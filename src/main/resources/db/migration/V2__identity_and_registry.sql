CREATE TABLE users (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 username VARCHAR(100) COLLATE utf8mb4_bin NOT NULL UNIQUE,
 password_hash VARCHAR(100) NOT NULL,
 role VARCHAR(12) NOT NULL CHECK (role IN ('ADMIN','OPERATOR','VIEWER')),
 enabled BOOLEAN NOT NULL DEFAULT TRUE,
 created_at DATETIME(3) NOT NULL
);
CREATE TABLE pipeline_sections (
 id BIGINT PRIMARY KEY, name VARCHAR(100) NOT NULL, description VARCHAR(1000) NOT NULL,
 active_device_id BIGINT NULL, commit_event_sequence BIGINT NOT NULL DEFAULT 0
);
INSERT INTO pipeline_sections(id,name,description) VALUES(1,'Laboratory circuit','Paired flow monitoring; suspected water loss only');
CREATE TABLE devices (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, public_device_id VARCHAR(64) COLLATE utf8mb4_bin NOT NULL UNIQUE,
 section_id BIGINT NOT NULL, source_type VARCHAR(12) NOT NULL CHECK(source_type IN ('SIMULATOR','PHYSICAL')),
 credential_hash CHAR(64) NOT NULL UNIQUE, enabled BOOLEAN NOT NULL DEFAULT TRUE,
 time_source_validated BOOLEAN NOT NULL, active_boot_id CHAR(36) NULL, last_received_at DATETIME(3) NULL,
 FOREIGN KEY(section_id) REFERENCES pipeline_sections(id)
);
ALTER TABLE pipeline_sections ADD FOREIGN KEY(active_device_id) REFERENCES devices(id);
CREATE TABLE sensors (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, device_id BIGINT NOT NULL, position VARCHAR(6) NOT NULL CHECK(position IN ('INLET','OUTLET')),
 model VARCHAR(100) NOT NULL, UNIQUE(device_id,position), FOREIGN KEY(device_id) REFERENCES devices(id)
);
CREATE TABLE calibrations (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, sensor_id BIGINT NOT NULL, version BIGINT NOT NULL,
 pulses_per_litre DOUBLE NOT NULL CHECK(pulses_per_litre > 0), effective_from DATETIME(3) NOT NULL,
 synthetic BOOLEAN NOT NULL, created_by BIGINT NOT NULL, notes VARCHAR(4000) NOT NULL,
 UNIQUE(sensor_id,version), UNIQUE(sensor_id,effective_from),
 FOREIGN KEY(sensor_id) REFERENCES sensors(id), FOREIGN KEY(created_by) REFERENCES users(id)
);
CREATE TABLE detection_configs (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, section_id BIGINT NOT NULL, version BIGINT NOT NULL,
 effective_from DATETIME(3) NOT NULL, synthetic BOOLEAN NOT NULL, created_by BIGINT NOT NULL,
 absolute_lpm DOUBLE NOT NULL CHECK(absolute_lpm>0), relative_fraction DOUBLE NOT NULL CHECK(relative_fraction BETWEEN 0 AND 1),
 window_ms BIGINT NOT NULL, stabilisation_ms BIGINT NOT NULL, trigger_ms BIGINT NOT NULL,
 recovery_ms BIGINT NOT NULL, stale_ms BIGINT NOT NULL,
 clearing_ratio DOUBLE NOT NULL CHECK(clearing_ratio>0 AND clearing_ratio<1), min_valid_lpm DOUBLE NOT NULL CHECK(min_valid_lpm>=0),
 UNIQUE(section_id,version), UNIQUE(section_id,effective_from),
 FOREIGN KEY(section_id) REFERENCES pipeline_sections(id), FOREIGN KEY(created_by) REFERENCES users(id)
);
CREATE TABLE audit_logs (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, actor_id BIGINT NULL, action VARCHAR(80) NOT NULL,
 target_type VARCHAR(80) NOT NULL, target_id VARCHAR(100) NOT NULL, changed_at DATETIME(3) NOT NULL,
 safe_summary VARCHAR(1000) NOT NULL, FOREIGN KEY(actor_id) REFERENCES users(id), INDEX(changed_at,id)
);
