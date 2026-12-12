package com.autolos.contracts.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.util.List;

public record DealStructureDto(

	@NotNull 
	@Positive 
	BigDecimal requestedLoanAmount,

	@NotNull 
	@PositiveOrZero 
	BigDecimal downPayment, 
	
	@PositiveOrZero 
	BigDecimal tradeInAllowance,

	@PositiveOrZero 
	BigDecimal tradeInPayoff, 

	TradeInDetailsDto tradeInDetails,
	
	@NotNull 
	@Min(12) 
	@Max(84) 
	Integer tenorMonths,

	@PositiveOrZero 
	BigDecimal gapInsuranceAmount, 
	
	@PositiveOrZero 
	BigDecimal warrantyAmount,
	
	@PositiveOrZero 
	BigDecimal dealerMarkupRate,
	List<TilaFeeDto> fees
	
) {
	public DealStructureDto {
		fees = fees == null ? List.of() : List.copyOf(fees);
	}

	public DealStructureDto(BigDecimal requestedLoanAmount, BigDecimal downPayment, BigDecimal tradeInAllowance,
			BigDecimal tradeInPayoff, TradeInDetailsDto tradeInDetails, Integer tenorMonths,
			BigDecimal gapInsuranceAmount, BigDecimal warrantyAmount, BigDecimal dealerMarkupRate) {
		this(requestedLoanAmount, downPayment, tradeInAllowance, tradeInPayoff, tradeInDetails, tenorMonths,
				gapInsuranceAmount, warrantyAmount, dealerMarkupRate, List.of());
	}

	public DealStructureDto(
            BigDecimal requestedLoanAmount,
            BigDecimal downPayment,
            BigDecimal tradeInAllowance,
            BigDecimal tradeInPayoff,
            int tenorMonths,
            BigDecimal gapInsuranceAmount,
            BigDecimal warrantyAmount,
            BigDecimal dealerMarkupRate) {
        this(requestedLoanAmount, downPayment, tradeInAllowance, tradeInPayoff, null, tenorMonths, gapInsuranceAmount, warrantyAmount, dealerMarkupRate, List.of());
    }
}
