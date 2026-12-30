package com.autolos.collateral.service.impl;

import com.autolos.collateral.external.BookValueProvider;
import com.autolos.collateral.models.BookValueQuote;
import com.autolos.collateral.properties.BlackBookValuationProperties;
import com.autolos.collateral.service.ValuationEngine;
import com.autolos.collateral.utils.VinYearDecoder;
import com.autolos.contracts.collateral.VehicleCondition;
import com.autolos.contracts.collateral.VehicleValuationRequest;
import com.autolos.contracts.collateral.VehicleValuationResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@Slf4j
public class BlackBookValuationEngineImpl implements ValuationEngine {

    private final Clock clock;
    private final BookValueProvider bookValueProvider;
    private final BlackBookValuationProperties blackBookValuationProperties;

    @Autowired
    public BlackBookValuationEngineImpl(
        BookValueProvider bookValueProvider,
        BlackBookValuationProperties blackBookValuationProperties
    ) {
        this(bookValueProvider, Clock.systemDefaultZone(), blackBookValuationProperties);
    }

    public BlackBookValuationEngineImpl(
        BookValueProvider bookValueProvider,
        Clock clock,
        BlackBookValuationProperties blackBookValuationProperties
    ) {
        this.clock = clock;
        this.bookValueProvider = bookValueProvider;
        this.blackBookValuationProperties = blackBookValuationProperties;
    }

    @Override
    public VehicleValuationResponse evaluate(VehicleValuationRequest request) {

        validateReq(request);
        log.info("[VEHICLE_VALUATION_ENGINE] Starting black book engine for valuation of: {}, mileage={}, condition={}",
            request.model(), request.mileage(), request.condition());

        List<String> knockouts = new ArrayList<>();
        int age = Math.max(0, Year.now(clock).getValue() - request.year());

        // Knockout #1: too much used/over aged car
        int maxAllowableAgeYears = blackBookValuationProperties.getMaxAllowableAgeInYears();
        if(age > maxAllowableAgeYears) {
            knockouts.add("VEHICLE_TOO_OLD_FOR_TERM: Vehicle exceeds " + maxAllowableAgeYears + " years limit");
        }

        double termYears = request.loanTermMonths() / 12.0;
        double endOfTermAge = age + termYears;
        if (endOfTermAge > blackBookValuationProperties.getMaxEndOfTermAgeInYears()) {
            knockouts.add(String.format(
                "EXCEEDS_END_OF_TERM_AGE: Vehicle will be %.1f years old at loan maturity (limit %d years)",
                endOfTermAge, blackBookValuationProperties.getMaxEndOfTermAgeInYears()
            ));
        }

        int maxAllowableMileage = blackBookValuationProperties.getMaxAllowableMileage();
        if (request.mileage() > maxAllowableMileage) {
            knockouts.add("EXCESSIVE_MILEAGE: Mileage " + request.mileage() + " exceeds " + maxAllowableMileage + " limit");
        }

        int effectiveAge = Math.max(1, age);
        int annualMileage = request.mileage() / effectiveAge;
        int maxAnnualUsage = blackBookValuationProperties.getMileage().getMaxAnnualUsage();

        if (annualMileage > maxAnnualUsage) {
            knockouts.add(String.format(
                "EXCESSIVE_ANNUAL_USAGE: Estimated %d miles/year exceeds %d miles/year limit",
                annualMileage, maxAnnualUsage
            ));
        }

        // Knockout #2. Condition parsing & title knockouts
        VehicleCondition condition = VehicleCondition.from(request.condition()).orElse(null);
        if (condition == null) {
            knockouts.add("INVALID_CONDITION: Unrecognized condition '" + request.condition() + "'");
        } else if (condition.isKnockout()) {
            knockouts.add("INELIGIBLE_CONDITION: Condition " + condition.name() + " is not eligible for financing");
        }

        VinYearDecoder.matchesModelYear(request.vin(), request.year())
            .filter(matches -> !matches)
            .ifPresent(ignored -> knockouts.add(String.format(
                "VIN_YEAR_MISMATCH: VIN %s 10th character '%s' does not match claimed model year %d",
                request.vin(), request.vin().trim().charAt(9), request.year()
            )));

        // Knockout #3. Book value lookup
        Optional<BookValueQuote> quoteOpt = bookValueProvider.lookup(
            request.vin(), request.make(), request.model(), request.year());
        if (quoteOpt.isEmpty()) {
            knockouts.add("BOOK_VALUE_NOT_FOUND: No book quote found for VIN " + request.vin());
            return new VehicleValuationResponse(
                request.vin(), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, false, knockouts);
        }
        BookValueQuote quote = quoteOpt.get();

        // 4. Declining-balance depreciation: V0 * (1 - r)^age
        BigDecimal ageFactor = calculateAgeFactor(age, quote.annualDepreciationRate());

        // 5. Expected-mileage delta adjustment
        BigDecimal mileageFactor = calculateMileageFactor(age, request.mileage());

        // 6. Condition multiplier (defaults to 0 if unknown/knockout)
        BigDecimal conditionFactor = condition != null ? condition.multiplier() : BigDecimal.ZERO;

        BigDecimal wholesale = quote.baseWholesale()
            .multiply(ageFactor)
            .multiply(mileageFactor)
            .multiply(conditionFactor)
            .setScale(2, RoundingMode.HALF_UP);

        if (condition != null && !condition.isKnockout()
            && wholesale.compareTo(blackBookValuationProperties.getMinWholesaleValue()) < 0) {
            knockouts.add(String.format(
                "COLLATERAL_VALUE_BELOW_MINIMUM: Wholesale value %s is below minimum floor %s",
                wholesale, blackBookValuationProperties.getMinWholesaleValue()
            ));
        }

        BigDecimal retail = wholesale
            .multiply(blackBookValuationProperties.getRetailMarkup())
            .setScale(2, RoundingMode.HALF_UP);

        if (retail.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal priceToRetailRatio = request.purchasePrice()
                .divide(retail, 4, RoundingMode.HALF_UP);

            if (priceToRetailRatio.compareTo(blackBookValuationProperties.getMaxPriceToRetailRatio()) > 0) {
                BigDecimal ratioPercent = priceToRetailRatio.multiply(BigDecimal.valueOf(100))
                    .setScale(1, RoundingMode.HALF_UP);
                BigDecimal limitPercent = blackBookValuationProperties.getMaxPriceToRetailRatio().multiply(BigDecimal.valueOf(100))
                    .setScale(1, RoundingMode.HALF_UP);
                knockouts.add(String.format(
                    "PRICE_EXCEEDS_BOOK_THRESHOLD: Purchase price %s is %s%% of retail book %s (limit %s%%)",
                    request.purchasePrice(), ratioPercent, retail, limitPercent
                ));
            }
        }

        BigDecimal ltvLimit = condition != null ? condition.maxLtv() : BigDecimal.ZERO;
        boolean eligible = knockouts.isEmpty();

        log.info("[VEHICLE_VALUATION_ENGINE] Completed valuation vin={}, wholesale={}, retail={}, ltv={}, eligible={}",
            request.vin(), wholesale, retail, ltvLimit, eligible);

        return new VehicleValuationResponse(
            request.vin(),
            wholesale,
            retail,
            ltvLimit,
            eligible,
            knockouts
        );

    }

