package com.krishisaarthi.backend.weather.controller;

import com.krishisaarthi.backend.common.api.ApiResponse;
import com.krishisaarthi.backend.weather.dto.WeatherSummaryResponse;
import com.krishisaarthi.backend.weather.service.WeatherService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/weather")
public class WeatherController {

    private final WeatherService weatherService;

    public WeatherController(WeatherService weatherService) {
        this.weatherService = weatherService;
    }

    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<WeatherSummaryResponse>> getWeatherSummary(
            @AuthenticationPrincipal Jwt jwt
    ) {

        UUID userId = UUID.fromString(jwt.getSubject());

        WeatherSummaryResponse response =
                weatherService.getWeatherSummary(userId);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Weather information retrieved successfully",
                        response
                )
        );
    }
}