package com.ridgecast.core.request

import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/** The local time at the location when the server sends daily forecasts. */
val DAILY_FORECAST_TIME: LocalTime = LocalTime.of(6, 0)

/**
 * The first [DAILY_FORECAST_TIME] in [zone] after [now]. At exactly 6 AM, that is tomorrow's.
 *
 * Daylight saving time is handled: the result is 6 AM on the location's clock, whether that day's
 * offset is standard or daylight time.
 */
fun nextDailyForecast(now: Instant, zone: ZoneId): Instant {
    val sameDay = ZonedDateTime.of(now.atZone(zone).toLocalDate(), DAILY_FORECAST_TIME, zone)
    val forecast = if (sameDay.toInstant() > now) sameDay else sameDay.plusDays(1)
    return forecast.toInstant()
}

/**
 * The fewest whole hours a tracker that starts at [now] must last to reach [nextDailyForecast],
 * from 1 to 25. One that ends exactly at the forecast reaches it.
 *
 * The app cannot know when the request will actually reach the server, so it counts from when the
 * request is made.
 */
fun hoursToNextDailyForecast(now: Instant, zone: ZoneId): Int {
    val wait = Duration.between(now, nextDailyForecast(now, zone))
    val wholeHours = wait.toHours().toInt()
    return if (Duration.ofHours(wholeHours.toLong()) < wait) wholeHours + 1 else wholeHours
}
