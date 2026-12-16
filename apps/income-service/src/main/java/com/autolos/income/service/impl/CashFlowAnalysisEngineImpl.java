package com.autolos.income.service.impl;

import com.autolos.income.domain.CashFlowRiskSignals;
import com.autolos.income.models.AnalyzeBankCashflowRequest;
import com.autolos.income.models.CashFlowResult;
import com.autolos.income.service.CashFlowAnalysisEngine;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class CashFlowAnalysisEngineImpl implements CashFlowAnalysisEngine {

    private static final Set<String> QUALIFYING_INFLOW_CATEGORIES = Set.of(
        "PAYROLL",
        "GIG_PAYOUT"
    );

    private static final Set<String> UNDISCLOSED_DEBT_CATEGORIES = Set.of(
        "AUTO_LOAN_EMI",
        "PERSONAL_LOAN_EMI"
    );

    @Override
    public CashFlowResult analyze(AnalyzeBankCashflowRequest req) {

        BigDecimal months = BigDecimal.valueOf(req.monthsCovered());

        BigDecimal totalCredits = BigDecimal.ZERO;
        BigDecimal totalQualifyingInflows = BigDecimal.ZERO;
        BigDecimal totalDebits = BigDecimal.ZERO;
        BigDecimal totalUndisclosedDebt = BigDecimal.ZERO;

        for (AnalyzeBankCashflowRequest.BankTransactionItem tx : req.transactions()) {
            if ("CREDIT".equalsIgnoreCase(tx.direction())) {
                totalCredits = totalCredits.add(tx.amount());
                if (QUALIFYING_INFLOW_CATEGORIES.contains(tx.category().toUpperCase())) {
                    totalQualifyingInflows = totalQualifyingInflows.add(tx.amount());
                }
            } else if ("DEBIT".equalsIgnoreCase(tx.direction())) {
                totalDebits = totalDebits.add(tx.amount());
                if (UNDISCLOSED_DEBT_CATEGORIES.contains(tx.category().toUpperCase())) {
                    totalUndisclosedDebt = totalUndisclosedDebt.add(tx.amount());
                }
            }
        }

        BigDecimal avgMonthlyInflow = totalCredits.divide(months, 2, RoundingMode.HALF_UP);
        BigDecimal avgMonthlyOutflow = totalDebits.divide(months, 2, RoundingMode.HALF_UP);
        BigDecimal qualifyingMonthlyIncome = totalQualifyingInflows.divide(months, 2, RoundingMode.HALF_UP);
        BigDecimal monthlyUndisclosedDebt = totalUndisclosedDebt.divide(months, 2, RoundingMode.HALF_UP);

        List<String> flags = new ArrayList<>();
        if (req.nsfOverdraftCount() >= 3) {
            flags.add("HIGH_NSF_COUNT_" + req.nsfOverdraftCount());
        }
        if (monthlyUndisclosedDebt.compareTo(BigDecimal.ZERO) > 0) {
            flags.add("UNDISCLOSED_RECURRING_DEBT_DETECTED");
        }
        if (avgMonthlyOutflow.compareTo(avgMonthlyInflow) > 0) {
            flags.add("NEGATIVE_NET_MONTHLY_CASHFLOW");
        }

        CashFlowRiskSignals signals = new CashFlowRiskSignals(
            req.monthsCovered(),
            avgMonthlyInflow,
            avgMonthlyOutflow,
            req.nsfOverdraftCount(),
            monthlyUndisclosedDebt,
            flags
        );

        String notes = String.format(
            "Analyzed %d months at %s (****%s): qualifying inflows=%s/mo, undisclosed debt=%s/mo, NSFs=%d",
            req.monthsCovered(), req.bankInstitutionName(), req.accountLastFour(),
            qualifyingMonthlyIncome, monthlyUndisclosedDebt, req.nsfOverdraftCount()
        );

        return new CashFlowResult(qualifyingMonthlyIncome, signals, notes);
    }

}
