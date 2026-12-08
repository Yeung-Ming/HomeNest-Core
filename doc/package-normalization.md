# 包结构规范化方案

## 1. 背景与目标

项目已重构为多模块工程（父模块 + `HomeNest-Core` + `Service`），但重构过程中包名只改了一半，当前处于混乱状态：

- **目录**已基本到位：Core 源码在 `com/github/yeungluhyun/core/`，Service 源码在 `com/github/yeungluhyun/service/`。
- **package 声明**不一致：混着 `com.github.core.*`、`com.service.core.*`、旧 `com.github.yeungluhyun.*`（缺 `.core`/`.service` 段）、以及正确的 `com.github.yeungluhyun.core.*` / `.service.*`。
- **import 语句**大量仍指向旧包名。
- **配置**中硬编码了旧包名（`@EnableJpaRepositories`、`beanconfig.yml`）。

**目标**：Core 模块全部代码归入 `com.github.yeungluhyun.core.*`，Service 模块全部代码归入 `com.github.yeungluhyun.service.*`，并修复因此牵动的 Spring 扫描配置。

## 2. 当前状态

三类问题：

1. **package 声明混乱**：部分文件已改为 `com.github.core.*`（缺 `yeungluhyun`），部分为 `com.service.core.*`（缺 `github.yeungluhyun`），部分仍是旧 `com.github.yeungluhyun.*`（缺 `.core`/`.service` 段），其余已是正确目标包名。
2. **import 指向旧包**：大量 `import` 引用 `com.github.yeungluhyun.context/response/devices/entity/repositry/views/services`，这些包已不存在或位置不对。
3. **配置硬编码旧包名**：`@EnableJpaRepositories` 的 `basePackages` 指向 `com.github.yeungluhyun.repositry`；`beanconfig.yml` 的 `parent-package` 指向 `com.github.yeungluhyun.devices.*`。

## 3. 目标包结构

```
com.github.yeungluhyun.core                     ← HomeNest-Core 模块
├── HomeNestCoreApplication
├── controller         （DeviceController / RaspberryPiController）
├── response           （Error / ResponseData / Success）
├── context            （AbstractClassSubClassFinder / RaspberryPiContext / RegistersBeanConfig
│                        ├── deviceTypeEnum
│                        ├── extension(.gpioregestry / .info / .operate)
│                        └── throwable）
└── devices            （roomexhaustfan / roomlight / toiletlight / toiletexhaustfan
                         ├── details / enums / operates / registies|registries / tools）

com.github.yeungluhyun.service                   ← Service 模块
├── entity             （BaseEntity / DeviceEntity / IOFeature / PiIoEntity / SerialEntity
│                        / SwitchEntity / SwitchTimerTaskRule / TriggerMethod）
├── repositry          （BaseRepository / DeviceRepository）
├── services.devices   （AbstractDevice / DeviceService / NormalDevice）
└── views              （InputTrigger / SerialUseIoId / SerialUseIoView）
```

## 4. 变更清单

> **深层子包处理规则**：只替换「根前缀」，深层子包路径**原样保留**，不合并、不拍平、不改名。
> - `com.github.core.<尾巴>` → `com.github.yeungluhyun.core.<尾巴>`
> - `com.service.core.<尾巴>` → `com.github.yeungluhyun.service.<尾巴>`（`com.service` → `com.github.yeungluhyun.service`，去掉多余 `core` 段）
> - 旧 import `com.github.yeungluhyun.<尾巴>` → 按所属模块补 `.core.` / `.service.`
>
> **拼写保留**：`registies`、`repositry` 等既有拼写一律不动（已确认，不修正）。

### A. package 声明修正（文件级）

**Core 模块 `com.github.core.*` → `com.github.yeungluhyun.core.*`（17 个文件）：**

