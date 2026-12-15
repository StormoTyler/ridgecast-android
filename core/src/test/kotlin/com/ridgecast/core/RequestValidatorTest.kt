package com.ridgecast.core

import com.ridgecast.core.name.TrackerNameProblem
import com.ridgecast.core.request.FormCheck
import com.ridgecast.core.request.FormProblem
import com.ridgecast.core.request.InvalidRequestException
import com.ridgecast.core.request.Request
import com.ridgecast.core.request.RequestForm
import com.ridgecast.core.request.RequestOption
import com.ridgecast.core.request.checkForm
import com.ridgecast.core.request.encodeRequest
import com.ridgecast.core.timezone.parseTimeZoneData
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import java.time.Instant
import java.time.OffsetDateTime

class RequestValidatorTest {

    // shared/fixtures/forms.json, which the iOS app runs too

    @TestFactory
    fun `a form gives its message or its problems`(): List<DynamicTest> =
        fixtureCases("forms.json").map { case ->
            DynamicTest.dynamicTest(case.text("name")) {
                when (val check = checkForm(form(case.getValue("form").jsonObject), usTimeZones, now(case))) {
                    is FormCheck.Ready -> {
                        assertEquals(case["message"]?.jsonPrimitive?.content, encodeRequest(check.request))
                        assertEquals(case["zone"]?.jsonPrimitive?.content, check.zoneId.id)
                    }
                    is FormCheck.NotReady -> {
                        val expected = case["problems"]?.jsonArray?.map { it.jsonObject }?.map { problem ->
                            listOfNotNull(problem.text("field"), problem.text("problem"), (problem["character"] ?: problem["minimum_hours"])?.jsonPrimitive?.content)
                        }
                        assertEquals(expected, check.problems.map(::describe))
                    }
                }
            }
        }

    // A form that is ready but cannot be encoded would show the user an error with no field to fix,
    // and one that could be encoded but is not ready would block a valid request

    @Test
    fun `a form is ready exactly when the encoder accepts its values`() {
        // an hour reaches the next 6 AM here, so the daily forecast check, which the encoder lacks, never applies
        val now = OffsetDateTime.parse("2026-06-15T05:30:00-07:00").toInstant()
        val optionSets = RequestOption.entries.map { setOf(it) } +
            listOf(emptySet(), RequestOption.entries.toSet(), setOf(RequestOption.TRACK_AVY, RequestOption.NO_FORECAST))
        var ready = 0
        var notReady = 0
        for (options in optionSets) for (hours in listOf(-1, 0, 1, 24, 168, 169)) for (days in -1..4) for (name in listOf("", " ", "Camp", "ABCDEFGHIJ", "ABCDEFGHIJK", "a_b")) {
            val form = RequestForm("45.3735, -121.6959", options, hours.toString(), days, name)
            val direct = try {
                encodeRequest(Request(45.3735, -121.6959, options, hours, days, name))
            } catch (_: InvalidRequestException) {
                null
            }
            val check = checkForm(form, usTimeZones, now)
            assertEquals(direct, (check as? FormCheck.Ready)?.let { encodeRequest(it.request) }, form.toString())
            if (check is FormCheck.NotReady) assertTrue(check.problems.isNotEmpty(), form.toString())
            if (check is FormCheck.Ready) ready++ else notReady++
        }
        assertTrue(ready > 0 && notReady > 0)
    }

    /** When the form is checked. Only cases with a daily forecast depend on it, and they must state it. */
    private fun now(case: JsonObject): Instant {
        val options = case.getValue("form").jsonObject["options"]?.jsonArray.orEmpty().map { it.jsonPrimitive.content }
        check("now" in case || "daily_forecast" !in options) { "fixture case needs now: ${case.text("name")}" }
        return case["now"]?.jsonPrimitive?.content?.let { OffsetDateTime.parse(it).toInstant() } ?: Instant.EPOCH
    }

    private fun form(json: JsonObject) = RequestForm(
        coordinates = json["coordinates"]?.jsonPrimitive?.content.orEmpty(),
        options = json["options"]?.jsonArray.orEmpty().map { option ->
            RequestOption.fromFieldName(option.jsonPrimitive.content) ?: error("unknown option in fixture: $option")
        }.toSet(),
        trackerHours = json["tracker_hours"]?.jsonPrimitive?.content.orEmpty(),
        forecastDays = json["forecast_days"]?.jsonPrimitive?.int ?: 1,
        trackerName = json["tracker_name"]?.jsonPrimitive?.content.orEmpty(),
    )

    /** The problem as the fixture writes it: field, problem, and the character or minimum hours if there is one. */
    private fun describe(problem: FormProblem): List<String> = when (problem) {
        FormProblem.MissingCoordinates -> listOf("coordinates", "missing")
        FormProblem.OnlyOneCoordinate -> listOf("coordinates", "only_one")
        is FormProblem.InvalidCoordinates ->
            listOfNotNull("coordinates", problem.reason.problem.name.lowercase(), problem.reason.character)
        FormProblem.OutsideCoverage -> listOf("coordinates", "outside_coverage")
        FormProblem.MissingTrackerHours -> listOf("tracker_hours", "missing")
        FormProblem.InvalidTrackerHours -> listOf("tracker_hours", "invalid")
        is FormProblem.EndsBeforeDailyForecast ->
            listOf("tracker_hours", "ends_before_daily_forecast", problem.minimumHours.toString())
        FormProblem.InvalidForecastDays -> listOf("forecast_days", "invalid")
        is FormProblem.InvalidTrackerName -> when (val reason = problem.reason) {
            TrackerNameProblem.Empty -> listOf("tracker_name", "missing")
            TrackerNameProblem.TooLong -> listOf("tracker_name", "too_long")
            is TrackerNameProblem.InvalidCharacter -> listOf("tracker_name", "invalid_character", reason.character)
        }
    }

    private fun JsonObject.text(key: String): String = getValue(key).jsonPrimitive.content

    private companion object {
        val usTimeZones by lazy { parseTimeZoneData(sharedFile("timezones/us-timezones.json").readText()) }
    }
}
