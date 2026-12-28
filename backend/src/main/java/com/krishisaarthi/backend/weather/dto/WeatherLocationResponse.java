package com.krishisaarthi.backend.weather.dto;

public record WeatherLocationResponse(
        String village,
        String district,
        String state,
        String providerLocation,
        String providerRegion,
        String country,
        String localTime
) {
}