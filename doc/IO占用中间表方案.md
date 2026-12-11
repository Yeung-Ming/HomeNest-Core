# IO 占用中间表方案（switch + 串口统一写入 io_use_view）

> 日期：2026-12-11
> 分支：feat/v2
> 状态：方案（本文档只描述设计，未修改代码）

---

## 1. 目标与范围

### 1.1 本次核心改动

| 文件 | 职责 |
|---|---|
| `core/src/main/java/com/github/yeungluhyun/core/io/services/IoService.java` | 返回 IO 列表，并根据中间表计算 `used` |
| `service/src/main/java/com/github/yeungluhyun/service/repositry/PiIORepository.java` | 用一条 `LEFT JOIN io_use_view` 查询同时返回 IO 与 `used` |

### 1.2 不在本次范围

- `IoController` 及 HTTP 接口形态不改。
- `DeviceEntity` 的“顶层设备 / 依赖设备”枚举**不纳入本次规划**。
- `SwitchEntity` 的业务字段不改；`PiIoEntity` 只新增 `driverBoard`（对应 `pi_io.driver_board`）。

### 1.3 必要的连带改动

为了支撑“串口 GPIO 也写入 `io_use_view`”：

- `IoUseView` 改成以 `io_id` 为主键的简单实体。
- `SerialEntity.piIoList` 改为 `Set<IoUseView>`，继续使用 `pi_io_list` 连接表。
- `DeviceEntity.serials` 改为 `Set<SerialEntity>`。
- 删除遗留的 `SerialUseIoView` / `SerialUseIoId`。
- 用 SQLite 触发器维护 `io_use_view`。
- `IoResultView` 改为 interface 投影，由 `PiIORepository` 的 JPQL 直接返回。

---

## 2. 已确认的决策

| 决策点 | 结论 |
|---|---|
| `io_use_view` 形态 | 物理中间表 |
| 表内字段 | `io_id`（主键）+ `device_id` |
| switch do/di | 写入 `io_use_view` |
| 串口 GPIO | **也写入 `io_use_view`** |
| 串口 `device_id` | 存**所属设备 id**（通过 `serial_ids` 推导） |
| `SerialEntity.piIoList` | 保留 `pi_io_list` 连接表，元素类型改为 `IoUseView` |
| `IoUseView` 标识 | `io_id` 作主键（一个 GPIO 只被一个主体占用） |
| 中间表维护 | SQLite 触发器 |
| 遗留类 | 完整清理 `SerialUseIoView` / `SerialUseIoId` |
| `used` 判定 | SQL 判断 `io_use_view` 中是否存在该 IO |

---

## 3. 数据模型

### 3.1 `io_use_view` 的语义

一行表示：**某个 IO（GPIO）已经被某个设备占用**。

| 来源 | `io_id` | `device_id` |
|---|---|---|
| switch 输出 `do` | `switch.do -> pi_io.id` | `device.id` |
| switch 输入 `di` | `switch.di -> pi_io.id` | `device.id` |
| 串口使用的 GPIO | `pi_io_list.io_id -> pi_io.id` | `serial_ids` 中该串口所属的 `device.id`；没有所属设备时为 `NULL` |

### 3.2 关键假设

1. **一个 GPIO 只能被一个主体占用**，因此 `io_id` 可以直接作为主键。如果同一 `io_id` 被两个来源写入，以最后写入者为准（`INSERT OR REPLACE`）。
2. **一个串口最多属于一个设备**。如果 `serial_ids` 中同一串口对应多个设备，取 `MIN(device_id)`。
3. 串口只有在 `pi_io_list` 中存在映射时才占用 GPIO；没有映射的串口不产生任何 `io_use_view` 行。
4. 软删除（`deleted = 1`）的设备、开关、串口不贡献占用行。

---

## 4. 实体改动

### 4.1 `IoUseView`

路径：`service/src/main/java/com/github/yeungluhyun/service/views/IoUseView.java`

不再继承 `BaseEntity`，只保留 `io_id` + `device_id`：

