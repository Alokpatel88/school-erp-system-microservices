package com.sms.common.tenant;

import com.sms.common.tenant.hibernate.SchemaBasedMultiTenantConnectionProvider;
import com.sms.common.tenant.hibernate.SchemaBasedTenantIdentifierResolver;
import org.hibernate.cfg.Environment;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.transaction.PlatformTransactionManager;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.Map;

/**
 * JPA + Hibernate configuration for SCHEMA-PER-TENANT multi-tenancy.
 *
 * Key Hibernate properties set:
 *  - hibernate.multiTenancy = SCHEMA  → Hibernate manages schema isolation
 *  - hibernate.tenant_identifier_resolver → reads from TenantContext
 *  - hibernate.multi_tenant_connection_provider → sets search_path per connection
 *  - hibernate.default_schema = public → fallback for non-tenant queries
 */
@Configuration
public class MultiTenantJpaConfig {

    @Value("${spring.jpa.hibernate.ddl-auto:update}")
    private String ddlAuto;

    @Value("${sms.entity.base-packages:com.sms}")
    private String entityBasePackages;

    @Bean
    @Primary
    public LocalContainerEntityManagerFactoryBean entityManagerFactory(
            DataSource dataSource,
            SchemaBasedMultiTenantConnectionProvider connectionProvider,
            SchemaBasedTenantIdentifierResolver tenantResolver) {

        LocalContainerEntityManagerFactoryBean em = new LocalContainerEntityManagerFactoryBean();
        em.setDataSource(dataSource);
        em.setPackagesToScan(entityBasePackages);

        HibernateJpaVendorAdapter vendorAdapter = new HibernateJpaVendorAdapter();
        vendorAdapter.setGenerateDdl(true);
        em.setJpaVendorAdapter(vendorAdapter);

        Map<String, Object> properties = new HashMap<>();
        properties.put(Environment.DIALECT, "org.hibernate.dialect.PostgreSQLDialect");
        properties.put(Environment.HBM2DDL_AUTO, ddlAuto);
        properties.put(Environment.FORMAT_SQL, false);
        properties.put(Environment.SHOW_SQL, false);
        properties.put(Environment.DEFAULT_SCHEMA, "public");

        // ─── Multi-tenancy strategy: SCHEMA ─────────────────────────────
        properties.put(Environment.MULTI_TENANT_CONNECTION_PROVIDER, connectionProvider);
        properties.put(Environment.MULTI_TENANT_IDENTIFIER_RESOLVER, tenantResolver);
        // Use DATABASE strategy for full schema isolation within the single DB
        properties.put("hibernate.multiTenancy", "SCHEMA");

        // ─── Performance settings ─────────────────────────────────────────
        properties.put(Environment.STATEMENT_BATCH_SIZE, 50);
        properties.put("hibernate.order_inserts", true);
        properties.put("hibernate.order_updates", true);
        properties.put("hibernate.jdbc.batch_versioned_data", true);

        em.setJpaPropertyMap(properties);
        return em;
    }

    @Bean
    @Primary
    public PlatformTransactionManager transactionManager(
            LocalContainerEntityManagerFactoryBean entityManagerFactory) {
        JpaTransactionManager tm = new JpaTransactionManager();
        tm.setEntityManagerFactory(entityManagerFactory.getObject());
        return tm;
    }
}
