package com.autolos.contracts.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;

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
	
	@NotNull 
	@Min(12) 
	@Max(84) 
	Integer tenorMonths,

	@PositiveOrZero 
	BigDecimal gapInsuranceAmount, 
	
	@PositiveOrZero 
	BigDecimal warrantyAmount,
	
	@PositiveOrZero 
	BigDecimal dealerMarkupRate
	
) {}
