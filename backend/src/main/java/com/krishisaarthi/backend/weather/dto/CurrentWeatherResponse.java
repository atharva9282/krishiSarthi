package com.krishisaarthi.backend.weather.dto;

public record CurrentWeatherResponse(
        Double temperatureC,
        Double feelsLikeC,
        Integer humidityPercent,
        Double windSpeedKph,
        String windDirection,
        Double pressureMb,
        Double precipitationMm,
        Double uvIndex,
        String condition,
        String iconUrl,
        String observedAt
) {
}