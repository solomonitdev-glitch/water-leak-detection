package ke.solomon.waterleak.config;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Gives Hibernate an explicit minimal mapping to validate against Flyway's schema. */
@Entity
@Table(name = "application_metadata")
public class ApplicationMetadata {
    @Id private Long id;
    @Column(name = "schema_generation", nullable = false) private int schemaGeneration;
    protected ApplicationMetadata() { }
}
