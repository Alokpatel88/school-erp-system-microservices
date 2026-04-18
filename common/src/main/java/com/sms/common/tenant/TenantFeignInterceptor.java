package com.sms.common.tenant;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.stereotype.Component;

/**
 * Feign interceptor that forwards the X-School-Code header on all
 * inter-service calls (e.g., fee-service → student-service).
 *
 * Without this, when fee-service calls student-service via Feign,
 * the X-School-Code header is lost and the downstream service
 * falls back to the public schema, causing data isolation breaks.
 *
 * Loaded conditionally only when OpenFeign is on the classpath.
 */
@Component
@ConditionalOnClass(name = "org.springframework.cloud.openfeign.FeignClient")
public class TenantFeignInterceptor implements RequestInterceptor {

    private static final Logger log = LoggerFactory.getLogger(TenantFeignInterceptor.class);
    private static final String SCHOOL_CODE_HEADER = "X-School-Code";

    @Override
    public void apply(RequestTemplate template) {
        String currentTenant = TenantContext.getCurrentTenant();

        // Only forward if we have a real tenant (not the fallback public schema)
        if (!TenantContext.DEFAULT_SCHEMA.equals(currentTenant)) {
            // Convert schema name back to school code: school_lfps_delhi → LFPS-DELHI
            String schoolCode = schemaToSchoolCode(currentTenant);
            template.header(SCHOOL_CODE_HEADER, schoolCode);
            log.trace("Feign forwarding X-School-Code: {} (from schema: {})", schoolCode, currentTenant);
        }
    }

    /**
     * Reverse of TenantContext.toSchemaName():
     * "school_lfps_delhi" → "LFPS-DELHI" (best effort — underscores back to hyphens)
     */
    private String schemaToSchoolCode(String schemaName) {
        if (schemaName == null || !schemaName.startsWith("school_")) return schemaName;
        return schemaName.substring("school_".length()).toUpperCase().replace("_", "-");
    }
}
