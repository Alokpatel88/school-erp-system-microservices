package com.sms.common.tenant.hibernate;

import com.sms.common.tenant.TenantContext;
import org.hibernate.engine.jdbc.connections.spi.MultiTenantConnectionProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Provides JDBC connections to Hibernate with the correct PostgreSQL search_path
 * set to the current tenant's schema.
 *
 * This is the core of the schema-per-tenant strategy:
 * - getConnection(tenantIdentifier) → sets search_path before returning
 * - releaseConnection() → resets search_path to "public" to prevent tenant leaks
 */
@Component
public class SchemaBasedMultiTenantConnectionProvider implements MultiTenantConnectionProvider<String> {

    private static final Logger log = LoggerFactory.getLogger(SchemaBasedMultiTenantConnectionProvider.class);
    private static final long serialVersionUID = 1L;

    private final DataSource dataSource;

    public SchemaBasedMultiTenantConnectionProvider(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Connection getAnyConnection() throws SQLException {
        return dataSource.getConnection();
    }

    @Override
    public void releaseAnyConnection(Connection connection) throws SQLException {
        connection.close();
    }

    @Override
    public Connection getConnection(String tenantIdentifier) throws SQLException {
        String schema = (tenantIdentifier != null && !tenantIdentifier.isBlank())
                ? tenantIdentifier : TenantContext.DEFAULT_SCHEMA;

        if (!TenantContext.isValidSchemaName(schema)) {
            log.warn("Invalid tenant identifier '{}', falling back to public", tenantIdentifier);
            schema = TenantContext.DEFAULT_SCHEMA;
        }

        Connection conn = dataSource.getConnection();
        try {
            // Set search_path: tenant schema first, then public (for shared objects)
            String searchPath = "\"" + schema + "\", public";
            conn.createStatement().execute("SET search_path TO " + searchPath);
            log.trace("Connection acquired with search_path: {}", searchPath);
        } catch (SQLException e) {
            log.error("Failed to set search_path to '{}': {}", schema, e.getMessage());
            // Return connection anyway — it will use the default search_path
        }
        return conn;
    }

    @Override
    public void releaseConnection(String tenantIdentifier, Connection connection) throws SQLException {
        try {
            // Reset to public schema before returning to pool — prevents tenant bleed
            connection.createStatement().execute("SET search_path TO public");
        } catch (SQLException e) {
            log.warn("Failed to reset search_path on connection release: {}", e.getMessage());
        } finally {
            connection.close();
        }
    }

    @Override
    public boolean supportsAggressiveRelease() {
        return false;
    }

    @Override
    public boolean isUnwrappableAs(Class<?> unwrapType) {
        return DataSource.class.equals(unwrapType);
    }

    @Override
    public <T> T unwrap(Class<T> unwrapType) {
        if (isUnwrappableAs(unwrapType)) {
            return unwrapType.cast(dataSource);
        }
        throw new IllegalArgumentException("Cannot unwrap to type: " + unwrapType.getName());
    }
}
