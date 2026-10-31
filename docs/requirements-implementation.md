# Requirements to implementation and evidence

Baseline: [software acceptance](verification-software.md), [requirements](02-requirements.md) and [test catalogue](08-test-plan.md). IMPLEMENTED means the feature exists; the evidence column states what was actually checked.

| Requirement | Implementation | Observed evidence / remaining limit |
| --- | --- | --- |
| FR-01 Identity and roles | Accounts, AuthController, BrowserIdentityFilter, SecurityConfiguration | BrowserIT session/CSRF/role/revocation; browser login/logout; no full security audit |
| FR-02 Registered paired source | Registry and device security chain | Device setup, two sensor records, source mismatch rejection, separate credentials |
| FR-03 Atomic paired ingestion | Telemetry, Contracts, RequestBoundary | Bounds, unknown fields, transactional invalid-batch rollback; neighbour code checks both sides |
| FR-04 Retry deduplication | Typed canonical payload and unique identity | Exact retry adds zero; changed delivery/payload conflicts |
| FR-05 Conversion | PulseMath and stored results | Independent 45/450 fixture, signed/weighted arithmetic, real device/API flow |
| FR-06 Version provenance | Immutable calibrations/configs and result FKs | Version creation/API schema and retained IDs; no physical factors inferred |
| FR-07 Detection | Monitor durable evidence/window/timers | Synthetic trigger/recovery integration; physical thresholds unvalidated |
| FR-08 Quality/connectivity | Time classification, gap/reset/offline logic | Missing-data/coverage and outage checks; not every timing/race combination exhaustive |
| FR-09 Live dashboard | LiveEvents, LiveConfiguration, SocketSessions, live.js | Authenticated STOMP and five-session delivery; snapshot/gap/reconnect logic implemented |
| FR-10 History/export | Reports, ReportWindow, CSV | Boundaries, missing coverage, weighted/signed totals, response contract and CSV escaping |
| FR-11 Acknowledgement | Monitor.acknowledge and role rules | Actor/time recorded without changing recovered condition |
| FR-12 Notifications | Outbox and TelegramGateway | Fake jobs; lease recovery/attempt cap; provider 429/transient/permanent tests. Actual delivery NOT YET DONE |
| FR-13 Simulation | Standard-library simulator | Seed/continuity tests and real authenticated browser fixture; extended matrix not exhaustive |
| FR-14 Experiments | TestRuns | Create/finish, duplicate-finish conflict, source attribution; no fabricated physical volume |
| FR-15 Admin/audit | Accounts, Registry, notification settings and audit logs | Mutations attributed, key once/hash storage, protected reads; no secrets in public DTOs |
| FR-16 Recovery | Flyway, monitoring state, boots, outbox | Unresolved alert survives restart with cleared evidence; expiry/budget retry tested |
| NFR-01 Time | UTC storage and EAT display | UTC contract/scalar handling and acquisition/receipt separation; Nairobi display code |
| NFR-02 Responsiveness | 1 Hz device flow and committed events | Five independent authenticated sessions in CI 41033256057: 437–2122 ms acquisition-to-all-render; not a general/hardware guarantee |
| NFR-03 Secret safety | Hashes, private process settings, safe errors | DTO/role tests, sanitised provider-policy checks, no default login; full penetration audit NOT DONE |
| NFR-04 Accessibility | Semantic labels/tables/focus, contrast and responsive CSS | Browser 1280/800/375 and keyboard-focus smoke; main text contrast exceeds 8:1, input boundary corrected above 3:1. Manual audit NOT DONE |
| NFR-05 Reproducibility | Wrapper/pins, runbook, Windows/Linux CI | Windows build/unit/simulator and Linux/MySQL pass; actual Windows/MySQL installation NOT DONE |
| NFR-06 Durability | Atomic transactions, persistent events/jobs and restore guide | Rollback/restart/lease and isolated restore pass; actual deployment backups NOT DONE |
| NFR-07 Bounds | Strict scalar/body/page/range/bucket limits | Unit and integration checks; streaming history avoids materialising all raw results |

The runbook and system guide map the public API to services, tables, worker and browser. The original OpenAPI remains the wire contract; generated request metadata is checked for drift. Not every line in the broader planned test catalogue has a dedicated executable test; residual scope is explicit.

Local handover supplement: [VS Code guide](vscode-localhost.md), launchers and shared tasks implement the Windows first-run path for NFR-05. CI now checks their PowerShell 5.1 syntax, Java preflight and process-variable preservation. The result for the new handover commit is tracked by its workflow; installation/runtime acceptance on the user's actual Windows/MySQL machine remains NOT YET DONE.