    private void validateReq(VehicleValuationRequest request) {
        int currentYear = Year.now(clock).getValue();
        if(request == null) {
            throw new IllegalArgumentException("VehicleValuationRequest cannot be null!");
        }
        if (request.vin() == null || request.vin().isBlank()) {
            throw new IllegalArgumentException("VIN is required");
        }
        if (request.year() == null || request.year() > currentYear + 1 || request.year() < 1980) {
            throw new IllegalArgumentException("Invalid model year: " + request.year());
        }
        if (request.mileage() == null || request.mileage() < 0) {
            throw new IllegalArgumentException("Mileage cannot be null or negative");
        }
        if (request.purchasePrice() == null || request.purchasePrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Purchase price must be greater than zero");
        }
    }

    private BigDecimal calculateAgeFactor(int age, BigDecimal annualRate) {
        if (age <= 0) {
            return BigDecimal.ONE;
        }
        // Year 1 takes at least the first-year drop; subsequent years compound
        BigDecimal yearOneRetention = BigDecimal.ONE.subtract(annualRate.max(blackBookValuationProperties.getDepreciation().getFirstYearFloor()));
        BigDecimal laterRetention = BigDecimal.ONE.subtract(annualRate).pow(Math.max(0, age - 1));
        BigDecimal combined = yearOneRetention.multiply(laterRetention);

        return combined.max(blackBookValuationProperties.getDepreciation().getResidualFactor()).setScale(4, RoundingMode.HALF_UP);
    }

    private BigDecimal calculateMileageFactor(int age, int actualMileage) {
        int expectedMileage = Math.max(1, age) * blackBookValuationProperties.getMileage().getExpectedPerYear();
        int delta = actualMileage - expectedMileage;

        BigDecimal adjustment = BigDecimal.valueOf(delta)
            .divide(BigDecimal.valueOf(10_000), 4, RoundingMode.HALF_UP)
            .multiply(blackBookValuationProperties.getMileage().getRatePer10k())
            .negate();

        BigDecimal capped = adjustment
            .max(blackBookValuationProperties.getMileage().getMaxAdjustment().negate())
            .min(blackBookValuationProperties.getMileage().getMaxAdjustment());
        return BigDecimal.ONE.add(capped);
    }

}
