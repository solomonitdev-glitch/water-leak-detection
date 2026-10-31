# Smart Water Distribution Leak Detection System Using IoT

**Student / project owner: Solomon Wahinya — Diploma in Information Technology, Kabarak University.**

A laboratory application that compares paired inlet/outlet flow, estimates signed unaccounted volume, records sustained suspected water loss, and displays live and historical results. Spring Boot serves the dashboard/API; MySQL retains measurements and alerts. A Python simulator supports repeatable software demonstrations.

## Download and run

Runnable source: **implementation/software-foundation**. The default main branch remains the original documentation baseline while the implementation pull request is under review.

```powershell
git clone --branch implementation/software-foundation --single-branch https://github.com/solomonitdev-glitch/water-leak-detection.git
cd water-leak-detection
code .
```

For a ZIP: select that branch on GitHub → Code → Download ZIP → right-click ZIP → Extract All → open the extracted folder containing pom.xml in VS Code.

Follow the [Windows installation and localhost guide](docs/vscode-localhost.md) in order. It covers prerequisites, the dedicated MySQL account/database, first login, simulator registration, synthetic calibration and troubleshooting.

After database setup, first start from the VS Code PowerShell terminal:

```powershell
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\scripts\start-local.ps1 -FirstRun
```

Wait for Started WaterLeakApplication, then open **http://127.0.0.1:8080/**. The launcher privately prompts for database and first dashboard passwords. There is no default dashboard password. Subsequent starts omit -FirstRun. No separate frontend server is required.

## Study and presentation

| Need | Guide |
| --- | --- |
| Academic report and development process | [SDLC report](docs/student-sdlc-report.md) |
| Demonstration, source walkthrough and questions | [Defence handbook](docs/defence-handbook.md) |
| Install, unzip, open VS Code and launch | [Windows setup](docs/vscode-localhost.md) |
| Operate, back up and restore | [Runbook](docs/runbook.md) |
| Modules and data flow | [System guide](docs/system-guide.md), [file map](docs/file-map.md) |
| Requirements, design and database | [Requirements](docs/02-requirements.md), [architecture](docs/03-architecture.md), [database](docs/04-database.md) |
| Actual API and detector | [OpenAPI](docs/05-api.yaml), [detection](docs/06-detection-logic.md) |
| Evidence and remaining work | [Traceability](docs/requirements-implementation.md), [preparation checks](docs/defence-verification.md), [limitations](docs/known-limitations.md) |
| Project credit and assistance | [Contributions](docs/contributions.md) |

## Verification and limits

The archived software revision d6f6d7a passed [GitHub run 25](https://github.com/solomonitdev-glitch/water-leak-detection/actions/runs/41067356819): Linux/MySQL, Windows build/launcher, simulator, browser/live, contract/assets, restore and outage checks. Later revisions require their own checks.

Implemented software includes roles, device keys, paired ingestion, signed calculations, durable detection/alerts, live charts, history/CSV, experiments and notification jobs. The intended physical setup is ESP32 plus two YF-S201 half-inch sensors. Firmware, safe wiring, calibration and physical trials remain unverified. Actual laptop installation and live Telegram delivery require separate acceptance. Simulation remains visibly labelled.

Scope: one laboratory section; no pressure sensing, ML, exact leak location or automatic control. Flow imbalance indicates suspected water loss, not conclusive leakage.

The original source and eight Notion page exports were preserved in **Water Vibes** before preparation. Historical decisions and development records remain available; third-party licences remain with browser assets.