```java
package com.github.yeungluhyun.service.views;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "io_use_view")
public class IoUseView {

    /** GPIO 的 pi_io.id；一个 GPIO 只会被一个主体占用 */
    @Id
    public long ioId;

    /** switch 行 = device.id；串口行 = 所属 device.id（无归属时为空） */
    public Long deviceId;

    public long getIoId() {
        return ioId;
    }

    public void setIoId(long ioId) {
        this.ioId = ioId;
    }

    public Long getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(Long deviceId) {
        this.deviceId = deviceId;
    }
}
```

Hibernate 生成的表结构：

```sql
CREATE TABLE io_use_view (
    io_id bigint not null,
    device_id bigint,
    primary key (io_id)
);
```

> 如果之前运行过旧版 `IoUseView`（继承 `BaseEntity`），表里会残留 `id/version/deleted` 列，`ddl-auto=update` 不会删除它们。需要手工 `DROP TABLE io_use_view` 后重启。

### 4.2 `SerialEntity`

路径：`service/src/main/java/com/github/yeungluhyun/service/entity/SerialEntity.java`

```java
@ManyToMany(fetch = FetchType.LAZY)
@JoinTable(name = "pi_io_list",
        joinColumns = @JoinColumn(name = "serial_device_id"),
        inverseJoinColumns = @JoinColumn(name = "io_id"),
        indexes = {
                @Index(columnList = "serial_device_id,io_id", name = "join_id_index"),
                @Index(columnList = "serial_device_id", name = "sd_id_index"),
                @Index(columnList = "io_id", name = "io_id_index")
        })
Set<IoUseView> piIoList;
```

同时把 getter/setter 的泛型改为 `Set<IoUseView>`。

说明：

- `pi_io_list` 仍然是串口 ↔ IO 的连接表。
- 通过 `pi_io_list.io_id -> io_use_view.io_id` 关联，所以 `IoUseView` 必须用 `io_id` 作主键。
- 该集合主要用于**读取**串口使用的 GPIO；写 `pi_io_list` 时触发器会同步 `io_use_view`。

### 4.3 `DeviceEntity`

路径：`service/src/main/java/com/github/yeungluhyun/service/entity/DeviceEntity.java`

`serials` 改为真正的 `SerialEntity` 集合，并修正连接表列方向：

```java
@ManyToMany(fetch = FetchType.LAZY)
@JoinTable(name = "serial_ids",
        joinColumns = @JoinColumn(name = "device_id", referencedColumnName = "id"),
        inverseJoinColumns = @JoinColumn(name = "serial_id", referencedColumnName = "id"))
Set<SerialEntity> serials;
```

> 原代码是 `joinColumns = serial_id, inverseJoinColumns = device_id`，方向反了；`DeviceEntity` 这一侧应使用 `device_id`。

### 4.4 删除遗留类

- 删除 `service/src/main/java/com/github/yeungluhyun/service/views/SerialUseIoView.java`
- 删除 `service/src/main/java/com/github/yeungluhyun/service/views/SerialUseIoId.java`
- 移除 `DeviceEntity`、`SerialEntity` 中对这两个类的 import。

数据库中的 `serial_use_io_view` 表将不再被 Hibernate 映射，可以保留不动，也可以手工删除：

```sql
DROP TABLE IF EXISTS serial_use_io_view;
```

---

## 5. 中间表维护（SQLite 触发器）

### 5.1 维护策略

| 源表事件 | 触发器 | 动作 |
|---|---|---|
| `device` INSERT | `trg_device_ai_io_use` | 写入该设备 switch 的 do/di |
| `device` UPDATE `switch_id` | `trg_device_au_switch_io_use` | 删除旧 switch 的 do/di，写入新 switch 的 do/di |
| `device` UPDATE `deleted` | `trg_device_au_deleted_io_use` | 删除该设备的全部占用行；未删除时重建 switch + 串口行 |
| `device` DELETE | `trg_device_ad_io_use` | 删除该设备的全部占用行 |
| `switch` INSERT | `trg_switch_ai_io_use` | 为引用它的设备写入 do/di |
| `switch` UPDATE `do/di/deleted` | `trg_switch_au_io_use` | 重建引用它的设备的 switch 行 |
| `switch` DELETE | `trg_switch_ad_io_use` | 删除引用它的设备的 switch 行 |
| `pi_io_list` INSERT | `trg_pi_io_list_ai_io_use` | 写入串口 GPIO 行 |
| `pi_io_list` DELETE | `trg_pi_io_list_ad_io_use` | 删除串口 GPIO 行 |
| `serial_ids` INSERT | `trg_serial_ids_ai_io_use` | 更新该串口行的 `device_id` |
| `serial_ids` DELETE | `trg_serial_ids_ad_io_use` | 更新该串口行的 `device_id`（可能变 NULL） |
| `serial_ids` UPDATE | `trg_serial_ids_au_io_use` | 重新计算新旧串口的 `device_id` |
| `serial_device` UPDATE `deleted` | `trg_serial_device_au_deleted_io_use` | 删除/重建该串口的 GPIO 行 |
| `serial_device` DELETE | `trg_serial_device_ad_io_use` | 删除该串口的 GPIO 行 |

