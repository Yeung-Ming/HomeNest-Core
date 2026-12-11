# IO 占用中间表：分阶段并行开发计划

> 日期：2026-12-11
> 依据：`doc/IO占用中间表方案.md`
> 状态：开发计划（本文档只描述计划，未修改代码）

---

## 1. 目标

把 `doc/IO占用中间表方案.md` 中的设计拆成**可并行执行**的开发任务：

- 4 条工作流（模型、数据库脚本、查询层、验证）尽量同时推进；
- 明确每条工作流的**前置依赖**和**文件边界**，避免多人/多 Agent 改同一个文件；
- 给出每个阶段的合并点、验收标准和回滚方式。

设计要点不变：

- `io_use_view` 是物理中间表，`io_id` 主键 + `device_id`；
- switch 的 `do/di` 与串口 `pi_io_list` 的 GPIO 都写入中间表；
- `PiIORepository` 用**一条 LEFT JOIN** 返回 `IoResultView`；
- `IoResultView` 是 **interface 投影**；
- `IoUseView` 仍是实体，供 `SerialEntity.piIoList` 使用。

---

## 2. 并行化前提：冻结契约

> 阶段 0 的唯一目的就是把这些契约定死。契约不变，后续 4 条车道才能互不阻塞。

### 2.1 表/列契约

```sql
-- Hibernate 根据 IoUseView 生成
CREATE TABLE io_use_view (
    io_id bigint not null,
    device_id bigint,
    primary key (io_id)
);

-- Hibernate ddl-auto=update 给 pi_io 增加
ALTER TABLE pi_io ADD COLUMN driver_board varchar(255);
```

| 来源 | `io_id` | `device_id` |
|---|---|---|
| switch `do` | `switch.do` | `device.id` |
| switch `di` | `switch.di` | `device.id` |
| 串口 GPIO | `pi_io_list.io_id` | `serial_ids` 中该串口所属 `device.id`，可为 `NULL` |

### 2.2 查询投影契约

`IoResultView` 的 getter 与 JPQL 别名必须一一对应：

| getter | JPQL 别名 | 类型 |
|---|---|---|
| `getId()` | `id` | `long` |
| `getVersion()` | `version` | `int` |
| `getDeleted()` | `deleted` | `Boolean` |
| `getAddress()` | `address` | `Integer` |
| `getFeature()` | `feature` | `IOFeature` |
| `getDescription()` | `description` | `String` |
| `getDriverBoard()` | `driverBoard` | `String` |
| `isUsed()` | `used` | `boolean` |

### 2.3 触发器事件契约

| 源表事件 | 触发器 |
|---|---|
| `device` INSERT / UPDATE `switch_id` / UPDATE `deleted` / DELETE | `trg_device_*` |
| `switch` INSERT / UPDATE `do,di,deleted` / DELETE | `trg_switch_*` |
| `pi_io_list` INSERT / DELETE | `trg_pi_io_list_*` |
| `serial_ids` INSERT / UPDATE / DELETE | `trg_serial_ids_*` |
| `serial_device` UPDATE `deleted` / DELETE | `trg_serial_device_*` |

### 2.4 脚本契约

- `schema.sql` / `data.sql` 使用 `@@` 作为语句分隔符；
- `application.yml` 配置：
  - `spring.sql.init.mode=always`
  - `spring.sql.init.separator=@@`
  - `spring.jpa.defer-datasource-initialization=true`
- `data.sql` 每次启动 `DELETE + 重新回填 io_use_view`（单实例部署）。

---

## 3. 工作流与依赖

