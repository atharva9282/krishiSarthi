package com.krishisaarthi.backend.weather;

import com.krishisaarthi.backend.common.exception.ResourceNotFoundException;
import com.krishisaarthi.backend.farmer.repository.FarmerProfileRepository;
import com.krishisaarthi.backend.weather.client.WeatherApiClient;
import com.krishisaarthi.backend.weather.service.WeatherService;

import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class WeatherServiceTest {

    @Test
    void shouldRejectFarmerWithoutProfile() {

        FarmerProfileRepository repository =
                mock(FarmerProfileRepository.class);

        WeatherApiClient client =
                mock(WeatherApiClient.class);

        WeatherService service =
                new WeatherService(repository, client);

        UUID userId = UUID.randomUUID();

        when(repository.findByUser_Id(userId))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> service.getWeatherSummary(userId)
        );

        verifyNoInteractions(client);
    }
}