package com.krishisaarthi.backend.weather.dto;

import java.time.Instant;
import java.util.List;

public record WeatherSummaryResponse(
        WeatherLocationResponse location,
        CurrentWeatherResponse current,
        List<DailyForecastResponse> forecast,
        List<WeatherAlertResponse> alerts,
        String source,
        String attribution,
        Instant retrievedAt
) {
}