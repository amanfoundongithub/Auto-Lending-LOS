package com.autolos.income.utils;

import com.autolos.income.models.AnalyzeBankCashflowRequest;
import com.autolos.income.models.VerifyTaxReturnRequest;

import java.math.BigDecimal;

public final class IncomeAssessmentNoteHelper {
    private IncomeAssessmentNoteHelper() {
        throw new UnsupportedOperationException("No support!");
    }

    public static String getCalculationNoteForTaxReturn(VerifyTaxReturnRequest req, BigDecimal qualifyingMonthly) {
        return String.format("2-year tax return (%d & %d) for %s -> qualifying %s/mo",
            req.priorTaxYear(), req.mostRecentTaxYear(), req.businessName(), qualifyingMonthly);
    }

    public static String getCalculationNoteForPayStub(BigDecimal ytdMonthlyRunRate, BigDecimal monthlyFromPeriod, BigDecimal verifiedVariableMonthly) {
        return ytdMonthlyRunRate.compareTo(monthlyFromPeriod) < 0
            ? "Capped base income at YTD run-rate (" + ytdMonthlyRunRate + " < period annualized " + monthlyFromPeriod + ")"
            : "Verified via period gross (" + monthlyFromPeriod + ") + 50% haircut variable (" + verifiedVariableMonthly + ")";
    }

    public static String getCalculationNoteForCashFlow(AnalyzeBankCashflowRequest req, BigDecimal qualifyingMonthlyIncome, BigDecimal monthlyUndisclosedDebt) {
        return String.format(
            "Analyzed %d months at %s (****%s): qualifying inflows=%s/mo, undisclosed debt=%s/mo, NSFs=%d",
            req.monthsCovered(), req.bankInstitutionName(), req.accountLastFour(),
            qualifyingMonthlyIncome, monthlyUndisclosedDebt, req.nsfOverdraftCount()
        );
    }

}
