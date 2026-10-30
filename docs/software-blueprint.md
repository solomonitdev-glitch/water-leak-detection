# Software Development Blueprint

> Historical planning source, retained for provenance only. The [topic documentation](01-project-definition.md), [OpenAPI contract](05-api.yaml), [dependency ledger](dependencies.md) and accepted [ADR 0001](decisions/0001-baseline-clarifications.md) supersede this narrative. Its Spring Boot version/support assertion and example master prompt are unverified historical statements, not build instructions. HTTP links resembling local filenames below are preserved import artefacts, not the current documentation index.

**Status: pre-implementation software blueprint, version 1.0.** This document specifies what to build before application generation. It does not claim that software has been implemented or tested.

**Project:** Design and Implementation of a Smart Water Distribution Leak Detection System Using IoT.

**Development approach:** Software first, using an external device simulator until physical hardware is available. Later ESP32 integration must reuse the same ingestion contract and backend calculations.



## 1. Product definition and success

Build a local-first monitoring web application for one controlled laboratory pipe section. It receives paired inlet/outlet pulse measurements, converts them using individual sensor calibrations, displays flow and volume, detects sustained unexplained imbalance, records events, and sends Telegram notifications.

The application must be understandable enough for its student developer to trace a displayed number to raw data and explain every module, endpoint and state transition.

### Agreed exclusions

No pressure sensors, Gmail/email, paid SMS requirement, machine learning, exact leak-location prediction, automatic valve/pump control, public registration, public utility deployment, microservices, Kubernetes or message broker.

Use “suspected water loss” in product labels. Flow imbalance alone does not prove a leak.

### First release boundaries

One pipeline section, one active source device, two sensors and three user roles. The schema can represent additional sections but V1 does not promise a multi-utility platform. Simulated and physical data must remain distinguishable.

Software success: repeatable simulator scenarios, correct volume arithmetic and deduplication, enforced permissions, clear missing-data handling, live/reconnect behaviour, durable alerts and explainable tests.

Hardware success remains unproven until physical calibration and controlled experiments. Passing simulator tests is not evidence of real sensor accuracy.

## 2. Glossary

| Term | Definition |
| --- | --- |
| Pipeline section | Closed monitored boundary between inlet and outlet sensors |
| Telemetry | Measurements and diagnostics sent by a device |
| Pulse count | Integer count of electrical sensor transitions |
| Calibration factor K | Experimentally measured pulses per litre |
| Flow rate Q | Litres passing per minute |
| Interval volume | Litres passing during one measurement interval |
| Unaccounted volume | Signed inlet volume minus outlet volume for identical valid periods |
| Sample | One paired inlet/outlet measurement interval |
| Boot ID | New identifier each time a device/simulator starts |
| Sequence number | Increasing sample number within one boot |
| Idempotency | Repeating an upload does not repeat its effect |
| Event/alert | One durable suspected-loss episode, not one sample |
| Acknowledgement | A user has seen the event; not proof of recovery |
| Recovery | Valid measurements satisfy the clearing rule for the required time |
| Data quality | Whether measurements support the claimed calculation |
| REST | Request/response interface for uploads, queries and commands |
| WebSocket/STOMP | Persistent server-to-browser event connection and message protocol |
| Outbox | Database jobs committed with an event, processed later for notifications |
| Migration | Versioned database schema change |
| DTO | Explicit API request/response structure separate from database entities |
| SDLC | Requirements, design, implementation, verification, deployment and maintenance |

## 3. SDLC choice: iterative and incremental, with risk-first verification

Use an iterative and incremental SDLC with short vertical slices. Each slice delivers one explainable capability through database, service, API, UI where relevant, and verification.

Reason: hardware is unavailable, sensor behaviour needs later validation, and large one-shot generation makes bugs difficult to isolate. Do not pretend to run Scrum ceremonies or use a strict waterfall process.

Each iteration:

1. Define outcome and acceptance criteria.
2. Confirm applicable requirements, data and interface contracts.
3. Plan a small file-level change.
4. Implement only that slice.
5. Verify calculations, permissions and failures relevant to the change.
6. Update documentation and evidence.
7. Review the result and commit a working checkpoint.

### SDLC deliverables

| Stage | Deliverables | Exit condition |
| --- | --- | --- |
| Initiation/feasibility | Product definition, scope, hardware/software assumptions, risks | V1 boundaries explicit |
| Requirements | Numbered requirements, role matrix, use cases, acceptance criteria | Each requirement testable |
| Design | Architecture, schema, API, state logic, UI specification, ADRs | No unresolved foundational choice |
| Implementation | Incremental slices, file map, migrations | Slice runs and is explainable |
| Verification | Test results and requirement traceability | Relevant acceptance checks pass |
| Deployment | Reproducible setup, configuration, backup/restore | Fresh setup succeeds |
| Maintenance | Issue log, versioned changes, regression checks | Changes retain traceability |

