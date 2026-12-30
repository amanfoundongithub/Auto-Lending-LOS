package com.autolos.collateral.external.impl;

import com.autolos.collateral.external.BookValueProvider;
import com.autolos.collateral.models.BookValueQuote;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

@Service
public class MockBookValueProvider implements BookValueProvider {

    private static final Map<String, BigDecimal> BASE_MSRP_BY_MODEL = Map.of(
        "CAMRY", new BigDecimal("28000.00"),
        "CIVIC", new BigDecimal("25000.00"),
        "F-150", new BigDecimal("42000.00"),
        "MODEL 3", new BigDecimal("40000.00")
    );

    @Override
    public Optional<BookValueQuote> lookup(String vin, String model, String make, int year) {
        String key = model == null ? "" : model.trim().toUpperCase();
        BigDecimal baseMsrp = BASE_MSRP_BY_MODEL.getOrDefault(key, new BigDecimal("30000.00"));
        BigDecimal baseWholesale = baseMsrp.multiply(new BigDecimal("0.88"));

        return Optional.of(new BookValueQuote(
            baseMsrp,
            baseWholesale,
            new BigDecimal("0.14"),
            "BLACK_BOOK_MOCK"
        ));
    }

}
