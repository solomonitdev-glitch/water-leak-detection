# Current limitations and remaining acceptance

The laboratory software is implemented and has passing automated acceptance evidence in [verification](verification-software.md). This does not make the physical prototype or a deployed installation complete.

| Item | Status and consequence |
| --- | --- |
| Hardware | Intended setup is ESP32 and two YF-S201 half-inch sensors. Safe wiring, exact board/rig dimensions and calibration remain unverified; the earlier one-sensor inventory is historical (ADR 0004). |
| Physical conclusions | No measured sensor accuracy, validated physical thresholds, confirmed-leak diagnosis, exact location or utility-scale claim. |
| Firmware | The authenticated paired-counter contract is implemented; board-specific firmware and physical tests remain unimplemented/unverified. |
| Telegram | Fake jobs/provider-policy tests pass. Actual delivery needs private bot/chat configuration and explicit live mode; accepted does not mean read and crashes can duplicate external delivery. |
| User deployment | CI is not installation on the user's machine. Local MySQL setup and private credentials are described in the runbook and VS Code guide. |
| Windows | Wrapper/unit/simulator checks pass. A complete Windows/MySQL runtime trial is not claimed. |
| Flyway/MySQL support | Actual 8.4.13 integration passes. Redgate's public verified list omits 8.4; no vendor-certification/commercial-support claim. |
| Fragmented reporting | Whole intervals only; many independent gaps may require a smaller query. No boundary interpolation or invented whole-period totals. |
| Source switching | Detached unresolved old-source alerts remain investigations; new-source recovery cannot close them. |
| Low/zero flow | Zero pulses do not distinguish no flow from sensor failure. Minimum-range/configuration quality gates remain visible. |
| Verification depth | Automated responsive/keyboard/browser tests pass; no manual full accessibility audit, exhaustive race/stress proof or production penetration test. |
| Cloud editor | Original editor/domain-draft issue was not repaired. The attached executor later became unavailable; GitHub/Notion and CI supplied independent continuity. |
| Review and academic work | PRs remain unmerged; report chapters, physical results and final academic acceptance are separate. |

Pressure/moisture sensors, Gmail, paid SMS requirements, ML and automatic controls remain excluded. See [progress](progress.md) for dated reasons and actual evidence.