### 5.2 触发器 SQL

> **重要：Spring 默认按 `;` 切分脚本，会切断 SQLite 触发器的 `BEGIN ... END;` 块。**
> 因此脚本使用自定义分隔符 `@@`，并在 `application.yml` 中配置
> `spring.sql.init.separator: "@@"`。每条语句以 `@@` 结尾。

```sql
-- ============================================================
-- io_use_view：所有 GPIO 占用（switch do/di + 串口 pi_io_list）
-- 分隔符为 @@（见 application.yml）
-- ============================================================

-- ---------- device：switch 占用 ----------

DROP TRIGGER IF EXISTS trg_device_ai_io_use;@@
CREATE TRIGGER trg_device_ai_io_use
AFTER INSERT ON device
WHEN NEW.deleted = 0 AND NEW.switch_id IS NOT NULL
BEGIN
    INSERT OR REPLACE INTO io_use_view(io_id, device_id)
    SELECT s.do, NEW.id
    FROM switch s
    WHERE s.id = NEW.switch_id AND s.deleted = 0 AND s.do IS NOT NULL;

    INSERT OR REPLACE INTO io_use_view(io_id, device_id)
    SELECT s.di, NEW.id
    FROM switch s
    WHERE s.id = NEW.switch_id AND s.deleted = 0 AND s.di IS NOT NULL;
END;@@

DROP TRIGGER IF EXISTS trg_device_au_switch_io_use;@@
CREATE TRIGGER trg_device_au_switch_io_use
AFTER UPDATE OF switch_id ON device
BEGIN
    -- 只删除旧 switch 的 do/di，避免误删同一 device 的串口占用行
    DELETE FROM io_use_view
    WHERE device_id = OLD.id
      AND io_id IN (
          SELECT do FROM switch WHERE id = OLD.switch_id AND do IS NOT NULL
          UNION
          SELECT di FROM switch WHERE id = OLD.switch_id AND di IS NOT NULL
      );

    INSERT OR REPLACE INTO io_use_view(io_id, device_id)
    SELECT s.do, NEW.id
    FROM switch s
    WHERE NEW.deleted = 0 AND NEW.switch_id IS NOT NULL
      AND s.id = NEW.switch_id AND s.deleted = 0 AND s.do IS NOT NULL;

    INSERT OR REPLACE INTO io_use_view(io_id, device_id)
    SELECT s.di, NEW.id
    FROM switch s
    WHERE NEW.deleted = 0 AND NEW.switch_id IS NOT NULL
      AND s.id = NEW.switch_id AND s.deleted = 0 AND s.di IS NOT NULL;
END;@@

DROP TRIGGER IF EXISTS trg_device_au_deleted_io_use;@@
CREATE TRIGGER trg_device_au_deleted_io_use
AFTER UPDATE OF deleted ON device
BEGIN
    -- 删除该设备名下的全部占用（switch + 串口）
    DELETE FROM io_use_view WHERE device_id = OLD.id;

    -- 未删除时重建 switch 行
    INSERT OR REPLACE INTO io_use_view(io_id, device_id)
    SELECT s.do, NEW.id
    FROM switch s
    WHERE NEW.deleted = 0 AND NEW.switch_id IS NOT NULL
      AND s.id = NEW.switch_id AND s.deleted = 0 AND s.do IS NOT NULL;

    INSERT OR REPLACE INTO io_use_view(io_id, device_id)
    SELECT s.di, NEW.id
    FROM switch s
    WHERE NEW.deleted = 0 AND NEW.switch_id IS NOT NULL
      AND s.id = NEW.switch_id AND s.deleted = 0 AND s.di IS NOT NULL;

    -- 未删除时重建该设备名下串口的 GPIO 行（仅当该设备是串口的 MIN 归属设备）
    INSERT OR REPLACE INTO io_use_view(io_id, device_id)
    SELECT pil.io_id, NEW.id
    FROM pi_io_list pil
    JOIN serial_ids si ON si.serial_id = pil.serial_device_id
    JOIN serial_device sd ON sd.id = si.serial_id
    WHERE NEW.deleted = 0
      AND si.device_id = NEW.id
      AND sd.deleted = 0
      AND si.device_id = (
          SELECT MIN(si2.device_id) FROM serial_ids si2 WHERE si2.serial_id = si.serial_id
      );
END;@@

DROP TRIGGER IF EXISTS trg_device_ad_io_use;@@
CREATE TRIGGER trg_device_ad_io_use
AFTER DELETE ON device
BEGIN
    DELETE FROM io_use_view WHERE device_id = OLD.id;
END;@@

-- ---------- switch：do/di 变化 ----------

DROP TRIGGER IF EXISTS trg_switch_ai_io_use;@@
CREATE TRIGGER trg_switch_ai_io_use
AFTER INSERT ON switch
WHEN NEW.deleted = 0
BEGIN
    INSERT OR REPLACE INTO io_use_view(io_id, device_id)
    SELECT NEW.do, d.id
    FROM device d
    WHERE d.switch_id = NEW.id AND d.deleted = 0 AND NEW.do IS NOT NULL;

    INSERT OR REPLACE INTO io_use_view(io_id, device_id)
    SELECT NEW.di, d.id
    FROM device d
    WHERE d.switch_id = NEW.id AND d.deleted = 0 AND NEW.di IS NOT NULL;
END;@@

DROP TRIGGER IF EXISTS trg_switch_au_io_use;@@
CREATE TRIGGER trg_switch_au_io_use
AFTER UPDATE OF do, di, deleted ON switch
BEGIN
    -- 删除引用该 switch 的设备的旧 do/di 行
    DELETE FROM io_use_view
    WHERE device_id IN (SELECT d.id FROM device d WHERE d.switch_id = OLD.id)
      AND (io_id = OLD.do OR io_id = OLD.di);

    -- 重建新 do/di 行
    INSERT OR REPLACE INTO io_use_view(io_id, device_id)
    SELECT NEW.do, d.id
    FROM device d
    WHERE d.switch_id = NEW.id AND d.deleted = 0
      AND NEW.deleted = 0 AND NEW.do IS NOT NULL;

    INSERT OR REPLACE INTO io_use_view(io_id, device_id)
    SELECT NEW.di, d.id
    FROM device d
    WHERE d.switch_id = NEW.id AND d.deleted = 0
      AND NEW.deleted = 0 AND NEW.di IS NOT NULL;
END;@@

DROP TRIGGER IF EXISTS trg_switch_ad_io_use;@@
CREATE TRIGGER trg_switch_ad_io_use
AFTER DELETE ON switch
BEGIN
    DELETE FROM io_use_view
    WHERE device_id IN (SELECT d.id FROM device d WHERE d.switch_id = OLD.id)
      AND (io_id = OLD.do OR io_id = OLD.di);
END;@@

-- ---------- pi_io_list：串口 GPIO 占用 ----------

DROP TRIGGER IF EXISTS trg_pi_io_list_ai_io_use;@@
CREATE TRIGGER trg_pi_io_list_ai_io_use
AFTER INSERT ON pi_io_list
WHEN EXISTS (
    SELECT 1 FROM serial_device sd
    WHERE sd.id = NEW.serial_device_id AND sd.deleted = 0
)
BEGIN
    INSERT OR REPLACE INTO io_use_view(io_id, device_id)
    SELECT NEW.io_id,
           (SELECT MIN(si.device_id)
            FROM serial_ids si
            WHERE si.serial_id = NEW.serial_device_id);
END;@@

DROP TRIGGER IF EXISTS trg_pi_io_list_ad_io_use;@@
CREATE TRIGGER trg_pi_io_list_ad_io_use
AFTER DELETE ON pi_io_list
BEGIN
    -- 只有当前行确实属于这个串口时才删除，避免误删 switch 行
    DELETE FROM io_use_view
    WHERE io_id = OLD.io_id
      AND device_id IS (
          SELECT MIN(si.device_id)
          FROM serial_ids si
          WHERE si.serial_id = OLD.serial_device_id
      );
END;@@

-- ---------- serial_ids：串口归属设备变化 ----------

DROP TRIGGER IF EXISTS trg_serial_ids_ai_io_use;@@
CREATE TRIGGER trg_serial_ids_ai_io_use
AFTER INSERT ON serial_ids
BEGIN
    UPDATE io_use_view
    SET device_id = (
        SELECT MIN(si.device_id) FROM serial_ids si WHERE si.serial_id = NEW.serial_id
    )
    WHERE io_id IN (
        SELECT pil.io_id FROM pi_io_list pil WHERE pil.serial_device_id = NEW.serial_id
    );
END;@@

DROP TRIGGER IF EXISTS trg_serial_ids_ad_io_use;@@
CREATE TRIGGER trg_serial_ids_ad_io_use
AFTER DELETE ON serial_ids
BEGIN
    UPDATE io_use_view
    SET device_id = (
        SELECT MIN(si.device_id) FROM serial_ids si WHERE si.serial_id = OLD.serial_id
    )
    WHERE io_id IN (
        SELECT pil.io_id FROM pi_io_list pil WHERE pil.serial_device_id = OLD.serial_id
    );
END;@@

DROP TRIGGER IF EXISTS trg_serial_ids_au_io_use;@@
CREATE TRIGGER trg_serial_ids_au_io_use
AFTER UPDATE OF serial_id, device_id ON serial_ids
BEGIN
    UPDATE io_use_view
    SET device_id = (
        SELECT MIN(si.device_id) FROM serial_ids si WHERE si.serial_id = OLD.serial_id
    )
    WHERE io_id IN (
        SELECT pil.io_id FROM pi_io_list pil WHERE pil.serial_device_id = OLD.serial_id
    );

    UPDATE io_use_view
    SET device_id = (
        SELECT MIN(si.device_id) FROM serial_ids si WHERE si.serial_id = NEW.serial_id
    )
    WHERE io_id IN (
        SELECT pil.io_id FROM pi_io_list pil WHERE pil.serial_device_id = NEW.serial_id
    );
END;@@

-- ---------- serial_device：串口软删除 ----------

DROP TRIGGER IF EXISTS trg_serial_device_au_deleted_io_use;@@
CREATE TRIGGER trg_serial_device_au_deleted_io_use
AFTER UPDATE OF deleted ON serial_device
BEGIN
    DELETE FROM io_use_view
    WHERE io_id IN (
        SELECT io_id FROM pi_io_list WHERE serial_device_id = NEW.id
    );

    INSERT OR REPLACE INTO io_use_view(io_id, device_id)
    SELECT pil.io_id,
           (SELECT MIN(si.device_id)
            FROM serial_ids si
            WHERE si.serial_id = NEW.id)
    FROM pi_io_list pil
    WHERE NEW.deleted = 0 AND pil.serial_device_id = NEW.id;
END;@@

DROP TRIGGER IF EXISTS trg_serial_device_ad_io_use;@@
CREATE TRIGGER trg_serial_device_ad_io_use
AFTER DELETE ON serial_device
BEGIN
    DELETE FROM io_use_view
    WHERE io_id IN (
        SELECT io_id FROM pi_io_list WHERE serial_device_id = OLD.id
    );
END;@@
```

