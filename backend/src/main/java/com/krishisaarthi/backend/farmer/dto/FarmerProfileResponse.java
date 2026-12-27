package com.krishisaarthi.backend.farmer.dto;

import java.time.Instant;
import java.util.UUID;

public record FarmerProfileResponse(

        UUID profileId,

        UUID userId,

        String fullName,

        String phoneNumber,

        String preferredLanguage,

        String state,

        String district,

        String village,

        Instant createdAt,

        Instant updatedAt

) {
}
