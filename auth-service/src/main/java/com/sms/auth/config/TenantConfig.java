package com.sms.auth.config;

import com.sms.common.tenant.TenantFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Auth service uses the PUBLIC schema only — users table is global.
 * We still install TenantFilter so X-School-Code is available in the thread,
 * but we do NOT install multi-tenant JPA (auth DB stays schema-flat).
 */
@Configuration
public class TenantConfig {

    /**
     * Register TenantFilter explicitly for auth-service.
     * This ensures X-School-Code is always available via TenantContext
     * even though auth-service doesn't use schema routing.
     */
    @Bean
    public TenantFilter tenantFilter() {
        return new TenantFilter();
    }
}
