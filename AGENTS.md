# Instructions for coding agents

## Read before work

Read README.md, docs/decisions/0001-baseline-clarifications.md, docs/software-blueprint.md, docs/progress.md and the requested task. Future approved ADRs override older blueprint details explicitly.

## Current task boundary

The user explicitly requested completion of all software stages and progress documentation on 2026-10-30. ADR 0003 supersedes the earlier stop-after-one-task boundary. Foundation MySQL CI passed. Proceed through verified increments, preserving the original scope and existing PRs. Never mark planned or blocked checks complete.

## Fixed scope

Java 17; Spring Boot with a verified supported compatible version; Maven Wrapper; MySQL 8.4 LTS; Flyway; vanilla HTML/CSS/JS ES modules; Chart.js; authenticated STOMP/WebSocket; Telegram outbox. Session/CSRF browser security, separate device credentials. One section, paired flow sensors and simulator first.

No React/Vue, JWT, MQTT, microservices, pressure sensors, Gmail, ML, exact leak diagnosis or automatic controls without an explicit scope change.

## Engineering rules

- Plan the requested slice and explain intended file responsibilities before editing.
- Preserve unrelated work. No generated empty architecture forests.
- Never invent installed dependencies, release availability, passing tests or physical calibration.
- Verify dependencies from official sources; record exact versions, compatibility, date and evidence. Unavailable verification is BLOCKED, never silently approved.
- Source type must distinguish SIMULATOR from physical hardware.
- Preserve raw pulses, calibration/config versions, signed differences, valid coverage and gaps.
- Backend owns calculations/detection. Browser does not invent measurements or decisions.
- Same identity/payload retry is idempotent; conflicting retry is rejected.
- Acknowledgement is not recovery; missing data does not prove normal operation.
- Exclude secrets from files/logs. Live Telegram disabled by default.
- For implementation tasks, run relevant checks and report actual results. Current docs-only task needs consistency/link/contract review, not fabricated application tests.
- Update progress, file map and requirements traceability with each slice.
- Record delivered behaviour, file responsibilities, verification and limitations for each increment; continue through the authorised software scope. Do not merge PRs without request.