### 5.3 历史数据回填（`data.sql`）

触发器只对之后的变更生效。首次部署或手工改库后，用启动脚本全量重建：

```sql
-- 启动阶段单实例运行，先清空再重建
DELETE FROM io_use_view;@@

-- switch do/di
INSERT OR REPLACE INTO io_use_view(io_id, device_id)
SELECT s.do, d.id
FROM device d
JOIN switch s ON s.id = d.switch_id
WHERE d.deleted = 0 AND s.deleted = 0 AND s.do IS NOT NULL;@@

INSERT OR REPLACE INTO io_use_view(io_id, device_id)
SELECT s.di, d.id
FROM device d
JOIN switch s ON s.id = d.switch_id
WHERE d.deleted = 0 AND s.deleted = 0 AND s.di IS NOT NULL;@@

-- 串口 GPIO（所属设备已软删除时不写入）
INSERT OR REPLACE INTO io_use_view(io_id, device_id)
SELECT pil.io_id, owner.device_id
FROM pi_io_list pil
JOIN serial_device sd ON sd.id = pil.serial_device_id
LEFT JOIN (
    SELECT si.serial_id, MIN(si.device_id) AS device_id
    FROM serial_ids si
    GROUP BY si.serial_id
) owner ON owner.serial_id = pil.serial_device_id
LEFT JOIN device d ON d.id = owner.device_id
WHERE sd.deleted = 0
  AND (owner.device_id IS NULL OR d.deleted = 0);@@
```

