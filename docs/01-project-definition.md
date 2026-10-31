# Project definition

Status: project definition for the implemented software baseline. The numbered topic documents and [API](05-api.yaml) define the contract; accepted ADRs take precedence over the historical blueprint. Current checks and external acceptance are recorded in [preparation verification](defence-verification.md). The dependency ledger retains tested versions and historical verification boundaries.

## Outcome and boundaries

A local-first academic prototype monitors one laboratory pipe section using paired inlet/outlet pulse intervals. The backend retains raw measurements, calculates signed unaccounted volume, records suspected water loss and serves an authenticated dashboard. Flow imbalance cannot establish exact leak location or prove a leak. One source device is active per section; each device has INLET and OUTLET channels. Sources are explicitly SIMULATOR or PHYSICAL and must never be combined into one measurement series.

The latest specified hardware is ESP32 plus two YF-S201 half-inch sensors, superseding the earlier one-sensor planning inventory. Assembly, board-specific network firmware, individual calibration and physical trials remain unverified. Two simulated channels support software evaluation; synthetic calibration and thresholds are not physical accuracy evidence.

Fixed direction: Java 17, compatible supported Spring Boot, Maven Wrapper, MySQL 8.4 LTS, Flyway, session/CSRF security, vanilla HTML/CSS/JS modules, locally served Chart.js and STOMP client, Telegram outbox, external Python standard-library simulator. Exact browser pins and backend artifact observations are recorded in the dependency ledger; earlier blocked entries describe historical checkpoints. Current runtime evidence is in the software verification records.

Excluded: pressure sensing, Gmail/email, required paid SMS, ML, exact leak diagnosis, automatic pump/valve controls, public signup, React/Vue, JWT, MQTT, microservices and message brokers.

## Vocabulary

| Term | Meaning |
|---|---|
| Sample | Self-contained paired counter interval [start,end) within one boot |
| Boot | Device execution identified by a new UUID on each restart |
| Calibration K | Pulses per litre for one sensor, immutable and versioned |
| Unaccounted volume | Signed inlet volume minus outlet volume over identical valid coverage |
| Live | Fresh, trusted, continuous acquisition eligible for forward state processing |
| Historical | Trusted-time backlog or out-of-order acquisition; stored without live transitions |
| Uncertain | Acquisition time cannot be bounded reliably; receipt is not acquisition |
| Alert | Durable suspected-loss episode; acknowledgement is separate from recovery |
| Coverage | Union of valid paired intervals wholly included in the requested period |
| Outbox | Durable notification_jobs committed with the alert transition |

## Development gates

Use iterative bounded increments: documentation → foundation → identity → ingestion → calculations → simulator → dashboard → detection → reporting → outbox → hardening → physical adapter. Each needs independent acceptance evidence and review. Software increments are implemented under subsequent authorised tasks. The physical adapter and experimental evaluation remain pending. The [SDLC report](student-sdlc-report.md) maps actual deliverables. No performance, availability or hardware accuracy target is a measured result.
