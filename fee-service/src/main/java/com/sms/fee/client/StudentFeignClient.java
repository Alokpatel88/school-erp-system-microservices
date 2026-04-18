package com.sms.fee.client;

import com.sms.fee.client.dto.FeeSummaryRequest;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * Feign Client to communicate with student-service.
 * Uses Eureka service discovery (name = "student-service").
 * Falls back gracefully via Resilience4j circuit breaker on failure.
 */
@FeignClient(
        name = "student-service",
        fallback = StudentFeignClientFallback.class
)
public interface StudentFeignClient {

    @PatchMapping("/api/students/{studentId}/fee-summary")
    @CircuitBreaker(name = "studentService", fallbackMethod = "updateFeeSummaryFallback")
    void updateFeeSummary(
            @PathVariable("studentId") Long studentId,
            @RequestBody FeeSummaryRequest feeSummaryRequest
    );
}
