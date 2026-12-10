# HomeNest V2 架构文档

> 版本：V2（feat/v2 多模块重构）
> 定位：运行在树莓派上的智能家居设备控制系统（HomeNest），通过 HTTP 接口对家里的一堆「用电器」做开关、调速、查询状态。

---

## 1. 项目概览

HomeNest 是一套跑在**树莓派（Raspberry Pi）**上的智能家居后端。核心思路很简单：

- 树莓派的 GPIO / 串口接各种真实设备（灯、换气扇等）；
- 用 **Pi4J** 库来操作这些 IO；
- 用 **Spring Boot** 暴露 HTTP 接口，让前端（App / 网页）能「查设备、看状态、控设备」；
- 设备的数据（叫什么名字、绑了哪个引脚、定时开关规则）存在 **SQLite** 里。

目前接入了 4 台设备：**房间灯、厕所灯、厕所换气扇、房间换气扇**（其中房间换气扇带 RS232 可控硅调速）。

### 技术栈

| 层面 | 技术 | 说明 |
|---|---|---|
| 语言 / JDK | Java 21 | 用了虚拟线程 `Thread.ofVirtual()` |
| 框架 | Spring Boot 4.1.1 | WebMVC + JPA + Actuator |
| 硬件 | Pi4J 2.7.0 | 树莓派 GPIO / 串口（pigpio provider） |
| 数据库 | SQLite（sqlite-jdbc） | 单文件库 `data/homeset_db.db`，Hibernate 社区方言 |
| 持久层 | Spring Data JPA / Hibernate | 实体映射 + 仓库 |
| 构建 | Maven 多模块 | 父模块 + `core` + `service` |
| 工具库 | Hutool、Fastjson2、Lombok | Bean 拷贝、序列化等 |

---

## 2. 整体架构（大白话）

整个项目分**两个 Maven 模块**，职责非常清晰：

- **`service` 模块（底层，偏"数据 + 设备模型"）**：负责「数据怎么存、设备本体长什么样」。里面有 JPA 实体（设备、开关、IO 引脚、定时规则）、数据仓库、以及一个 `AbstractDevice` 抽象类（管真实的开关动作 + 定时开关逻辑）。它依赖 Pi4J 和数据库。
- **`core` 模块（上层，偏"Web + 设备插件"）**：负责「对外提供 HTTP 接口」和「每种设备怎么具体实现」。里面是 Spring Boot 启动类、Controller、以及一套**设备扩展框架**——每接入一种新设备，就按约定写一个包，自动被系统发现。

依赖方向是单向的：**core 依赖 service**（core 的 pom 里引了 service），service 不依赖 core。这样把「稳定领域模型」和「多变的设备实现/接口层」拆开。

用一句话概括数据流：

```
浏览器/App  --HTTP-->  Controller  --发现设备Bean-->  设备扩展(Detail/Operate)
                                                     --找注册器-->  GPIO/串口注册器  -->  Pi4J --> 真实硬件
                              |
                              +-->  DeviceService --> Repository --> SQLite
```

---

## 3. 架构图

