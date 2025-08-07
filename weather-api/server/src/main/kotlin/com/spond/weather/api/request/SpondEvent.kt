package com.spond.weather.api.request

import com.spond.weather.api.serializers.InstantSerializer
import kotlinx.serialization.Serializable
import java.time.Instant

@Serializable
data class SpondEvent(
    val eventId: String,
    val lat: Double,
    val lon: Double,
    @Serializable(with = InstantSerializer::class)
    val startTimeInUtc: Instant,
    @Serializable(with = InstantSerializer::class)
    val endTimeInUtc: Instant
)
