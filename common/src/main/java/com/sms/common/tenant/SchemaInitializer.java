package com.sms.common.tenant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Creates and initializes PostgreSQL schemas for new tenants (schools).
 *
 * When a new school is onboarded, this component:
 * 1. Creates the schema if it doesn't exist: CREATE SCHEMA IF NOT EXISTS school_xxx
 * 2. Grants necessary permissions to the application DB user
 * 3. Sets the search_path so Hibernate can run DDL (ddl-auto: update)
 *
 * Hibernate's ddl-auto: update will then CREATE TABLE inside the new schema
 * on the next request that uses that tenant's connection.
 */
@Component
public class SchemaInitializer {

    private static final Logger log = LoggerFactory.getLogger(SchemaInitializer.class);
    private final JdbcTemplate jdbcTemplate;

    public SchemaInitializer(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Create a schema for the given school code if it doesn't already exist.
     * Safe to call multiple times (idempotent).
     *
     * @param schoolCode e.g. "LFPS-DELHI"
     * @return schema name created/verified, e.g. "school_lfps_delhi"
     */
    public String createSchemaIfAbsent(String schoolCode) {
        String schemaName = TenantContext.toSchemaName(schoolCode);

        if (!TenantContext.isValidSchemaName(schemaName)) {
            throw new IllegalArgumentException("Invalid schema name derived from school code: " + schoolCode);
        }

        try {
            // CREATE SCHEMA is idempotent with IF NOT EXISTS
            jdbcTemplate.execute("CREATE SCHEMA IF NOT EXISTS \"" + schemaName + "\"");
            log.info("Schema verified/created: {}", schemaName);

            // Ensure the current DB user has usage + create rights on this schema
            String currentUser = jdbcTemplate.queryForObject("SELECT current_user", String.class);
            if (currentUser != null) {
                jdbcTemplate.execute(
                    "GRANT USAGE, CREATE ON SCHEMA \"" + schemaName + "\" TO \"" + currentUser + "\""
                );
                jdbcTemplate.execute(
                    "ALTER DEFAULT PRIVILEGES IN SCHEMA \"" + schemaName +
                    "\" GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO \"" + currentUser + "\""
                );
            }

            return schemaName;
        } catch (Exception e) {
            log.error("Failed to create schema for school code '{}': {}", schoolCode, e.getMessage(), e);
            throw new RuntimeException("Schema creation failed for school: " + schoolCode, e);
        }
    }

    /** Check if a schema already exists */
    public boolean schemaExists(String schemaName) {
        Integer count = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM information_schema.schemata WHERE schema_name = ?",
            Integer.class, schemaName
        );
        return count != null && count > 0;
    }

    /** List all tenant schemas (schema names starting with "school_") */
    public java.util.List<String> listTenantSchemas() {
        return jdbcTemplate.queryForList(
            "SELECT schema_name FROM information_schema.schemata WHERE schema_name LIKE 'school\\_%' ESCAPE '\\'",
            String.class
        );
    }
}
