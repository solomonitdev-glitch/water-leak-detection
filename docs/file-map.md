# Current file map

## Student preparation materials

| File | Responsibility |
| --- | --- |
| docs/student-sdlc-report.md | Academic chapters, SDLC deliverables and physical-evaluation template |
| docs/defence-handbook.md | Presentation, localhost demonstration, code trace and rehearsal |
| docs/contributions.md | Accurate ownership/assistance and personal practical-work log |
| docs/defence-verification.md | Original archive identity, current checks and pending external acceptance |

## Existing implementation map

Only files below exist in this baseline. Application paths in the historical blueprint are proposals, not generated files.

| File | Responsibility |
|---|---|
| `README.md` | Current status and authoritative documentation index |
| `.gitignore` | Existing Java ignore rules, unchanged |
| `AGENTS.md` | Agent scope and engineering instructions, unchanged |
| `docs/software-blueprint.md` | Historical imported narrative; supersession notice added |
| `docs/decisions/0001-baseline-clarifications.md` | Accepted baseline corrections, unchanged |
| `docs/tasks/000-documentation-baseline.md` | Requested documentation assignment, unchanged |
| `docs/tasks/001-application-foundation.md` | Future bounded task with blocked prerequisites; not implementation |
| `docs/01-project-definition.md` | Authority, scope, glossary and stage gates |
| `docs/02-requirements.md` | FR/NFR acceptance and server role matrix |
| `docs/03-architecture.md` | Trust boundaries, telemetry validation, atomicity, time and live transport |
| `docs/04-database.md` | Logical tables, constraints, versions, indexes and transactions |
| `docs/05-api.yaml` | OpenAPI 3.0.3 HTTP contract with DTOs/auth/errors/examples |
| `docs/06-detection-logic.md` | Arithmetic, coverage, whole-interval boundaries and state timing |
| `docs/07-ui-specification.md` | Screen content, states, interactions and responsive/accessibility targets |
| `docs/08-test-plan.md` | Planned acceptance scenarios and FR/NFR traceability; no application tests |
| `docs/09-setup-and-operations.md` | Current environment, future configuration, outbox and restore plan |
| `docs/10-hardware-integration.md` | Simulator/ESP32 contract boundary and unperformed physical experiments |
| `docs/dependencies.md` | Dated exact release/BOM observations, integrity evidence and remaining approval gates |
| `docs/known-limitations.md` | Remaining dependency/policy, timing and physical limitations |
| `docs/verification-000.md` | Task 000 check commands, outcomes and limits |
| `docs/progress.md` | Actual completed documentation and remaining gates |
| `docs/file-map.md` | Complete current inventory; no planned application files presented as existing |


## Foundation implementation additions

| Path | Responsibility |
| --- | --- |
| `pom.xml` | Boot BOM, Java 17 build, dependencies and explicit mysql-it profile |
| `mvnw`, `mvnw.cmd`, `.mvn/wrapper/maven-wrapper.properties` | Verified Maven bootstrap and distribution checksum |
| `.env.example`, `.gitignore` | Required configuration names and exclusion of local secrets/builds |
| `src/main/java/ke/solomon/waterleak/WaterLeakApplication.java` | Spring Boot entry point |
| `src/main/java/ke/solomon/waterleak/config/SecurityConfiguration.java` | Permit only two minimal health probes; deny other routes; no default account |
| `src/main/java/ke/solomon/waterleak/config/ApplicationMetadata.java` | Minimal explicit Hibernate schema-validation mapping |
| `src/main/resources/application.yml`, `application-local.yml` | External DB configuration, validation and restricted health |
| `src/main/resources/db/migration/V1__foundation.sql` | Minimal versioned schema; no business tables yet |
| `src/test/java/ke/solomon/waterleak/FoundationIT.java` | Real-MySQL guarded migration/restart/health integration test |
| `.github/workflows/foundation.yml` | Independent MySQL integration and service-outage verification |
| `docs/decisions/0002-software-takeover.md` | Takeover authority, dependency/runtime gates |
| `docs/foundation-quickstart.md`, `docs/verification-001.md` | Run instructions and honest evidence |

### Identity and registry

`api/Contracts` validates scalar request fields from `contracts.json` (generated from OpenAPI); `api/RequestBoundary` limits body size and origin; `api/Problems` provides safe errors; `storage/Db` contains parameterised persistence. `security/Accounts`, `AuthController` and `BrowserIdentityFilter` implement passwords, sessions and revocation. `devices/Registry` owns devices, source activation and immutable versions; `AdminController` maps privileged HTTP calls. Flyway V2/V3 establish the domain tables and foreign keys. `BrowserIT` tests session/CSRF/role/credential behaviour on real MySQL.

### Measurement and event pipeline

`telemetry/PulseMath` owns conversion; `Telemetry` owns atomic ingestion, deduplication, time trust and version provenance. `monitoring/Monitor` owns durable evidence, offline/loss lifecycles and acknowledgement. `live/LiveEvents` orders and publishes committed events; `config/LiveConfiguration` restricts STOMP subscriptions and CONNECT CSRF. `reports/ReportWindow` calculates whole-interval coverage; `Reports` streams history and exports; `api/MonitoringController` maps reads and telemetry. `notifications/Outbox` leases committed jobs and separates fake from live delivery; `NotificationController` handles audited admin settings/retries. `experiments/TestRuns` records labelled experiments.

### Dashboard

`static/index.html` is the same-origin shell; `assets/app.css` defines responsive navy/cyan presentation; `dom.js` creates DOM using text nodes, labels and tables; `api.js` owns session/CSRF fetches; `live.js` merges STOMP events from snapshot watermarks; `app.js` implements domain screens and role-specific forms. `assets/vendor` holds verified offline browser distributions, licenses, archive integrity metadata and SHA256SUMS. No frontend build tool or runtime CDN is needed.

### Final acceptance and handover

`ContractTest` tests strict integers, fields, batches, body cap and origin. `DurabilityIT` tests unresolved-episode restart and expired notification leases/budgets. `TelegramGateway` isolates the provider transport and safe outcome policy; `TelegramGatewayTest` uses deterministic transport doubles. `tests/browser_smoke.py` checks real login/STOMP, five sessions, viewport navigation and focus; `tests/backup_restore.sh` guards its CI-only restore target. `scripts/check_contract.py` checks generated metadata, vendor integrity and local documentation links. `docs/system-guide.md`, `runbook.md`, `requirements-implementation.md` and `verification-software.md` explain connections, operations and actual evidence. `.github/workflows/foundation.yml` now runs the full software verification workflow, despite its historical filename.

## VS Code / localhost handover

`docs/vscode-localhost.md` is the first-install guide. `scripts/start-local.ps1` checks Java, prompts for private local credentials, builds/starts the loopback JAR, restores process settings and keeps Telegram disabled. `scripts/start-simulator.ps1` privately prompts for a device key and runs the existing API simulator. `.vscode/tasks.json` supplies Windows terminal shortcuts; `extensions.json` recommends Java tooling. `tests/launcher_checks.ps1` parses scripts with Windows PowerShell 5.1 and checks real-JDK preflight/environment restoration. ADR 0004 records local-run choices and supersedes the historical one-sensor inventory without claiming physical acceptance.
