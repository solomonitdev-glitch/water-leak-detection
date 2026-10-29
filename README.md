# Water Leak Detection

Software-first IoT water-loss monitoring prototype using Spring Boot, MySQL, an ESP32-compatible simulator, and a live web dashboard.

## Current status

Documentation and planning only. No application, verified dependency baseline, running dashboard, or hardware accuracy claim yet.

The software models two flow channels. Only one physical sensor is currently available; inlet/outlet physical comparison still requires a second suitable sensor. Use explicitly labelled simulated data until then.

## Start here

1. [AI working rules](AGENTS.md)
2. [Baseline clarifications](docs/decisions/0001-baseline-clarifications.md)
3. [Full software blueprint](docs/software-blueprint.md)
4. [First Codex task](docs/tasks/000-documentation-baseline.md)
5. [Progress](docs/progress.md)
6. [File map](docs/file-map.md)

## Scope

One laboratory section; paired flow measurements and derived volume; ADMIN/OPERATOR/VIEWER; authenticated REST ingestion; backend-authoritative calculations; MySQL history; live WebSocket dashboard; Telegram alerts.

No pressure sensing, Gmail, mandatory paid SMS, machine learning, exact leak location or automatic pump/valve control.

## Development process

Iterative and incremental SDLC. Implement one bounded task, verify its acceptance criteria, document results and preserve a Git checkpoint. Begin with task 000; do not generate the entire product in one pass.
