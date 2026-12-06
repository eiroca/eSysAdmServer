# AGENTS.md

Single-module Java 17 service (`net.eiroca:eSysAdmServer`). One entrypoint,
`net.eiroca.sysadm.tools.eSysAdmServer`, loads config, starts an eLib scheduler, an
embedded Javalin collector, monitors and exporters, then blocks until stopped.
`config/` is runtime configuration, not packaged code.

## Build & test

- Use the wrapper: `./mvnw ...` (`mvn` is not installed). It needs a JDK 17 with `javac`
  on `PATH` or via `JAVA_HOME`, and downloads Maven 3.10.2 on first use.
- `./mvnw test` — JUnit 5. Single test: `./mvnw test -Dtest=DynatraceAlertTest`.
- `./mvnw package` — builds `target/eSysAdmServer.jar` and copies runtime dependencies to
  `target/libs/`. The jar manifest classpath is `libs/`, so the jar cannot run without that
  directory next to it.
- The `net.eiroca` dependencies (`eLibSys`, `eLibServer`, `eLibSysAdm`, `eLicense-API`,
  `eJDBCDrivers` 1.17.4) are not on Maven Central and `pom.xml` declares no `<repositories>`.
  They must already be installed in the local `~/.m2`. Do not add a public repo to fix this.
- Tests read fixtures via repo-root-relative paths (`data/*.json`, `config/templates/*.ftl`),
  so run Maven from the repository root.
- No CI (`.github` is absent) and no lint/format/typecheck plugin is bound. Match the manual
  style: 2-space indent, `final` parameters/locals, and the AGPL-3.0 file header
  (`Copyright (C) 1999-2026 Enrico Croce`) on every source file.

## Run & runtime quirks

- Run with `java -jar target/eSysAdmServer.jar [configFileOrDir]` (from the repo root:
  `... jar config`). Lookup order: argument (file, or dir → `eSysAdmServer.config`), then
  `./eSysAdmServer.config`, then `./config/eSysAdmServer.config`. Relative paths inside the
  config resolve against the config file's parent; `&` means that directory and `~` means
  `user.home`.
- Startup validates the eLicense and calls `System.exit(1)` when invalid. Licenses live in
  `src/main/resources` (`eSysAdmServer.lic`, `eSysAdmServer.key`).
- The process writes `<configDir>/eSysAdmServer.lock` and runs forever. Deleting the lock file
  makes the main loop exit (license expiry also breaks it); a normal stop is just that or
  SIGTERM from the systemd unit.
- Logging config is intentionally excluded from the jar. `scripts/start.sh` passes
  `-Dlog4j.configurationFile=config/log4j2.xml`; that file must be supplied at deploy time
  (the committed `config/` has no `log4j2.xml`).
- `scripts/start.sh` and `scripts/eSysAdmin.service` assume the deployed layout
  `/app/ETL/eSysAdm` with the jar, `libs/` and `config/` together.

## Architecture map

- `SystemContext` is the global wiring: config, scheduler, rule engine, metric consumer,
  host groups, credential store, then `managers` (Collector, Monitor) and `handlers`
  (Alert, Measure, UserRole, Trace, Task). Add new cross-cutting components there.
- `manager/CollectorManager` is the HTTP API (Javalin, port `collector.port`, default 1972).
  Routes are normally exposed twice, under `/rest/...` and `/api/v1/...`; register both when
  adding an endpoint.
- `manager/MonitorManager` loads only `*.monitor` files from `monitors.path`. The committed
  `config/monitors/*.monitor.dist` are examples and stay inactive until renamed.
- Every HTTP action extends `collector/GenericAction`. Its `handle()` performs the license
  check, resolves the caller role and enforces the `collector.action.*` permission; subclasses
  implement `execute()`. A new route needs: action class, registration in
  `CollectorManager.accept`, and the permission enabled in `config/roles/*.rule` (unlisted
  permissions are denied; the sample roles do not list trace/task).
- Rule-based handlers (`UserRole`, `Trace`, `Task`) load `config/{roles,traces,tasks}/*.rule`.
  The rule ID is the filename without `.rule` (role name, task ID, trace namespace).
- Alert flow: `POST /rest/alert/{namespace}` → optional input template
  `<namespace>_format.ftl` from `alert.templatesDir` → hardcoded Dynatrace-shaped
  `events[].event` parsing → all enabled exporters. Enable exporters with
  `alert.export.<ID>.enabled` where `<ID>` is `LOG`, `DB`, `HOOK`, `MAIL`; `consumer.alert.type`
  in the config is not read by the code.
- Metrics: ingest/metric endpoints feed the eLib `MeasureConsumer`; export targets and index
  naming are configured under `exporter.*`.

## Configuration conventions

- Settings are declared in `SystemConfig` as `net.eiroca.library.config.parameter.*Parameter`
  fields (config key + default) plus a public field populated by `setup()`. When adding a
  setting, update both and mirror the key in `config/eSysAdmServer.config`.
- Handlers/exporters follow the same pattern with their own prefixes (`AlertHandlerContext`
  uses `alert.`, exporters use `alert.export.<ID>.`).
