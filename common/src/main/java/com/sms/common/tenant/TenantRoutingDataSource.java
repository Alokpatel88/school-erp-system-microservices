package com.sms.common.tenant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.datasource.lookup.AbstractRoutingDataSource;

/**
 * Spring DataSource that dynamically sets the PostgreSQL search_path
 * based on the current tenant (school) extracted from TenantContext.
 *
 * We use a single physical DataSource connection pool and change the
 * schema search_path per-connection via SET search_path = 'schema_name'.
 * AbstractRoutingDataSource.determineCurrentLookupKey() is called
 * before each connection acquisition.
 */
public class TenantRoutingDataSource extends AbstractRoutingDataSource {

    private static final Logger log = LoggerFactory.getLogger(TenantRoutingDataSource.class);

    @Override
    protected Object determineCurrentLookupKey() {
        String tenant = TenantContext.getCurrentTenant();
        log.trace("DataSource routing → tenant schema: {}", tenant);
        return tenant;
    }
}