---

## 6. 初始化配置

### 6.1 `application.yml`

```yaml
spring:
  sql:
    init:
      mode: always          # SQLite 不是 Spring 认定的嵌入式库，必须显式 always
      separator: "@@"       # 避免 ScriptUtils 按 ; 切断触发器 BEGIN...END
  jpa:
    defer-datasource-initialization: true   # 等 Hibernate 建完表，再执行 schema.sql / data.sql
```

执行顺序：

```
Hibernate ddl-auto=update 创建 io_use_view（io_id 主键）
        ↓
schema.sql（触发器）
        ↓
data.sql（历史数据回填）
```

### 6.2 文件位置

- `core/src/main/resources/schema.sql`
- `core/src/main/resources/data.sql`

---

## 7. 读取路径：`PiIORepository` + `IoService`

### 7.1 `PiIORepository`：一次 LEFT JOIN 完成

路径：`service/src/main/java/com/github/yeungluhyun/service/repositry/PiIORepository.java`

不再“先查 IO 列表、再查 used id 列表”两次查询，直接用一条 `LEFT JOIN`：

```java
/**
 * 一次查询返回 IO 及其 used 标记。
 * left join io_use_view：中间表存在该 io_id 即 used = true。
 *
 * @param driverBoard 驱动板标识，可为空
 */
@Query("""
        select p.id as id, p.version as version, p.deleted as deleted,
               p.address as address, p.feature as feature, p.description as description,
               p.driverBoard as driverBoard,
               case when u.ioId is not null then true else false end as used
        from PiIoEntity p
        left join IoUseView u on u.ioId = p.id
        where (:driverBoard is null or p.driverBoard = :driverBoard)
        """)
List<IoResultView> findAllWithUsed(@Param("driverBoard") String driverBoard);
```

