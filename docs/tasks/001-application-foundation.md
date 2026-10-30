# Task 001 — Application foundation (not started)

Status: IN PROGRESS following explicit user software takeover on 2026-10-30. See ADR 0002 and verification-001. Build, migration/restart/health/outage and schema-drift checks pass in real-MySQL CI run 41022064103. Windows execution and backup/restore verification remain incomplete.

## Prerequisites

Explicit user request for this task; review task 000 contracts/ADRs; resolve every foundation dependency row in [ledger](../dependencies.md) with exact official release/support/Java-17 evidence. Confirm working repository/network access, available Java toolchain, MySQL 8.4 runtime/patch, OS resources, safe development/test database credentials and isolated destructive-test guard. Browser asset verification can remain future work only if explicitly gated before its implementation; no guessed pins in a build. Address OpenAPI validation limitation before relying on generated contract tooling.

## Bounded outcome and files

A minimal Spring Boot root application using verified Java 17-compatible pins starts with MySQL and Flyway, validates schema and provides minimal liveness/database readiness. No telemetry, detector, simulator, security feature slice, UI, Telegram adapter or hardware firmware.

Proposed files only when requested: pom.xml (BOM/build/test pins); mvnw/mvnw.cmd/.mvn (verified wrapper); src/main/java/ke/solomon/waterleak/WaterLeakApplication.java (bootstrap); profile configuration (environment references, ddl-auto=validate); one minimal reviewed foundation migration (no speculative business schema); focused startup/MySQL migration test; .env.example (names only); .gitignore (local secrets/build outputs); setup/dependency/progress/file-map evidence updates. Decide and document restricted health exposure; do not expose default unsecured application endpoints or Actuator environment/config.

## Acceptance and verification

Verify exact Java/wrapper versions and resolved dependency tree; frozen verified pins. From an empty dedicated test database run Flyway then Hibernate validation; restart without destructive schema mutation; DB outage causes readiness failure while liveness stays minimal; no secret/default account in Git/logs. Run meaningful foundation tests against actual MySQL 8.4, capture counts/exit status. Document tested Windows PowerShell and Unix install/run/health commands and required environment variables. Optional containers only if supported, never replace MySQL compatibility with H2. Restore test uses separate guarded target.

Update traceability OPS-01, NFR-03/05/06, file map/progress and limitations. Report actual startup/check results and remaining blockers. Do not continue to task 002, ingestion or dashboard; no merge without request.

