package com.spond.weather.api.response

import com.spond.weather.api.serializers.InstantSerializer
import kotlinx.serialization.Serializable
import java.time.Instant

@Serializable
data class WeatherForecastResponse(
    val eventId: String,
    val weatherInCelsius: Double,
    val windSpeedInMs: Double,
    @Serializable(with = InstantSerializer::class)
    val forecastTimeInUtc: Instant,
)
