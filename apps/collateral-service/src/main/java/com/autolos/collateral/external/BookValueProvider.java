package com.autolos.collateral.external;

import com.autolos.collateral.models.BookValueQuote;

import java.util.Optional;

public interface BookValueProvider {
    Optional<BookValueQuote> lookup(String vin, String model, String make, int year);
}
