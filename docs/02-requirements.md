# Requirements and permissions

Acceptance scenarios and evidence status are mapped in [test plan](08-test-plan.md). [API](05-api.yaml) defines wire fields; [detection](06-detection-logic.md) defines numeric and temporal semantics.

| ID | Requirement | Observable acceptance |
|---|---|---|
| FR-01 | Browser identity and roles | Session login/logout; disabled users denied; server enforces matrix and CSRF |
| FR-02 | Registered source and two sensors | Only enabled device key for its registered section/source accepted |
| FR-03 | Paired ingestion | Reject malformed, unbounded, overlapping or inconsistent intervals atomically |
| FR-04 | Retry deduplication | Identical identity/payload has no new effects; changed payload returns 409 |
| FR-05 | Pulse conversion | K=450, 45 pulses/1000 ms yields 0.1 L and 6 L/min |
| FR-06 | Versioned calibration/config | Result retains exact immutable versions; no silent recalculation |
| FR-07 | Sustained discrepancy | Trigger and clear only after complete valid elapsed evidence |
| FR-08 | Quality/connectivity | Gaps, uncertain time, low flow and offline never imply zero or recovery |
| FR-09 | Live dashboard | Only committed fresh acquisitions published; reconnect deduplicates/refetches |
| FR-10 | History/export | Half-open ranges, source isolation, explicit coverage and excluded boundaries |
| FR-11 | Acknowledge | ADMIN/OPERATOR actor/time recorded; detection condition unchanged |
| FR-12 | Telegram jobs | Atomic outbox, bounded retries and visible failure; fake sending by default |
| FR-13 | Deterministic simulation | Seeded scenarios call authenticated ingestion, never write database directly |
| FR-14 | Experimental evidence | SIMULATOR/PHYSICAL labels retained; actual collected volume optional and attributed |
| FR-15 | Administration/audit | Version append, key rotation and account changes attributed without secrets |
| FR-16 | Restart recovery | Committed events survive; downtime does not advance trigger/recovery |

## Server permission matrix

All browser reads below require an enabled session. Scope V1 has one section; validate section membership on reads and subscriptions nevertheless. Device credentials cannot call browser routes.

| Operation | ADMIN | OPERATOR | VIEWER |
|---|---|---|---|
| Overview/live/history/alerts/export/test-run reads | Yes | Yes | Yes |
| Acknowledge alert, create/finish/note test run | Yes | Yes | No |
| Accounts/devices/key rotation | Yes | No | No |
| Calibration/detection/source activation | Yes | No | No |
| Notification configuration/retry, audit | Yes | No | No |

Anonymous access: login page, GET CSRF and POST login only (login still CSRF protected). Logout and every other browser mutation require session plus CSRF. No public registration. Explicit first-admin bootstrap only; no committed password. Authentication failure is 401, role/CSRF failure 403, inaccessible resource 404 after authorised scope filtering.

## Nonfunctional acceptance

| ID | Requirement | Verification target |
|---|---|---|
| NFR-01 | UTC storage, Africa/Nairobi display | DST-independent UTC round trips; labelled display zone |
| NFR-02 | Responsiveness target | Measure fresh-data acquisition-to-render latency; initial target 1–5 s, 1 Hz, 1–5 sessions; no guarantee yet |
| NFR-03 | Secret safety | No passwords/keys/tokens in logs, Git, browser DTOs or audit; hash passwords/keys |
| NFR-04 | Accessibility | Keyboard, focus, labels, contrast, text status and responsive layout |
| NFR-05 | Reproducibility | Verified pins, wrapper and Windows PowerShell/Unix setup; dedicated MySQL tests |
| NFR-06 | Durability | Transaction rollback, restart and isolated backup/restore evidence |
| NFR-07 | Bounded work | 60 samples/128 KiB; bounded pagination, range/point caps and timeouts |

Targets remain unmeasured. Timing defaults are synthetic-only until experiments validate them.

