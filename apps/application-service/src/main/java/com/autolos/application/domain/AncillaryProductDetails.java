package com.autolos.application.domain;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@RequiredArgsConstructor
@AllArgsConstructor
@Builder
public class AncillaryProductDetails {
    private String code;
    private String name;
    private BigDecimal price;
}
