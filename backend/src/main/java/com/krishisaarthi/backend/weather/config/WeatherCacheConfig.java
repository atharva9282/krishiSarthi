package com.krishisaarthi.backend.weather.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration(proxyBeanMethods = false)
@EnableCaching
public class WeatherCacheConfig {

    @Bean
    public CacheManager weatherCacheManager()
    {
        CaffeineCacheManager cacheManager = new CaffeineCacheManager("weatherForecast");

        cacheManager.setCaffeine(
                Caffeine.newBuilder()
                        .maximumSize(500)
                        .expireAfterWrite(Duration.ofMinutes(30))
        );

        return cacheManager;
    }
}
