package com.krishisaarthi.backend.weather.client;

import com.krishisaarthi.backend.weather.config.WeatherApiProperties;
import com.krishisaarthi.backend.weather.exception.WeatherLocationNotFoundException;
import com.krishisaarthi.backend.weather.exception.WeatherProviderException;
import com.krishisaarthi.backend.weather.exception.WeatherProviderUnavailableException;
import com.krishisaarthi.backend.weather.exception.WeatherQuotaExceededException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class WeatherApiClient {

    private static final int MAX_FREE_FORECAST_DAYS = 3;
    private final RestClient restClient;
    private final WeatherApiProperties properties;

    private final ObjectMapper objectMapper;

    public WeatherApiClient(@Qualifier("weatherApiRestClient") RestClient weatherApiRestClient,
                            WeatherApiProperties properties, ObjectMapper objectMapper) {
        this.restClient = weatherApiRestClient;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Cacheable(
            cacheNames = "weatherForecast",
            key = "#location.trim().toLowerCase() + ':' + #days",
            unless = "#result == null"
    )
    public JsonNode getForecast(String location, int days)
    {

        if (properties.apiKey() == null || properties.apiKey().isBlank()) {
            throw new WeatherProviderException("WeatherAPI integration is not configured");
        }

        if (location == null || location.isBlank()) {
            throw new IllegalArgumentException("Location is required");
        }

        if (days < 1 || days > MAX_FREE_FORECAST_DAYS) {
            throw new IllegalArgumentException("Forecast days must be between 1 and 3 on the configured free plan");
        }

        try {
            JsonNode response = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/forecast.json")
                            .queryParam("key", properties.apiKey())
                            .queryParam("q", location)
                            .queryParam("days", days)
                            .queryParam("aqi", "no")
                            .queryParam("alerts", "yes")
                            .build())
                    .retrieve()
                    .body(JsonNode.class);

            if (response == null || response.has("error")) {
                throw new WeatherProviderException(
                        "Weather provider returned an invalid response"
                );
            }

            return response;
        } catch (RestClientResponseException exception) {

        int providerCode = extractProviderErrorCode(
                exception.getResponseBodyAsString()
        );

        if (providerCode == 1006) {
            throw new WeatherLocationNotFoundException();
        }

        if (providerCode == 2007 || providerCode == 2011) {
            throw new WeatherQuotaExceededException();
        }

        if (providerCode == 2012
                || exception.getStatusCode().value() == 429
                || exception.getStatusCode().is5xxServerError()) {

            throw new WeatherProviderUnavailableException(
                    "Weather provider is temporarily unavailable",
                    exception
            );
        }

        throw new WeatherProviderException(
                "Weather provider request failed",
                exception
        );

    } catch (ResourceAccessException exception) {

        throw new WeatherProviderUnavailableException(
                "Unable to connect to the weather provider",
                exception
        );
    }

    }


    private int extractProviderErrorCode(String responseBody) {

        try {
            JsonNode root = objectMapper.readTree(responseBody);
            JsonNode code = root.path("error").path("code");

            return code.isIntegralNumber()
                    ? code.intValue()
                    : -1;

        } catch (JacksonException exception) {
            return -1;
        }
    }

}