Git commits mark completed checkpoints. Documentation is maintained alongside code, not reconstructed at the end.

## 4. Fixed technology decisions

| Concern | Decision | Reason |
| --- | --- | --- |
| Language | Java 17 | Align with existing learning environment |
| Backend | Spring Boot 4.1.2 baseline | Official system requirements list Java 17 compatibility; verify dependency resolution at bootstrap |
| Build | Maven Wrapper, pinned Maven version | Reproducible commands on Windows/Linux |
| Web API | Spring MVC REST, JSON | Clear synchronous contracts |
| Security | Spring Security, session-based browser authentication | Same-origin application |
| Persistence | Spring Data JPA with explicit queries where needed | Familiar relational application |
| Database | MySQL 8.4 LTS | Stable relational baseline |
| Schema | Flyway SQL; Hibernate ddl-auto=validate | Reviewed, repeatable migrations |
| UI | HTML5, CSS3, vanilla JavaScript ES modules | Understandable without an additional UI framework |
| Charts | Chart.js, pinned and served locally | Explicit live/history visualisation |
| Live transport | Spring WebSocket + STOMP; pinned local browser client | Authenticated live events |
| Notifications | Backend Telegram Bot API client | Free low-volume alerting |
| Simulator | Python 3 standard library HTTP client | Existing Python environment, no third-party simulator dependency |
| Tests | JUnit, Spring test/MockMvc; dedicated MySQL integration database | Verify actual application behaviour |
| Version control | Git | Reviewable checkpoints |