```mermaid
flowchart TB
    subgraph Client["① 客户端"]
        APP["浏览器 / App"]
    end

    subgraph Core["② core 模块（HomeNest-Core）：Web + 设备扩展框架"]
        direction TB
        subgraph Web["表现层 controller"]
            DC["DeviceController<br/>/device —— 设备分页查询"]
            RC["RaspberryPiController<br/>/ —— 设备列表 / 详情 / 操作"]
        end

        subgraph Ext["设备扩展框架 context.extension"]
            EB["AbstractExtensionBase<br/>deviceName() / getRegistries() / findByType()"]
            GR["AbstractGpioRegistry&lt;T&gt;<br/>GPIO·串口注册 + ioOperate()"]
            DD["AbstractDeviceDetail<br/>设备详情抽象"]
            DO["AbstractDeviceOperate<br/>设备操作抽象"]
        end

        subgraph Ctx["运行期发现 context"]
            FINDER["AbstractClassSubClassFinder<br/>从 Spring 容器收集派生 Bean"]
            RPC["RaspberryPiContext<br/>启动时统一注册 GPIO"]
            CFG["RegistersBeanConfig<br/>读取 beanconfig.yml"]
        end

        subgraph DevImpl["设备实现 devices"]
            RL["房间灯 roomlight · GPIO23"]
            TL["厕所灯 toiletlight · GPIO25"]
            TEF["厕所换气扇 toiletexhaustfan · GPIO24"]
            REF["房间换气扇 roomexhaustfan · GPIO18 + RS232"]
        end

        RESP["response 统一返回体<br/>ResponseData / Success / Error"]
        EXH["throwable 全局异常<br/>ServiceException / GlobalExceptionHandler"]
    end

    subgraph Service["③ service 模块：设备模型 + 数据"]
        DS["DeviceService<br/>设备分页查询 / 保存 / 更新"]
        AD["AbstractDevice / NormalDevice<br/>开关控制 + 定时开关任务"]
        subgraph DAO["数据访问"]
            REPO["BaseRepository / DeviceRepository"]
            ENTITY["entity JPA 实体<br/>Device / Switch / PiIo / Serial / 规则"]
        end
    end

    subgraph Infra["④ 基础设施"]
        PI4J["Pi4J 2.7.0<br/>GPIO / 串口"]
        SQLITE[("SQLite<br/>data/homeset_db.db")]
    end

    APP -->|"HTTP"| Web
    DC --> DS
    RC --> FINDER
    RC --> CFG
    RC -->|"调用"| DevImpl
    FINDER -->|"注入"| Ext
    RPC --> FINDER
    RPC --> CFG
    DevImpl -->|"继承"| Ext
    DevImpl --> PI4J
    AD --> PI4J
    DS --> REPO
    REPO --> ENTITY
    ENTITY --> SQLITE
    RESP -.-> Web
```

---

## 4. 核心设计：设备扩展框架（最值得看懂的部分）

这是整个项目最有意思、也最容易绕晕的地方。它本质上是一套**"约定式插件机制"**：系统不写死「房间灯怎么控、换气扇怎么控」，而是定义了几条抽象的"插座"，每种设备各写一个实现类去"插"进去。Spring 启动后，系统用反射/容器把所有的实现类找出来，按 URL 里的设备名动态路由。

### 4.1 四个"插座"（抽象基类）

| 抽象类 | 作用 | 子类必须实现 |
|---|---|---|
| `AbstractExtensionBase` | 一切设备扩展的根 | `deviceName()`（返回设备中文名，如"房间灯"） |
| `AbstractGpioRegistry<T extends IO>` | 一个"IO 注册器"，负责把某个 GPIO/串口初始化为 Pi4J 的 IO 对象，并提供 `ioOperate()` 安全地操作它 | `gpioRegistry(context)` |
| `AbstractDeviceDetail` | 查设备状态（详情） | `methodName()`、`detail(registries)` |
| `AbstractDeviceOperate` | 操作设备（下发指令） | `methodName()`、`operate(registries, param)` |

关键机制：

1. **`AbstractClassSubClassFinder`**：拿 Spring 的 `ApplicationContext`，`getBeansOfType(抽象类.class)` 一把捞出所有实现类 Bean。这是"发现设备"的引擎。
2. **`RegistersBeanConfig`**：读 `beanconfig.yml` 里的 `registers.modules`，每条记录一个设备的 `name`（中文名）、`parentPackage`（该设备代码所在的包）、`deviceType`（Switch 开关 / Speeder 调速）、`icon`。
3. **名字 + 包双重校验**（`RaspberryPiController.checkTheModuleIsRegistered`）：一个实现类 Bean 只有在 `beanconfig.yml` 里登记过（`name` 对得上、且它的包名包含对应 `parentPackage`）才被承认。这样"接没接这个设备"由配置决定，代码里写死的设备可以被一键禁用。
4. **`deviceName()` 就是路由键**：URL `/房间换气扇` 进来，框架把所有 `AbstractDeviceDetail` 里 `deviceName()` 等于"房间换气扇"的 Bean 筛出来，并行执行。

