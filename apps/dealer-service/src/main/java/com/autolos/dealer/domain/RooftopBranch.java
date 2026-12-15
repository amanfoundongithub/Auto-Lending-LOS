package com.autolos.dealer.domain;

import lombok.*;

import java.time.Instant;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RooftopBranch {
    private String rooftopId;          // e.g., "RT-01"
    private String name;              // e.g., "Madhapur Flagship Showroom"
    private String streetAddress;
    private String city;
    private String state;
    private String postalCode;
    private String phone;
    private String generalManagerName;
    private boolean active;            // Allows suspending a single branch without freezing the whole dealer group
    private Instant onboardedAt;
}
