# Progress

## Student preparation — 2026-10-31

Original implementation d6f6d7a and eight Notion page exports were archived in Water Vibes before changes. The README now leads with installation, ownership, scope and evidence. Added an implementation-grounded [SDLC report](student-sdlc-report.md), [defence handbook](defence-handbook.md), accurate [contribution statement](contributions.md) and [preparation verification](defence-verification.md). Corrected obsolete current-status and one-sensor statements. Runtime code and dependency pins are unchanged. Historical entries below remain chronological evidence.

Local simulator and original contract/assets checks passed. Fresh local Maven verification is network-blocked; updated-revision runtime checks are tracked by PR #3. Actual laptop, physical calibration and live Telegram acceptance remain pending.

## Current software handover — 2026-10-30

The laboratory software is implemented and its automated acceptance run is green: [run 41033256057](https://github.com/solomonitdev-glitch/water-leak-detection/actions/runs/41033256057), code commit `39e9421`. Eleven Java unit tests, four real-MySQL integration tests, two simulator tests, browser/STOMP/five-session delivery, responsive navigation, keyboard smoke, asset/contract checks, isolated restore and database-outage probes passed; Windows wrapper/unit verification also passed. No tests were silently skipped in the selected suites.

| Stage | Status | Why it was necessary |
| --- | --- | --- |
| Requirements, design and contracts | DOCUMENTED | Define source, timing, permissions, calculations and exclusions before implementation |
| Foundation and migrations | IMPLEMENTED / VERIFIED | Reproducible startup, real MySQL and schema validation |
| Accounts and roles | IMPLEMENTED / VERIFIED | Attribute actions, protect sessions and revoke access |
| Device registry and versions | IMPLEMENTED / VERIFIED | Separate device keys, source identity and immutable provenance |
| Transactional paired ingestion | IMPLEMENTED / VERIFIED | Reject invalid/conflicting batches and make exact retries harmless |
| Calculations, coverage and reports | IMPLEMENTED / VERIFIED | Explain signed volumes and missing/boundary data without zero filling |
| Detection and alert lifecycle | IMPLEMENTED / VERIFIED CORE | Fresh continuous evidence, persistence/hysteresis, separate acknowledgement and restart-safe uncertainty |
| Durable notifications | IMPLEMENTED / VERIFIED FAKE + POLICY | Keep provider failure outside ingestion and retain bounded retry state |
| Dashboard and STOMP | IMPLEMENTED / VERIFIED | Show committed backend results, role controls, source/quality and reconnect watermarks |
| External simulator | IMPLEMENTED / VERIFIED GENERATOR + CORE API FLOW | Exercise paired input through the actual device endpoint without claiming physical accuracy |
| Reproducibility and handover | DOCUMENTED / VERIFIED CI | Windows build, Linux runtime, restore, operating guide and module map |
| Actual user-machine installation | NOT YET DONE | Requires the user's local Java/MySQL environment and private credentials |
| Actual Telegram delivery | NOT YET DONE | Requires private bot/destination configuration and a deliberate live test |
| Physical rig, firmware and calibration | NOT YET DONE | Exact board/wiring, second sensor and experiments still required |
| Public deployment / PR merge | NOT DONE | Neither was authorised by this implementation task |

[Runbook](runbook.md), [system connections](system-guide.md), [requirement evidence](requirements-implementation.md), [verification](verification-software.md) and [file map](file-map.md) are the handover. The Notion Progress section contains chronological steps and reasons. Existing documentation PR #2 is preserved; expanded draft PR #3 contains the implementation. The attached cloud executor later became unavailable; connector edits and independent CI continued without deleting/recreating it.

## Historical checkpoints

Task 000 documentation continued for review on **2026-10-29** on branch `work`, preserving prior commit `2b40f02`. No task 001 implementation begun.

| Item | Status | Evidence |
|---|---|---|
| Repository/source inventory | Complete | Clean restored working branch; no reset, reapplication of old changes or application generation |
| Topic documentation and HTTP contract | Draft complete | Topic files 01–10 (05 is OpenAPI YAML); exact source/time/atomicity/report/detection semantics |
| UI states and FR/NFR traceability | Draft complete | UI specification and planned acceptance mappings |
| Browser dependencies | **Verified documentation pins** | Chart.js 4.6.1 and STOMP 7.5.0; official package integrity/signatures, licenses and local-distribution instructions |
| Backend/JDK release and BOM observations | **Partially verified** | Temurin 17.0.21+9; Boot 4.1.2 and exact managed pins; Maven/Wrapper candidate metadata; ledger records checksum scope |
| Foundation support/compatibility and MySQL patch | **BLOCKED by destination policy** | Required official documentation requests return CONNECT 403; no unsupported exact MySQL patch or support approval invented |
| Full OpenAPI conformance | **PASS** | openapi-spec-validator 0.7.2 validates complete 3.0.3 document, exit 0 |
| Native OpenAPI examples | **PASS** | 5 example validations and 5 negative fixtures with openapi-schema-validator 0.6.3 |
| Additional local documentation checks | **PASS** | Strict YAML, local references/links, file-map/FR/NFR coverage, role/CSRF/path checks, arithmetic and whitespace; verification record |
| Network diagnosis | Corrected | Supported approved execution reaches Git/Maven/npm/PyPI; default-sandbox proxy error was EPERM, not a runtime proxy outage |
| Environment network draft | Saved, not applied/published | Nine narrow domain additions for official documentation and GitHub API; no proxy, CA, credentials or saved startup instructions changed |
| Remote review delivery | **Branch pushed; PR creation BLOCKED** | Task 000 commits are on origin/work; `gh pr create --base main --head work --draft` failed: `Post "https://api.github.com/graphql": Forbidden`. No PR was created or merged |
| Task 001 specification | Prepared; prerequisites still BLOCKED | Future foundation specification only, not implementation |
| Application/hardware/performance/live-provider evidence | Not performed | No executable application or accuracy claims |

Task 000 is not fully acceptance-complete: dependency support/compatibility and exact MySQL patch verification remain outstanding. The former full OpenAPI tooling blocker is resolved. Review/save and publish the narrow domain additions in environment settings to activate policy, then retry affected evidence and API operations; saving the draft alone is not activation. The assistant has not published the environment. Do not begin Task 001 without its explicit request and prerequisite gate. See [verification](verification-000.md), [dependencies](dependencies.md), [limitations](known-limitations.md) and [file map](file-map.md).


## Software takeover — 2026-10-30

The user asked this assistant to continue implementation. Recovered the exact `work` checkpoint at `79e5d64`; existing draft PR #2 is the documentation review target (the earlier no-PR report above is historical). Original Codex environment/editor and unapplied domain draft were left unchanged.

| Step | Status | What and why |
| --- | --- | --- |
| Repository recovery | COMPLETE | Retrieved all 22 files at the existing checkpoint to preserve contracts |
| Official dependency review | COMPLETE for release/Java baseline; Flyway/MySQL runtime gate remains | Verified official Boot/Java/Maven/Connector evidence without guessing compatibility |
| Task 001 implementation | IN PROGRESS | Minimal build, migration, schema validation and closed-by-default routes make a testable foundation |
| Build and test compilation | COMPLETE | Temurin 17.0.21+9, Maven 3.9.16; executable JAR produced |
| Real MySQL verification | PASS | CI run 41022064103 at commit 852a402 passed 2 integration tests (0 failures/errors/skips) and outage check, including schema-drift rejection and recovery |
| Documentation and file responsibilities | UPDATED | Quickstart, evidence, ADR, map and traceability keep generated code understandable |
| Later application features | NOT YET DONE | Identity/roles, devices/configuration, ingestion, calculation/coverage, detection, reports, WebSocket/dashboard, Telegram outbox, simulator |
| Release readiness | NOT YET DONE | Full contract/security/system/restore tests, deployment and handover |
| Hardware validation | NOT YET DONE | Second flow sensor, final rig dimensions, calibration and comparison trials still required |

See [foundation evidence](verification-001.md) and [run instructions](foundation-quickstart.md). No PR merged; product is not complete.

## Stage 2 — Identity and registry

Implementation added: explicit first-admin bootstrap; BCrypt passwords; session fixation protection, session CSRF and live account revocation; ADMIN/OPERATOR/VIEWER server rules; hashed one-time device credentials; immutable calibration/detection configuration; source activation and audit. Why: secure identities and immutable configuration must exist before accepting device measurements. Request schemas are generated from the unchanged OpenAPI contract and checked strictly. New JDBC services isolate row locks and SQL from controllers/browser. CI acceptance is pending; compilation is checked separately. User instruction now authorises continued software stages under ADR 0003.

## Stage 3 — Measurements, detection and history

Implemented paired ingestion in one row-locked transaction, typed canonical retry equality, sequence/counter-neighbour checks, trusted acquisition classification, immutable result provenance, duration-weighted pulse calculations and coverage-aware reporting. Durable monitoring resets evidence on discontinuity/restart, preserves unresolved alerts and commits notification jobs with alert transitions. Authenticated STOMP topics publish after commit. Fake/Telegram outbox uses bounded retries and leases without holding DB transactions during HTTP. Test runs retain source attribution. Four local pure arithmetic/coverage/CSV tests pass; integrated MySQL acceptance is pending. The prior stage-2 failure was an outdated anonymous-Actuator status assertion; BrowserIT itself passed.

## Stage 4 — Dashboard and integrated review

Implemented a same-origin vanilla-module dashboard: login, overview, live charts and accessible table, alerts/acknowledgement, coverage reports/CSV, test runs and role-specific administration. Local Chart.js/STOMP packages match npm integrity hashes; their licenses and file checksums are retained. Browser uses backend calculations, explicit source/quality labels and subscribe-before-snapshot event merging. Live Telegram remains disabled without server credentials. Integration review found and corrected direct field access on a proxied JDBC repository; calls now use a method so Spring forwards to the initialized target. End-to-end acceptance is pending another CI run.

## Final accepted code checkpoint

Code commit `39e9421ecd936143c3f2efc14042a6f12525fc42` passed full run 41033256057. Five distinct authenticated HTTP sessions received five 1 Hz acquisitions with acquisition-to-all-render delays of 437, 368, 2122, 1412 and 508 ms. This is software-only CI evidence within the 5-second target, not hardware or general-load certification. The browser also verifies that disabling a viewer closes live access and clears the dashboard to sign-in. Diagnostic values excluded by backend quality are not plotted as validated live flow. Runnable JAR, guides and evidence are retained in the run artifact for seven days; source remains in GitHub. Subsequent handover documentation does not change the accepted application code.

## VS Code localhost handover — 2026-10-30

The software code at `5dcb81a` passed full CI run 41034524759, including source-change chart clearing. The user requested completion and local VS Code instructions. Added a Windows-first installation/demo guide, two private-prompt launchers, shared tasks/extension recommendation and Windows PowerShell 5.1 parser/JDK preflight checks. Why: a passing CI build is not an understandable installation procedure on the user's laptop. Local launch deliberately binds loopback, uses the existing database/JAR/API, stores no credential file and keeps external delivery disabled.

The latest intended hardware configuration is ESP32 plus two YF-S201 half-inch sensors (ADR 0004); older one-sensor inventory entries above remain historical. Firmware, safe wiring, rig dimensions, calibration and experiments are NOT YET DONE. Real Telegram destination testing and user-machine installation are NOT YET DONE. New handover checks are pending CI at this commit; do not infer they passed from older runs. No merge or public deployment performed. See [VS Code guide](vscode-localhost.md).