### 4.2 类关系图

```mermaid
classDiagram
    class AbstractExtensionBase {
        <<abstract>>
        +deviceName() String
        +getRegistries(deviceName) List~AbstractGpioRegistry~
        +findByType(beans, type) T
    }
    class AbstractGpioRegistry {
        <<abstract>>
        -T io
        +registry(context)
        +ioOperate(Consumer~T~)
        #gpioRegistry(context) T
    }
    class AbstractDeviceDetail {
        <<abstract>>
        +resultName() String
        +detail() Map
        #methodName() String
        #detail(registries) Map
    }
    class AbstractDeviceOperate {
        <<abstract>>
        +resultName() String
        +operate(param) Map
        #methodName() String
        #operate(registries, param) Map
    }
    class AbstractClassSubClassFinder {
        +getSubClassBeans(type) Map
        +getSubClassBeansToList(type) List
    }
    class RegistersBeanConfig {
        -modules List~Module~
    }
    class RoomLightIoRegistry
    class RoomLightRelayStatus
    class RoomLightRelayStatusChange
    class RoomExhaustFanSerialIoRegistry

    AbstractExtensionBase <|-- AbstractGpioRegistry
    AbstractExtensionBase <|-- AbstractDeviceDetail
    AbstractExtensionBase <|-- AbstractDeviceOperate

    AbstractGpioRegistry <|-- RoomLightIoRegistry
    AbstractGpioRegistry <|-- RoomExhaustFanSerialIoRegistry
    AbstractDeviceDetail <|-- RoomLightRelayStatus
    AbstractDeviceOperate <|-- RoomLightRelayStatusChange

    AbstractDeviceDetail ..> AbstractClassSubClassFinder : 查找注册器
    AbstractDeviceOperate ..> AbstractClassSubClassFinder : 查找注册器
    AbstractClassSubClassFinder ..> RegistersBeanConfig : 校验是否登记
```

---

## 5. 时序图

### 5.1 设备列表（`GET /`）

```mermaid
sequenceDiagram
    participant C as 客户端
    participant RC as RaspberryPiController
    participant CFG as RegistersBeanConfig
    C->>RC: GET /
    RC->>CFG: getModules()（读 beanconfig.yml）
    CFG-->>RC: 已登记设备列表
    RC->>RC: BeanUtil.beanToMap 转成 Map 列表
    RC-->>C: Success(设备名称列表)
```

### 5.2 设备详情（`GET /{name}`）

```mermaid
sequenceDiagram
    participant C as 客户端
    participant RC as RaspberryPiController
    participant F as AbstractClassSubClassFinder
    participant D as AbstractDeviceDetail 实现类
    participant R as AbstractGpioRegistry 实现类

    C->>RC: GET /房间换气扇
    RC->>F: getSubClassBeans(AbstractDeviceDetail)
    F-->>RC: 所有详情 Bean
    RC->>RC: 过滤 deviceName()=="房间换气扇" + 校验已登记
    par 并行执行每个匹配的 Detail Bean
        RC->>D: detail()
        D->>F: getRegistries("房间换气扇") 找注册器
        D->>R: findByType(...) 拿到目标注册器
        D->>R: ioOperate(output -> ...)（synchronized 安全操作 IO）
        R-->>D: 状态结果 Map
        D-->>RC: Map.Entry(resultName, 结果)
    end
    RC->>RC: 合并所有结果 -> {deviceName, methodResult}
    RC-->>C: Success(详情)
```

### 5.3 操作设备（`POST /{name}`）

