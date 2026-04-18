package com.sms.common.tenant.hibernate;

import com.sms.common.tenant.TenantContext;
import org.hibernate.context.spi.CurrentTenantIdentifierResolver;
import org.springframework.stereotype.Component;

/**
 * Tells Hibernate which tenant (schema) to use for the current request.
 * Hibernate calls this before opening a Session to get the tenant key.
 */
@Component
public class SchemaBasedTenantIdentifierResolver implements CurrentTenantIdentifierResolver<String> {

    @Override
    public String resolveCurrentTenantIdentifier() {
        return TenantContext.getCurrentTenant();
    }

    @Override
    public boolean validateExistingCurrentSessions() {
        return false;
    }
}
