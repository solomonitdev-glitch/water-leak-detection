# Project definition

Status: documentation specification, not implemented behaviour. Together the numbered topic documents and [API](05-api.yaml) supersede the [historical blueprint](software-blueprint.md); accepted ADRs take precedence. [ADR 0001](decisions/0001-baseline-clarifications.md) corrects its dependency and hardware assumptions. [Dependencies](dependencies.md) is the only version authority.

## Outcome and boundaries

A local-first academic prototype monitors one laboratory pipe section using paired inlet/outlet pulse intervals. The backend retains raw measurements, calculates signed unaccounted volume, records suspected water loss and serves an authenticated dashboard. Flow imbalance cannot establish exact leak location or prove a leak. One source device is active per section; each device has INLET and OUTLET channels. Sources are explicitly SIMULATOR or PHYSICAL and must never be combined into one measurement series.

Only one physical sensor is currently available. Develop with two simulated channels; physical comparison needs a second suitable sensor and experiments. Synthetic calibration and thresholds are demonstration inputs, not accuracy evidence.

Fixed direction: Java 17, compatible supported Spring Boot, Maven Wrapper, MySQL 8.4 LTS, Flyway, session/CSRF security, vanilla HTML/CSS/JS modules, locally served Chart.js and STOMP client, Telegram outbox, external Python standard-library simulator. Exact browser pins and backend artifact observations are recorded in the dependency ledger; full foundation support/compatibility approval remains BLOCKED.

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

Use iterative bounded increments: documentation → foundation → identity → ingestion → calculations → simulator → dashboard → detection → reporting → outbox → hardening → physical adapter. Each needs independent acceptance evidence and review. Task 000 defines contracts only. Task 001 is described, not authorised or implemented. No performance, availability or hardware accuracy target is a measured result.

