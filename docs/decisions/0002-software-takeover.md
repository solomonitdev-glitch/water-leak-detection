# ADR 0002 — Continue implementation outside the unavailable editor

Date: 2026-10-30. Status: accepted implementation direction; real-MySQL foundation checks passed in CI run 41022064103. Windows/restore verification remains incomplete.

The user asked this assistant to take over and finish the software. This authorizes implementation in the existing fixed stack. It does not authorize merging existing PRs, claiming hardware validation, replacing the database or bypassing environment policy.

Recover from `work` at `79e5d64be009ecd02841a7fb06ef875633f37cde`. Preserve documentation PR #2 and implement foundation in a separate branch targeting `work`. Build one tested increment at a time. Do not advance past foundation until its MySQL acceptance checks pass.

Official dependency documentation is accessible through this session's supported research tools. Use the verified versions and evidence in the updated dependency ledger. The Maven build resolves and compiles under Temurin 17.0.21+9.

Redgate's current MySQL page lists 5.7, 8.0 and 9.4 as verified versions, not 8.4. Connector/J explicitly supports MySQL 8.0 and later. Therefore do not claim Flyway vendor certification for 8.4. Keep MySQL 8.4.13 and require actual migration/restart tests before accepting the integration; if those fail, investigate rather than silently changing versions. This is a documented test gate, not a claim of commercial support.

This runtime permits loopback TCP but rejects Unix socket creation. MySQL initializes, then aborts creating its Unix socket with `Operation not permitted`. No policy bypass is attempted. A GitHub Actions MySQL service supplied independent verification: run 41022064103 passed two integration tests and the outage check. This does not repair or alter the original Codex editor.

Future increments remain: identity/roles; device registry and versioned calibration; transactional paired-counter ingestion; calculation and coverage; durable detection/alerts; dashboard/WebSocket; Telegram outbox; simulator scenarios; system/security/restore checks; deployment and handover. Physical calibration and two-sensor rig validation remain separate and incomplete.
