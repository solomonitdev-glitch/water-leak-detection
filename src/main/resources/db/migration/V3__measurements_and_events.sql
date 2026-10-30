CREATE TABLE device_boots (
 device_id BIGINT NOT NULL, boot_id CHAR(36) NOT NULL, retired BOOLEAN NOT NULL DEFAULT FALSE,
 first_received_at DATETIME(3) NOT NULL, live_sequence BIGINT NULL, live_end_ms BIGINT NULL,
 PRIMARY KEY(device_id,boot_id), FOREIGN KEY(device_id) REFERENCES devices(id)
);
CREATE TABLE telemetry_samples (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, device_id BIGINT NOT NULL, boot_id CHAR(36) NOT NULL, sequence_number BIGINT NOT NULL,
 interval_start_ms BIGINT NOT NULL, interval_end_ms BIGINT NOT NULL,
 inlet_start_count BIGINT NOT NULL, inlet_end_count BIGINT NOT NULL, outlet_start_count BIGINT NOT NULL, outlet_end_count BIGINT NOT NULL,
 device_time DATETIME(3) NULL, uncertainty_ms BIGINT NULL, clock_synchronized BOOLEAN NOT NULL,
 received_at DATETIME(3) NOT NULL, classification VARCHAR(12) NOT NULL, delivery_mode VARCHAR(8) NOT NULL,
 acquisition_start DATETIME(3) NULL, acquisition_end DATETIME(3) NULL, canonical_payload JSON NOT NULL, raw_interval JSON NOT NULL,
 UNIQUE(device_id,boot_id,sequence_number), INDEX(device_id,acquisition_end), INDEX(device_id,received_at),
 FOREIGN KEY(device_id,boot_id) REFERENCES device_boots(device_id,boot_id),
 CHECK(sequence_number BETWEEN 0 AND 9007199254740991),
 CHECK(interval_start_ms>=0 AND interval_end_ms>interval_start_ms AND interval_end_ms-interval_start_ms<=60000),
 CHECK(inlet_start_count>=0 AND inlet_end_count>=inlet_start_count), CHECK(outlet_start_count>=0 AND outlet_end_count>=outlet_start_count)
);
CREATE TABLE measurement_results (
 sample_id BIGINT PRIMARY KEY, inlet_calibration_id BIGINT NULL, outlet_calibration_id BIGINT NULL, config_id BIGINT NULL,
 inlet_litres DOUBLE NULL, outlet_litres DOUBLE NULL, inlet_lpm DOUBLE NULL, outlet_lpm DOUBLE NULL,
 report_valid BOOLEAN NOT NULL, result_json JSON NOT NULL,
 FOREIGN KEY(sample_id) REFERENCES telemetry_samples(id), FOREIGN KEY(inlet_calibration_id) REFERENCES calibrations(id),
 FOREIGN KEY(outlet_calibration_id) REFERENCES calibrations(id), FOREIGN KEY(config_id) REFERENCES detection_configs(id)
);
CREATE TABLE alerts (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, section_id BIGINT NOT NULL, device_id BIGINT NOT NULL, source_type VARCHAR(12) NOT NULL,
 boot_id CHAR(36) NULL, category VARCHAR(20) NOT NULL, condition_state VARCHAR(12) NOT NULL, quality_unknown BOOLEAN NOT NULL DEFAULT FALSE,
 started_at DATETIME(3) NOT NULL, recovered_at DATETIME(3) NULL, config_id BIGINT NULL, peak_difference_lpm DOUBLE NULL,
 acknowledged_by BIGINT NULL, acknowledged_at DATETIME(3) NULL,
 FOREIGN KEY(section_id) REFERENCES pipeline_sections(id), FOREIGN KEY(device_id) REFERENCES devices(id),
 FOREIGN KEY(config_id) REFERENCES detection_configs(id), FOREIGN KEY(acknowledged_by) REFERENCES users(id), INDEX(section_id,started_at,id)
);
CREATE TABLE monitoring_states (
 section_id BIGINT PRIMARY KEY, device_id BIGINT NULL, active_alert_id BIGINT NULL, offline_alert_id BIGINT NULL, state_json JSON NOT NULL,
 FOREIGN KEY(section_id) REFERENCES pipeline_sections(id), FOREIGN KEY(device_id) REFERENCES devices(id),
 FOREIGN KEY(active_alert_id) REFERENCES alerts(id), FOREIGN KEY(offline_alert_id) REFERENCES alerts(id)
);
INSERT INTO monitoring_states(section_id,state_json) VALUES(1,'{}');
CREATE TABLE notification_settings (id BIGINT PRIMARY KEY, enabled BOOLEAN NOT NULL, mode VARCHAR(10) NOT NULL CHECK(mode IN ('FAKE','TELEGRAM')));
INSERT INTO notification_settings VALUES(1,TRUE,'FAKE');
CREATE TABLE notification_jobs (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, alert_id BIGINT NOT NULL, event_type VARCHAR(10) NOT NULL, channel VARCHAR(10) NOT NULL,
 status VARCHAR(15) NOT NULL, attempts INT NOT NULL DEFAULT 0, next_attempt_at DATETIME(3) NULL, lease_expiry DATETIME(3) NULL,
 provider_id VARCHAR(100) NULL, safe_last_error VARCHAR(200) NULL,
 UNIQUE(alert_id,event_type,channel), FOREIGN KEY(alert_id) REFERENCES alerts(id), INDEX(status,next_attempt_at,lease_expiry), CHECK(attempts BETWEEN 0 AND 5)
);
CREATE TABLE test_runs (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, section_id BIGINT NOT NULL, device_id BIGINT NOT NULL, source_type VARCHAR(12) NOT NULL,
 scenario VARCHAR(100) NOT NULL, seed BIGINT NOT NULL, started_at DATETIME(3) NOT NULL, ended_at DATETIME(3) NULL,
 actual_collected_litres DOUBLE NULL, notes VARCHAR(4000) NOT NULL, created_by BIGINT NOT NULL,
 FOREIGN KEY(section_id) REFERENCES pipeline_sections(id), FOREIGN KEY(device_id) REFERENCES devices(id),
 FOREIGN KEY(created_by) REFERENCES users(id), INDEX(section_id,started_at)
);
