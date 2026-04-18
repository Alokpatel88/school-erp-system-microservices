package com.sms.fee.client;

import com.sms.fee.client.dto.FeeSummaryRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Fallback implementation for StudentFeignClient.
 * Called automatically by Resilience4j when student-service is unreachable
 * or circuit is open — prevents cascade failure.
 */
@Component
public class StudentFeignClientFallback implements StudentFeignClient {

    private static final Logger log = LoggerFactory.getLogger(StudentFeignClientFallback.class);

    @Override
    public void updateFeeSummary(Long studentId, FeeSummaryRequest feeSummaryRequest) {
        log.warn("[FALLBACK] student-service unavailable — fee summary NOT synced for studentId={}", studentId);
        // Non-critical: fee ledger data is source-of-truth; summary sync will retry on next payment event
    }
}