```mermaid
flowchart LR
    T0["阶段 0<br/>冻结契约"]

    T11["T1.1 IoUseView<br/>io_id 主键"]
    T12["T1.2 PiIoEntity<br/>driverBoard"]
    T21["T2.1 SerialEntity / DeviceEntity<br/>+ 删除遗留类"]
    T31["T3.1 schema.sql<br/>触发器"]
    T32["T3.2 data.sql<br/>回填"]
    T33["T3.3 application.yml<br/>SQL 初始化"]
    T41["T4.1 IoResultView<br/>interface 投影"]
    T42["T4.2 PiIORepository<br/>单条 LEFT JOIN"]
    T43["T4.3 IoService<br/>参数归一化"]
    T51["T5.1 触发器验证"]
    T52["T5.2 Spring SQL 解析验证"]
    T61["T6.1 JPQL 投影测试"]
    T71["T7.1 应用启动集成"]
    T72["T7.2 driver_board 回填"]
    T81["T8.1 GET /io 端到端"]

    T0 --> T11
    T0 --> T12
    T0 --> T31
    T0 --> T32
    T0 --> T33
    T0 --> T41

    T11 --> T21
    T11 --> T42
    T12 --> T42
    T41 --> T42
    T42 --> T43

    T31 --> T51
    T32 --> T51
    T31 --> T52
    T33 --> T52

    T43 --> T61
    T11 --> T71
    T12 --> T71
    T21 --> T71
    T33 --> T71
    T43 --> T71

    T12 --> T72
    T71 --> T81
    T72 --> T81
```

### 3.1 四条可并行车道

| 车道 | 内容 | 文件边界 |
|---|---|---|
| **A 模型** | `IoUseView`、`SerialEntity`、`DeviceEntity`、删除遗留类 | `service/.../views/IoUseView.java`、`service/.../entity/*` |
| **B 数据** | `PiIoEntity.driverBoard`、触发器脚本、回填脚本、SQL 初始化配置 | `PiIoEntity.java`、`core/src/main/resources/*` |
| **C 查询** | `IoResultView` interface、`PiIORepository`、`IoService` | `service/.../views/IoResultView.java`、`service/.../repositry/PiIORepository.java`、`core/.../io/services/IoService.java` |
| **D 验证** | 触发器场景、Spring 脚本解析、JPQL 投影、端到端 | 测试文件 / 临时 SQLite 库 |

四类车道的文件基本不重叠，可以同时开工。

---

## 4. 阶段计划

### Phase 0：契约冻结（阻塞项，约 0.5 天）

| 项 | 内容 |
|---|---|
| 任务 | 确认 §2 的表、投影、触发器、脚本契约 |
| 产出 | 本文档 §2 定稿；所有车道负责人确认 |
| 门禁 | 没有未决的表/列/别名问题 |
| 并行 | 无，这是所有车道的共同起点 |

### Phase 1：模型与脚本并行（约 1 天）

三条车道同时开工：

| 任务 | 车道 | 依赖 | 产出 |
|---|---|---|---|
| **T1.1** `IoUseView` 改成 `io_id` 主键的简单实体 | A | T0 | `IoUseView.java` |
| **T1.2** `PiIoEntity` 增加 `driverBoard` | B | T0 | `PiIoEntity.java` |
| **T2.1** `SerialEntity.piIoList -> Set<IoUseView>`、`DeviceEntity.serials -> Set<SerialEntity>`、删除 `SerialUseIoView`/`SerialUseIoId` | A | T1.1 | `SerialEntity.java`、`DeviceEntity.java`、删除两个遗留类 |
| **T3.1** `schema.sql` 14 个触发器 | B | T0 | `core/src/main/resources/schema.sql` |
| **T3.2** `data.sql` 启动回填 | B | T0 | `core/src/main/resources/data.sql` |
| **T3.3** `application.yml` SQL 初始化配置 | B | T0 | `application.yml` |
| **T4.1** `IoResultView` 改为 interface | C | T0 | `IoResultView.java` |

**并行说明**

- T1.1 是 T2.1 和 T4.2 的硬前置，应优先合并。
- T1.2、T3.1、T3.2、T3.3、T4.1 都不依赖 T1.1，可与 T1.1 同时做。
- T2.1 在 T1.1 合并后立即开始，可与 T3.x / T4.1 并行。

**Phase 1 验收**

- 模型代码编译通过，Hibernate 映射能建出 `io_use_view`；
- `schema.sql` / `data.sql` 在临时 SQLite 库上可完整执行；
- `application.yml` 配置就绪。

### Phase 2：查询层与验证并行（约 1 天）