```mermaid
sequenceDiagram
    participant C as 客户端
    participant RC as RaspberryPiController
    participant F as AbstractClassSubClassFinder
    participant O as AbstractDeviceOperate 实现类
    participant R as AbstractGpioRegistry 实现类

    C->>RC: POST /房间灯  body={relay:{status:true}}
    RC->>F: getSubClassBeans(AbstractDeviceOperate)
    F-->>RC: 所有操作 Bean
    RC->>RC: 过滤 deviceName()=="房间灯" + 校验已登记
    par 并行执行匹配的 Operate Bean
        RC->>O: operate(body)
        O->>O: getRegistries("房间灯") 找注册器
        O->>R: findByType(...)
        O->>R: ioOperate(output -> output.high()/low())
        R-->>O: 操作结果
        O-->>RC: Map.Entry(resultName, 结果)
    end
    RC->>RC: 合并结果
    RC-->>C: Success(操作结果)
```

### 5.4 GPIO 注册（启动期，当前代码已注释）

```mermaid
sequenceDiagram
    participant APP as 应用启动
    participant RPC as RaspberryPiContext
    participant F as AbstractClassSubClassFinder
    participant CFG as RegistersBeanConfig
    participant R as AbstractGpioRegistry 实现类

    APP->>RPC: PiAutoContext() 创建 Pi4J 上下文
    RPC->>F: getSubClassBeansToList(AbstractGpioRegistry)
    F-->>RPC: 所有注册器 Bean
    loop 每个注册器 Bean
        RPC->>CFG: 该 Bean 的包是否在 yml 的 parentPackage 里？
        alt 已登记
            RPC->>R: registry(context) -> gpioRegistry(context)
            R-->>RPC: IO 对象挂到 io 字段上
        else 未登记
            RPC->>R: 跳过（不注册）
        end
    end
```

> ⚠️ 注意：`RaspberryPiContext.PiAutoContext()` 当前返回 `null`，上面的启动期 GPIO 自动注册逻辑被注释掉了。也就是说目前 GPIO 注册并未在启动时统一触发，属于"半成品/待接通"状态，详见第 9 节。

---

## 6. 模块大白话说明

### 6.1 `core` 模块（HomeNest-Core）

| 包 | 大白话 |
|---|---|
| `HomeNestCoreApplication` | 程序入口。干三件事：建 `data` 目录、扫整个 `com.github.yeungluhyun` 包、把 JPA 的仓库/实体位置指到 service 模块。 |
| `controller` | 对外 HTTP 接口。`DeviceController` 管设备增删改查分页；`RaspberryPiController` 管"设备列表 / 详情 / 操作"，是设备扩展框架的调度入口。 |
| `context` | 运行期"发现设备"的地盘。`AbstractClassSubClassFinder` 从 Spring 容器捞派生类；`RaspberryPiContext` 负责启动时注册 GPIO；`RegistersBeanConfig` 读 yml 配置。 |
| `context.extension` | 设备扩展框架的抽象基类（详见第 4 节），是"接设备"的插座。 |
| `context.deviceTypeEnum` | `DeviceTypeEnum`：设备类型枚举，目前只有 `Switch`（开关）和 `Speeder`（调速）。 |
| `context.throwable` | `ServiceException` 业务异常 + `GlobalExceptionHandler` 全局异常处理器，统一转成 `Error` 返回。 |
| `devices/*` | 每种真实设备的具体实现，按"一个设备一个包"组织。 |
| `response` | 统一返回体 `ResponseData`（success/code/message/data），`Success` / `Error` 是它的两个子类。 |

### 6.2 `service` 模块

