# Academic report and SDLC record

**Design and Implementation of a Smart Water Distribution Leak Detection System Using IoT**  
**Student / project owner: Solomon Wahinya — Diploma in Information Technology, Kabarak University**

Add the actual registration number, supervisor, required institutional layout and real experimental results before submission. See [contributions](contributions.md) for ownership and development assistance.

## Abstract

This project develops a laboratory-scale system for monitoring suspected water loss between two measurement points. Paired pulse intervals become flow and volume through individually versioned calibration factors. A Spring Boot backend retains raw/derived data in MySQL, evaluates sustained imbalance, records alerts and serves an authenticated live dashboard. A Python simulator exercises the API intended for ESP32 integration. Automated software verification covers principal calculations, access controls, ingestion, detection, reports and browser behaviour. Physical accuracy, field applicability and real notification delivery require separate evaluation. The system indicates suspected loss and does not locate a leak precisely.

## Chapter 1 — Problem, objectives and scope

Water loss may go unnoticed without timely comparison of water entering and leaving a monitored section. A laboratory rig permits controlled trials. Normal unmetered consumption between sensors would also create imbalance; the monitored boundary therefore has no normal outlet, only a controlled leak branch.

General objective: design, implement and evaluate an IoT-compatible flow-imbalance monitoring prototype.

Specific objectives:

1. Validate and store authenticated paired pulse intervals.
2. Calculate traceable flow and signed volume difference.
3. Detect sustained discrepancy using tolerance, persistence and hysteresis.
4. Present live conditions, events and historical reports.
5. Evaluate software correctness and later physical performance.

Software demonstration is implemented. Physical evaluation remains pending. No field water-loss reduction or physical accuracy percentage has been established.

Included: one section, two channels, roles, API, history, reports, alerts and simulator. Excluded: pressure sensing, ML, exact leak location, automatic controls and public utility deployment.

## Chapter 2 — Related work and technology rationale

Review actual academic sources on water balance, turbine sensing, calibration, IoT monitoring and measurement uncertainty. For each paper record author/year, actual method, limitations and the relationship to this project. Do not submit invented citations. Existing technical references in the dependency ledger/blueprint do not replace a genuine literature review.

| Choice | Reason | Trade-off |
| --- | --- | --- |
| Two flow sensors | Bound inlet/outlet comparison | Bias and transients can resemble loss |
| Raw pulse intervals | Preserve evidence and actual duration | Low-flow response needs physical evaluation |
| Java 17 / Spring Boot | One backend for API, security and dashboard | Requires JDK/runtime |
| MySQL / Flyway | Durable atomic history and versioned schema | Installation, credentials and backups |
| Explicit JDBC services | Visible SQL, locks and transaction boundaries | Manual mapping; JPA verifies foundation metadata |
| REST device input | Inspectable contract | Device recovery/buffering needs firmware work |
| STOMP/WebSocket | Push committed changes | Reconnect needs snapshot/watermark recovery |
| Durable outbox | Provider failure does not block storage | Crash can cause duplicate external submission |
| Simulator first | Repeatable tests before assembly | Cannot establish sensor accuracy |

## Chapter 3 — Methodology and SDLC

The documented process is iterative and incremental: requirements/contracts → design → bounded implementation → verification → documentation/checkpoint → next increment. This describes recorded development, not a claim the student personally performed every automated or assisted step. It is not an asserted Scrum project.

| Stage | Deliverable | Evidence / remaining work |
| --- | --- | --- |
| Initiation/feasibility | Problem, constraints and flow-only scope | Project definition/exclusions |
| Requirements | FR-01–FR-16, NFRs and role matrix | Requirements and traceability |
| Design | Architecture, schema, OpenAPI and detection rules | Topic documents, ADRs and migrations |
| Foundation | Java application, wrapper and schema validation | Foundation verification |
| Identity/registry | Roles, sessions, keys and versions | API/security checks |
| Ingestion/calculation | Atomic paired intervals and arithmetic | Unit and real-MySQL tests |
| Detection/outbox | Durable evidence, alerts and queued delivery | Detection/restart/provider-policy checks |
| Dashboard | Same-origin UI, live state and reports | Browser/STOMP and responsive checks |
| Integration/handover | Simulator, launchers, backup/restore | CI; actual laptop acceptance pending |
| Physical evaluation | Firmware, rig, calibration and trials | Pending real hardware experiments |
| Maintenance | Issues, appended versions/migrations and regression checks | Preserve prior data and evidence |