| 任务 | 车道 | 依赖 | 产出 |
|---|---|---|---|
| **T4.2** `PiIORepository.findAllWithUsed(driverBoard)`：JPQL 左连 `io_use_view` | C | T1.1、T1.2、T4.1 | `PiIORepository.java` |
| **T4.3** `IoService.getAllIo`：空字符串归一化后调用 T4.2 | C | T4.2 | `IoService.java` |
| **T5.1** 触发器场景验证：switch、串口、软删除、换 switch、双触发器 | D | T3.1、T3.2 | 临时 SQLite 验证记录 |
| **T5.2** Spring SQL 解析验证：`@@` + `BEGIN...END` | D | T3.1、T3.2、T3.3 | 验证记录 |

**并行说明**

- C 车道在 T1.1/T1.2/T4.1 合并后开始；T4.2 与 T5.1/T5.2 完全并行。
- D 车道不写生产代码，只准备临时 SQLite 库和验证 SQL。
- T5.1 需要覆盖：
  - switch 新增 do/di；
  - switch 修改 do/di；
  - device 软删除/恢复；
  - 串口 `pi_io_list` 新增/删除；
  - `serial_ids` 绑定/解绑；
  - device 更换 switch；
  - 两个 device 触发器同时触发时的最终收敛结果。

**Phase 2 验收**

- `findAllWithUsed` 生成**一条** `select ... from pi_io left join io_use_view ...`；
- 投影接口的所有 getter 可正常取值；
- 触发器验证场景全部通过。

### Phase 3：测试与启动集成（约 1 天）

| 任务 | 车道 | 依赖 | 产出 |
|---|---|---|---|
| **T6.1** JPQL 投影测试：临时 SQLite、显式 id、used、driverBoard、枚举 | D | T4.2、T4.3 | `PiIORepositoryJpqlTest`（建议新增） |
| **T7.1** 应用启动集成：Hibernate DDL + `schema.sql` + `data.sql` | D | T1.1、T1.2、T2.1、T3.1、T3.2、T3.3、T4.3 | 启动验证记录 |
| **T7.2** `pi_io.driver_board` 数据回填 | B/D | T1.2 | 回填 SQL / 数据 |

**并行说明**

- T6.1 只依赖查询层，可在应用启动前先验证 SQL。
- T7.2 只依赖 `driver_board` 列存在，可与 T7.1 并行；但端到端过滤测试必须在 T7.2 之后。
- T7.1 必须在树莓派或可初始化 Pi4J 的环境执行；Windows 开发机只能做编译和 SQL 层验证。

**Phase 3 验收**

- 应用启动后 `io_use_view`、触发器、`driver_board` 均存在；
- `data.sql` 回填无报错；
- T6.1 测试通过。

### Phase 4：端到端与收尾（约 0.5 天）

| 任务 | 车道 | 依赖 | 产出 |
|---|---|---|---|
| **T8.1** `GET /io` 端到端：switch do/di、串口 GPIO、driverBoard 过滤 | D | T7.1、T7.2 | 接口验证记录 |
| **T8.2** 回归：`IoController` 不变、JSON 字段不变、单条 SQL | D | T8.1 | 回归记录 |

**Phase 4 验收**

- switch 设备的 do/di 对应 IO `used = true`；
- 串口实际占用的 GPIO `used = true`；
- 未占用 IO `used = false`；
- `driverBoard` 过滤正确；
- 日志中只有一条 JOIN 查询。

---

## 5. 任务明细与文件所有权

