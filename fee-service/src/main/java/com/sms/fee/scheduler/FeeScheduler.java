package com.sms.fee.scheduler;

import com.sms.fee.service.FeeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Scheduled jobs for fee-service.
 * Runs nightly to mark overdue fees.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FeeScheduler {

    private final FeeService feeService;

    /**
     * Every day at 00:15 — mark all past-due PENDING/PARTIAL records as OVERDUE.
     */
    @Scheduled(cron = "0 15 0 * * *")
    public void markOverdueFees() {
        log.info("Scheduler: Starting overdue fee marking...");
        try {
            int count = feeService.markOverdue();
            log.info("Scheduler: Marked {} fee ledger(s) as OVERDUE", count);
        } catch (Exception e) {
            log.error("Scheduler: Failed to mark overdue fees: {}", e.getMessage(), e);
        }
    }

    /**
     * First day of every month at 01:00 — log monthly collection stats.
     */
    @Scheduled(cron = "0 0 1 1 * *")
    public void monthlyCollectionLog() {
        log.info("Scheduler: Monthly collection report trigger - implement notification here");
    }
}
