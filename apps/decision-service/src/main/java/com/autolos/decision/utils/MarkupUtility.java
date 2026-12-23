package com.autolos.decision.utils;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class MarkupUtility {

    private MarkupUtility() {
        throw new UnsupportedOperationException("This method is not supported!");
    }

    public static int toBasisPoints(BigDecimal rate) {
        return (rate == null ? BigDecimal.ZERO : rate.max(BigDecimal.ZERO))
            .movePointRight(2)
            .setScale(0, RoundingMode.HALF_UP)
            .intValueExact();
    }

}
