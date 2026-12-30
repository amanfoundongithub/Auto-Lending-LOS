package com.autolos.collateral.properties;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;

@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "valuation.blackbook")
public class BlackBookValuationProperties {

    @Positive
    private int maxAllowableAgeInYears;

    @Positive
    private int maxAllowableMileage;

    @DecimalMin("0.0")
    @DecimalMax("1.0")
    private BigDecimal baseAnnualDepreciation;

}
