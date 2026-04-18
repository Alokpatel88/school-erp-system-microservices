package com.sms.school.config;

import com.sms.common.tenant.*;
import com.sms.common.tenant.hibernate.*;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration
@Import({
    TenantDataSourceConfig.class,
    MultiTenantJpaConfig.class
})
@ComponentScan(basePackages = {
    "com.sms.school",
    "com.sms.common.tenant"
})
public class TenantConfig {}
