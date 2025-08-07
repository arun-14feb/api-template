package com.spond.weather.api

import com.spond.weather.api.db.WeatherForcastCache
import com.spond.weather.api.db.WeatherForecast
import com.spond.weather.api.external.MetClient
import com.spond.weather.api.request.SpondEvent
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.concurrent.CompletableFuture

/**
 * This service handles weather forecasts for Spond events.
 * getWeatherForEvent retrieves the weather forecast for a given event. For a valid event, it checks the cache first.
 * */
class WeatherService(
    private val cache: WeatherForcastCache,
    private val metClient: MetClient
) {
    fun getWeatherForEvent(event: SpondEvent, now: Instant = Instant.now()): CompletableFuture<WeatherForecast?> {

        if (event.startTimeInUtc.isAfter(now.plus(7, ChronoUnit.DAYS)))
            return CompletableFuture.completedFuture(null)
        if (event.lat == 0.0 && event.lon == 0.0)
            return CompletableFuture.completedFuture(null)

        val cached = cache.getForecast(event.eventId)
        if (cached != null) return CompletableFuture.completedFuture(cached)

        return metClient.fetchForecast(event.lat, event.lon).thenApply { forecast ->
            if (forecast != null) {
                cache.saveForecast(event.eventId, forecast)
            }
            forecast
        }
    }
}