# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this module.

## Role

`core` is the Spring Boot entry point, HTTP layer, and application orchestration. It depends on `service`; `service` must not depend on `core`.

## Entry point

`com.github.yeungluhyun.core.HomeNestCoreApplication`:

- `@SpringBootApplication(scanBasePackages = "com.github.yeungluhyun")`
- `@EnableJpaRepositories(basePackages = "com.github.yeungluhyun.service.repositry")`
- `@EntityScan(basePackages = "com.github.yeungluhyun.service")`
- `@EnableAsync`
- creates the `data/` directory before starting Spring

## Endpoints and services

- `GET /io?driverBoard=` → `io/services/IoService.getAllIo` → `PiIORepository.findAllWithUsed`. One LEFT JOIN returns `IoResultView`; blank `driverBoard` becomes null.
- `GET /device?pageNo=&pageSize=` → `device/services/DeviceService.getAllDevice`. `DeviceService` keeps an in-memory device cache and invalidates it on save.
- `DeviceService.save/update` is the service-side save path for devices + switches: it saves the switch first (cascading `io_use_view`), then the device, then calls `switch.linkDevice(device.id)` and saves the switch again.
- Controllers use `CompletableFuture` with an injected `AsyncTaskExecutor`; responses are `Success`/`Error` wrappers from `core/response`.

There is currently no POST/PUT endpoint for devices or switches.

## Resources

- `src/main/resources/application.yml` — SQLite datasource (`./data/homeset_db.db`), SQLite dialect, `ddl-auto=update`, `spring.sql.init.mode=always`, `separator=@@`, `defer-datasource-initialization=true`, `show-sql`, virtual threads.
- `src/main/resources/data.sql` — startup `DELETE` + rebuild of `io_use_view` from existing device/switch/serial rows. This is a single-instance backfill; there is no `schema.sql` and no trigger.
- `src/main/resources/beanconfig.yml` — imported register config. It still references the removed `core.devices.*` extension packages; treat it as transitional.

## Commands

From the repo root:

- Compile core + service: `mvn -pl core -am -DskipTests compile`
- Package: `mvn clean package -DskipTests` → `core/target/HomeNset.jar`
- Run on a Pi: `cd core && java -jar target/HomeNset.jar` (or run from the directory whose `data/` should hold the DB)

Do not run the app or `@SpringBootTest` on Windows: `Pi4jContextHolder` (in `service`) creates a real Pi4J context at construction.