| 文件 | 现状 package | 目标 package |
|---|---|---|
| controller/RaspberryPiController.java | com.github.core.controller | com.github.yeungluhyun.core.controller |
| controller/DeviceController.java | com.github.core.controller | 同上 |
| response/Error.java | com.github.core.response | com.github.yeungluhyun.core.response |
| response/ResponseData.java | com.github.core.response | 同上 |
| response/Success.java | com.github.core.response | 同上 |
| devices/roomlight/details/RoomLightRelayStatus.java | com.github.core.devices.roomlight.details | com.github.yeungluhyun.core.devices.roomlight.details |
| devices/roomlight/enums/RoomLightEnum.java | com.github.core.devices.roomlight.enums | 同前缀替换 |
| devices/roomlight/operates/RoomLightRelayStatusChange.java | com.github.core.devices.roomlight.operates | 同前缀替换 |
| devices/roomlight/registies/RoomLightIoRegistry.java | com.github.core.devices.roomlight.registies | 同前缀替换 |
| devices/toiletlight/details/ToiletLightRelayStatusDetail.java | com.github.core.devices.toiletlight.details | 同前缀替换 |
| devices/toiletlight/operates/ToiletLightRelayStatusChange.java | com.github.core.devices.toiletlight.operates | 同前缀替换 |
| devices/toiletexhaustfan/details/ToiletExhaustFanRelayStatus.java | com.github.core.devices.toiletexhaustfan.details | 同前缀替换 |
| devices/toiletexhaustfan/enums/ToiletExhaustFanEnum.java | com.github.core.devices.toiletexhaustfan.enums | 同前缀替换 |
| devices/toiletexhaustfan/operates/ToiletExhaustFanRelayChange.java | com.github.core.devices.toiletexhaustfan.operates | 同前缀替换 |
| devices/toiletexhaustfan/registries/ToiletExhaustFanGpioRegistry.java | com.github.core.devices.toiletexhaustfan.registries | 同前缀替换 |
| devices/roomexhaustfan/tools/CrcTools.java | com.github.core.devices.roomexhaustfan.tools | 同前缀替换 |
| devices/roomexhaustfan/tools/SiliconControlledCmd.java | com.github.core.devices.roomexhaustfan.tools | 同前缀替换 |

> 注：Core 其余文件（context/、roomexhaustfan 的 details/enums/operates/registries、toiletlight 的 enums/registies）已是正确包名，无需改动。

**Service 模块 `com.service.core.*` → `com.github.yeungluhyun.service.*`（8 个文件）：**

| 文件 | 现状 package | 目标 package |
|---|---|---|
| entity/TriggerMethod.java | com.service.core.entity | com.github.yeungluhyun.service.entity |
| repositry/BaseRepository.java | com.service.core.repositry | com.github.yeungluhyun.service.repositry |
| repositry/DeviceRepository.java | com.service.core.repositry | 同上 |
| services/devices/DeviceService.java | com.service.core.services.devices | com.github.yeungluhyun.service.services.devices |
| services/devices/NormalDevice.java | com.service.core.services.devices | 同上 |
| views/InputTrigger.java | com.service.core.views | com.github.yeungluhyun.service.views |
| views/SerialUseIoId.java | com.service.core.views | 同上 |
| views/SerialUseIoView.java | com.service.core.views | 同上 |

**测试文件（package + 目录都要改，2 个文件）：**

| 文件 | 现状 | 目标 |
|---|---|---|
| HomeNest-Core/src/test/java/com/github/yeungluhyun/FanControlCoreApplicationTests.java | package com.github.yeungluhyun; | 移到 `.../com/github/yeungluhyun/core/`，package `com.github.yeungluhyun.core` |
| Service/src/test/java/com/service/yeungluhyun/ServiceApplicationTests.java | package com.service.yeungluhyun; | 移到 `.../com/github/yeungluhyun/service/`，package `com.github.yeungluhyun.service` |

### B. import 语句修正（前缀映射）

| 旧前缀 | 新前缀 |
|---|---|
| `com.github.yeungluhyun.context.` | `com.github.yeungluhyun.core.context.` |
| `com.github.yeungluhyun.response.` | `com.github.yeungluhyun.core.response.` |
| `com.github.yeungluhyun.devices.` | `com.github.yeungluhyun.core.devices.` |
| `com.github.yeungluhyun.entity.` | `com.github.yeungluhyun.service.entity.` |
| `com.github.yeungluhyun.repositry.` | `com.github.yeungluhyun.service.repositry.` |
| `com.github.yeungluhyun.views.` | `com.github.yeungluhyun.service.views.` |
| `com.github.yeungluhyun.services.devices.` | `com.github.yeungluhyun.service.services.devices.` |