| ID | 任务 | 文件 | 前置 | 可并行 |
|---|---|---|---|---|
| T1.1 | `IoUseView`：去掉 `BaseEntity`，`io_id` 主键 + `device_id` | `service/.../views/IoUseView.java` | T0 | T1.2、T3.x、T4.1 |
| T1.2 | `PiIoEntity` 增加 `driverBoard` 字段/getter/setter | `service/.../entity/PiIoEntity.java` | T0 | T1.1、T3.x、T4.1 |
| T2.1 | `SerialEntity.piIoList -> Set<IoUseView>`；`DeviceEntity.serials -> Set<SerialEntity>`；删除两个遗留类 | `SerialEntity.java`、`DeviceEntity.java`、`SerialUseIoView.java`、`SerialUseIoId.java` | T1.1 | T3.x、T4.x |
| T3.1 | `schema.sql`：14 个触发器，`@@` 分隔 | `core/src/main/resources/schema.sql` | T0 | T1.x、T4.1 |
| T3.2 | `data.sql`：switch + 串口回填 | `core/src/main/resources/data.sql` | T0 | T3.1、T3.3 |
| T3.3 | `application.yml`：SQL 初始化 + 延迟初始化 | `core/src/main/resources/application.yml` | T0 | T3.1、T3.2 |
| T4.1 | `IoResultView` 改为 interface 投影 | `service/.../views/IoResultView.java` | T0 | T1.x、T3.x |
| T4.2 | `PiIORepository.findAllWithUsed`：单条 LEFT JOIN | `service/.../repositry/PiIORepository.java` | T1.1、T1.2、T4.1 | T5.1、T5.2 |
| T4.3 | `IoService.getAllIo`：参数归一化 + 调用 T4.2 | `core/.../io/services/IoService.java` | T4.2 | T5.1、T5.2 |
| T5.1 | 触发器场景验证 | 临时 SQLite / 验证记录 | T3.1、T3.2 | T4.2、T5.2 |
| T5.2 | Spring `@@` 脚本解析验证 | 临时 SQLite / 验证记录 | T3.1、T3.2、T3.3 | T4.2、T5.1 |
| T6.1 | JPQL 投影测试 | `service/src/test/.../PiIORepositoryJpqlTest.java`（建议） | T4.2、T4.3 | T7.2 |
| T7.1 | 应用启动集成 | 无源码（运行验证） | T1.1、T1.2、T2.1、T3.x、T4.3 | T7.2 |
| T7.2 | `driver_board` 回填 | 回填 SQL / 数据 | T1.2 | T6.1、T7.1 |
| T8.1 | `GET /io` 端到端 | 无源码（运行验证） | T7.1、T7.2 | — |
| T8.2 | 回归检查 | 无源码（运行验证） | T8.1 | — |

**文件所有权原则**

- 每个文件只归一个任务所有；跨车道的任务不改同一文件。
- `IoController`、`SwitchEntity` 不属于任何任务，保持不动。
- `application.yml` 只归 T3.3，查询层不要顺手改配置。

---

## 6. 并行执行建议

### 6.1 人员/Agent 分配

| 角色 | 负责 | 起始条件 |
|---|---|---|
| **模型开发** | T1.1 → T2.1 | Phase 0 完成；T1.1 优先合并 |
| **数据开发** | T1.2、T3.1、T3.2、T3.3 | Phase 0 完成；T3.x 可同时开工 |
| **查询开发** | T4.1 → T4.2 → T4.3 | T4.1 可先写；T4.2 等 T1.1/T1.2 合并 |
| **验证/集成** | T5.x → T6.1 → T7.x → T8.x | T5.x 等脚本；T6.1 等查询层 |

如果只有 2 个人：

- 人 A：T1.1 → T2.1 → T4.1 → T4.2 → T4.3；
- 人 B：T1.2 → T3.1 → T3.2 → T3.3 → T5.x → T6.1 → T7.x。

### 6.2 分支与合并顺序

建议每个车道一个分支/worktree，按以下顺序合并：

```
1. T0 契约（文档）
2. T1.1（解锁 T2.1、T4.2）
3. T1.2 + T4.1（解锁 T4.2）
4. T2.1 与 T3.1/T3.2/T3.3（可交错合并）
5. T4.2 → T4.3
6. T6.1、T5.x
7. T7.x、T8.x
```

合并前每个分支必须：

- 编译通过；
- 不修改其他车道的文件；
- 不引入新的未决契约。

### 6.3 冲突边界

| 冲突点 | 处理方式 |
|---|---|
| `IoUseView` 主键变化 | 只允许 T1.1 改；T2.1/T4.2 只使用它 |
| `PiIoEntity.driverBoard` | 只允许 T1.2 改；T4.2 只查询它 |
| `IoResultView` getter 名称 | T0 冻结；T4.1 改接口，T4.2 改别名，必须同一 PR 或紧邻合并 |
| `application.yml` | 只归 T3.3；其他人不要改 |
| 测试文件 | 只归 D 车道 |

