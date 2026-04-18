package com.sms.fee.client.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * DTO used by fee-service to push fee summary updates to student-service.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FeeSummaryRequest {

    private BigDecimal totalFeesDue;
    private BigDecimal totalFeesPaid;
    private BigDecimal totalFeesBalance;
}