Exact Maven, Chart.js, STOMP client and transitive-compatible Flyway/MySQL dependency versions are recorded in docs/[dependencies.md](http://dependencies.md) before source generation. Resolve and pin them; do not silently choose alternatives. Use the Spring Boot dependency management where available.

If the baseline cannot resolve or has a security/support issue, record a replacement in an architecture decision record before generating feature code. Do not mix Spring Boot 3 configuration examples into a Boot 4 application.

No runtime CDN dependency. Do not add React, Node build tooling, JWT, Redis, Kafka or MQTT without a documented requirement.

## 5. Requirements and acceptance criteria

| ID | Requirement | Acceptance |
| --- | --- | --- |
| FR-01 | Login/logout and three roles | Anonymous access blocked; server enforces matrix |
| FR-02 | Register a source device and two sensors | Only enabled credential uploads accepted |
| FR-03 | Accept paired telemetry | Defined payload validated; invalid fields rejected |
| FR-04 | Deduplicate uploads | Identical retry changes no totals/events |
| FR-05 | Convert pulses to flow/volume | Known arithmetic matches expected values |
| FR-06 | Retain calibration/config history | Result references versions used |
| FR-07 | Detect sustained discrepancies | Trigger/clear only after defined valid duration |
| FR-08 | Handle offline/invalid/low-flow | No false normal/recovery due to missing data |
| FR-09 | Live overview | Committed readings displayed without manual refresh |
| FR-10 | Historical queries/export | Half-open date ranges, explicit gaps and units |
| FR-11 | Alert acknowledgement | Actor/time logged; condition state unchanged |
| FR-12 | Telegram jobs/retry | Submission/failure visible; storage independent |
| FR-13 | Repeatable simulation | Named deterministic scenarios use real ingestion |
| FR-14 | Experiments/test runs | Label simulated runs and future physical evidence |
| FR-15 | Admin settings and audit | Changes attributed and versioned |
| FR-16 | Restart recovery | Active events survive backend restart |

### Nonfunctional requirements

- Dashboard target: fresh local readings displayed within 1–5 seconds during normal connected operation. Measure it; do not guarantee across outages.
- Detection persistence is separate from dashboard latency.
- Initial target: one source at 1 sample/second, 1–5 concurrent dashboard sessions.
- UTC storage and Africa/Nairobi display.
- No password, device secret or Telegram token in logs, API responses or Git.
- Fresh setup documented for Windows PowerShell; Unix equivalents where useful.
- No loss of committed history on ordinary application restart.
- Charts and tables show loading, empty, stale, error and permission-denied states.
- Accessible labels, keyboard navigation, visible focus and text beyond colour.
- Configuration and data changes have an audit trail where material.

## 6. Users and use cases

| Capability | Admin | Operator | Viewer |
| --- | --- | --- | --- |
| View overview/live/history/alerts | Yes | Yes | Yes |
| Export data | Yes | Yes | Yes |
| Acknowledge alert | Yes | Yes | No |
| Start/finish experimental run | Yes | Yes | No |
| Manage accounts/devices | Yes | No | No |
| Change calibration/detection | Yes | No | No |
| Configure Telegram destination | Yes | No | No |

No public signup. First administrator is created with an explicit local bootstrap command/configuration using environment credentials, not a committed default password. Disabled accounts cannot login. Use BCrypt password hashes.

### Principal user journeys

1. Operator logs in → confirms active source and last reading → watches live measurements → investigates alert → acknowledges → records outcome.
2. Viewer logs in → selects time period → reviews chart/quality → exports report.
3. Admin logs in → registers device → records calibration → configures thresholds → reviews audit.
4. Developer runs simulator → normal scenario → sustained loss → recovery → checks history, outbox and arithmetic.

Acknowledgement and resolution are separate operations. No arbitrary manual “resolve” that falsifies measured recovery; investigation notes may be added.

## 7. Architecture and boundaries

Single deployable modular monolith. Spring Boot serves the same-origin static UI and API; MySQL is private to the backend. External simulator and later ESP32 submit the same JSON.

Data path:<br />source → authenticated ingestion → raw samples → calculations/quality → detection/event/outbox → database commit → live publication.<br />Notification worker reads committed outbox jobs → Telegram → stores outcome.

### Layer responsibilities

- Controller: authentication context, validation and HTTP mapping.
- Service: business operation and transaction boundary.
- Domain/calculator: explicit measurement and state rules, no HTTP concerns.
- Repository: persistence and queries.
- DTO: request/response contract.
- Entity: persistence mapping; never returned directly to browser.
- Mapper: explicit DTO/entity/result mapping.
- Worker: bounded asynchronous notification processing.
- Browser module: render state, call API and subscribe; no independent detection engine.

Avoid circular module dependencies. Reuse a calculation service for production and tests, but expected test values must be independently determined.

## 8. Repository and file responsibilities

Single Maven application at repository root. Do not create empty speculative layers.

| Path | Responsibility |
| --- | --- |
| [README.md](http://README.md) | Purpose, setup, commands, first demo and documentation index |
| [AGENTS.md](http://AGENTS.md) | Project-specific AI rules, stage limits and verification commands |
| pom.xml | Pinned application dependencies/build |
| mvnw, mvnw.cmd, .mvn/ | Reproducible Maven wrapper |
| .gitignore | Ignore secrets, builds and local data |
| .env.example | Names and safe placeholders only |
| docs/[01-project-definition.md](http://01-project-definition.md) | Scope and terminology |
| docs/[02-requirements.md](http://02-requirements.md) | FR/NFR and acceptance |
| docs/[03-architecture.md](http://03-architecture.md) | Components, trust boundaries and data flow |
| docs/[04-database.md](http://04-database.md) | Tables, relationships, constraints and indexes |
| docs/05-api.yaml | OpenAPI contract, auth, DTOs and errors |
| docs/[06-detection-logic.md](http://06-detection-logic.md) | Formulae and state transitions |
| docs/[07-ui-specification.md](http://07-ui-specification.md) | Pages, layout, states, interactions |
| docs/[08-test-plan.md](http://08-test-plan.md) | Tests and traceability |
| docs/[09-setup-and-operations.md](http://09-setup-and-operations.md) | Config, run, backup, restore and troubleshooting |
| docs/[10-hardware-integration.md](http://10-hardware-integration.md) | ESP32 contract and future validation |
| docs/decisions/ | Numbered architecture decision records |
| docs/[file-map.md](http://file-map.md) | Actual file purpose, updated with each slice |
| docs/[dependencies.md](http://dependencies.md) | Exact versions and reasons |
| docs/[progress.md](http://progress.md) | Completed/pending slices and evidence |
| docs/[known-limitations.md](http://known-limitations.md) | Measured limits and unresolved risks |
| tools/simulator/ | External Python sender, scenarios, fixture configuration, README |
| src/main/java/ke/solomon/waterleak/[WaterLeakApplication.java](http://WaterLeakApplication.java) | Application entry point |
| .../config/ | Security, persistence time handling, live configuration |
| .../auth/ | Login/session DTOs and user identity |
| .../users/ | Account administration |
| .../devices/ | Devices, sensors and credentials |
| .../telemetry/ | Ingestion, duplicate handling, raw samples |
| .../measurement/ | Calibration and derived measurements |
| .../detection/ | Pure rules and durable state |
| .../alerts/ | Event history/acknowledgement |
| .../notifications/ | Telegram adapter and outbox worker |
| .../reports/ | History, aggregation and export |
| .../experiments/ | Run metadata and ground-truth measurements |
| .../audit/ | Attributed important changes |
| .../common/ | Small shared errors/time utilities only |
| src/main/resources/application.yml | Nonsecret defaults |
| .../application-local.yml | Local profile |
| .../application-test.yml | Isolated test configuration |
| .../db/migration/ | Ordered Flyway SQL |
| .../static/login.html | Sign-in screen |
| .../static/app.html | Authenticated application shell |
| .../static/assets/css/ | Tokens, base, layout and component styles |
| .../static/assets/js/api-client.js | Fetch, CSRF, errors, authentication expiry |
| .../static/assets/js/session.js | Current account/role |
| .../static/assets/js/live-client.js | STOMP lifecycle and reconnect |
| .../static/assets/js/router.js | Simple allowed page navigation |
| .../static/assets/js/pages/ | One module per page |
| .../static/assets/js/components/ | Reused cards, tables, badges and charts |
| .../static/assets/vendor/ | Pinned third-party browser dependencies/licences |
| src/test/java/... | Unit, API, security and integration tests |
| src/test/resources/ | Synthetic fixtures and isolated configuration |

Within a feature, create named files such as TelemetryController, TelemetryService, TelemetrySampleRepository and request/response DTOs only when needed. Avoid an unexplained generic Utils class, giant service/controller, hidden “magic” generated mappings or Lombok in V1.

## 9. Database model

Use BIGINT database IDs, explicitly typed columns, foreign keys and indexes. Telemetry counters are BIGINT; require nonnegative values and supported upper bounds. Derived values use finite doubles for engineering calculations, with documented rounding only at display. API counters exceeding safe browser integer precision are serialised as strings.

| Table | Essential fields |
| --- | --- |
| users | id, username unique, password_hash, role, enabled, created_at |
| pipeline_sections | id, name, description |
| devices | id, public_device_id unique, section_id, source_type, credential_hash, enabled, last_received_at |
| sensors | id, device_id, position INLET/OUTLET, model; unique(device_id, position) |
| calibrations | id, sensor_id, pulses_per_litre, effective_from, created_by, notes |
| detection_configs | id, section_id, absolute_lpm, relative_fraction, window_ms, persistence_ms, recovery_ms, clearing_ratio, min_valid_lpm, stale_ms, version, effective_from |
| telemetry_samples | id, device_id, boot_id, sequence, interval_start_ms, interval_end_ms, inlet_start_count, inlet_end_count, outlet_start_count, outlet_end_count, device_time nullable, received_at, timing_quality, processing_status |
| measurement_results | sample_id unique, inlet_calibration_id, outlet_calibration_id, detection_config_id, inlet_litres, outlet_litres, inlet_lpm, outlet_lpm, signed_difference_litres, quality, measurement_start, measurement_end |
| monitoring_states | section_id primary key, detection_state, pending_since, recovery_since, active_alert_id nullable, last_processed_sample_id, version |
| alerts | id, section_id, category, condition_state, started_at, recovered_at nullable, config_id, peak_difference_lpm, acknowledged_by nullable, acknowledged_at nullable |
| notification_jobs | id, alert_id, event_type, channel, status, attempts, next_attempt_at, provider_message_id nullable, last_error; unique(alert_id,event_type,channel) |
| test_runs | id, section_id, source_type, scenario, started_at, ended_at, actual_collected_litres nullable, notes |
| audit_logs | id, actor_id, action, target_type, target_id, changed_at, safe change summary |

Store calibration/detection configurations as immutable versions. Results retain configuration references. Secrets encrypted if stored (Telegram destination configuration) or supplied through environment; device keys are high-entropy secrets stored as hashes.

### Time and ordering

- Measurement intervals use monotonic device uptime.
- Device wall time is optional and labelled trustworthy/untrusted.
- Server receipt time is always captured.
- Never label estimated wall-clock times as precise original acquisition times.
- Half-open report intervals: from inclusive, to exclusive.
- Unique(device_id,boot_id,sequence); lock per section/state while advancing ordered live processing.
- Historical/out-of-order samples do not rewind live state or generate retroactive phone floods.
- Backend restart reloads durable monitoring state. Exclude unobserved downtime from persistence and require fresh valid continuity.

Keep all raw data in V1; document growth and use indexed aggregation. No automatic destructive retention job.

## 10. Precise device/simulator contract

POST /api/v1/telemetry/batches authenticated by Authorization: Bearer DEVICE_SECRET. Device secrets are separate from browser login sessions.

Use self-contained paired intervals, with both start and end counters. This refines the earlier cumulative-count concept so the first interval after a boot can be validated without assuming a missing baseline.

Example structure (illustrative values, no actual secret):

```json
{
  "schemaVersion": 1,
  "deviceId": "lab-sim-001",
  "bootId": "c463d7ef-5e66-4e71-9722-43d5111c037e",
  "sourceType": "SIMULATOR",
  "samples": [
    {
      "sequence": 1,
      "intervalStartMs": 0,
      "intervalEndMs": 1000,
      "inletStartCount": 0,
      "inletEndCount": 30,
      "outletStartCount": 0,
      "outletEndCount": 30,
      "deviceTime": null,
      "clockSynchronized": false
    }
  ]
}
```

Device registry, not the caller's sourceType alone, is authoritative for device type and section. Pulse counters and interval numbers are integers; elapsed time >0; end counts >= start counts; sequences nonnegative/increasing; bounded batch size 60, bounded body 128 KiB initially.

Within a continuous boot, overlapping intervals or counters inconsistent with accepted neighbours are flagged/rejected according to documented validation. Batches sorted ascending; validate entire new batch before persistence. Exact duplicate identity+payload is harmless; same identity with different values returns 409. Future schema versions rejected until supported.

Response: acceptedCount, duplicateCount, historicalCount, lastAcceptedSequence and requestId. HTTP 200 denotes committed acceptance including exact retries, not a claim of physical accuracy.

Errors: 400 invalid payload, 401 invalid key, 403 disabled/not permitted, 409 conflicting identity, 413 oversized request, 429 rate limit, 503 unavailable storage. Use application/problem+json with safe detail, requestId and field errors. Never return stack traces.

Buffer retries preserve boot ID, sequence and counters. A new restart uses a new boot ID. Live classification uses interval age and timing evidence; delayed backlog is stored as historical, not displayed as freshly acquired. Uncertain timing is visible.

## 11. Measurement mathematics and quality

K = pulses/litre. For each self-contained interval:<br />deltaN = endCount - startCount.<br />deltaV = deltaN / K.<br />Q = 60000 \* deltaV / intervalMs.<br />differenceV = inletV - outletV.

Sum signed interval volumes over matching accepted intervals. Do not clamp every positive discrepancy and discard negative samples. Do not average one-second flow naively when durations differ; use total interval volume / total elapsed valid time.

Use individually versioned K values. Calibration changes apply to new intervals; any deliberate reprocessing is explicit, produces traceable results and does not silently rewrite experimental evidence.

Quality flags include VALID, UNCALIBRATED, BELOW_VALIDATED_RANGE, TIMING_UNCERTAIN, COUNTER_INCONSISTENT, GAP and SENSOR_SUSPECT. Zero pulses cannot conclusively distinguish a failed sensor from zero flow; do not pretend firmware knows.

During software-only development, synthetic K values can be configured with a conspicuous SIMULATED CALIBRATION label. They are not physical calibration evidence.

## 12. Detection state and event lifecycle

Separate connectivity, data quality and detection state. Device online does not imply measurement validity.

Detection states: STABILISING → NORMAL → PENDING → SUSPECTED_LOSS → RECOVERY_PENDING → NORMAL. A durable event retains its recovered history. QUALITY_UNKNOWN suspends evidence accumulation without clearing an active event.

### Algorithm

1. Accept only valid, chronologically continuous, live intervals for detection.
2. Require startup stabilisation and minimum validated flow.
3. Calculate duration-weighted inlet/outlet flow over a complete 5-second starting window.
4. Trigger boundary T = max(absolute_lpm, relative_fraction \* inlet_lpm).
5. If signed inlet-outlet flow exceeds T continuously for trigger persistence, open one loss event.
6. During an active event update evidence; do not create one event per sample.
7. Start recovery only when difference falls below clearing_ratio \* T for valid continuing measurements.
8. Resolve after recovery persistence.
9. Invalid/missing interval resets pending timers; active events remain unresolved with quality unknown.
10. A restarted backend restores event state but requires fresh evidence; downtime never counts toward triggering or recovery.

Initial simulation defaults: sample 1 s, smoothing 5 s, stabilisation 10 s, trigger 10 s, recovery 10 s, stale 10 s, clearing_ratio 0.7. Synthetic-only absolute/relative defaults may be 0.5 L/min and 10%; physical values require calibration and a new documented configuration.

Persist actual elapsed evidence time, not counts of WebSocket messages. An ACK changes acknowledgement fields only. Device offline is a separate event/category, not a water-loss conclusion.

No pressure logic or “leak confirmed” labels.

## 13. Simulator design before hardware

External Python process calls the real telemetry endpoint using a registered SIMULATOR credential. Do not write directly to MySQL or bypass authentication/calculation.

Commands will support --scenario, --device-id, --base-url, --duration, --seed and --realtime; secrets come from environment. Fixed seeds make scenarios repeatable. Accumulate fractional expected pulses across intervals to avoid systematic rounding bias.

| Scenario | Purpose |
| --- | --- |
| normal | Equal true volumes with optional bounded sensor noise |
| sustained-loss | Step from equal flow to persistent inlet-outlet difference |
| small-loss | Discrepancy below tolerance |
| transient | Brief change shorter than persistence |
| recovery | Return to valid balanced flow after loss |
| zero-flow | Stopped system, no unsupported normal-flow claims |
| sensor-suspect | One counter stops; ambiguity visible |
| offline | Pause transmissions beyond stale threshold |
| duplicate-retry | Send exact payload repeatedly |
| restart | New boot ID and reset counters |
| backlog | Replay old samples without fresh-live classification |
| malformed | Deliberate validation failures |
| out-of-order | Arrival-order handling |

Example arithmetic fixture K=450, inlet=45 pulses/second gives 6 L/min; outlet=30 gives 4 L/min; over 60 valid seconds volumes are 6 L and 4 L, signed difference 2 L. Detection timing is evaluated separately from volume totals.

No fake “hardware connected” labels. Every simulator view/report shows source type.

## 14. Browser/API and WebSocket contracts

### Browser REST

| Method/path | Permission and result |
| --- | --- |
| GET /api/v1/auth/csrf | CSRF token for login and mutations |
| POST /api/v1/auth/login | JSON login; session cookie; no JWT |
| POST /api/v1/auth/logout | Authenticated, CSRF-protected session invalidation |
| GET /api/v1/auth/me | Identity and role |
| GET /api/v1/pipeline-sections | Allowed section list |
| GET /api/v1/pipeline-sections/{id}/overview | Current measurements, source, quality, status and timestamps |
| GET /api/v1/pipeline-sections/{id}/readings | from/to, bucket size, pagination |
| GET /api/v1/alerts | Filters and pagination |
| POST /api/v1/alerts/{id}/acknowledgement | Admin/operator |
| GET/POST /api/v1/test-runs | Read/create |
| PATCH /api/v1/test-runs/{id} | Finish or add experiment evidence |
| GET /api/v1/reports/volume | Totals, valid coverage and gaps |
| GET /api/v1/reports/export | Escaped CSV |
| /api/v1/admin/users | Admin account operations |
| /api/v1/admin/devices | Admin device/credential operations |
| /api/v1/admin/calibrations | Append calibration versions |
| /api/v1/admin/detection-configs | Append configuration versions |
| GET /api/v1/admin/audit | Safe administrative history |

List endpoints have bounded pagination; history/export ranges and maximum points bounded. Chart aggregates preserve min/max/mean where appropriate and state coverage; volume reports use underlying interval totals. Invalid periods are not zero-filled. Reports distinguish observed unaccounted volume from an unknowable whole-period total when gaps exist.

### WebSocket

Endpoint /ws with same-origin session authentication and explicit origin policy. Browser read-only subscriptions:

- /topic/sections/{id}/measurements
- /topic/sections/{id}/status
- /topic/sections/{id}/alerts

Envelope: eventId, eventType, sectionId, occurredAt, sampleId or alertId, sourceType, payload.<br />Publish only after commit. Authorise subscriptions; deny arbitrary browser publishes. Retain STOMP CONNECT CSRF protections consistent with Spring Security.

On load/reconnect: authenticate, establish subscription, fetch current snapshot/history, merge using monotonically comparable event/sample identifiers, discard older duplicate updates, render live. If an event gap is suspected, refetch. Display connecting/offline state and bounded exponential reconnect. Live delivery is not the database of record.

## 15. Visual design specification

Professional water-monitoring control room, calm and readable. Dark navy background, slightly lighter panels, cyan/blue measurement accents, restrained green/amber/red status colours. Avoid decorative sci-fi elements and excessive animation.

### Design tokens and layout

- Colours: background #0B1220; panels #111C2E; primary text #E6EDF7; muted #A7B4C8; accent #22D3EE. Verify contrast during UI review.
- System font stack; base 16px; clear tabular numerals for readings.
- 8px spacing scale; restrained rounded corners.
- Desktop sidebar about 240px; header about 64px; content maximum about 1440px.
- Under 900px collapse navigation; under 600px stack metric cards.
- Charts have accessible summaries; tables scroll within their container.
- Status combines icon/label/colour; keyboard focus always visible.

### Screens and behaviour

| Screen | Required content |
| --- | --- |
| Login | Product identity, labelled username/password, pending/error state |
| Overview | Source badge, last acquisition/receipt times, health, six metric cards, paired flow chart, active event and recent alerts |
| Live Monitoring | Paired flow chart, discrepancy chart, quality and recent samples; pause display does not stop collection |
| Alerts | Filter/paginate events, detail evidence, acknowledge action and submission status |
| History/Reports | Period selector, coverage, volumes, charts, CSV export |
| Test Runs | Create/start/finish labelled run, scenario, notes and actual physical volume if known |
| Administration | Accounts, devices, key rotation, calibrations, thresholds, notification config and audit |

Six overview metrics: inlet flow, outlet flow, inlet volume, outlet volume, signed unaccounted volume, current flow difference. Every volume card names its period. Before data show “—” with explanation, never fabricated zero readings.

Do not place database/API implementation details in operator-facing UI unless diagnostically useful. Admin diagnostics may expose safe technical information.

Each screen specifies loading, empty, success, stale, invalid, error, unauthorised and narrow-screen states before implementation.

## 16. Security and configuration

Two security chains: stateless device telemetry credential authentication restricted to ingestion; session+CSRF browser authentication for application routes. CSRF exemption only for the device endpoint using its dedicated credentials, not the entire API.

Cookies HttpOnly and SameSite; Secure under HTTPS. Enforce all roles on backend. No wildcard CORS with credentials. Use same-origin defaults. Rate-limit login/ingestion appropriately for the stated load.

Environment configuration: DB_URL, DB_USERNAME, DB_PASSWORD, TELEGRAM_BOT_TOKEN, TELEGRAM_CHAT_ID, NOTIFICATIONS_ENABLED, bootstrap credentials only when deliberately invoked. Python simulator device secret stays in its environment.

Telegram live sending disabled by default in development; use a logging/fake adapter that records simulated submission without claiming an external send. Enable live tests deliberately with the configured destination. Never expose secrets to frontend.

## 17. Notification reliability and operations

Outbox job committed with alert transition. Worker claims jobs safely, uses connection/request timeouts, records attempt and retries with bounded exponential backoff. Respect Telegram retry-after. Proposed maximum 5 attempts, then FAILED with an admin retry operation and audit.

Unique alert/event-type/channel avoids ordinary duplicate jobs. At-least-once submission can still duplicate a Telegram message after a crash between provider acceptance and database update; document this limitation and include stable alert reference in text. Do not claim exactly-once external delivery.

Message includes section, event ID, suspected status, timestamp, relevant measured flow and dashboard address if reachable. A local laptop URL is only useful on that local network.

Actuator health exposes minimal liveness; readiness includes required storage. Do not publish internal configuration endpoints. Structured logs include requestId/deviceId/sample identity/alertId without secrets.

Document backup with mysqldump and restore verification; never test restoration over the only live database. Separate local and test databases, with an explicit destructive-test guard.

## 18. Verification and evidence

### Unit tests

Independently known pulse/volume arithmetic, unequal-duration aggregation, signed differences, calibration version selection, persistence/recovery, invalid-data timer resets, low flow, restart treatment and pulse rounding.

### API/security tests

Invalid payloads, exact duplicate, conflicting duplicate, unauthorised upload, disabled device, role matrix, CSRF on browser mutations, protected WebSocket subscriptions, safe errors and bounded pagination.

### MySQL integration tests

Flyway from empty schema, real constraints, transaction rollback, unique sample under retry, durable monitoring state, alert/outbox atomicity and restart behaviour. Use dedicated MySQL 8.4 test database; H2 is not evidence of MySQL compatibility. Docker/Testcontainers optional, not mandatory for a Windows learner setup.

### End-to-end acceptance

Run normal → sustained loss → acknowledgement → recovery. Check chart, totals, event history and queued notification. Then exercise offline, replay and restart. Record command, expected/actual and pass/fail in docs.

UI smoke review at desktop/mobile widths, keyboard traversal, login expiry, no-data and connection loss. Automate meaningful flows when tooling is available; do not claim visual checks were performed without evidence.

Trace every FR to test IDs and evidence. Hardware-dependent accuracy targets remain pending physical validation.

## 19. Increment plan and gates

| Increment | Build | Acceptance gate |
| --- | --- | --- |
| 0 | Documentation, decisions, file plan and API contract | Foundational choices recorded, no application generation |
| 1 | Maven app, Flyway, MySQL, profile config, health | Fresh start and schema validation |
| 2 | Users, sessions, CSRF and role security | Matrix and auth checks |
| 3 | Device/sensor registration and telemetry | Valid sample, invalid sample and duplicates verified |
| 4 | Calculator, calibration and history | Independent fixture arithmetic |
| 5 | External deterministic simulator | Real endpoint ingestion and replay scenarios |
| 6 | Dashboard shell, overview and WebSocket | Persisted/live data with reconnection |
| 7 | Detection and durable alerts | State and timing acceptance |
| 8 | Alerts UI, acknowledgement and reports | Permissioned event lifecycle and coverage |
| 9 | Telegram outbox and provider adapter | Fake adapter first, then controlled live submission |
| 10 | Experiments, admin, audit and hardening | Requirements traced, fresh setup and backup test |
| 11 | ESP32 adapter after purchase | Contract reused; calibrated physical evaluation |

A completed increment includes working behaviour, relevant checks, file-map update, limitations and a Git checkpoint. Do not move past failures silently.

## 20. Rules for AI-assisted coding

1. Read [AGENTS.md](http://AGENTS.md) and applicable docs before edits.
2. Treat written requirements/contracts as authoritative.
3. Implement one requested increment only.
4. List intended files and responsibilities before generating.
5. Record necessary architecture changes in an ADR; do not quietly substitute stack.
6. Separate DTOs/entities and controllers/business logic.
7. Keep credentials out of code and logs.
8. Never bypass authentication, migrations or real ingestion for a demo.
9. Use simulated labels until physical data exists.
10. Do not invent passing tests, performance results or hardware accuracy.
11. Do not overwrite user changes or mass-rewrite unrelated files.
12. Add only necessary dependencies and explain each.
13. After changes run relevant checks, fix failures within scope and record results.
14. Explain data path and file interactions in plain language.
15. Update docs/[file-map.md](http://file-map.md) and progress evidence with each increment.
16. Finish with changed behaviour, files, commands run, results and remaining limitations.

Comment why non-obvious engineering rules exist; do not narrate every Java statement. Keep functions cohesive and names tied to domain concepts. No arbitrary file/line limits replacing judgment.

## 21. Master context prompt for the coding AI

Use this to initialise a coding session; it is project context, not permission to generate the whole application.

```txt
You are implementing my Smart Water Distribution Leak Detection project as an explainable software-first academic system.

Read AGENTS.md and docs in their documented order. If this is an empty repository, first create the documentation baseline from the supplied blueprint. Do not start application features yet.

Fixed scope:
- One laboratory section, one active device, two flow sensors.
- External Python simulator first; ESP32 later uses identical telemetry.
- No pressure sensors, Gmail, ML, paid SMS requirement or automatic controls.
- Report suspected water loss, never conclusive leak diagnosis.
- Java 17, Spring Boot 4.1.2 baseline, Maven Wrapper, MySQL 8.4 LTS, Flyway, Spring Security sessions and CSRF, vanilla HTML/CSS/JS, Chart.js, STOMP/WebSocket, Telegram outbox.
- Confirm and pin remaining dependency versions before code. Record compatibility corrections in an ADR.
- Use the exact measurement, role, API, schema and UI rules in the blueprint.
- Preserve raw evidence, source labels, calibration/config versions and missing-data coverage.

Architecture: modular monolith, same-origin dashboard, private MySQL, backend-authoritative calculations. Separate device credentials from browser sessions. Notifications cannot block ingestion.

Work one increment at a time. Before editing, state the increment, requirements, files and verification. Do not make unrelated changes. After editing run appropriate checks, fix relevant failures and update the file map/progress. Never claim checks you did not run.

Explain how new files cooperate and how to trace one measurement through them. State remaining limitations accurately.

Current task: Increment 0 only. Produce the documentation/decision baseline, dependency pinning record and proposed repository plan. Do not generate business application code.
```

## 22. Reusable increment prompt

```txt
Implement Increment [NUMBER]: [NAME] from docs/progress.md.

Read the current requirements, architecture decisions, API contract and existing implementation first.

Outcome: [CONCRETE USER/SYSTEM BEHAVIOUR]
Requirements: [FR/NFR IDS]
Allowed scope: [MODULES/FILES]
Dependencies: [COMPLETED INCREMENTS]
Acceptance checks: [OBSERVABLE EXPECTED RESULTS]
Explicit exclusions: [LATER FEATURES]

Start with a short change plan and file responsibilities.
Implement this increment only. Preserve the fixed stack/contracts.
Run relevant checks and resolve failures within scope.
Update file-map, requirement traceability, progress and limitations.
Finish with behaviour delivered, changed files and their roles, commands/results, how to run the feature, and any unverified assumptions.
Do not generate subsequent increments.
```

### Example: telemetry increment

Outcome: registered simulator submits a paired sample; exact retry has no duplicate effect.<br />Requirements: FR-02, FR-03, FR-04.<br />Scope: devices, telemetry, corresponding migrations/API DTOs/tests/documentation.<br />Acceptance: valid persisted sample; invalid key denied; reversed interval rejected; exact retry counted once; changed payload under same identity returns 409; database failure not acknowledged as success.<br />Exclude dashboard, detection and Telegram.

## 23. Decisions and validation still outstanding

- Exact minor/pinned versions for Maven and browser libraries must be resolved in Increment 0.
- Physical sensor K factors, minimum reliable flow and real detection tolerances await purchased hardware.
- Pump/rig dimensions remain proposed physical choices from the parent project specification.
- Performance and accuracy are targets until measured.
- Telegram destination and credentials are configured privately when live alerts are enabled.
- Hardware firmware is a later adapter, not a reason to change software measurement contracts casually.

## Official technical references

- [Spring Boot 4.1 system requirements](https://docs.spring.io/spring-boot/system-requirements.html)
- [MySQL LTS selection](https://dev.mysql.com/doc/refman/8.4/en/which-version.html)
- [Spring WebSocket security](https://docs.spring.io/spring-security/reference/servlet/integrations/websocket.html)
- [Spring STOMP authentication](https://docs.spring.io/spring-framework/reference/web/websocket/stomp/authentication.html)
- [Telegram Bot API](https://core.telegram.org/bots/api)
- [Telegram limits](https://core.telegram.org/bots/faq)
