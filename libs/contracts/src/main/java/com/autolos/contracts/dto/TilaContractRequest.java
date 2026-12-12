package com.autolos.contracts.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TilaContractRequest(
        String applicationId,
        String dealerName,
        String dealerAddress,
        String primaryBuyerName,
        String coBuyerName,
        String buyerAddress,
        String vin,
        String vehicleDescription,
        int mileage,
        BigDecimal apr,
        BigDecimal financeCharge,
        BigDecimal amountFinanced,
        BigDecimal totalOfPayments,
        int tenorMonths,
        BigDecimal monthlyPayment,
        LocalDate firstPaymentDate,
        BigDecimal cashPrice,
        BigDecimal downPayment,
        BigDecimal netTradeAllowance,
        BigDecimal gapInsuranceAmount,
        BigDecimal warrantyAmount,
        String primarySignatureId,
        String primarySignatureTimestamp,
        String primarySignatureIp,
        String coBuyerSignatureId,
        String coBuyerSignatureTimestamp,
        String coBuyerSignatureIp,
        TilaDealDetails dealDetails) {}
