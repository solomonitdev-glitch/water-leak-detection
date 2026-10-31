# Test plan and traceability

The catalogue below defines acceptance objectives. Implemented checks and observed results are mapped in [requirements implementation](requirements-implementation.md), [software verification](verification-software.md) and [current preparation checks](defence-verification.md); a catalogue row alone is not proof that every listed case has been executed. Unit fixtures use independent expected values; integration uses dedicated MySQL 8.4, not H2 as compatibility evidence. No physical accuracy claim follows from simulator results.

| Test ID | Requirement(s) | Acceptance scenario / oracle |
|---|---|---|
| SEC-01 | FR-01, NFR-03 | Enabled/disabled login, session invalidation, anonymous 401, role 403, missing/wrong CSRF 403 including login and STOMP CONNECT; no secrets in responses/logs |
| DEV-01 | FR-02 | Wrong key 401, disabled/source mismatch 403, unique paired positions, device cannot access browser routes |
| ING-01 | FR-03, NFR-07 | 0/61 samples, >128 KiB, future schema, fractions/negative/unsafe integers, reversed/>60 s interval, bad counters rejected; adjacent/gapped/backfill neighbours checked |
| ING-02 | FR-04 | Exact retry/new+retry batch, concurrent retries, repeated identity in body, changed payload conflict; assert one raw/result and one set of effects; mixed invalid batch rolls back all |
| CAL-01 | FR-05 | 45/450=0.1 L, 6 L/min; paired 45/30 x60=6/4/+2 L; negative discrepancy retained; unequal duration 10.5 L/min; no nonfinite output |
| CAL-02 | FR-06 | Per-sensor versions retained; boundary crossing excluded; immutable/no backdating; uncertain provisional versions never become authoritative |
| DET-01 | FR-07 | Stabilisation not counted as trigger; complete 5 s window; exactly 10 s trigger/recovery, strict > and < equalities; one alert/job per transition |
| DET-02 | FR-08, FR-16 | Gap, invalid, low flow, offline and restart reset evidence; unresolved alert survives; downtime not recovery; same data replay produces no new live transition |
| LIVE-01 | FR-09 | No precommit events; snapshot watermark merge, duplicate/gap/reconnect and session expiry; delayed/uncertain data never labelled fresh; denied SEND/subscription |
| REP-01 | FR-10 | [from,to) exact boundaries, partial samples excluded, union coverage/gaps, 0-coverage null, bucket crossing, separate sources/boots/configs, typed safe CSV and pagination/range caps |
| ACK-01 | FR-11 | ADMIN/OPERATOR ACK persists original actor/time idempotently; VIEWER denied; condition and recovery timer unchanged |
| JOB-01 | FR-12, NFR-06 | Alert+job atomic; fake adapter default; lease crash/retry/backoff/retry-after, 5-attempt FAILED, audited admin retry; provider-accepted crash may duplicate message |
| SIM-01 | FR-13 | Seeded normal/sustained-loss/small-loss/transient/recovery/zero-flow/sensor-suspect/offline/duplicate-retry/restart/backlog/malformed/out-of-order call real endpoint; fractional pulse carry retained |
| EXP-01 | FR-14 | Source/scenario/seed and notes retained; optional actual collected volume separate; create/finish roles and timestamp validation |
| ADM-01 | FR-15 | Admin-only append config/calibration, source change, rotation, account disable and audit; old key denied; source activation detaches prior-source unresolved alert without recovery; new-source evidence cannot close it; no returned hashes |
| OPS-01 | FR-16, NFR-05, NFR-06 | Empty-schema Flyway then validate, ordinary restart retains committed history; interrupted transaction rollback; guarded backup into isolated restore database |
| TIME-01 | NFR-01, FR-03, FR-08 | Trusted clock bounds, future/unsynchronised/large uncertainty, BACKLOG forced history, retired boot cannot reactivate, UTC/Nairobi round trip |
| PERF-01 | NFR-02, NFR-07 | Record actual acquisition-to-render p50/p95 under 1 Hz / 1–5 sessions; test caps and bounded job/network timeouts; target not guaranteed |
| UI-01 | NFR-04 | Keyboard/labels/focus/contrast; 1280/800/375 px; loading/empty/stale/invalid/error/forbidden/expiry states per screen |

## End-to-end and failure gates

After relevant increments exist: isolated test database, fake notifications, registered SIMULATOR with synthetic K=450 and fixed seed. Run normal → sustained loss → ACK → recovery. Verify raw/derived totals, single episode, independent ACK, live ordering and outbox status. Repeat offline, backlog and new boot/restart; verify no fabricated zeros/recovery/floods. Roll back an injected failed mixed batch and inspect all business tables. These are required future checks, not runnable commands today.

Record command, environment/tool versions, selected target, test counts, expected/actual, exit status and result artifact time. Separate failures/skips/unrun from pass; a zero-test run is not readiness. Optional physical and live Telegram checks require explicit prerequisites. Documentation-stage checks: local links, file-map completeness, YAML parsing, reference resolution, example schema validation and manual cross-document role/time/atomicity review; full OpenAPI conformance now passes with openapi-spec-validator 0.7.2 as recorded in [verification](verification-000.md).


## Foundation implementation traceability — 2026-10-30

OPS-01 and NFR-05/06: `FoundationIT` covers migrate/validate, retained migration and metadata across two starts. CI outage step covers readiness/liveness separation. NFR-03: integration checks deny unrelated routes and hide health details; full SEC-01 identity/CSRF/role behaviour remains unimplemented. Real-MySQL CI run 41022064103 passed two tests with zero failures/errors/skips, including schema drift/repaired-schema startup; separate outage step passed. See verification-001. Backup/restore, interrupted transaction rollback and Windows execution remain incomplete.

## Implemented acceptance evidence

See [requirements-to-implementation mapping](requirements-implementation.md) and [software acceptance](verification-software.md). Current baseline has 11 passing Java unit tests, 4 passing real-MySQL integration tests, 2 passing generator tests, real-browser/STOMP/responsive/keyboard checks, guarded restore, outage probes and Windows build checks. Planned cases above remain the broader review catalogue; passing the selected suites does not assert exhaustive coverage of every race, physical scenario or manual audit.
