# ADR 0004: Local VS Code handover

Status: accepted implementation decision, 2026-10-30.

The user requested completion and instructions to open/run the software locally in VS Code. Preserve the tested Java/MySQL/vanilla-browser architecture. Do not add another frontend server or database substitute.

Provide a Windows-first guide, shared VS Code tasks and two small PowerShell launchers. The server launcher uses the existing Maven Wrapper/JAR, binds loopback, prompts privately for credentials, explicitly opts into first-account creation, disables external notifications, and restores inherited variables. It does not provision or delete a database, save secrets, modify migrations or change global PowerShell policy. The simulator launcher uses the existing authenticated Python API sender. The manual runbook remains the cross-platform/custom-configuration route.

The latest intended hardware configuration is ESP32 with two YF-S201 half-inch flow sensors. This supersedes ADR 0001's historical one-sensor inventory for planning. It does not prove purchase, assembly, safe wiring, firmware operation, calibration, rig dimensions or experimental accuracy. Board-specific firmware and physical acceptance remain incomplete; do not represent simulator success as physical completion.

The implementation branch and review remain intact. User-machine acceptance and actual Telegram delivery require actions in the user's private environment; public deployment and PR merge are not implied by a local handover request.