| 包 | 大白话 |
|---|---|
| `DeviceService` | 设备业务服务。用 `ConcurrentHashMap.newKeySet()` 做内存缓存 + `Semaphore` 控制并发，提供分页查询/保存/更新。 |
| `devices.AbstractDevice` | 设备本体的抽象类：把实体里的开关绑定成 Pi4J 的输入/输出引脚，实现 `open()` 开关动作，还带了**临时定时开关**和**长期定时开关（按星期几 + 忽略日期）**两套定时逻辑。 |
| `devices.NormalDevice` | `AbstractDevice` 的最简单子类——普通开关设备。 |
| `entity` | JPA 实体（见第 8 节数据模型）。 |
| `repositry` | Spring Data JPA 仓库。`BaseRepository` 是自定义父接口（提供逻辑删除相关的查询），`DeviceRepository` 继承它。 |
| `views` | 一些"视图/关联"类：`SerialUseIoView`（串口用了哪些 GPIO 的关联表实体）、`InputTrigger`（输入触发，已注释弃用）等。 |

### 6.3 四个设备实现（`core/devices/*`）

| 设备 | 包 | 硬件 | 类型 |
|---|---|---|---|
| 房间灯 | `roomlight` | GPIO 23 继电器 | Switch |
| 厕所灯 | `toiletlight` | GPIO 25 继电器 | Switch |
| 厕所换气扇 | `toiletexhaustfan` | GPIO 24 继电器 | Switch |
| 房间换气扇 | `roomexhaustfan` | GPIO 18（继电器）+ RS232 串口可控硅调速 | Speeder |

每个设备包内一般按同样结构拆：

- `enums/`：设备名、方法名的常量（如 `DEVICE_NAME("房间灯")`、`RELAY_METHOD("relay")`）。
- `registries/`（个别拼作 `registies`）：GPIO/串口注册器，继承 `AbstractGpioRegistry`。
- `details/`：查状态，继承 `AbstractDeviceDetail`。
- `operates/`：下发操作，继承 `AbstractDeviceOperate`。
- `tools/`（仅房间换气扇）：串口协议工具。`SiliconControlledCmd` 拼装 Modbus 风格命令，`CrcTools` 算 CRC16-Modbus 校验。

**房间换气扇**最特殊：调速不是 GPIO，而是走 RS232 串口发命令（`/dev/ttyAMA0`，9600 8N1），用可控硅调电压百分比。`RoomExhaustFanSerialIoRegistry` 把 Pi4J 的 `Serial` 包装成 `SerialExtension`，提供 `sendRequest(packet, timeout)` 同步收发 8 字节报文。

---

## 7. 模块目录结构

