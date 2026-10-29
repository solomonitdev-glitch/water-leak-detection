# Known limitations

- Documentation only; contracts are design decisions, not implemented or runtime-tested behaviour.
- Proxy connection failure blocks official dependency/support/artifact verification; exact pins remain BLOCKED in [ledger](dependencies.md).
- Full OpenAPI conformance validation requires a suitable validator; parsing/ref/schema checks alone do not establish it.
- No application, MySQL integration, live UI, simulator, notification or performance checks exist yet.
- One physical sensor only; paired accuracy, calibration, operating range and thresholds await experiments. Simulation is not physical evidence.
- Whole-interval reporting excludes partial boundaries; coverage explains the omitted time. Arbitrary interval durations may not form an exact detection window.
- Untrusted acquisition time cannot enter authoritative temporal reports/live detection; availability depends on validated clock evidence.
- Telegram submission can duplicate after provider-acceptance crash; outbox does not promise exactly-once external delivery.

- Source activation detaches unresolved prior-source alerts with quality unknown; new-source measurements cannot resolve them. They remain historical unresolved investigations, not measured recoveries.
