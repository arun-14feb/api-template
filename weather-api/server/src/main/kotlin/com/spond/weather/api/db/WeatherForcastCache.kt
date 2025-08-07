package com.spond.weather.api.db

import io.lettuce.core.api.sync.RedisCommands
import java.time.Instant

/**
 * This class stores and retrieves weather forecasts for Spond events in Redis. Using a hash structure.
 * And with a TTL of 2 hours based on the requirement.
 * */
class WeatherForcastCache(
    private val redis: RedisCommands<String, String>,
) {
    companion object {
        private const val TTL_SECONDS = 7200.toLong() // 2 hours in seconds
    }

    fun getForecast(eventId: String): WeatherForecast? {
        val map = redis.hgetall("event:$eventId")
        if (map.isEmpty()) return null

        val forecastTime = Instant.parse(map["forecastTime"])
        if (forecastTime.isBefore(Instant.now().minusSeconds(TTL_SECONDS))) return null

        return WeatherForecast(
            tempInCelsius = map["temperature"]?.toDoubleOrNull() ?: return null,
            windSpeedInMs = map["windSpeed"]?.toDoubleOrNull() ?: return null,
            forecastTime = forecastTime
        )
    }

    fun saveForecast(eventId: String, forecast: WeatherForecast) {
        redis.hset("event:$eventId", mapOf(
            "temperature" to forecast.tempInCelsius.toString(),
            "windSpeed" to forecast.windSpeedInMs.toString(),
            "forecastTime" to forecast.forecastTime.toString()
        ))
        redis.expire("event:$eventId", 7200)
    }
}