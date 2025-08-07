package com.spond.weather.api.external

import ch.qos.logback.classic.Logger
import com.spond.weather.api.db.WeatherForecast
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.apache.hc.client5.http.classic.methods.HttpGet
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient
import org.apache.hc.core5.net.URIBuilder
import org.slf4j.LoggerFactory.getLogger
import java.time.Duration
import java.time.Instant
import java.util.concurrent.CompletableFuture

open class MetClient(
    private val client: CloseableHttpClient
) {

    private val logger = getLogger("MetClient") as Logger

    /**
     * The response parsing logic generated using an AI agent
     * */
    open fun fetchForecast(lat: Double, lon: Double): CompletableFuture<WeatherForecast?> = CompletableFuture.supplyAsync {
        try {
            val uri = URIBuilder("https://api.met.no/weatherapi/locationforecast/2.0/compact")
                .addParameter("lat", lat.toString())
                .addParameter("lon", lon.toString())
                .build()

            val request = HttpGet(uri)
            client.execute(request).use { response ->
                if (response.code != 200) return@supplyAsync null

                val body = response.entity.content.reader().readText()
                val json = Json.parseToJsonElement(body).jsonObject

                logger.info("api response from met {} ", json)

                val series = json["properties"]
                    ?.jsonObject?.get("timeseries")
                    ?.jsonArray
                    ?: return@supplyAsync null

                val now = Instant.now()
                val closest = series.minByOrNull {
                    val time = Instant.parse(it.jsonObject["time"]!!.jsonPrimitive.content)
                    Duration.between(now, time).abs()
                } ?: return@supplyAsync null

                val details = closest.jsonObject["data"]
                    ?.jsonObject?.get("instant")
                    ?.jsonObject?.get("details")
                    ?.jsonObject
                    ?: return@supplyAsync null

                WeatherForecast(
                    tempInCelsius = details["air_temperature"]!!.jsonPrimitive.double,
                    windSpeedInMs = details["wind_speed"]!!.jsonPrimitive.double,
                    forecastTime = Instant.parse(closest.jsonObject["time"]!!.jsonPrimitive.content)
                )
            }
        } catch (e: Exception) {
            throw RuntimeException("Failed to fetch forecast", e)
        }
    }
}