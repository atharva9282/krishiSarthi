package com.krishisaarthi.backend.weather.dto;

public record WeatherAlertResponse(
        String headline,
        String event,
        String severity,
        String areas,
        String effectiveAt,
        String expiresAt,
        String description,
        String instruction
) {
}