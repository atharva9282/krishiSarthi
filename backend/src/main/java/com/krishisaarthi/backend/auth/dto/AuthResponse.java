package com.krishisaarthi.backend.auth.dto;

import com.krishisaarthi.backend.auth.entity.Role;

import java.time.Instant;
import java.util.UUID;

public record AuthResponse(
        UUID userId,
        String email,
        Role role,
        String accessToken,
        String tokenType,
        Instant expiresAt
) {}
