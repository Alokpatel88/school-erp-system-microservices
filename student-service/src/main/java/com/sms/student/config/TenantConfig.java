package com.sms.student.config;

import com.sms.common.tenant.*;
import com.sms.common.tenant.hibernate.*;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/**
 * Activates multi-tenancy for student-service.
 * Imports TenantDataSourceConfig and MultiTenantJpaConfig from common module.
 * TenantFilter (a @Component in common) is auto-scanned here.
 */
@Configuration
@Import({
    TenantDataSourceConfig.class,
    MultiTenantJpaConfig.class
})
@ComponentScan(basePackages = {
    "com.sms.student",
    "com.sms.common.tenant"
})
public class TenantConfig {
    // Multi-tenancy is fully wired by imported configs and component scan.
    // Individual service JPA entity scanning is set via sms.entity.base-packages in application.yml
}
