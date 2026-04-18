package com.sms.common.tenant;

import org.hibernate.EmptyInterceptor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Hibernate interceptor alternative: A Spring AOP approach to ensure
 * search_path is set before any SQL execution.
 *
 * This companion to TenantRoutingDataSource uses a Hibernate
 * CurrentTenantIdentifierResolver + MultiTenancyStrategy approach.
 * We set the search_path at the connection level via JDBC.
 */
@Component
public class TenantSchemaInterceptor {

    private static final Logger log = LoggerFactory.getLogger(TenantSchemaInterceptor.class);
    private final DataSource dataSource;

    public TenantSchemaInterceptor(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /**
     * Sets PostgreSQL search_path on the current connection.
     * Called programmatically at transaction start by TenantTransactionListener.
     */
    public void setSearchPath(String schemaName) {
        if (schemaName == null || schemaName.isBlank()) return;
        if (!TenantContext.isValidSchemaName(schemaName)) {
            log.warn("Invalid schema name, using public: {}", schemaName);
            schemaName = TenantContext.DEFAULT_SCHEMA;
        }

        Connection conn = DataSourceUtils.getConnection(dataSource);
        try {
            // Set search_path to tenant schema first, then public (for shared sequences/types)
            String sql = "SET search_path TO \"" + schemaName + "\", public";
            conn.createStatement().execute(sql);
            log.trace("search_path set: {}", sql);
        } catch (SQLException e) {
            log.error("Failed to set search_path to '{}': {}", schemaName, e.getMessage());
        } finally {
            DataSourceUtils.releaseConnection(conn, dataSource);
        }
    }
}
