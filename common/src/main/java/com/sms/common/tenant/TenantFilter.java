package com.sms.common.tenant;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Servlet filter that reads the X-School-Code header (set by API Gateway
 * after JWT validation) and populates TenantContext for the current thread.
 *
 * Must run BEFORE Spring Security and JPA, so @Order(Ordered.HIGHEST_PRECEDENCE).
 * Guarantees TenantContext is cleared after the request via finally block.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TenantFilter implements Filter {

    private static final Logger log = LoggerFactory.getLogger(TenantFilter.class);
    public static final String SCHOOL_CODE_HEADER = "X-School-Code";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest httpRequest = (HttpServletRequest) request;
        String schoolCode = httpRequest.getHeader(SCHOOL_CODE_HEADER);

        try {
            TenantContext.setCurrentTenant(schoolCode);
            if (schoolCode != null && !schoolCode.isBlank()) {
                log.debug("Tenant resolved: schoolCode={} → schema={}",
                        schoolCode, TenantContext.getCurrentTenant());
            }
            chain.doFilter(request, response);
        } finally {
            // CRITICAL: always clear the ThreadLocal to prevent tenant leaks in thread pools
            TenantContext.clear();
        }
    }
}