生成的 SQL 近似为：

```sql
select p.id, p.version, p.deleted, p.address, p.feature, p.description, p.driver_board,
       case when u.io_id is not null then 1 else 0 end
from pi_io p
left join io_use_view u on u.io_id = p.id
where (? is null or p.driver_board = ?);
```

说明：

- `IoUseView` 与 `PiIoEntity` 没有实体关联，这里用的是 Hibernate 6+ 支持的**实体 JOIN + ON**语法。
- `IoResultView` 是 interface 投影，getter 与 `select ... as 别名` 一一对应；Spring Data 自动把元组映射成投影对象，`feature` 仍是 `IOFeature`，`used` 是 `boolean`。
- 一次查询只占一次数据库连接/一次往返，不再需要 `findUsedIoIdsIn` 的第二次查询。
- `driverBoard` 为空时不过滤；非空时按 `pi_io.driver_board` 过滤。`IoService` 负责把空字符串归一化为 `null`。
- 如果当前 Hibernate 版本不接受实体 JOIN ON，可退化为原生 SQL + 接口投影，仍然是一条查询：
  ```java
  @Query(value = """
          select p.id as id, p.version as version, p.deleted as deleted,
                 p.address as address, p.feature as feature,
                 p.description as description,
                 case when u.io_id is null then 0 else 1 end as used
          from pi_io p
          left join io_use_view u on u.io_id = p.id
          """, nativeQuery = true)
  List<IoWithUsedProjection> findAllWithUsed();
  ```
  投影接口的 getter 与 `select` 别名一一对应；如果改用这个退路，`IoService` 需要把 `IoWithUsedProjection` 映射成 `IoResultView`。这只是兼容退路，优先使用上面的 JPQL 接口投影。

