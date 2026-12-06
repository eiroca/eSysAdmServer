# eSysAdmServer

System-administration collector and automation server. It accepts metrics, alerts and
traces over HTTP, runs scheduled monitoring probes, applies rule-based processing, and
exports the results to logs, databases, webhooks, mail or a metrics backend.

## Features

- Embedded HTTP collector (Javalin), exposed under both `/rest/...` and `/api/v1/...`.
- Metric ingestion as JSON (single object or array), as compact query-string measures, and
  metric/export queries for reading collected data.
- Alert ingestion with pluggable Freemarker input templates (Dynatrace is the built-in
  example) and multiple exporters: log, JDBC database, webhook and mail.
- Scheduled monitoring probes for Elasticsearch, Redis, Flume, Apache mod_status, generic
  web probes, Oracle, SQL Server and PostgreSQL.
- Trace/log ingestion with rule-based routing, and task rules (forward, HTTP, query, trace).
- Role-based access control by source subnet and token.

## Requirements

- JDK 17 (the build needs `javac`, not just a JRE).
- The Maven wrapper (`./mvnw`); a system Maven installation is not required.
- The `net.eiroca` runtime libraries at version `1.17.4` in the local Maven repository.

## Build and test

```bash
./mvnw test                      # run all tests
./mvnw test -Dtest=MeasureFormattingTest   # run a single test
./mvnw package                   # build target/eSysAdmServer.jar + target/libs/
```

Tests read fixtures through repo-root-relative paths (`data/`, `config/templates/`), so run
Maven from the repository root.

`target/eSysAdmServer.jar` uses a manifest class path of `libs/`. Keep the `target/libs/`
directory next to the jar when moving the application elsewhere.

## Run

```bash
java -jar target/eSysAdmServer.jar config
```

The optional argument is a configuration file or a directory containing
`eSysAdmServer.config`. Without it, the application tries `./eSysAdmServer.config` and then
`./config/eSysAdmServer.config`. Relative paths in the configuration are resolved against
the config file's directory; `&` refers to that directory and `~` to `user.home`.

The process validates its eLicense at startup and exits with status 1 if it is not valid.
On start it creates a lock file (`lockFile` in the configuration, by default
`eSysAdmServer.lock`) and runs until the lock file is deleted or the license expires.

## Configuration

The main file is `config/eSysAdmServer.config`. It references the other configuration
directories and files:

| Path | Purpose |
| --- | --- |
| `config/monitors/*.monitor` | Monitoring probe definitions (the committed `*.monitor.dist` files are examples) |
| `config/roles/*.rule` | Role definitions and `collector.action.*` permissions |
| `config/user-role.mapping` | Subnet/token to role mapping |
| `config/traces/*.rule` | Trace routing rules |
| `config/tasks/*.rule` | Task definitions invoked by ID |
| `config/rule-engine.config` | Metric rule engine definitions |
| `config/templates/*.ftl` | Freemarker input/output templates |
| `config/alias.config` | Metric metadata aliases |
| `config/keystore.config` | Credentials used by monitors and exporters |
| `config/hostgroups.config` | Host groups used in monitor definitions |

Alert ingestion uses an optional input template named `<namespace>_format.ftl` from
`alert.templatesDir`, so `POST /rest/alert/dynatrace` applies `dynatrace_format.ftl` before
parsing. Alert exporters are enabled independently with
`alert.export.<LOG|DB|HOOK|MAIL>.enabled`.

Runtime logging is not packaged in the jar. The deployment script points Log4j to
`config/log4j2.xml`, which must be provided with the runtime configuration.

## HTTP API

Most resources are available under both `/rest` and `/api/v1`; select one and use it
consistently. Requests are authorized against the caller's role. When a route has no
`{namespace}` segment, the namespace defaults to `unknown`.

| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/rest/about` | Service name and API version |
| `GET`, `POST` | `/rest/alert/{namespace}` | Ingest alerts (JSON body, or `?message=` for a single alert) |
| `GET` | `/rest/export[/{namespace}]` | Export collected measures (the export clears the namespace) |
| `GET`, `POST` | `/rest/feed/{namespace}` | Ingest compact measures from query string (GET) or newline-separated body (POST) |
| `GET` | `/rest/metric/{namespace}` | Current metrics for a namespace |
| `POST` | `/rest/ingest` | Bulk JSON metric ingestion |
| `GET`, `POST` | `/rest/log/{namespace}` | Ingest trace/log records |
| `POST` | `/rest/task/{id}` | Run the task rule with the given ID |

Examples:

```bash
curl http://localhost:1972/rest/about

# Compact feed: namespace Metrics, metric "cpu"
curl 'http://localhost:1972/rest/feed/Metrics?cpu=10'

# Dynatrace alert sample (namespace template is applied automatically)
curl -X POST http://localhost:1972/rest/alert/dynatrace \
  -H 'Content-Type: application/json' \
  --data @data/dynatrace_alert1.json
```

See `config/roles/*.rule` for the permission names and `config/user-role.mapping` for how
clients are mapped to roles.

## Deployment

`scripts/start.sh` starts the jar in the background from `/app/ETL/eSysAdm`, and
`scripts/eSysAdmin.service` is the matching systemd unit. A deployment therefore needs the
application jar, `target/libs/` (or an equivalent `libs/` directory next to the jar), the
`config/` directory, and a `config/log4j2.xml`.

## Project layout

- `src/main/java/net/eiroca/sysadm/tools/eSysAdmServer.java` — entry point.
- `.../sysadmserver/SystemContext.java` — startup wiring for configuration, scheduler,
  managers and handlers.
- `.../sysadmserver/manager/` — HTTP collector and monitor managers.
- `.../sysadmserver/collector/` — HTTP actions and shared handler/action base classes.
- `.../sysadmserver/handler/` — alert, measure, trace, task and role handling.
- `.../sysadmserver/exporter/` — alert and trace exporters.
- `config/`, `data/`, `scripts/` — runtime configuration, sample payloads and deployment
  helpers.

## License

This project is licensed under the GNU Affero General Public License v3.0 or later. See
[COPYING](COPYING) for the full text.
