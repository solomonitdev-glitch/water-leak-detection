# Smart Water Distribution Leak Detection System Using IoT

**Project owner:** Solomon Wahinya  
**Programme:** Diploma in Information Technology, Kabarak University

A laboratory-scale, IoT-compatible water-loss monitoring prototype. The software compares paired inlet/outlet pulse intervals, calculates traceable flow and signed volume differences, records sustained suspected-loss events, and presents live and historical results. The backend is Java 17 / Spring Boot with MySQL persistence; the browser dashboard is served by the same application. A Python simulator supports repeatable software demonstrations.

## Repository layout

- `src/` — Spring Boot application, database migrations, dashboard and automated tests.
- `simulator/` — deterministic synthetic telemetry simulator and unit tests.
- `scripts/` — Windows PowerShell launchers and contract checks.
- `docs/` — requirements, architecture, API, database, setup, runbook, verification and defence material.
- `pom.xml`, `mvnw`, `mvnw.cmd` — Maven build and wrappers.

## Run locally on Windows

1. Install JDK 17 and MySQL 8.4.
2. Follow [Windows setup and localhost guide](docs/vscode-localhost.md) for the database, private credentials, first-run setup and simulator registration.
3. Open the project root (the folder containing `pom.xml`) in VS Code.
4. In PowerShell, start the application:

```powershell
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\scripts\start-local.ps1 -FirstRun
```

Use `-FirstRun` only for initial setup. The launcher prompts privately for secrets; do not commit credentials. Open **http://127.0.0.1:8080/** after the application reports that it has started.

5. In a second terminal, start the simulator using the registered simulator device and its private key:

```powershell
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\scripts\start-simulator.ps1 -DeviceId lab-simulator
```

The dashboard labels synthetic readings as simulation. Do not present simulator output as physical sensor evidence.

## Start with these documents

- [Project definition](docs/01-project-definition.md)
- [Requirements](docs/02-requirements.md)
- [Architecture](docs/03-architecture.md)
- [Database design](docs/04-database.md)
- [OpenAPI contract](docs/05-api.yaml)
- [Detection logic](docs/06-detection-logic.md)
- [Windows setup](docs/vscode-localhost.md)
- [Runbook](docs/runbook.md)
- [Software verification](docs/verification-software.md)
- [Known limitations](docs/known-limitations.md)
- [Defence handbook](docs/defence-handbook.md)

## Scope and evidence

The current software baseline includes authenticated device ingestion, source separation, persistent telemetry and results, detection/alerts, a live dashboard, historical reports and a simulator. See [software verification](docs/verification-software.md) for the exact automated evidence and [known limitations](docs/known-limitations.md) for outstanding work.

The intended physical setup is an ESP32 with two YF-S201 flow sensors. Board-specific firmware, safe signal conditioning, physical sensor calibration and controlled hydraulic trials remain unverified. Flow imbalance indicates suspected water loss; it does not prove a leak or locate it precisely. Pressure sensing, machine learning, automatic valve/pump control and municipal deployment are outside this prototype's scope.

**Academic report alignment:** the separately supplied Word report contains some earlier implementation details (including an ESP32 firmware file and API descriptions) that do not match this repository revision. It must be reconciled against the current code and actual experiments before being represented as a final, code-matched report. Do not claim pending hardware tests as completed.

## Security

Never commit `.env`, database passwords, device keys, Telegram tokens or private configuration. Use `.env.example` only as a template. Review the Git history before publishing any future secrets; deleting a secret from the latest tree does not remove it from history.
