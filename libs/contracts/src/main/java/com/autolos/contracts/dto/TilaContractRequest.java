package com.autolos.contracts.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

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
        TilaDealDetails dealDetails,
        List<TilaSignerSignature> coBuyerSignatures,
        String dealerSignatureIp,
        String dealerSignatureId,
        String dealerSignatureTimestamp) {

    public TilaContractRequest(String applicationId, String dealerName, String dealerAddress,
            String primaryBuyerName, String coBuyerName, String buyerAddress, String vin,
            String vehicleDescription, int mileage, BigDecimal apr, BigDecimal financeCharge,
            BigDecimal amountFinanced, BigDecimal totalOfPayments, int tenorMonths,
            BigDecimal monthlyPayment, LocalDate firstPaymentDate, BigDecimal cashPrice,
            BigDecimal downPayment, BigDecimal netTradeAllowance, BigDecimal gapInsuranceAmount,
            BigDecimal warrantyAmount, String primarySignatureId, String primarySignatureTimestamp,
            String primarySignatureIp, String coBuyerSignatureId, String coBuyerSignatureTimestamp,
            String coBuyerSignatureIp, TilaDealDetails dealDetails) {
        this(applicationId, dealerName, dealerAddress, primaryBuyerName, coBuyerName, buyerAddress,
                vin, vehicleDescription, mileage, apr, financeCharge, amountFinanced, totalOfPayments,
                tenorMonths, monthlyPayment, firstPaymentDate, cashPrice, downPayment,
                netTradeAllowance, gapInsuranceAmount, warrantyAmount, primarySignatureId,
                primarySignatureTimestamp, primarySignatureIp, coBuyerSignatureId,
                coBuyerSignatureTimestamp, coBuyerSignatureIp, dealDetails,
                legacyCoBuyerSignatures(coBuyerName, coBuyerSignatureId, coBuyerSignatureTimestamp, coBuyerSignatureIp),
                "SYSTEM_AUTOMATED", null, null);
    }

    private static List<TilaSignerSignature> legacyCoBuyerSignatures(String names, String id, String timestamp, String ip) {
        if (names == null || names.isBlank()) return List.of();
        String[] split = names.split("\\s*/\\s*");
        return java.util.stream.IntStream.range(0, split.length)
                .mapToObj(index -> new TilaSignerSignature(split[index], index == 0 ? id : null,
                        index == 0 ? timestamp : null, index == 0 ? ip : null)).toList();
    }
}
