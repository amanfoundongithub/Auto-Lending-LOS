package com.autolos.collateral.utils;

import java.util.Map;
import java.util.Optional;

public final class VinYearDecoder {

    private static final Map<Character, Integer> BASE_YEAR_BY_CODE = Map.ofEntries(
        Map.entry('A', 2010), Map.entry('B', 2011), Map.entry('C', 2012),
        Map.entry('D', 2013), Map.entry('E', 2014), Map.entry('F', 2015),
        Map.entry('G', 2016), Map.entry('H', 2017), Map.entry('J', 2018),
        Map.entry('K', 2019), Map.entry('L', 2020), Map.entry('M', 2021),
        Map.entry('N', 2022), Map.entry('P', 2023), Map.entry('R', 2024),
        Map.entry('S', 2025), Map.entry('T', 2026), Map.entry('V', 2027),
        Map.entry('W', 2028), Map.entry('X', 2029), Map.entry('Y', 2030),
        Map.entry('1', 2031), Map.entry('2', 2032), Map.entry('3', 2033),
        Map.entry('4', 2034), Map.entry('5', 2035), Map.entry('6', 2036),
        Map.entry('7', 2037), Map.entry('8', 2038), Map.entry('9', 2039)
    );

    private VinYearDecoder() {
        throw new UnsupportedOperationException("This method is not supported!");
    }

    public static Optional<Boolean> matchesModelYear(String vin, int claimedYear) {
        if (vin == null || vin.trim().length() != 17) {
            return Optional.empty();
        }

        char yearCode = Character.toUpperCase(vin.trim().charAt(9));
        Integer modernYear = BASE_YEAR_BY_CODE.get(yearCode);
        if (modernYear == null) {
            return Optional.of(false);
        }

        boolean matches = (claimedYear == modernYear) || (claimedYear == modernYear - 30);
        return Optional.of(matches);
    }


}
