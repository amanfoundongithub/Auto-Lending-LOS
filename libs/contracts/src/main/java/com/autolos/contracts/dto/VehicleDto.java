package com.autolos.contracts.dto;

import com.autolos.contracts.enums.VehicleCondition;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;

public record VehicleDto(
	
	@NotBlank(message = "VIN is required") 
	String vin,

	@NotBlank(message = "Make is required") 
	String make, 
	
	@NotBlank(message = "Model is required") 
	String model,

	@NotNull 
	@Min(1900) 
	Integer year, 
	
	String trim, 
	
	@NotNull 
	@PositiveOrZero 
	Integer mileage,

	@NotNull 
	VehicleCondition condition, 
	
	@NotNull 
	@Positive 
	BigDecimal purchasePrice

) {}