---

## 7. 验证矩阵

| 场景 | 验证方式 | 期望 |
|---|---|---|
| switch 新增 do/di | T5.1 临时库 | `io_use_view` 出现两条记录 |
| switch 修改 do/di | T5.1 | 旧行消失、新行出现 |
| device 软删除 | T5.1 | 该设备相关行全部消失 |
| device 恢复 | T5.1 | switch + 串口行恢复 |
| device 换 switch | T5.1 | 旧 switch 行删除、新 switch 行写入，串口行保留 |
| 串口绑定 GPIO | T5.1 | 写入 `(io_id, device_id)` |
| 串口解绑设备 | T5.1 | `device_id` 变为 `NULL` |
| 串口软删除 | T5.1 | 该串口 GPIO 行消失 |
| Spring 脚本解析 | T5.2 | 触发器 `BEGIN...END` 不被 `;` 切断 |
| JPQL 投影 | T6.1 | 所有 getter 可取值，`used`/`driverBoard` 正确 |
| 单条 SQL | T6.1 / 日志 | 只有一条 LEFT JOIN 查询 |
| 应用启动 | T7.1 | 表、触发器、回填均成功 |
| `GET /io` | T8.1 | `used` 标记与 `driverBoard` 过滤正确 |

---

## 8. 风险与回滚

| 风险 | 影响 | 应对 |
|---|---|---|
| Hibernate 在 SQLite 新建表时 `id` 类型不是 rowid 别名 | 测试里自动 id 为 null | 测试使用显式 id；真实库保留现有 `id integer` |
| 旧的 `io_use_view` 表结构残留 | 新实体列不匹配 | 部署前 `DROP TABLE io_use_view` 后重启 |
| `data.sql` 每次启动清空表 | 多实例时互相覆盖 | 当前按单实例部署；多实例改为增量修复 |
| `pi_io.driver_board` 全为 NULL | 非空过滤查不到数据 | T7.2 先回填驱动板标识 |
| 触发器顺序不确定 | 多触发器同时触发 | T5.1 覆盖“两个 device 触发器同时触发”的收敛场景 |
| JPQL 实体 JOIN 兼容性 | 查询启动失败 | 退回原生 SQL + 接口投影（设计文档 §7.1 的退路） |
| 串口/switch 共用同一个 GPIO | 后者覆盖前者 | 视为配置错误；唯一键 `io_id` 会暴露冲突 |

回滚策略：

- 代码回滚：按车道分别 revert；
- 数据库回滚：`DROP TRIGGER`、`DROP TABLE io_use_view`；
- 数据回滚：`driver_board` 保留 NULL 即可，不影响原功能。

---

## 9. 交付清单

- [ ] `IoUseView`：`io_id` 主键 + `device_id`
- [ ] `PiIoEntity.driverBoard`
- [ ] `SerialEntity.piIoList -> Set<IoUseView>`
- [ ] `DeviceEntity.serials -> Set<SerialEntity>`
- [ ] 删除 `SerialUseIoView` / `SerialUseIoId`
- [ ] `schema.sql`：14 个触发器
- [ ] `data.sql`：switch + 串口回填
- [ ] `application.yml`：SQL 初始化配置
- [ ] `IoResultView`：interface 投影
- [ ] `PiIORepository.findAllWithUsed`
- [ ] `IoService.getAllIo`
- [ ] 触发器验证记录
- [ ] JPQL 投影测试
- [ ] 应用启动验证
- [ ] `GET /io` 端到端验证

---

## 10. 关键路径

```
T0 契约
  → T1.1 IoUseView
  → T4.2 PiIORepository（同时需要 T1.2、T4.1）
  → T4.3 IoService
  → T7.1 应用启动
  → T8.1 GET /io
```

T2.1（串口/设备映射）、T3.x（SQL 脚本）、T5.x（触发器验证）都可以在这条关键路径之外并行完成。
