# ADR 0003 — Complete the software in verified increments

Accepted 2026-10-30, following the user's explicit instruction to continue through software completion and document every step in Notion. This supersedes the earlier stop-after-one-task instruction. Preserve draft PRs; do not merge without a separate request.

The MySQL foundation gate passed in CI. Continue identity and administration, paired ingestion, measurement/reporting, durable detection/outbox, live dashboard, simulator, integrated acceptance and handover. Each checkpoint records implementation and actual evidence. Physical calibration, missing hardware, live Telegram delivery without credentials and deployment to a user machine cannot be fabricated.

Keep the OpenAPI contract authoritative. Spring Security manages session/CSRF and WebSocket security. JDBC repositories supplement the existing JPA mapping for explicit row-lock order and append-only provenance; Flyway remains the schema authority. SQL stays behind services, not in browser code. Use generated contract metadata for strict request-field/scalar validation, with separate domain checks and tests for transactional/time invariants. Browser dependencies remain local, verified assets.

CI supplies real MySQL because this session rejects Unix sockets. Tests must fail rather than silently skip. No environment policy changes, paid service, account creation, public deployment or PR merge is implied.
