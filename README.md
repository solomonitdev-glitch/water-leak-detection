# Water Leak Detection

Software-first IoT water-loss monitoring prototype using Spring Boot, MySQL, an ESP32-compatible simulator, and a live web dashboard.

## Current status

Documentation and planning only. No application, fully approved foundation dependency baseline, running dashboard, or hardware accuracy claim yet.

The software models two flow channels. Only one physical sensor is currently available; inlet/outlet physical comparison still requires a second suitable sensor. Use explicitly labelled simulated data until then.

## Start here

1. [AI working rules](AGENTS.md) and [baseline ADR](docs/decisions/0001-baseline-clarifications.md)
2. [Project definition and authority](docs/01-project-definition.md)
3. [Requirements and permissions](docs/02-requirements.md)
4. [Architecture and telemetry rules](docs/03-architecture.md)
5. [Database design](docs/04-database.md) and [OpenAPI contract](docs/05-api.yaml)
6. [Calculations, reporting and detection](docs/06-detection-logic.md)
7. [UI states](docs/07-ui-specification.md) and [test traceability](docs/08-test-plan.md)
8. [Setup/operations](docs/09-setup-and-operations.md) and [hardware boundary](docs/10-hardware-integration.md)
9. [Dependency verification (partial)](docs/dependencies.md), [limitations](docs/known-limitations.md), [progress](docs/progress.md) and [file map](docs/file-map.md)

The [original blueprint](docs/software-blueprint.md) is historical; topic documents and accepted ADRs govern. Task 000 documentation is prepared for review and the OpenAPI contract passes full conformance validation. Browser pins and backend release/BOM evidence are verified; foundation support/compatibility approval remains BLOCKED by documentation-host policy denials. See the ledger for exact evidence and limits. [Task 001](docs/tasks/001-application-foundation.md) is a future bounded specification, not started or authorised by task 000.

## Scope

One laboratory section; paired flow measurements and derived volume; ADMIN/OPERATOR/VIEWER; authenticated REST ingestion; backend-authoritative calculations; MySQL history; live WebSocket dashboard; Telegram alerts.

No pressure sensing, Gmail, mandatory paid SMS, machine learning, exact leak location or automatic pump/valve control.

## Development process

Iterative and incremental SDLC. Implement one bounded task, verify its acceptance criteria, document results and preserve a Git checkpoint. Complete task 000 verification gates before requesting task 001; do not generate the entire product in one pass.
