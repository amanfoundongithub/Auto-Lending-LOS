package com.autolos.income.service;

import com.autolos.income.models.PaystubCalcResult;
import com.autolos.income.models.VerifyPayStubRequest;

public interface PaystubCalculationEngine {
    PaystubCalcResult calculate(VerifyPayStubRequest request);
}
