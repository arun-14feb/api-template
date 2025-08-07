package com.spond.weather.api.db

import com.spond.weather.api.serializers.InstantSerializer
import kotlinx.serialization.Serializable
import java.time.Instant

@Serializable
class WeatherForecast(
    val tempInCelsius: Double,
    val windSpeedInMs: Double,
    @Serializable(with = InstantSerializer::class)
    val forecastTime: Instant,
)