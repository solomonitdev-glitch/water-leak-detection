-- Minimal foundation only. Feature schemas belong to their reviewed increments.
CREATE TABLE application_metadata (
    id BIGINT NOT NULL PRIMARY KEY,
    schema_generation INT NOT NULL,
    CONSTRAINT ck_schema_generation_positive CHECK (schema_generation > 0)
);
INSERT INTO application_metadata (id, schema_generation) VALUES (1, 1);
