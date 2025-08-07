package com.spond.weather.api

import com.spond.weather.api.db.WeatherForcastCache
import com.spond.weather.api.db.WeatherForecast
import com.spond.weather.api.external.MetClient
import com.spond.weather.api.request.SpondEvent
import io.kotest.core.spec.style.FreeSpec
import io.kotest.matchers.shouldBe
import io.lettuce.core.RedisClient
import io.mockk.every
import io.mockk.mockk
import org.testcontainers.containers.GenericContainer
import org.testcontainers.containers.wait.strategy.Wait
import org.testcontainers.utility.DockerImageName
import java.time.Instant
import java.util.concurrent.CompletableFuture
import java.util.concurrent.atomic.AtomicInteger

class WeatherServiceTest : FreeSpec({

    val redisContainer = GenericContainer(DockerImageName.parse("redis:6.2.6"))
        .withExposedPorts(6379)
        .waitingFor(Wait.forListeningPort())

    redisContainer.start()

    val redisClient = RedisClient
        .create("redis://${redisContainer.host}:${redisContainer.getMappedPort(6379)}")

    val redisCache = redisClient.connect().sync()
    val mockMetClient = mockk<MetClient>()

    val fakeForecast = WeatherForecast(
        tempInCelsius = 25.0,
        windSpeedInMs = 5.0,
        forecastTime = Instant.now()
    )

    every { mockMetClient.fetchForecast(any(), any()) } answers {
        CompletableFuture.completedFuture(fakeForecast)
    }

    val weatherForcastCache = WeatherForcastCache(redisCache)
    val weatherService = WeatherService(weatherForcastCache, mockMetClient)

    afterSpec {
        redisClient.shutdown()
        redisContainer.stop()
    }

    "WeatherService" - {
        "should return forecast for valid event within 7 days" {
            val event = SpondEvent(
                eventId = "event1",
                lat = 59.91,
                lon = 10.75,
                startTimeInUtc = Instant.now().plusSeconds(3600),
                endTimeInUtc = Instant.now().plusSeconds(7200)
            )

            val forecast = weatherService.getWeatherForEvent(event).get()
            forecast shouldBe fakeForecast
        }

        "should not fetch from api if forecast is cached" {
            val event = SpondEvent(
                eventId = "saved_event",
                lat = 59.91,
                lon = 10.75,
                startTimeInUtc = Instant.now().plusSeconds(3600),
                endTimeInUtc = Instant.now().plusSeconds(7200)
            )

            val cachedForecast = WeatherForecast(
                tempInCelsius = 30.0,
                windSpeedInMs = 10.0,
                forecastTime = Instant.now()
            )

            weatherForcastCache.saveForecast(event.eventId, cachedForecast)

            val forecast = weatherService.getWeatherForEvent(event).get()
            forecast?.tempInCelsius shouldBe 30.0
            forecast?.windSpeedInMs shouldBe 10.0
        }

        "should return null for event outside 7 days" {
            val event = SpondEvent(
                eventId = "event1",
                lat = 59.91,
                lon = 10.75,
                startTimeInUtc = Instant.now().plusSeconds(8 * 24 * 3600),
                endTimeInUtc = Instant.now().plusSeconds(8 * 24 * 3600 + 3600)
            )

            val forecast = weatherService.getWeatherForEvent(event).get()
            forecast shouldBe null
        }

        "should return null for event with invalid location" {
            val event = SpondEvent(
                eventId = "event1",
                lat = 0.0,
                lon = 0.0,
                startTimeInUtc = Instant.now().plusSeconds(3600),
                endTimeInUtc = Instant.now().plusSeconds(7200)
            )

            val forecast = weatherService.getWeatherForEvent(event).get()
            forecast shouldBe null
        }
    }
})