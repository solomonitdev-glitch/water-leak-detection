# Water Leak Detection

Software-first IoT water-loss monitoring prototype using Spring Boot, MySQL, an ESP32-compatible simulator, and a live web dashboard.

## Current status

The software now includes session roles, device administration, strict paired ingestion, calculations, durable detection/alerts, history/reports, notification jobs, an external simulator and a same-origin dashboard. Automated Linux/MySQL, Windows build, browser/live, responsive, restore and outage acceptance checks pass. See [acceptance evidence](docs/verification-software.md), [runbook](docs/runbook.md) and [how it connects](docs/system-guide.md). No hardware accuracy, live Telegram delivery or deployed user installation is claimed.

The intended physical setup is ESP32 plus two YF-S201 half-inch sensors. Wiring, firmware, rig dimensions and calibration remain unverified physical work. Use explicitly labelled simulated data until physical acceptance. See [ADR 0004](docs/decisions/0004-local-vscode-handover.md).

## Run locally in VS Code

Follow the [Windows VS Code / localhost guide](docs/vscode-localhost.md) for installation, cloning the implementation branch, MySQL creation, first login and simulated flow. Shared VS Code tasks and private-prompt PowerShell launchers are included. Keep the implementation branch selected while PR #3 remains unmerged. The [manual runbook](docs/runbook.md) supports other platforms/custom configuration.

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

The [original blueprint](docs/software-blueprint.md) is historical; topic documents and accepted ADRs govern. Documentation PR #2 remains unmerged. The explicit takeover request authorizes foundation implementation under [ADR 0002](docs/decisions/0002-software-takeover.md) and the full-scope [ADR 0003](docs/decisions/0003-end-to-end-implementation.md). Earlier dependency-policy blockers remain historical; current verification and runtime limits are recorded separately.

## Scope

One laboratory section; paired flow measurements and derived volume; ADMIN/OPERATOR/VIEWER; authenticated REST ingestion; backend-authoritative calculations; MySQL history; live WebSocket dashboard; Telegram alerts.

No pressure sensing, Gmail, mandatory paid SMS, machine learning, exact leak location or automatic pump/valve control.

## Development process

Iterative and incremental SDLC. Implement one bounded task, verify its acceptance criteria, document results and preserve a Git checkpoint. Complete task 000 verification gates before requesting task 001; do not generate the entire product in one pass.