### 7.2 `IoService`

路径：`core/src/main/java/com/github/yeungluhyun/core/io/services/IoService.java`

补全 `getAllIo`，直接返回 JOIN 查询结果，**不再做第二次查询**：

```java
package com.github.yeungluhyun.core.io.services;

import com.github.yeungluhyun.service.repositry.PiIORepository;
import com.github.yeungluhyun.service.views.IoResultView;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class IoService {

    private final PiIORepository ioRepository;

    public IoService(PiIORepository ioRepository) {
        this.ioRepository = ioRepository;
    }

    public List<IoResultView> getAllIo(String driverBoard) {
        String filter = (driverBoard == null || driverBoard.isBlank()) ? null : driverBoard;
        return ioRepository.findAllWithUsed(filter);
    }
}
```

`IoResultView` 改为 interface 投影，getter 与 JPQL 的 select 别名对应：

```java
package com.github.yeungluhyun.service.views;

import com.github.yeungluhyun.service.entity.IOFeature;

public interface IoResultView {

    long getId();

    int getVersion();

    Boolean getDeleted();

    Integer getAddress();

    IOFeature getFeature();

    String getDescription();

    String getDriverBoard();

    boolean isUsed();
}
```

说明：

- 整个 `getAllIo` 只执行**一条 SQL**：`from pi_io left join io_use_view`，不会为每个 IO 或每次请求额外占用连接。
- `used` 由 JOIN 结果直接带出，不需要 Java 侧再做集合比对。
- 原 `IoService` 注入的 `AsyncTaskExecutor` 未使用，计划移除；执行器由 Controller 自己持有。
- `findByDriverBoard` 计划删除，过滤统一由 `findAllWithUsed(driverBoard)` 完成。

---

## 8. 改动清单

| 文件 | 类型 | 内容 |
|---|---|---|
| `service/.../views/IoUseView.java` | 重写 | 去掉 `BaseEntity`，`io_id` 主键 + `device_id` |
| `service/.../entity/SerialEntity.java` | 修改 | `piIoList` 改为 `Set<IoUseView>`，修正 `@JoinTable` |
| `service/.../entity/DeviceEntity.java` | 修改 | `serials` 改为 `Set<SerialEntity>`，修正连接列方向 |
| `service/.../entity/PiIoEntity.java` | 修改 | 新增 `driverBoard` 字段及 getter/setter |
| `service/.../views/SerialUseIoView.java` | 删除 | 遗留类 |
| `service/.../views/SerialUseIoId.java` | 删除 | 遗留类 |
| `service/.../views/IoResultView.java` | 修改 | 改为 interface 投影，由 Repository 直接返回 |
| `service/.../repositry/PiIORepository.java` | 修改 | 新增 `findAllWithUsed`（单条 `LEFT JOIN`） |
| `core/.../io/services/IoService.java` | 修改 | 直接调用 JOIN 查询，不再二次查询 |
| `core/src/main/resources/schema.sql` | 新增 | 触发器 |
| `core/src/main/resources/data.sql` | 新增 | 历史回填 |
| `core/src/main/resources/application.yml` | 修改 | SQL 初始化配置 |

不改：`IoController`、`SwitchEntity`。

---

## 9. 风险与待确认

### 9.1 `driverBoard` 采用补齐方案

已确认采用方案 B：

- `PiIoEntity` 增加 `String driverBoard` 字段；
- Hibernate `ddl-auto=update` 会给 `pi_io` 增加 `driver_board varchar(255)` 列；
- `findAllWithUsed` 按该字段过滤；
- 原来基于 Specification 的 `findByDriverBoard` 计划删除，统一走 `findAllWithUsed`。

注意：现有 `pi_io` 行的 `driver_board` 为 `NULL`，传非空过滤条件时不会返回这些行，需要先回填数据。

### 9.2 一个 GPIO 只能有一个占用者

