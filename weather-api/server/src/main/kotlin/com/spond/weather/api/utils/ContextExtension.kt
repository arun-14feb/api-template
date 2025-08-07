package com.spond.weather.api.utils

import io.vertx.ext.web.RoutingContext

fun handleRequest(ctx: RoutingContext, handler: () -> Unit) {
    try {
        handler()
    } catch (e: VertxException.BadRequestException) {
        ctx.response().setStatusCode(400).end(e.message)
    } catch (e: Exception) {
        e.printStackTrace()
        ctx.response().setStatusCode(500).end("Internal server error")
    }
}