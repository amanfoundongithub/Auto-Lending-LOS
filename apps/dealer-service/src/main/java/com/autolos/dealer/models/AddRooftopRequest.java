package com.autolos.dealer.models;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AddRooftopRequest(
    @NotBlank
    @Pattern(regexp = "^RT-[A-Z0-9]{2,8}$", message = "Rooftop ID must match format RT-XX")
    String rooftopId,

    @NotBlank @Size(max = 120)
    String name,

    @NotBlank @Size(max = 200)
    String streetAddress,

    @NotBlank @Size(max = 80)
    String city,

    @NotBlank @Pattern(regexp = "^[A-Z]{2}$", message = "State must be 2-letter code")
    String state,

    @NotBlank @Pattern(regexp = "^[A-Z0-9 -]{5,10}$", message = "Invalid postal/PIN/ZIP code")
    String postalCode,

    @NotBlank @Pattern(regexp = "^\\+?[0-9]{10,15}$", message = "Invalid phone number")
    String phone,

    @NotBlank @Size(max = 100)
    String generalManagerName
) {}
