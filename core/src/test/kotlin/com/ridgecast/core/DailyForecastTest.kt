package com.ridgecast.core

import com.ridgecast.core.request.hoursToNextDailyForecast
import com.ridgecast.core.request.nextDailyForecast
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId

// Whole forms with a daily forecast are in shared/fixtures/forms.json, run by RequestValidatorTest.
class DailyForecastTest {

    @Test
    fun `the next daily forecast is 6 AM on the location's clock on both sides of a clock change`() {
        // the evening before Denver springs forward: 6 AM the next morning is daylight time
        assertEquals(at("2026-03-08T06:00:00-06:00"), nextDailyForecast(at("2026-03-07T18:00:00-07:00"), DENVER))
        // the evening before Denver falls back: 6 AM the next morning is standard time
        assertEquals(at("2026-11-01T06:00:00-07:00"), nextDailyForecast(at("2026-10-31T18:00:00-06:00"), DENVER))
    }

    @Test
    fun `the next daily forecast is today's until 6 AM, then tomorrow's`() {
        assertEquals(at("2026-06-15T06:00:00-06:00"), nextDailyForecast(at("2026-06-15T05:59:59-06:00"), DENVER))
        assertEquals(at("2026-06-16T06:00:00-06:00"), nextDailyForecast(at("2026-06-15T06:00:00-06:00"), DENVER))
    }

    @Test
    fun `a part of an hour counts as a whole one`() {
        assertEquals(1, hoursToNextDailyForecast(at("2026-06-15T05:59:59-06:00"), DENVER))
        assertEquals(1, hoursToNextDailyForecast(at("2026-06-15T05:00:00-06:00"), DENVER))
        assertEquals(2, hoursToNextDailyForecast(at("2026-06-15T04:59:59.999-06:00"), DENVER))
        assertEquals(24, hoursToNextDailyForecast(at("2026-06-15T06:00:00-06:00"), DENVER))
    }

    @Test
    fun `the wait is 23 or 25 hours across a clock change`() {
        assertEquals(23, hoursToNextDailyForecast(at("2026-03-07T06:00:00-07:00"), DENVER))
        assertEquals(25, hoursToNextDailyForecast(at("2026-10-31T06:00:00-06:00"), DENVER))
    }

    private companion object {
        val DENVER: ZoneId = ZoneId.of("America/Denver")

        fun at(text: String): Instant = OffsetDateTime.parse(text).toInstant()
    }
}