[Requirements traceability](requirements-implementation.md) connects requirements to implementation/evidence. [Progress](progress.md) retains historical checkpoints; earlier incomplete statements describe earlier stages.

## Chapter 4 — System design

Actors: administrator manages accounts/devices/configuration; operator monitors and acknowledges; viewer reads/exports; device submits telemetry. Server checks permissions.

```mermaid
flowchart TD
  source["Simulator or ESP32"] --> api["Credential and interval checks"]
  api --> tx["Atomic persistence and processing"]
  tx --> db["MySQL raw data, results and alerts"]
  tx --> live["After-commit publication"]
  live --> ui["Authenticated dashboard"]
  db --> reports["History and reports"]
  reports --> ui
  db --> worker["Notification worker"]
  worker --> telegram["Telegram when configured"]
```

Raw sample, derived result, monitoring update, alert and job commit together. Publication follows commit; provider HTTP runs separately.

Use the actual [database design](04-database.md) and SQL migrations V1–V3 for the ER model. Relationships include section → devices → sensors → calibration versions; device → boots/samples → results; section → detection configurations/state; alert → notification jobs/acknowledgement actor; user → audit. Only one source is active per section. Simulator/physical history is not silently combined.

## Chapter 5 — Implementation and mathematics

For calibration K pulses/litre and duration dt milliseconds:

```text
deltaN = endCount - startCount
deltaV = deltaN / K                         litres
Q = 60000 * deltaV / dt                     litres/minute
signedDifference = inletLitres - outletLitres
T = max(absoluteLpm, relativeFraction * windowInletLpm)
```

At K=450, 45 inlet pulses and 36 outlet pulses in 1000 ms mean 0.10 L/6 Lpm inlet, 0.08 L/4.8 Lpm outlet and 0.02 L signed imbalance. Absolute tolerance 0.5 Lpm and fraction 0.1 give T=0.6 Lpm at 6 Lpm inlet. Difference 1.2 Lpm exceeds T, but a sustained valid window is required. Clearing ratio 0.7 means difference below 0.42 Lpm for the recovery duration. These are synthetic teaching values, not sensor calibration.

PulseMath converts intervals. Telemetry validates/deduplicates and persists. Monitor manages stabilisation, pending/loss/recovery evidence. ReportWindow uses whole valid intervals within the selected period and exposes gaps; whole-period totals are null without full coverage.

Device/boot/sequence identifies a sample. Equal retries add nothing; conflicting retries reject the atomic batch. Monotonic uptime determines duration. Acquisition UTC and server receipt time are distinct; uncertain time is diagnostic. Negative differences are retained to prevent upward loss bias. Missing samples are not zero flow.

## Chapter 6 — Testing and evaluation

Consult [current checks](defence-verification.md) and [baseline verification](verification-software.md). A green software test does not prove installed laptop readiness or physical accuracy.

| Trial | Source/calibration versions | Condition | Collected loss L | Estimated loss L | Delay s | False alarm/miss |
| --- | --- | --- | --- | --- | --- | --- |
| Pending | Physical experiment not performed | — | — | — | — | — |

Calibrate each sensor separately against known volumes and repeat at several flow rates. Determine tolerance using no-leak disagreement, then freeze evaluation settings before leak trials. Include multiple leak sizes, short transients, pump restart and network interruption. Compare common valid periods.

Absolute error = abs(estimate - collected). Relative error = 100 × absolute error / collected only when collected > 0. For zero-reference trials report absolute residual and false alarms, not a percentage error. Define leak-start and alert timestamps for detection delay; retain misses and failed trials. Stop before pump dry-running.

## Chapter 7 — Conclusions and next steps

The verified software baseline demonstrates authenticated paired measurement processing, traceable calculations, durable loss alerts and live/history display using simulation. The physical prototype cannot yet be declared evaluated. Complete laptop acceptance, board firmware, safe interfacing, separate calibration, controlled trials and actual notification delivery before claiming them.

## Submission checklist

- Add required cover details and use institutional report/declaration rules.
- Include genuine literature references and third-party acknowledgements.
- Attach requirements, architecture/database design, API, evidence and manuals.
- Replace pending results only with observed measurements.
- Rehearse localhost startup and trace one interval through the code.
- Exclude passwords, device keys and tokens from report/screenshots.
