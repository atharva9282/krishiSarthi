package com.krishisaarthi.backend.farmer.controller;

import com.krishisaarthi.backend.common.api.ApiResponse;

import com.krishisaarthi.backend.farmer.dto.FarmerProfileRequest;
import com.krishisaarthi.backend.farmer.dto.FarmerProfileResponse;

import com.krishisaarthi.backend.farmer.service.FarmerProfileService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.access.prepost.PreAuthorize;

import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/farmers/me/profile")
@PreAuthorize("hasRole('FARMER')")
public class FarmerProfileController {

    private final FarmerProfileService profileService;

    public FarmerProfileController(
            FarmerProfileService profileService
    ) {
        this.profileService = profileService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<FarmerProfileResponse>> createProfile(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody FarmerProfileRequest request
    ) {

        UUID userId = UUID.fromString(jwt.getSubject());

        FarmerProfileResponse response =
                profileService.createProfile(userId, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        ApiResponse.success(
                                "Farmer profile created successfully",
                                response
                        )
                );
    }

    @GetMapping
    public ResponseEntity<ApiResponse<FarmerProfileResponse>> getProfile(
            @AuthenticationPrincipal Jwt jwt
    ) {

        UUID userId = UUID.fromString(jwt.getSubject());

        FarmerProfileResponse response =
                profileService.getProfile(userId);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Farmer profile retrieved successfully",
                        response
                )
        );
    }

    @PutMapping
    public ResponseEntity<ApiResponse<FarmerProfileResponse>> updateProfile(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody FarmerProfileRequest request
    ) {

        UUID userId = UUID.fromString(jwt.getSubject());

        FarmerProfileResponse response =
                profileService.updateProfile(userId, request);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Farmer profile updated successfully",
                        response
                )
        );
    }
}