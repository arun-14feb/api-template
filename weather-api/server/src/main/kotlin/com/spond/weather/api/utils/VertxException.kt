package com.spond.weather.api.utils

object VertxException {
    class BadRequestException(
        message: String = "Invalid request",
        throwable: Throwable? = null,
    ) : Exception(message, throwable)
}