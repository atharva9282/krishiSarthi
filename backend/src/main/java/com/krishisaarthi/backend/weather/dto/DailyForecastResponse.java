package com.krishisaarthi.backend.weather.dto;

public record DailyForecastResponse(
        String date,
        Double minimumTemperatureC,
        Double maximumTemperatureC,
        Double averageTemperatureC,
        Double totalPrecipitationMm,
        Integer chanceOfRainPercent,
        Double averageHumidityPercent,
        String condition,
        String iconUrl,
        Double uvIndex
) {
}