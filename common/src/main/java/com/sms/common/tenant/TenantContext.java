package com.sms.common.tenant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Thread-local holder for the current tenant (school) identifier.
 * Populated from the X-School-Code header forwarded by the API Gateway.
 * Must be cleared after each request to avoid memory leaks in thread pools.
 */
public final class TenantContext {

    private static final Logger log = LoggerFactory.getLogger(TenantContext.class);

    /**
     * DEFAULT_SCHEMA is used for global / shared data and as a fallback
     * when X-School-Code is absent (e.g., public endpoints, Swagger).
     */
    public static final String DEFAULT_SCHEMA = "public";

    private static final ThreadLocal<String> CURRENT_TENANT = new InheritableThreadLocal<>();

    private TenantContext() {}

    /** Set the current tenant schema name. Normalizes to lowercase. */
    public static void setCurrentTenant(String schoolCode) {
        if (schoolCode == null || schoolCode.isBlank()) {
            CURRENT_TENANT.set(DEFAULT_SCHEMA);
        } else {
            // Schema name: "school_" + lowercased code, e.g. school_lfps_delhi
            String schema = toSchemaName(schoolCode);
            CURRENT_TENANT.set(schema);
            log.debug("TenantContext set → schema: {}", schema);
        }
    }

    /** Get the current tenant schema name. Falls back to "public". */
    public static String getCurrentTenant() {
        String tenant = CURRENT_TENANT.get();
        return (tenant != null && !tenant.isBlank()) ? tenant : DEFAULT_SCHEMA;
    }

    /** Clear the context. Must be called after each request. */
    public static void clear() {
        CURRENT_TENANT.remove();
    }

    /** Convert a school code like "LFPS-DELHI" → schema "school_lfps_delhi" */
    public static String toSchemaName(String schoolCode) {
        if (schoolCode == null || schoolCode.isBlank()) return DEFAULT_SCHEMA;
        return "school_" + schoolCode.toLowerCase()
                .replaceAll("[^a-z0-9_]", "_")
                .replaceAll("_+", "_");
    }

    /** Validate schema name to prevent SQL injection */
    public static boolean isValidSchemaName(String schemaName) {
        return schemaName != null && schemaName.matches("^[a-z][a-z0-9_]*$");
    }
}
