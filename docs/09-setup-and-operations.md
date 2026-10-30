# Setup and operations

## Current executable software

Use the [runbook](runbook.md) for first-admin bootstrap, MySQL setup, simulator/device configuration, demonstration, private Telegram settings, tests and backup/restore. [System guide](system-guide.md) explains connections; [verification](verification-software.md) distinguishes CI acceptance from user-machine/hardware checks. The scheduler uses separate capacity so provider waits do not hold the freshness/session schedules.

## Historical onboarding and planned operating detail

The following records the earlier documentation-stage state and its operating decisions; references to absent application files describe that earlier point, not today's checkout.

## Current repository

Documentation only. No pom.xml, wrapper, migrations, application, simulator or runnable dashboard exists. Git/Python 3 support document inspection; PyYAML/jsonschema were available for task 000 checks. Use existing /workspace/water-leak-detection checkout in this isolated environment; do not create a worktree unless explicitly requested. Read AGENTS.md and accepted ADRs. Do not treat future commands as tested startup steps.

On 2026-10-29, the default command sandbox reported proxy connection failure, but the same read-only Git command succeeded with supported approved execution outside that sandbox. Keep inherited proxy/CA/TLS verification and use that approval mechanism when required; never bypass a denied approval. Maven/npm/PyPI reads also work. Separate official documentation and GitHub API requests returned destination-policy CONNECT 403; required domain additions are saved in the environment draft, not applied/published. See [dependencies](dependencies.md) for partial verified evidence and remaining support/compatibility gates. No proxy repair or duplicate credentials are justified by the original sandbox error.

## Future foundation prerequisites (not installed/verified by task 000)

After dependency verification and explicit task 001 request, pin compatible Java 17 runtime, Maven Wrapper and MySQL 8.4 patch; use Flyway and ddl-auto=validate. Document both Windows PowerShell (mvnw.cmd) and Unix (./mvnw) with exact versions, dedicated development/test databases and tested run/health commands. No Maven command can run yet. Optional Docker/Testcontainers must not become a hidden mandatory prerequisite.

| Configuration name | Purpose / treatment |
|---|---|
| DB_URL, DB_USERNAME, DB_PASSWORD | Backend database; secure settings for password; separate dev/test identities |
| TELEGRAM_BOT_TOKEN, TELEGRAM_CHAT_ID | Only required for deliberate live Telegram; secure token, never frontend |
| NOTIFICATIONS_ENABLED | false by default; fake adapter records SIMULATED, not external send |
| BOOTSTRAP_ADMIN_USERNAME, BOOTSTRAP_ADMIN_PASSWORD | Proposed explicit one-time admin bootstrap; no automatic default account; remove after use |
| DEVICE_SECRET | Future simulator process only; registry hash, never committed |

These are application configuration names, not credentials added to cloud settings by this documentation task. Never ask for secret values in chat or commit .env. Runtime bootstrap and profile details must be tested when implemented.

## Durable notification operations

notification_jobs outbox commits with live alert transitions. Worker claims using transaction/lease, bounded connection/read timeouts, exponential backoff (initial 1 s, cap 60 s, jitter), honours Telegram retry-after even above cap. Maximum 5 attempts then FAILED; ADMIN explicit retry resets attempt budget with audit and same job identity. Retry only transient transport/429/5xx failures; safe permanent errors fail visibly. Process expired leases after crash; do not hold database transaction during HTTP call. Mark fake calls SIMULATED. A crash after provider acceptance before local commit can duplicate external delivery; include stable alert reference and do not promise exactly-once delivery.

## Health, backup and troubleshooting plan

Minimal liveness; readiness requires DB connection and schema validation, never exposes configuration. Structured logs requestId/device/sample/alert identifiers, no payload credentials. Do not log Authorization, login body or tokens embedded in Telegram URL paths.

Future backup procedure: use mysqldump with a secure option-file path/interactive credential mechanism (never password on command line), --single-transaction --routines --triggers for the chosen development database; retain encrypted backup outside repository. Restore with mysql into a newly created dedicated restore database using a least-privilege restore account. Guard target name/host against development/production databases before any destructive step. Verify counts, foreign keys, configuration references and representative history; record timestamp/checksum and restore evidence. This procedure is a plan, not a completed backup test.

Troubleshoot in order: service logs → exact runtime/pins → schema/readiness → authentication/CSRF → source/time quality → outbox status. Never fix unavailable DB by disabling Flyway/validation, missing data by zero-fill, or proxy/TLS issues by bypassing verification. Bound list/history/export sizes as in detection/API docs; no retention deletion until reviewed policy exists.


## Implemented foundation instructions

Use [foundation quickstart](foundation-quickstart.md) for the current executable slice and [verification record](verification-001.md) for test limits. Earlier full-product procedures are planned specifications, not completed features.
