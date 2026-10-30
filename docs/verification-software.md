# Software acceptance record

Updated 2026-10-30. Implementation is under review; do not equate this record with physical calibration or a deployed installation.

| Check | Current evidence |
| --- | --- |
| Java foundation | Earlier CI 41022064103: migration/restart/health/schema-drift/outage passed |
| Core integrated backend | CI 41025836798: four pure tests and three real-MySQL tests passed, plus outage step |
| Expanded transactions/contracts | CI 41026558937 and 41027173267: integration passed; atomic rollback, source mismatch and unknown-field checks added |
| Simulator | Two deterministic generator tests pass locally and in CI |
| Browser assets/contract drift | Package integrity verified; local asset SHA256s and generated request metadata checks pass |
| Isolated backup/restore | Passed in CI 41026558937 and 41027173267; table counts and result/sample references checked |
| Windows wrapper and Java tests | Passed in CI 41027173267 under observed available Temurin 17.0.20+8 |
| Real browser/complete STOMP | IN PROGRESS: browser login renders, live connection check identified a repeated disconnect; direct handshake and session checks added, no passing claim yet |
| Provider failure policy | Seven local unit tests pass, including safe Telegram permanent/transient/429/transport handling; no real message sent |
| 1 Hz, five-browser latency | Test added; NOT YET MEASURED |
| Visual/keyboard/mobile review | Screenshots/checks requested in CI; NOT YET ACCEPTED |
| Full simulator scenario matrix | Generator and core loss/recovery/retry exercised; extended outage/restart/backlog cases still being expanded |
| Windows + MySQL installation | NOT YET DONE; compilation is not database-runtime evidence |
| Physical rig/calibration | NOT YET DONE: second sensor, board confirmation, assembly and measured thresholds remain |
| Actual Telegram delivery | NOT YET DONE: requires privately configured destination and explicit live mode |
| Public deployment/user installation | NOT YET DONE; reproducible runbook supplied, no live deployment claimed |

Expected missing-schema errors in the negative foundation test are deliberate. Earlier failed runs are retained in GitHub history: the obsolete HTTP status assertion and proxied JDBC field access were corrected. Browser CSP test code was corrected without disabling CSP. Final acceptance must cite the exact successful code commit and run, with any remaining limits.
