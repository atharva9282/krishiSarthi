package com.krishisaarthi.backend.weather.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.net.URI;
import java.time.Duration;

@ConfigurationProperties(prefix = "app.integrations.weatherapi")
public record WeatherApiProperties(
        URI baseUrl,
        String apiKey,
        Duration connectTimeout,
        Duration readTimeout
) {
}
