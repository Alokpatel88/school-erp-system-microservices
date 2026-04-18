package com.sms.fee.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/**
 * Application-level configuration.
 *
 * NOTE: RestTemplate bean has been REMOVED.
 * Inter-service HTTP calls now use OpenFeign (StudentFeignClient)
 * with Resilience4j circuit breaker + automatic Eureka load balancing.
 */
@Configuration
@OpenAPIDefinition(info = @Info(
        title       = "SMS-ERP — Fee Service API",
        version     = "2.0",
        description = "Fee structures, ledgers, payments, receipts, reports"
))
@SecurityScheme(
        name         = "bearerAuth",
        type         = SecuritySchemeType.HTTP,
        scheme       = "bearer",
        bearerFormat = "JWT"
)
public class AppConfig {
    // Feign + Eureka handle service discovery and load balancing automatically.
    // No RestTemplate bean needed.
}
