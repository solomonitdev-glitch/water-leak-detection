# Software acceptance record

Updated 2026-10-30. Scope: laboratory software and synthetic input. No physical accuracy or live deployment claim.

## Accepted baseline

[CI run 41033256057](https://github.com/solomonitdev-glitch/water-leak-detection/actions/runs/41033256057) passed at code commit `39e9421ecd936143c3f2efc14042a6f12525fc42`. Earlier full run 41029688668 also passed. The final code includes quality-gated plotting, explicit resource scope, blank-private-setting rejection and revoked-session cleanup. Subsequent handover documentation does not change the accepted application code; current PR checks remain independently observable.

| Check | Observed result |
| --- | --- |
| Java unit suites | 11 passed, 0 failures/errors/skips: arithmetic/coverage/CSV, request bounds/origin, Telegram provider policy |
| Real MySQL 8.4.13 suites | 4 passed, 0 failures/errors/skips: foundation restart/schema rejection; HTTP/session/CSRF/roles/device/ingestion/detection/recovery/report flow; durable episode and expired-job recovery |
| Python simulator | 2 deterministic generator tests pass; browser test uses real authenticated counter submission |
| Browser flow | Chromium login, authenticated STOMP CONNECT, five live sessions, navigation, disabled-user live revocation, logout and screenshots pass |
| Responsive/keyboard | 1280, 800 and 375 px overflow checks and keyboard-focus smoke pass |
| Software latency example | Run 41033256057: five 1 Hz acquisitions reached five distinct authenticated HTTP sessions in 437, 368, 2122, 1412, 508 ms; this CI fixture is not a hardware/general performance guarantee |
| Backup/restore | Separate guarded restore database; counts for domain/migration tables and measurement/sample references match |
| Database outage | Packaged app readiness becomes 503 while liveness remains 200 |
| Windows | PowerShell Maven Wrapper, Java unit and simulator checks pass under Temurin 17.0.20+8 |
| Linux runtime | Temurin 17.0.21+9, Boot 4.1.2, Maven 3.9.16 and MySQL 8.4.13 acceptance |
| Contract/assets/docs | Generated schema metadata equals OpenAPI; local vendor SHA256s and Markdown targets resolve |

Evidence XML, screenshots, restore checksum and CI application log are attached to each run. Artifacts expire after seven days; tests/source remain in Git. No manual visual/screen-reader audit is claimed.

## Interpreting the tests

Assertions cover normal and sustained discrepancy, recovery distinct from acknowledgement, exact retry/conflict, whole-batch rollback, registry/source authority, unknown fields, scalar/body bounds, real migration restart, missing-schema rejection, expired leases/attempt budget and persistence of unresolved alerts with fresh timers after restart. Shorter synthetic timing is used in integration fixtures to test state transitions without making a hardware timing claim.

The simulator supplies normal/loss/recovery/transient/offline/gap/retry/reboot/backlog modes. Generator and core device/API flow are verified; this is not a claim that every extended scenario combination or every adversarial race has been exhaustively tested. Full OpenAPI document validation passed in task 000; request metadata drift is checked in current CI. A manual requirement review remains part of PR review.

Expected missing-column errors belong to the negative schema test. Failed development runs identified an obsolete status assertion, proxy-field access, mismatched masked CSRF, a browser-context test setup issue and tablet overflow; each was corrected and rerun. CSP, CSRF, Flyway and TLS validation were retained.

## Still incomplete

- Actual Windows/MySQL installation and user's local demonstration.
- Actual Telegram destination delivery with private credentials; tests use fake transport/provider outcomes.
- Physical board confirmation, second sensor, rig/firmware/wiring, measured factors/tolerances and experiments.
- Public/production deployment, full security/accessibility audit and exhaustive stress/chaos testing.
- PR review/merge and academic-report alignment.

These are explicit boundaries, not completed work. See [requirement mapping](requirements-implementation.md), [runbook](runbook.md) and [hardware integration](10-hardware-integration.md).
