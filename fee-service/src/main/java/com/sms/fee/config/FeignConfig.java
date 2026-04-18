package com.sms.fee.config;

import feign.Logger;
import feign.RequestInterceptor;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Global Feign configuration for fee-service.
 *
 * - Sets logging level (BASIC = method, URL, status code, time)
 * - Forwards the incoming JWT Authorization header to downstream services
 *   so that student-service security filter accepts the request.
 */
@Configuration
public class FeignConfig {

    /**
     * Feign log level.
     * NONE (default) | BASIC | HEADERS | FULL
     * Combined with logging.level.feign=DEBUG in application.yml.
     */
    @Bean
    public Logger.Level feignLoggerLevel() {
        return Logger.Level.BASIC;
    }

    /**
     * Propagates the JWT Bearer token from the incoming request to all Feign calls.
     * This ensures inter-service calls pass authentication without re-signing tokens.
     */
    @Bean
    public RequestInterceptor jwtRequestInterceptor() {
        return requestTemplate -> {
            ServletRequestAttributes attrs =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs != null) {
                HttpServletRequest request = attrs.getRequest();
                String authHeader = request.getHeader("Authorization");
                if (authHeader != null && authHeader.startsWith("Bearer ")) {
                    requestTemplate.header("Authorization", authHeader);
                }
                // Also forward X-Auth-User header set by the API Gateway
                String authUser = request.getHeader("X-Auth-User");
                if (authUser != null) {
                    requestTemplate.header("X-Auth-User", authUser);
                }
            }
        };
    }
}