`io_use_view.io_id` 是主键。如果数据里同一个 GPIO 同时出现在 switch 和串口上，后写入的会覆盖先写入的。这是物理约束，正常数据不应出现；如果出现，应视为配置错误。

### 9.3 串口 ↔ 设备假设为 1:1

`device_id` 取 `MIN(device_id)`。如果一个串口被多个设备共享，只会记录其中一个设备。当前业务按 1:1 处理。

### 9.4 串口行与设备软删除的时序

`trg_pi_io_list_ai_io_use` 目前只检查 `serial_device.deleted`，不检查所属 `device.deleted`。如果设备先被软删除、之后才新增 `pi_io_list`，实时触发器会写入一行；启动时的 `data.sql` 回填会把它修正掉。若要求运行期严格一致，需要在 `pi_io_list` 触发器里再 join `serial_ids` / `device` 判断。

另外，`SerialEntity.piIoList` 是 `Set<IoUseView>` 的只读映射：应用侧通过它读取串口使用的 GPIO，不直接向 `io_use_view` 写入。写 `pi_io_list` 时由触发器同步中间表。

### 9.5 触发器的可移植性

方案绑定 SQLite 语法（`INSERT OR REPLACE`、触发器）。项目本身就是 SQLite，可接受；未来换库需要重写。

### 9.6 启动回填会清空表

`data.sql` 每次启动 `DELETE + INSERT`，依赖单实例部署。如果未来多实例共享数据库，需要改成按来源增量修复。

### 9.7 `serial_use_io_view` 遗留表

删除实体后该表不再被映射，可以保留或手工删除，不影响功能。

---

## 10. 验证

### 10.1 表与触发器

```sql
select type, name from sqlite_master
where name = 'io_use_view' or name like 'trg_%';
```

### 10.2 switch do/di

```sql
insert into switch(id, deleted, version, di_trigger_method, do_trigger_method, di, do)
values (1, 0, 0, 'Low', 'Low', 13, 11);

insert into device(id, deleted, version, name, type_code, switch_id)
values (1, 0, 0, '测试灯', 'switch', 1);

select * from io_use_view;   -- 期望 (11, 1)、(13, 1)

update switch set do = 12 where id = 1;
select * from io_use_view;   -- 期望 do 行变为 (12, 1)

update device set deleted = 1 where id = 1;
select * from io_use_view;   -- 期望为空
```

### 10.3 串口 GPIO

```sql
-- 新建一个只挂串口、没有 switch 的设备
insert into device(id, deleted, version, name, type_code, switch_id)
values (2, 0, 0, '串口设备', 'serial', null);

insert into serial_device(id, deleted, version, com_address)
values (2, 0, 0, '/dev/ttyS0');

insert into serial_ids(serial_id, device_id) values (2, 2);

insert into pi_io_list(serial_device_id, io_id) values (2, 8);

select * from io_use_view;   -- 期望包含 (8, 2)

-- 解除串口与设备的绑定，device_id 应变为 NULL
delete from serial_ids where serial_id = 2 and device_id = 2;
select * from io_use_view;   -- 期望 (8, NULL)

-- 串口软删除，行应消失
update serial_device set deleted = 1 where id = 2;
select * from io_use_view;   -- 8 行消失
```

### 10.4 `used` 标记

在测试中调用 `IoService.getAllIo(null)`，确认：

- `io_use_view` 中存在的 `io_id`，对应 `IoResultView.isUsed() = true`；
- 其余 IO `isUsed() = false`。

打开 `show-sql`，确认整个调用只产生**一条** `select ... from pi_io p left join io_use_view u ...`，没有额外的 used 查询。

---

## 11. 实施顺序

1. 重写 `IoUseView`；修改 `SerialEntity`、`DeviceEntity`、`PiIoEntity`（新增 `driverBoard`）；删除 `SerialUseIoView` / `SerialUseIoId`。
2. 新增 `schema.sql`、`data.sql`，修改 `application.yml`。
3. 启动应用，确认 Hibernate 建表 + 触发器 + 回填成功。
4. 修改 `PiIORepository`、`IoResultView`，补全 `IoService.getAllIo`。
5. 按 §10 验证 switch、串口和 `used` 标记。
