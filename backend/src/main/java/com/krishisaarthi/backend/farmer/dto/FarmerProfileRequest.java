package com.krishisaarthi.backend.farmer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record FarmerProfileRequest(

        @NotBlank(message = "Full name is required")
        @Size(max = 120)
        String fullName,

        @Pattern(
                regexp = "^(\\+?[1-9]\\d{7,14})?$",
                message = "Enter a valid phone number"
        )
        String phoneNumber,

        @NotBlank(message = "Preferred language is required")
        String preferredLanguage,

        @NotBlank(message = "State is required")
        @Size(max = 100)
        String state,

        @NotBlank(message = "District is required")
        @Size(max = 100)
        String district,

        @NotBlank(message = "Village is required")
        @Size(max = 120)
        String village

) { }
