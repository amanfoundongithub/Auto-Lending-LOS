package com.autolos.funding.service;

import com.autolos.contracts.dto.TitleSlaSweepReport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class TitleSlaWatchdog {

    private static final Logger log = LoggerFactory.getLogger(TitleSlaWatchdog.class);

    private final TitlePerfectionService perfectionService;

    public TitleSlaWatchdog(TitlePerfectionService perfectionService) {
        this.perfectionService = perfectionService;
    }

    // Runs nightly at 02:00 AM server time
    @Scheduled(cron = "0 0 2 * * ?")
    public void executeNightlyTitleAudit() {
        log.info("[NIGHTLY TITLE AUDIT] Initiating 30-day and 60-day DMV title perfection sweep...");
        TitleSlaSweepReport report = perfectionService.runSlaEvaluationSweep();
        log.info("[NIGHTLY TITLE AUDIT COMPLETE] Evaluated={}, Overdue={}, BuybackDemanded={}",
                report.totalTitlesEvaluated(), report.transitionedToOverdue(), report.transitionedToBuybackDemanded());
    }
}