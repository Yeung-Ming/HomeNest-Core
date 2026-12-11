# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project

HomeNest is a Raspberry Pi smart-home backend. Stack: Java 21, Spring Boot 4.1.1, Pi4J 2.7.0, SQLite (sqlite-jdbc + Hibernate community dialect), Maven multi-module.

- `core` — Spring Boot application, HTTP endpoints, orchestration. Depends on `service`.
- `service` — JPA entities/repositories, IO occupancy model, Pi4J device runtime. Must not depend on `core`.

## Commands

From the repo root:

- Compile: `mvn -DskipTests compile`
- Run all service tests: `mvn -pl service test`
- Run one test: `mvn -pl service -Dtest=IoUseViewPersistenceTest test`
- Package: `mvn clean package -DskipTests` → `core/target/HomeNset.jar` (note the jar name typo)
- Run on a Pi: from the directory whose `data/` should hold `homeset_db.db`, `java -jar <repo>/core/target/HomeNset.jar`

Do not start the application or run `@SpringBootTest` on Windows: `service/.../config/Pi4jContextHolder` calls `Pi4J.newAutoContext()` at construction and needs Pi hardware. Use `mvn -pl service test` plus the JPQL/persistence tests for local verification.

## Architecture

- HTTP: `GET /io?driverBoard=` (`IoController` → `IoService` → `PiIORepository.findAllWithUsed`) and `GET /device?pageNo=&pageSize=` (`DeviceController` → `DeviceService.getAllDevice`). Responses are wrapped by `Success`/`Error` in `core/response`.
- Query path: `PiIORepository.findAllWithUsed` executes one `select ... from pi_io left join io_use_view ...` and returns the `IoResultView` interface projection. `used` comes from the join; `driverBoard` is an optional filter (blank normalized to null).
- IO occupancy: `io_use_view(io_id PK, device_id)` is maintained by JPA associations, **not** DB triggers:
  - `SwitchEntity.doUse/diUse` are `@OneToOne(cascade = ALL, orphanRemoval = true)` to `IoUseView`; `switch.do/di` point at `io_use_view.io_id`. `setDoAddress`/`setDiAddress` create/replace the row; `linkDevice(deviceId)` fills `device_id`.
  - `IoUseView.piIo` is a read-only link to `PiIoEntity`, so `SwitchEntity.getDoAddress()` still returns a `PiIoEntity` for Pi4J.
  - `SerialEntity.piIoList` is `Set<SerialIoUse>` over `pi_io_list` with cascade + orphanRemoval; adding/removing a link adds/removes the `io_use_view` row.
  - `DeviceService.save/update` saves the switch first, then the device, then calls `linkDevice(device.id)` and saves the switch again.
  - `core/src/main/resources/data.sql` runs at startup (`DELETE` + rebuild) as a single-instance backfill. There is no `schema.sql` and no trigger.
- Device runtime lives in `service/devices`: `DeviceFactory` routes `device.type_code` (`DeviceTypes.SWITCH`) to a `DeviceCreator`; `DeviceRegistry` caches `AbstractDevice` instances; `AbstractDevice.open()` binds Pi4J `DigitalOutput`/`DigitalInput` from the switch's `do/di` and never writes the DB.
- `service/config/ResbarypiGpioHolder` seeds `pi_io` rows 1..40 at startup. `service/config/DeviceConfiguration` wires creators → factory → registry.

## Conventions and caveats

- Package `com.github.yeungluhyun.service.repositry` is intentionally misspelled (do not "fix" it). `TriggerMethod.Height` means "High".
- `core/src/main/resources/beanconfig.yml` is imported by `application.yml`; it still names the removed `core.devices.*` extension packages. Treat it as transitional during the v2 refactor.
- SQLite/Hibernate: `ddl-auto=update`, `spring.sql.init.mode=always`, `separator=@@`, `defer-datasource-initialization=true`. Hibernate-created `id` columns are not SQLite rowid aliases; JPA tests that need generated ids must use explicit DDL with `id integer primary key` (see `service/src/test/resources/io-persistence-schema.sql`) or explicit ids.
- The runtime DB is `./data/homeset_db.db` relative to the process working directory. `HomeNestCoreApplication` creates `data/` before boot.
- `scripts/backfill-driver-board.sql` is a one-time `UPDATE pi_io SET driver_board='raspberrypi'` for deployment.
- `doc/IO占用中间表方案.md` describes the earlier trigger-based design; the current implementation uses JPA associations and has no triggers. Prefer the code and this file when they disagree.
