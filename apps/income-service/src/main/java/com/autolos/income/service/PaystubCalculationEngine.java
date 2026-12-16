package com.autolos.income.service;

import com.autolos.income.models.PaystubCalcResult;
import com.autolos.income.models.VerifyPaystubRequest;

public interface PaystubCalculationEngine {
    PaystubCalcResult calculate(VerifyPaystubRequest request);
}
