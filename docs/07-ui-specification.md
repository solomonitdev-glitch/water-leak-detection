# UI specification

Vanilla HTML/CSS/JS ES modules; [verified browser pins](dependencies.md): Chart.js 4.6.1 and @stomp/stompjs 7.5.0. Use the local Chart UMD bundle before app-owned ES modules (raw Chart ESM needs bare dependency resolution), and vendor the complete STOMP esm6 tree with native WebSocket. Keep package licenses and verified asset hashes; no runtime CDN or Node build is required. Browser displays server calculations, quality and event state; it never runs a second detector. [Permission matrix](02-requirements.md) and [API](05-api.yaml) govern all actions; hiding controls is not authorisation.

## Layout and common states

Navy #0B1220 background, #111C2E panels, #E6EDF7 primary text, #A7B4C8 secondary, #22D3EE accent. Verify actual contrast later. System fonts, 16 px base, 8 px spacing, tabular numbers, visible focus. About 240 px sidebar/64 px header/max 1440 px content; collapse nav below 900 px, stack cards below 600 px. Charts have text summaries and keyboard-accessible equivalent tables. No colour-only status.

Every screen: initial loading skeleton with aria-busy; successful content; empty explanation with “—” rather than invented zero; stale values labelled with last acquisition and receipt times; invalid measurements excluded with reason; network/server error banner and retry preserving inputs; session expiry clears sensitive content and returns to login; forbidden action explains permission without retry loop. Narrow screens preserve labels/units, charts resize and tables scroll in their container. UTC data is displayed Africa/Nairobi with explicit zone. SIMULATOR/PHYSICAL badge and synthetic calibration label remain visible in live/history/export/test-run views.

| Screen | Content and interactions | Specific states |
|---|---|---|
| Login | Labelled username/password, CSRF-backed submit, pending disables duplicate submit | Generic wrong-credentials message; disabled account safe error; preserve username only; no public signup |
| Overview | Six metrics: inlet/outlet flow, inlet/outlet period volume, signed unaccounted volume, signed flow difference; source, last acquisition/receipt, coverage, active event, recent alerts | No data shows —; uncertain acquisition label; offline/quality distinct from loss; period always on volume cards |
| Live monitoring | Paired flow/discrepancy charts, quality and recent samples; pause rendering, resume refetch | Pause does not stop collection; connecting/reconnecting indicator, event gap refetch, bounded buffer |
| Alerts | Filters/pagination, detail evidence/config/source, separate condition/ACK/notification status; ADMIN/OPERATOR acknowledge | Disable pending ACK; already acknowledged shows original actor/time; VIEWER read-only; no manual measured-recovery button |
| History/reports | From/to, source/device, bucket controls; valid coverage/gaps, observed vs whole-period totals; CSV export | Reject reversed/oversized ranges inline; boundary exclusions explained; zero coverage unknown; historical data visibly historical |
| Test runs | List/detail, scenario/seed/source, start/finish/notes for ADMIN/OPERATOR | Disallow end before start or duplicate finish; actual physical volume optional; simulator never labelled hardware evidence |
| Administration | ADMIN-only accounts/devices/rotation, immutable calibration/config append, source activation, Telegram settings/jobs, audit | Validate version conflicts; show key once and never on later reads; deliberate source change warning; fake notification status never says Telegram delivered |

Interactions follow fetch snapshot plus ordered live merge from [architecture](03-architecture.md). Reconnect backoff capped at 30 s; clear/reset on login expiry. Forms retain safe input after server validation errors. Notification failure shows alert remains durable; acknowledgement success does not imply recovery. Destructive administrative choices need clear scope and deliberate submission. Keyboard smoke review at 1280, 800 and 375 px is planned, not performed.

