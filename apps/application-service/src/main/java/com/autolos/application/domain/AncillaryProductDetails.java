package com.autolos.application.domain;

import lombok.*;

@Getter
@Setter
@RequiredArgsConstructor
@AllArgsConstructor
@Builder
public class AncillaryProductDetails {
    private String code;
    private String name;
    private float price;
}
