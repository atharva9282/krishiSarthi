package com.krishisaarthi.backend.weather.exception;

public class WeatherQuotaExceededException
        extends WeatherProviderException {

    public WeatherQuotaExceededException() {
        super("Weather service usage limit has been reached");
    }
}