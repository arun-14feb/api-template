package com.spond.weather.api

import ch.qos.logback.classic.Logger
import com.spond.weather.api.db.WeatherForcastCache
import com.spond.weather.api.db.WeatherForecast
import com.spond.weather.api.external.MetClient
import com.spond.weather.api.request.SpondEvent
import com.spond.weather.api.response.WeatherForecastResponse
import com.spond.weather.api.utils.VertxException
import com.spond.weather.api.utils.handleRequest
import io.lettuce.core.RedisClient
import io.lettuce.core.api.sync.RedisCommands
import io.vertx.core.Vertx
import io.vertx.ext.web.Router
import io.vertx.ext.web.handler.BodyHandler
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient
import org.apache.hc.client5.http.impl.classic.HttpClients
import org.slf4j.LoggerFactory.getLogger
import java.time.Instant

fun main() {

    val vertx = Vertx.vertx()
    val router = Router.router(vertx)
    val client = RedisClient.create("redis://localhost:6379")
    val connection = client.connect()
    val redisCommands: RedisCommands<String, String> = connection.sync()

    /**
     * User-Agent is set as per API Terms of Service.
     * */

    val httpClient: CloseableHttpClient = HttpClients.custom()
        .setUserAgent("SpondWeatherApp/1.0 github.com/arun-14feb")
        .build()

    val metApiClient = MetClient(httpClient)
    val weatherCache = WeatherForcastCache(redisCommands)
    val weatherService = WeatherService(weatherCache, metApiClient)

    val log: Logger = getLogger("WeatherApi") as Logger

    router.route().handler(BodyHandler.create())

    router.get("/v1/weather/:eventId/forecast").handler { ctx ->
        // Todo: API authentication and authorization not implemented

        handleRequest(ctx) {
            val eventId = ctx.pathParam("eventId")
                ?: throw VertxException.BadRequestException("Missing eventId in path parameter")

            /**
             * Assuming based on the requirement that the eventId is the unique identifier for the event,
             * and the APP has information about the event's location (latitude and longitude, start and end time)
             * so this service doesn't need to fetch them from some database.
             * */

            val query = ctx.queryParams()
            val lat = query["lat"]?.toDoubleOrNull()
            val lon = query["lon"]?.toDoubleOrNull()
            val start = query["startUtc"]?.let { Instant.parse(it) }
            val end = query["endUtc"]?.let { Instant.parse(it) }

            if (lat == null || lon == null || start == null || end == null) {
                throw VertxException.BadRequestException("Missing or invalid query parameters")
            }

            val event = SpondEvent(
                eventId = eventId,
                lat = lat,
                lon = lon,
                startTimeInUtc = start,
                endTimeInUtc = end
            )

            weatherService.getWeatherForEvent(event).thenAccept { forecast ->
                if (forecast == null) {
                    ctx.response().setStatusCode(204).end()
                } else {
                    val response = Json.encodeToString(forecast.toResponse(event.eventId))
                    ctx.response().putHeader("Content-Type", "application/json").end(response)
                }
            }.exceptionally { ex ->
                ctx.fail(500, ex)
                null
            }
        }
    }

    vertx.createHttpServer()
        .requestHandler(router)
        .listen(8080) { http ->
            if (http.succeeded()) {
                log.info("HTTP server started on port 8080")
            } else {
                log.error("Failed to start HTTP server", http.cause())
            }
        }

    Runtime.getRuntime().addShutdownHook(Thread {
        println("Shutting down Redis and Vert.x...")
        client.close()
        vertx.close()
    })
}

fun WeatherForecast.toResponse(eventId: String): WeatherForecastResponse {
    return WeatherForecastResponse(
        eventId = eventId,
        weatherInCelsius = this.tempInCelsius,
        windSpeedInMs = this.windSpeedInMs,
        forecastTimeInUtc = this.forecastTime
    )
}