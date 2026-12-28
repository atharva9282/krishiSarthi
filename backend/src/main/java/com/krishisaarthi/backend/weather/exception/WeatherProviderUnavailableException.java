package com.krishisaarthi.backend.weather.exception;

public class WeatherProviderUnavailableException
        extends WeatherProviderException {

    public WeatherProviderUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}