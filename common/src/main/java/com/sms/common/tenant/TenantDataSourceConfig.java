package com.sms.common.tenant;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.transaction.PlatformTransactionManager;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Multi-tenant DataSource configuration (Schema-per-Tenant approach).
 *
 * Strategy:
 *   - One physical HikariCP connection pool to a SINGLE PostgreSQL database
 *   - TenantRoutingDataSource wraps it; per request, we SET search_path = 'school_xxx'
 *   - Hibernate uses AbstractRoutingDataSource: it calls determineCurrentLookupKey()
 *     which returns TenantContext.getCurrentTenant() (set by TenantFilter)
 *
 * NOTE: This config is imported by each service via @Import or component scan.
 * Each service has its own database (sms_studentDB, sms_feeDB, etc.) but applies
 * schema isolation within that database.
 */
@Configuration
public class TenantDataSourceConfig {

    private static final Logger log = LoggerFactory.getLogger(TenantDataSourceConfig.class);

    @Value("${spring.datasource.url}")
    private String datasourceUrl;

    @Value("${spring.datasource.username}")
    private String datasourceUsername;

    @Value("${spring.datasource.password}")
    private String datasourcePassword;

    @Value("${spring.datasource.hikari.maximum-pool-size:15}")
    private int maxPoolSize;

    @Value("${spring.datasource.hikari.minimum-idle:3}")
    private int minIdle;

    /**
     * Physical HikariCP DataSource — the real connection pool.
     * connectionInitSql sets search_path dynamically per connection using
     * our TenantConnectionProvider approach.
     */
    @Bean(name = "masterDataSource")
    public HikariDataSource masterDataSource() {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(datasourceUrl);
        config.setUsername(datasourceUsername);
        config.setPassword(datasourcePassword);
        config.setDriverClassName("org.postgresql.Driver");
        config.setMaximumPoolSize(maxPoolSize);
        config.setMinimumIdle(minIdle);
        config.setConnectionTimeout(20000);
        config.setIdleTimeout(300000);
        config.setMaxLifetime(1200000);
        config.setPoolName("SMS-HikariPool");
        config.setAutoCommit(false);
        // Each connection starts at public schema; search_path will be set per-transaction
        config.setConnectionInitSql("SET search_path TO public");
        return new HikariDataSource(config);
    }

    /**
     * TenantRoutingDataSource — the DataSource Spring/Hibernate sees.
     * It wraps the physical pool and returns the correct "key" (schema)
     * based on TenantContext for each request.
     *
     * We register the master DataSource as BOTH the default AND the
     * single target, because we use schema-level routing (not separate
     * connection pools per tenant). The actual schema switching is done
     * via Hibernate's schema configuration and PostgreSQL search_path.
     */
    @Bean
    @Primary
    public DataSource dataSource(HikariDataSource masterDataSource) {
        TenantRoutingDataSource routingDs = new TenantRoutingDataSource();

        // Register one target: the master pool
        Map<Object, Object> targetDataSources = new HashMap<>();
        // Wildcard key "default" is the fallback for all schema keys
        targetDataSources.put(TenantContext.DEFAULT_SCHEMA, masterDataSource);
        routingDs.setTargetDataSources(targetDataSources);
        routingDs.setDefaultTargetDataSource(masterDataSource);
        routingDs.setLenientFallback(true);  // fall back to default if key not found

        routingDs.afterPropertiesSet();
        log.info("TenantRoutingDataSource configured with master pool");
        return routingDs;
    }

    @Bean
    public JdbcTemplate jdbcTemplate(HikariDataSource masterDataSource) {
        return new JdbcTemplate(masterDataSource);
    }
}
