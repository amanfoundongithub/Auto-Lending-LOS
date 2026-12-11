package com.autolos.credit.service.impl;

import com.autolos.contracts.constants.CreditTiers;
import com.autolos.contracts.credit.CreditBureauPullRequest;
import com.autolos.contracts.credit.CreditBureauReportResponse;
import com.autolos.contracts.credit.TradelineItem;
import com.autolos.credit.service.CreditIntegrationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class MockCreditIntegrationService implements CreditIntegrationService {

    @Override
    public CreditBureauReportResponse pullReport(CreditBureauPullRequest request) {

        log.info("[CREDIT_REPORT_PULL] Received new request to pull credit report for: {} {}.",
            request.firstName(), request.lastName());

        if(request.applicantTaxId() == null) {
            log.warn("[CREDIT_REPORT_PULL] No taxId was provided for user = {} {}.",
                request.firstName(), request.lastName());
            return null;
        }

        // Get tier of the credit based on the score
        int score = generateMockScore(request);
        String tier = CreditTiers.getCreditTier(score);

        // Define mock trade line items
        List<TradelineItem> tradelines = new ArrayList<>();
        List<String> derogatories = new ArrayList<>();
        boolean hasBankruptcy = false;

        // Generate synthetic tradelines based on score profile
        if (score >= 680) {
            tradelines.add(new TradelineItem("Chase Bank", "REVOLVING", BigDecimal.valueOf(1200.00), BigDecimal.valueOf(65.00), 0));
            tradelines.add(new TradelineItem("Ally Auto", "AUTO", BigDecimal.valueOf(4500.00), BigDecimal.valueOf(310.00), 0));
        } else if (score >= 620) {
            tradelines.add(new TradelineItem("Capital One", "REVOLVING", BigDecimal.valueOf(3800.00), BigDecimal.valueOf(140.00), 1));
            tradelines.add(new TradelineItem("Discover", "REVOLVING", BigDecimal.valueOf(2100.00), BigDecimal.valueOf(85.00), 0));
            derogatories.add("LATE_PAYMENT_30_DAYS: Reported within last 12 months");
        } else {
            tradelines.add(new TradelineItem("Credit One", "REVOLVING", BigDecimal.valueOf(1800.00), BigDecimal.valueOf(120.00), 3));
            tradelines.add(new TradelineItem("Santander Consumer", "AUTO", BigDecimal.valueOf(11000.00), BigDecimal.valueOf(490.00), 2));
            hasBankruptcy = (score % 3 == 0);
            derogatories.add("DELINQUENT_COLLECTION_RECORD");
            if (hasBankruptcy) {
                derogatories.add("BANKRUPTCY_CHAPTER_7: Discharged within last 24 months");
            }
        }

        BigDecimal totalMonthlyDebt = tradelines.stream()
            .map(TradelineItem::monthlyPayment)
            .reduce(BigDecimal.ZERO, BigDecimal::add)
            .setScale(2, RoundingMode.HALF_UP);

        long autoLoans = tradelines.stream().filter(t -> "AUTO".equalsIgnoreCase(t.accountType())).count();

        log.info("[CREDIT_REPORT_PULL] Successfully fetched credit report for: {} {}",
            request.firstName(), request.lastName());

        return new CreditBureauReportResponse(
            "RPT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
            request.applicantTaxId(),
            score,
            tier,
            totalMonthlyDebt,
            (int) autoLoans,
            hasBankruptcy,
            tradelines,
            derogatories
        );

    }

    private int generateMockScore(CreditBureauPullRequest request) {
        String taxId = request.applicantTaxId();
        int hash =  Math.abs(taxId.hashCode());
        return 540 + (hash % 281);
    }

}