```
HomeNest/                                   ← git 仓库根（父 POM）
├── pom.xml                                 ← 父 POM（packaging=pom，modules=core+service）
├── .gitignore
├── data/
│   └── homeset_db.db                       ← 运行时 SQLite 库
├── doc/                                    ← 文档（本文档在此）
├── core/                                   ← ② core 模块（HomeNest-Core）
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/github/yeungluhyun/core/
│       │   ├── HomeNestCoreApplication.java
│       │   ├── controller/
│       │   │   ├── DeviceController.java
│       │   │   └── RaspberryPiController.java
│       │   ├── response/
│       │   │   ├── ResponseData.java
│       │   │   ├── Success.java
│       │   │   └── Error.java
│       │   ├── context/
│       │   │   ├── AbstractClassSubClassFinder.java
│       │   │   ├── RaspberryPiContext.java
│       │   │   ├── RegistersBeanConfig.java
│       │   │   ├── deviceTypeEnum/
│       │   │   │   └── DeviceTypeEnum.java
│       │   │   ├── extension/
│       │   │   │   ├── AbstractExtensionBase.java
│       │   │   │   ├── gpioregestry/AbstractGpioRegistry.java
│       │   │   │   ├── info/AbstractDeviceDetail.java
│       │   │   │   └── operate/AbstractDeviceOperate.java
│       │   │   └── throwable/
│       │   │       ├── GlobalExceptionHandler.java
│       │   │       └── ServiceException.java
│       │   └── devices/
│       │       ├── roomlight/
│       │       │   ├── details/RoomLightRelayStatus.java
│       │       │   ├── enums/RoomLightEnum.java
│       │       │   ├── operates/RoomLightRelayStatusChange.java
│       │       │   └── registies/RoomLightIoRegistry.java
│       │       ├── toiletlight/
│       │       │   ├── details/ToiletLightRelayStatusDetail.java
│       │       │   ├── enums/ToiletLightEnums.java
│       │       │   ├── operates/ToiletLightRelayStatusChange.java
│       │       │   └── registies/ToiletLightRelayIoRegistry.java
│       │       ├── toiletexhaustfan/
│       │       │   ├── details/ToiletExhaustFanRelayStatus.java
│       │       │   ├── enums/ToiletExhaustFanEnum.java
│       │       │   ├── operates/ToiletExhaustFanRelayChange.java
│       │       │   └── registries/ToiletExhaustFanGpioRegistry.java
│       │       └── roomexhaustfan/
│       │           ├── details/RoomExhaustFanPower.java
│       │           ├── enums/ (CmdIndexes / DetailResponseKey / RoomExhaustFanEnums)
│       │           ├── operates/RoomExhaustFanPowerOperate.java
│       │           ├── registries/ (RoomExhaustFanGpioRegistry / RoomExhaustFanSerialIoRegistry)
│       │           └── tools/ (CrcTools / SiliconControlledCmd)
│       └── resources/
│           ├── application.yml               ← 数据源 / JPA / 引入 beanconfig.yml
│           └── beanconfig.yml                ← registers.modules 设备登记表
└── service/                                ← ③ service 模块
    ├── pom.xml
    └── src/main/java/com/github/yeungluhyun/service/
        ├── DeviceService.java
        ├── devices/
        │   ├── AbstractDevice.java
        │   └── NormalDevice.java
        ├── entity/
        │   ├── BaseEntity.java
        │   ├── DeviceEntity.java
        │   ├── IOFeature.java
        │   ├── PiIoEntity.java
        │   ├── SerialEntity.java
        │   ├── SwitchEntity.java
        │   ├── SwitchTimerTaskRule.java
        │   ├── TimerTaskIgnore.java
        │   └── TriggerMethod.java
        ├── repositry/
        │   ├── BaseRepository.java
        │   └── DeviceRepository.java
        └── views/
            ├── InputTrigger.java
            ├── SerialUseIoId.java
            └── SerialUseIoView.java
```

---

## 8. 数据模型（实体关系）

所有实体都继承 `BaseEntity`（含 `id`、`version` 乐观锁、`deleted` 逻辑删除标记）。

| 实体 | 表 | 大白话 |
|---|---|---|
| `DeviceEntity` | `device` | 设备：名字 `name`，关联一个开关 `switchEntity`，多对多关联串口用到的 GPIO。 |
| `SwitchEntity` | `switch` | 开关：输入引脚 `diAddress`、输出引脚 `doAddress`、输入/输出触发方式（高/低电平）。 |
| `PiIoEntity` | `pi_io` | 一个树莓派 IO 引脚：地址 `address` + 功能 `feature`（DO/DI/PWM/I2C 等）。 |
| `SerialEntity` | `serial_device` | 串口设备：串口地址 `comAddress`，多对多关联用到的 GPIO 列表。 |
| `SwitchTimerTaskRule` | `switch_timer_task_rule` | 长期定时开关规则：星期几（`day` 位掩码 0~127）、时间、持续时间、开/关。 |
| `TimerTaskIgnore` | `timer_task_ignore` | 定时任务忽略日期：某个 `ignoreDate`（yyyy-MM-dd）当天不执行。 |
| `SerialUseIoView` | `serial_use_io_view` | 串口↔GPIO 关联（`@EmbeddedId` 复合主键）。 |

