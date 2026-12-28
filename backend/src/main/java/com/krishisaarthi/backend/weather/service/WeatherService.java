package com.krishisaarthi.backend.weather.service;

import com.krishisaarthi.backend.common.exception.ResourceNotFoundException;
import com.krishisaarthi.backend.farmer.entity.FarmerProfile;
import com.krishisaarthi.backend.farmer.repository.FarmerProfileRepository;
import com.krishisaarthi.backend.weather.client.WeatherApiClient;
import com.krishisaarthi.backend.weather.dto.*;
import com.krishisaarthi.backend.weather.exception.WeatherProviderException;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;


@Service
public class WeatherService {

    private static final int FORECAST_DAYS = 3;

    private final FarmerProfileRepository farmerProfileRepository;
    private final WeatherApiClient weatherApiClient;

    public WeatherService(FarmerProfileRepository farmerProfileRepository, WeatherApiClient weatherApiClient) {
        this.farmerProfileRepository = farmerProfileRepository;
        this.weatherApiClient = weatherApiClient;
    }

    public WeatherSummaryResponse getWeatherSummary(UUID userId)
    {
        FarmerProfile profile = farmerProfileRepository.findByUser_Id(userId)
                .orElseThrow(()->new ResourceNotFoundException(
                        "Farmer profile not found. Please complete your profile first."
                ));

        String locationQuery = buildLocationQuery(profile);

        JsonNode root = weatherApiClient.getForecast(locationQuery, FORECAST_DAYS);

        JsonNode locationNode = root.path("location");
        JsonNode currentNode = root.path("current");
        JsonNode forecastNode = root.path("forecast").path("forecastday");

        if (locationNode.isMissingNode()
                || currentNode.isMissingNode()
                || !forecastNode.isArray()
                || forecastNode.isEmpty()) {

            throw new WeatherProviderException(
                    "Weather provider returned incomplete weather information"
            );
        }

        WeatherLocationResponse location = mapLocation(profile, locationNode);
        CurrentWeatherResponse current = mapCurrentWeather(currentNode);
        List<DailyForecastResponse> forecast = mapForecast(forecastNode);
        List<WeatherAlertResponse> alerts = mapAlerts(root.path("alerts").path("alert"));

        return new WeatherSummaryResponse(
                location,
                current,
                forecast,
                alerts,
                "WeatherAPI.com",
                "Weather data provided by WeatherAPI.com",
                Instant.now()
        );


    }

    public String buildLocationQuery(FarmerProfile profile)
    {
        return String.join(
                ", ",
                profile.getDistrict(),
                profile.getState(),
                "India"
        );

    }

    private WeatherLocationResponse mapLocation(
            FarmerProfile profile,
            JsonNode node
    ) {
        return new WeatherLocationResponse(
                profile.getVillage(),
                profile.getDistrict(),
                profile.getState(),
                text(node, "name"),
                text(node, "region"),
                text(node, "country"),
                text(node, "localtime")
        );
    }

    private CurrentWeatherResponse mapCurrentWeather(JsonNode node) {

        JsonNode conditionNode = node.path("condition");

        return new CurrentWeatherResponse(
                decimal(node, "temp_c"),
                decimal(node, "feelslike_c"),
                integer(node, "humidity"),
                decimal(node, "wind_kph"),
                text(node, "wind_dir"),
                decimal(node, "pressure_mb"),
                decimal(node, "precip_mm"),
                decimal(node, "uv"),
                text(conditionNode, "text"),
                normalizeIcon(text(conditionNode, "icon")),
                text(node, "last_updated")
        );
    }

    private List<DailyForecastResponse> mapForecast(JsonNode forecastNode) {

        List<DailyForecastResponse> result = new ArrayList<>();

        for (JsonNode dayNode : forecastNode) {

            JsonNode day = dayNode.path("day");
            JsonNode condition = day.path("condition");

            result.add(
                    new DailyForecastResponse(
                            text(dayNode, "date"),
                            decimal(day, "mintemp_c"),
                            decimal(day, "maxtemp_c"),
                            decimal(day, "avgtemp_c"),
                            decimal(day, "totalprecip_mm"),
                            integer(day, "daily_chance_of_rain"),
                            decimal(day, "avghumidity"),
                            text(condition, "text"),
                            normalizeIcon(text(condition, "icon")),
                            decimal(day, "uv")
                    )
            );
        }

        return List.copyOf(result);
    }

    private List<WeatherAlertResponse> mapAlerts(JsonNode alertNode) {

        if (!alertNode.isArray()) {
            return List.of();
        }

        List<WeatherAlertResponse> result = new ArrayList<>();

        for (JsonNode alert : alertNode) {

            result.add(
                    new WeatherAlertResponse(
                            text(alert, "headline"),
                            text(alert, "event"),
                            text(alert, "severity"),
                            text(alert, "areas"),
                            text(alert, "effective"),
                            text(alert, "expires"),
                            text(alert, "desc"),
                            text(alert, "instruction")
                    )
            );
        }

        return List.copyOf(result);
    }

    private String text(JsonNode node, String field) {

        JsonNode value = node.path(field);

        if (value.isMissingNode() || value.isNull()) {
            return null;
        }

        return value.asText();
    }

    private Double decimal(JsonNode node, String field) {

        JsonNode value = node.path(field);

        if (!value.isNumber()) {
            return null;
        }

        return value.doubleValue();
    }

    private Integer integer(JsonNode node, String field) {

        JsonNode value = node.path(field);

        if (!value.isIntegralNumber()) {
            return null;
        }

        return value.intValue();
    }

    private String normalizeIcon(String icon) {

        if (icon == null || icon.isBlank()) {
            return null;
        }

        if (icon.startsWith("//")) {
            return "https:" + icon;
        }

        return icon;
    }


}
