package com.autolos.income.service;

import com.autolos.income.models.AnalyzeBankCashflowRequest;
import com.autolos.income.models.CashFlowResult;

public interface CashFlowAnalysisEngine {
    CashFlowResult analyze(AnalyzeBankCashflowRequest req);
}
