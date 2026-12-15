package com.autolos.contracts.new_deal;

import java.math.BigDecimal;

public record AnciliaryProductRecord(
    String code,
    String name,
    BigDecimal price
) {}
