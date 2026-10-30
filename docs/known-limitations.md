# Known limitations

- Documentation only; contracts are design decisions, not implemented or runtime-tested behaviour.
- Official documentation-host policy denials block full backend support/compatibility approval and exact MySQL patch selection. Browser releases and backend artifact/BOM observations are verified in the [ledger](dependencies.md); they are not all approved foundation pins.
- OpenAPI 3.0.3 passes full conformance validation with openapi-spec-validator 0.7.2; this does not execute service rules, security or integration behaviour.
- No application, MySQL integration, live UI, simulator, notification or performance checks exist yet. GitHub API access is currently denied by destination policy; Git read access does not prove API authorisation.
- One physical sensor only; paired accuracy, calibration, operating range and thresholds await experiments. Simulation is not physical evidence.
- Whole-interval reporting excludes partial boundaries; coverage explains the omitted time. Arbitrary interval durations may not form an exact detection window.
- Untrusted acquisition time cannot enter authoritative temporal reports/live detection; availability depends on validated clock evidence.
- Telegram submission can duplicate after provider-acceptance crash; outbox does not promise exactly-once external delivery.

- Source activation detaches unresolved prior-source alerts with quality unknown; new-source measurements cannot resolve them. They remain historical unresolved investigations, not measured recoveries.


## Current foundation checkpoint

Backend code now exists but is not the full application. Compilation and packaging pass; actual MySQL migration/restart/outage checks passed in CI run 41021679380. Schema-drift rejection/restoration also passed in CI run 41022064103. Local server startup is blocked by Unix socket policy. Windows commands are untested. Flyway's public verified-version list omits MySQL 8.4; do not claim vendor certification. Dashboard, accounts, telemetry, detector, reports, simulator, Telegram and physical validation remain unimplemented. See verification-001 and ADR 0002.
