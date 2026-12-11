# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this module.

## Role

`service` is the domain model and device runtime: JPA entities, repositories, IO occupancy rules, Pi4J device creation/caching, and GPIO pin seeding. It is a library module with no dependency on `core`.

## Packages

- `entity` — `BaseEntity` (`id`, `version`, `deleted`), `DeviceEntity`, `SwitchEntity`, `PiIoEntity`, `SerialEntity`, `SerialIoUse` / `SerialIoUseId`, timer-rule entities.
- `views` — `IoUseView` (entity for `io_use_view`), `IoResultView` (Spring Data interface projection), `InputTrigger` (legacy, unused).
- `repositry` — deliberately misspelled package: `BaseRepository`, `DeviceRepository`, `PiIORepository`, `SwitchRepository`, `SerialRepository`.
- `devices` — `DeviceFactory` / `DeviceCreator` / `DeviceRegistry`, `AbstractDevice`, `NormalDevice`, `SwitchDeviceCreator`, capability interfaces.
- `config` — `DeviceConfiguration` (wires creators → factory → registry), `Pi4jContextHolder`, `ResbarypiGpioHolder` (seeds `pi_io` pins 1..40 at startup).

## IO occupancy (`io_use_view`)

`io_use_view(io_id PK, device_id)` is maintained through JPA associations, not SQLite triggers.

- `SwitchEntity.doUse` / `diUse` are `@OneToOne(cascade = ALL, orphanRemoval = true)` to `IoUseView`, mapped via `switch.do/di -> io_use_view.io_id`.
  - `setDoAddress(piIo)` / `setDiAddress(piIo)` create or replace the corresponding `IoUseView`.
  - Replacing or nulling the address deletes the old row via orphanRemoval.
  - `linkDevice(deviceId)` fills `device_id` (the business layer calls it after the device id exists).
- `IoUseView.piIo` is a read-only `@OneToOne` to `PiIoEntity`; `SwitchEntity.getDoAddress()` returns `doUse.getPiIo()` so `AbstractDevice` can keep using `pi_io.address`.
- `SerialEntity.piIoList` is `Set<SerialIoUse>` mapped to `pi_io_list` with `cascade = ALL, orphanRemoval = true`. Adding/removing a `SerialIoUse` adds/removes both the `pi_io_list` row and the linked `io_use_view` row.
- `DeviceRepository.findAllWithDeleteFalseFetchSwitch` fetch-joins `switch → doUse/diUse → piIo` so the cached device is self-contained for Pi4J use.
- `PiIORepository.findAllWithUsed` is the single LEFT JOIN query behind `GET /io`.

`core/src/main/resources/data.sql` performs the startup `DELETE` + rebuild; there are no triggers and no `schema.sql`.

## Device runtime

- `DeviceFactory` maps `device.type_code` to a `DeviceCreator`; `DeviceTypes.SWITCH` is the only registered type today (`SwitchDeviceCreator` → `NormalDevice`).
- `DeviceRegistry` caches `AbstractDevice` instances and calls `close()` on eviction to release Pi4J handles and timers.
- `AbstractDevice.open()` reads `getSwitchEntity().getDoAddress()/getDiAddress()` and binds Pi4J `DigitalOutput`/`DigitalInput`. It never writes the database.
- `ResbarypiGpioHolder` seeds pins 1..40 with their `IOFeature` on startup; it does not create devices or switches.

## SQLite / JPA caveats

- Hibernate `ddl-auto=update` with the SQLite community dialect. Hibernate-created `id` columns are not SQLite rowid aliases, so generated ids can be null/out of sync. Tests that need generated ids use explicit DDL with `id integer primary key` (`src/test/resources/io-persistence-schema.sql`) or explicit ids.
- `@ForeignKey(ConstraintMode.NO_CONSTRAINT)` is used on `switch.do/di` and `pi_io_list` mappings to avoid adding DB constraints that would conflict with legacy data or the startup `data.sql` delete/rebuild.
- `TriggerMethod.Height` means "High" (misspelling intentionally kept), and the `repositry` package name is intentionally misspelled.

## Tests

From the repo root:

- All service tests: `mvn -pl service test`
- One test: `mvn -pl service -Dtest=IoUseViewPersistenceTest test`
- JPQL projection: `mvn -pl service -Dtest=PiIORepositoryJpqlTest test`

`IoUseViewPersistenceTest` uses `@DataJpaTest` with a temporary SQLite file, explicit test DDL, and verifies switch/serial cascade behavior plus the `DeviceRepository` fetch join. `PiIORepositoryJpqlTest` uses explicit ids and verifies `used`/`driverBoard` projection.
