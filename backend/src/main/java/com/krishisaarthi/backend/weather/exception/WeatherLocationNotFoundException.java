package com.krishisaarthi.backend.weather.exception;

public class WeatherLocationNotFoundException
        extends WeatherProviderException {

    public WeatherLocationNotFoundException() {
        super("Weather information is unavailable for the saved farmer location");
    }
}