> 已正确（`com.github.yeungluhyun.core.*`、`com.github.yeungluhyun.service.*`）的 import 保持不变。

### C. 目录移动

仅两个测试文件需要移动目录（见 A 的「测试文件」）。主源码目录已就位，无需移动。

### D. 配置修复（Spring 扫描）

文件 `HomeNest-Core/src/main/java/com/github/yeungluhyun/core/HomeNestCoreApplication.java`：

1. **`@EnableJpaRepositories`**：`basePackages = "com.github.yeungluhyun.repositry"` → `"com.github.yeungluhyun.service.repositry"`（仓库实际在 Service 模块）。
2. **补充 `@EntityScan`**：`@EntityScan(basePackages = "com.github.yeungluhyun.service.entity")`（`DeviceEntity` 等 `@Entity` 在 Service 模块，默认扫描不到）。
3. **扩展组件扫描**：`@SpringBootApplication` → `@SpringBootApplication(scanBasePackages = "com.github.yeungluhyun")`（`DeviceService` 是 `@Component`，位于 Service 模块，默认只扫 `.core` 扫不到）。

文件 `HomeNest-Core/src/main/resources/beanconfig.yml`，4 处 `parent-package` 加 `.core` 段：

| 现状 | 目标 |
|---|---|
| com.github.yeungluhyun.devices.roomexhaustfan | com.github.yeungluhyun.core.devices.roomexhaustfan |
| com.github.yeungluhyun.devices.toiletlight | com.github.yeungluhyun.core.devices.toiletlight |
| com.github.yeungluhyun.devices.roomlight | com.github.yeungluhyun.core.devices.roomlight |
| com.github.yeungluhyun.devices.toiletexhaustfan | com.github.yeungluhyun.core.devices.toiletexhaustfan |

> `RegistersBeanConfig` 用 `@ConfigurationProperties(prefix="registers")` 读取这些值做设备类扫描，故必须同步。

## 5. 执行步骤（实施顺序）

1. 移动两个测试文件目录，并改其 package。
2. 修正全部 `package` 声明（A）。
3. 修正全部 `import`（B）。
4. 修正 `beanconfig.yml` 与 `HomeNestCoreApplication.java`（D）。
5. 全量 grep 校验无残留旧包名。
6. `mvn clean compile` + 跑测试验证。

## 6. 风险与注意事项

- `@EnableJpaRepositories` / `@EntityScan` / 组件扫描必须一起改，否则编译通过但运行期缺 Bean、缺实体映射。
- 当前 git 工作区存在「已暂存 rename 到 `com/github/core/`」与「未跟踪的 `com/github/yeungluhyun/`」并存的状态，实施后需 `git add -A` 重新收编，避免残留旧目录。
- `beanconfig.yml` 的 `parent-package` 若漏改，`RegistersBeanConfig` / `RaspberryPiContext` 会扫不到设备类。

## 7. 验证方式

- `grep -rn "com.github.core\|com.service.core\|com.github.yeungluhyun\.\(context\|response\|devices\|entity\|repositry\|views\|services\)" --include=*.java` 应无结果。
- `mvn clean compile` 通过（reactor 先 Service 后 Core）。
- `mvn test` 通过。
- 启动 Core 应用，确认 `device` 接口可分页查询（验证扫描配置生效）。

## 附：关键文件

- `HomeNest-Core/src/main/java/com/github/yeungluhyun/core/HomeNestCoreApplication.java`（改扫描配置）
- `HomeNest-Core/src/main/resources/beanconfig.yml`（改 parent-package）
- `HomeNest-Core/src/main/java/com/github/yeungluhyun/core/context/RegistersBeanConfig.java`（读取 beanconfig 的组件）
- 全部 `.java` 的 package / import（按上述映射）
- 两个测试文件（移动目录）