```mermaid
erDiagram
    DEVICE ||--o| SWITCH : "绑定开关"
    SWITCH }o--|| PI_IO : "输出引脚(do)"
    SWITCH }o--|| PI_IO : "输入引脚(di)"
    DEVICE ||--o{ SWITCH_TIMER_TASK_RULE : "拥有定时规则"
    DEVICE ||--o{ TIMER_TASK_IGNORE : "拥有忽略日期"
    SERIAL_DEVICE }o--o{ SERIAL_USE_IO_VIEW : "使用多个GPIO"
    DEVICE {
        long id
        string name
    }
    SWITCH {
        long id
        string doTriggerMethod
        string diTriggerMethod
    }
    PI_IO {
        long id
        int address
        string feature
    }
```

---

## 9. 现状与注意事项（读代码时别踩坑）

1. **GPIO 自动注册未接通**：`RaspberryPiContext.PiAutoContext()` 直接 `return null`，`invokeTheAllRegisters` 没被执行。也就是说"启动时统一把 GPIO 注册起来"这套机制目前是停用的。
2. **两套设备抽象并存、尚未打通**：
   - `core` 侧的 `AbstractDeviceDetail` / `AbstractDeviceOperate`（Web 用的设备扩展，目前生效）；
   - `service` 侧的 `AbstractDevice` / `NormalDevice`（带开关 + 定时逻辑的真实设备模型，目前**没有**被 Controller 调用，处于"造好了但没接上"状态）。
   两者将来大概率要合并/打通：Web 操作最终落到 `AbstractDevice.open()` 这类真实动作上。
3. **`DeviceService.getAllDevice` 的缓存语义有点绕**：首次查库后塞进 `deviceEntities` 内存缓存，之后分页直接对内存集合做 `skip/limit`；`save()` 会清空缓存。要注意并发下 `ConcurrentHashMap.newKeySet()` 的元素顺序不保证，`skip/limit` 分页可能不稳定。
4. **拼写不统一但刻意保留**：`registies`（错拼）、`repositry`（错拼）、`Height`（应为 High）等，属于历史遗留，重构文档中已明确"不改"。
5. **数据库路径**：`application.yml` 里配的是 `jdbc:sqlite:./data/homeset_db.db`，而 `HomeNestCoreApplication` 启动时 `Files.createDirectories("data")` 保证目录存在——即工作目录下要有 `data/`。
6. **`@Async` 与手动线程池混用**：`RaspberryPiController` 的 detail/operate 用了 `@Async` + 手动 `newFixedThreadPool` 并行执行多个设备 Bean，异常被 `.exceptionally` 吞掉转成结果里的 `msg`，方便前端定位。
7. **串口协议是"死循环等应答"**：`RoomExhaustFanSerialIoRegistry.sendRequest` 用 `while(true)` 读串口直到返回非全 0 或超时，`RoomExhaustFanPowerOperate` 设置电压时也是 `while(true)` 等回包比对，没有重试上限，理论上可能卡死。

---

## 10. 如何新增一种设备（扩展框架的使用姿势）

假设要接一台"厨房灯"，只需三步，不用动任何框架代码：

1. **建包 + 写三个类**（照抄 `roomlight` 的结构）：
   - `kitchenlight/enums/KitchenLightEnums.java`（定义 `DEVICE_NAME`、方法名）；
   - `kitchenlight/registies/KitchenLightIoRegistry.java`（继承 `AbstractGpioRegistry<DigitalOutput>`，写死 GPIO 地址）；
   - `kitchenlight/details/KitchenLightRelayStatus.java` + `kitchenlight/operates/KitchenLightRelayStatusChange.java`。
2. **在 `beanconfig.yml` 登记**：
   ```yaml
   - name: "厨房灯"
     parent-package: com.github.yeungluhyun.core.devices.kitchenlight
     device-type: Switch
     icon: ""
   ```
3. 重启即可：`GET /厨房灯` 查状态、`POST /厨房灯` 操作，全由框架自动发现并路由。

这正是"开闭原则"的落地：**对扩展开放（加设备只加包），对修改关闭（框架/Controller 不用改）。**
