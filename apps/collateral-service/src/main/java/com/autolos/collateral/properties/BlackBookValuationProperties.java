package com.autolos.collateral.properties;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "valuation.blackbook")
public class BlackBookValuationProperties {

    private int maxAllowableAgeInYears;
    private int maxAllowableMileage;
    private BigDecimal retailMarkup;
    private BigDecimal maxPriceToRetailRatio;
    private BigDecimal minWholesaleValue;
    private int maxEndOfTermAgeInYears;

    private Depreciation depreciation;
    private Mileage mileage;

    @Getter
    @Setter
    public static class Depreciation {
        private BigDecimal firstYearFloor;
        private BigDecimal residualFactor;
    }

    @Getter
    @Setter
    public static class Mileage {
        private int expectedPerYear;
        private int maxAnnualUsage;
        private BigDecimal ratePer10k;
        private BigDecimal maxAdjustment;
    }

}
