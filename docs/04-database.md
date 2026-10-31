# Database design and implementation

Implemented on MySQL 8.4.13 with Flyway V1–V3; exact dependency and runtime evidence is in [verification](verification-software.md) and the [ledger](dependencies.md). Domain JDBC services supplement the foundation JPA validation mapping; migration SQL is the executed schema authority. Use InnoDB, explicit foreign keys/checks/uniques, UTC DATETIME(3), unsigned-free signed BIGINT identifiers and nonnegative bounded telemetry integers. API database IDs are decimal strings. No destructive automatic retention in V1.

| Table | Required data and constraints |
|---|---|
| users | BIGINT id; unique username; password_hash; ADMIN/OPERATOR/VIEWER; enabled; created_at |
| pipeline_sections | id; name; description; active_device_id FK; commit_event_sequence |
| devices | id; unique public_device_id; section FK; SIMULATOR/PHYSICAL; credential_hash; enabled; time_source_validated; active_boot_id; last_received_at |
| device_boots | unique(device_id,boot_id); retired flag; first receipt; live sequence/uptime watermark; time-validation evidence |
| sensors | id; device FK; INLET/OUTLET; model; unique(device_id,position) |
| calibrations | id; sensor FK; version unique per sensor; K>0 finite; effective_from; synthetic flag; actor; notes; immutable |
| detection_configs | id; section FK; version unique per section; effective_from; window/stabilisation/trigger/recovery/stale ms; absolute_lpm>0; relative_fraction in [0,1]; clearing_ratio in (0,1); min_valid_lpm>=0; synthetic flag; immutable |
| telemetry_samples | id; device/boot; sequence; interval_start/end_ms; inlet/outlet_start/end_count; device_time nullable; clock claim/uncertainty; delivery_mode; received_at; timing evidence; LIVE/HISTORICAL/UNCERTAIN; canonical payload; unique(device_id,boot_id,sequence) |
| measurement_results | unique sample FK; both calibration FKs; config FK; litres/lpm/signed_difference; quality flags; trusted measurement_start/end nullable; provisional flag; no nonfinite derived numbers |
| monitoring_states | section PK; device/boot; enum state; quality/connectivity; active_alert FK nullable; fresh_evidence_ms; pending/recovery evidence ms; last sample/time; smoothing window evidence; optimistic version |
| alerts | id; section/device/source/boot; SUSPECTED_LOSS or DEVICE_OFFLINE category; condition; opened/recovered timestamps; config FK; peak discrepancy; nullable acknowledged_by/time; quality_unknown flag |
| notification_jobs | id; alert FK; event_type; channel; PENDING/IN_PROGRESS/SENT/FAILED/SIMULATED; attempts; lease expiry; next_attempt_at; provider id; safe last_error; unique(alert_id,event_type,channel) |
| test_runs | id; section/device/source; scenario; seed; start/end; optional actual_collected_litres>=0; attributed notes |
| audit_logs | id; actor/type/action/target/time; redacted safe summary; no raw passwords or keys |

Keep database constraints and application bounds aligned. Unique calibration effective times per sensor and config effective times per section. Changes are append-only and effective no earlier than commit time; never backdate over accepted samples. Valid intervals crossing an effective boundary retain raw data but are excluded with CONFIG_BOUNDARY quality; do not split pulses without evidence. Calibration/config delete is forbidden while referenced. Sensor replacement/source activation forces fresh evidence. Uncertain-time diagnostics retain receipt-effective versions and provisional=true; they do not become trusted measurements.

## Transactions, indexes and restart

Lock section monitoring/source row then boot row; consistent lock order. Validate batch against stored identities and neighbouring samples, then write all new raw/results and forward live effects once. Unique identity closes concurrent retry races; transaction loser rereads and returns exact retry or conflict. Failure rolls back business effects and returns 503 for unavailable storage. Deadlock retries bounded and idempotent. Never acknowledge before commit.

Indexes: samples(device_id,boot_id,sequence) unique and (device_id,measurement/end via results); results trusted measurement_end + device/source filters; alerts(section_id,started_at,id); jobs(status,next_attempt_at,lease expiry); test_runs(section_id,started_at); audit(changed_at,id). Verify actual query plans later; no performance claim.

On restart restore active alerts/config references/watermarks; clear rolling fresh window and pending/recovery durations. State QUALITY_UNKNOWN until fresh stabilisation; do not advance time with downtime. Persist restart generation so recovered timers cannot resume accidentally. Event sequence persists across restarts. Offline status is separate from loss, and any offline alert lifecycle cannot close a loss alert. Backups include all FKs and version history; restore only into a guarded isolated database before counting recovery as verified.
