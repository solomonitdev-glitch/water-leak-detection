# How the software works

This guide explains the implemented laboratory software. Verification evidence, including any unrun checks, lives in [software verification](verification-software.md). Physical calibration and actual Telegram delivery are separate acceptance items.

## The complete connection

```mermaid
flowchart TD
  source["Paired simulator or future device"] --> auth["Device credential and strict contract"]
  auth --> tx["One MySQL transaction"]
  tx --> raw["Raw pulses and versioned results"]
  tx --> state["Monitoring evidence and alerts"]
  state --> jobs["Durable notification jobs"]
  raw --> history["Coverage-aware history and reports"]
  tx --> events["Publish after commit"]
  events --> dashboard["Authenticated dashboard"]
  history --> dashboard
  jobs --> delivery["Fake adapter or Telegram"]
```

The simulator represents both inlet and outlet sensors. The future physical device must provide the same paired counters. A single physical sensor cannot supply the second measurement point by software inference.

1. A user signs in with a server session and CSRF token. ADMIN, OPERATOR and VIEWER permissions are enforced on the server. Device keys are separate and cannot log into the dashboard.
2. An administrator registers a device. The server generates a high-entropy key, stores only its hash, and shows the plaintext once. The registry owns section/source identity, two sensor records and time-source validation.
3. Calibration and detection configurations are append-only versions. The administrator selects a future effective time so previous measurements cannot silently change. Simulation factors are explicitly synthetic.
4. The device posts a bounded, sequence-sorted batch. Each sample contains both channels' cumulative start/end counts over one monotonic interval, boot identity and acquisition-time evidence.
5. The backend locks the section, rechecks the credential, compares retries, checks both neighbouring intervals and classifies acquisition time. Any invalid or conflicting new sample rolls back the whole batch. An exact retry adds no measurements, evidence or jobs.
6. Pulse conversion uses each channel's recorded factor: litres = pulse difference / pulses-per-litre; L/min = 60000 × litres / duration in milliseconds. Signed differences are retained, including negative values.
7. A result records its raw interval, source, classification, quality and immutable calibration/configuration IDs. Untrusted time stays diagnostic; receipt time is not substituted for acquisition time.
8. Only fresh, trusted, valid, continuous active-source data advances live evidence. Stabilisation, complete duration-weighted windows, persistence and separate clearing hysteresis control one loss episode. Gaps, restart and offline state reset evidence; they do not establish recovery.
9. An alert transition and its notification job commit with the measurement/state. Only after commit are ordered STOMP messages published. A failed socket cannot erase committed history; the client refetches after a gap or reconnect.
10. The outbox worker leases a committed job, releases its database transaction, and sends through the selected adapter. Fake jobs say SIMULATED. Transport/429/5xx retry with bounded attempts; permanent failures remain visible. Acceptance by Telegram does not prove a person read it, and a crash can duplicate external delivery.
11. Reports use only whole valid paired acquisition intervals wholly within the requested period. They show signed observed totals, coverage, gaps and boundary exclusions. Whole-period totals remain null unless coverage is complete. CSV uses the same calculation and escapes spreadsheet text formulas.

## Files and responsibilities

| Location | Responsibility | Connects to |
| --- | --- | --- |
| `config/` | HTTP security, health, scheduling and STOMP restrictions | All request entry points |
| `security/` | Bootstrap, password checks, session login/logout and revocation | Users table and browser cookie |
| `api/` | HTTP mapping, strict scalar validation, safe problems, request size and pagination | Services; never calculates browser measurements |
| `devices/` | Registered sources, key rotation, calibration/configuration versions | Ingestion and administrator forms |
| `storage/Db` | Parameterised SQL, generated keys, JSON/time conversion and audit | Private MySQL |
| `telemetry/` | Atomic raw ingestion, neighbouring intervals, time trust and pulse math | Registry, stored results and monitor |
| `monitoring/` | Durable loss/offline evidence, alert lifecycle and acknowledgement | Results, alerts and notification jobs |
| `reports/` | Whole-interval coverage, weighted rates, history and CSV | Stored acquisition/result rows |
| `live/` | Commit sequence, after-commit publication and socket session checks | Authenticated STOMP clients |
| `notifications/` | Leases/retry policy, safe provider boundary and fake/live selection | Committed notification jobs |
| `experiments/` | Attributed source-labelled test runs and measured physical evidence | Users and devices |
| `resources/db/migration/` | Reviewed append-only schema changes | Flyway before application startup |
| `resources/static/` | Same-origin HTML, CSS, ES modules and local licensed assets | REST/CSRF and STOMP |
| `simulator/` | Deterministic external paired-counter sender | Public device ingestion endpoint only |
| `src/test/`, `tests/`, `.github/workflows/` | Mathematics, real-MySQL, browser, outage and restore evidence | Actual packaged software and isolated test data |

The existing JPA metadata mapping verifies the foundation schema. JDBC services handle the domain's explicit locking and batch transactions; there is no browser SQL or second client-side detector. The [file map](file-map.md) records individual files.

## Dashboard screens and roles

| Screen | What it displays | Actions |
| --- | --- | --- |
| Overview | Flow, signed discrepancy, observed last-hour volumes, source, quality, freshness, coverage, active loss | All roles read |
| Live readings | Backend measurements, paired chart, equivalent table and sequence/provenance | All roles; pause rendering does not stop collection |
| Alerts | Condition, acknowledgement, peak discrepancy and job state | ADMIN/OPERATOR acknowledge; no manual measured-recovery button |
| History & reports | One device/source, UTC range, valid totals, gaps, CSV and measurement provenance | All roles read/export |
| Test runs | Scenario, seed, source, notes, start/finish and optional physical collection evidence | ADMIN/OPERATOR write; VIEWER reads |
| Administration | Accounts, devices, keys, source activation, versions, notification jobs and audit | ADMIN only |

API timestamps are UTC; the UI labels Africa/Nairobi time as EAT. SIMULATOR/PHYSICAL is visible. Physical sources with synthetic configuration are not accepted as calibrated physical evidence.

## SDLC and traceability

The project uses iterative/incremental SDLC: defined scope → requirements/contracts → architecture → one implemented increment → tests → evidence/documentation → next increment. It does not equate generated files with acceptance.

Foundation established reproducible startup and schema validation. Identity and registry made access/source provenance explicit. Ingestion and calculations connected devices to reliable history. Detection/outbox made events durable. Dashboard and simulator connected those services into an operator workflow. Integration, browser, restore, cross-platform build and operational checks establish the release boundary. See [progress](progress.md) and [test plan](08-test-plan.md) for current evidence.

## Deliberate limits

No pressure/moisture sensors, Gmail, mandatory paid SMS, ML, exact leak location or automatic controls. No physical accuracy claim or live utility deployment. The firmware board, voltage protection, second sensor and actual calibration still need physical confirmation. External Telegram requires private user configuration and a controlled delivery test; no token is committed or requested in chat. Windows build evidence does not substitute for a Windows/MySQL installation trial. Detached old-source unresolved episodes remain investigations, not measured recoveries.
