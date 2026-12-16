package app.ridgecast.core

import app.ridgecast.core.location.Coordinate
import app.ridgecast.core.location.CoordinateProblem
import app.ridgecast.core.location.CoordinateText
import app.ridgecast.core.location.coveredLocation
import app.ridgecast.core.location.parseCoordinateText
import app.ridgecast.core.request.Request
import app.ridgecast.core.request.encodeRequest
import app.ridgecast.core.timezone.parseTimeZoneData
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory

class CoordinateParserTest {

    // shared/fixtures/coordinates.json, which the iOS app runs too

    @TestFactory
    fun `coordinate text is read exactly or rejected`(): List<DynamicTest> =
        fixtureCases("coordinates.json").map { case ->
            DynamicTest.dynamicTest(case.getValue("name").jsonPrimitive.content) {
                assertEquals(expected(case), parseCoordinateText(case.getValue("input").jsonPrimitive.content))
            }
        }

    // Typed text all the way to the message, since a mistake between the steps sends the wrong area

    @Test
    fun `a pasted pair reaches the message unchanged`() {
        listOf("45.3735, \u2212121.6959", "45.3735 -121.6959").forEach { text ->
            val pair = parseCoordinateText(text) as CoordinateText.LatLonPair
            val location = requireNotNull(coveredLocation(usTimeZones, pair.coordinate))
            val request = Request(location.coordinate.latitude, location.coordinate.longitude)
            assertEquals("RC1 45.3735 -121.6959 0000 0 1", encodeRequest(request), text)
        }
    }

    @Test
    fun `pairs the user did not mean are read but not accepted as locations`() {
        // swapped, missing minus sign, decimal comma, space for a period, degrees and minutes
        listOf("-121.6959 45.3735", "45.3735 121.6959", "45,3735", "45 3735", "45 22.41").forEach { text ->
            val pair = parseCoordinateText(text) as CoordinateText.LatLonPair
            assertNull(coveredLocation(usTimeZones, pair.coordinate), text)
        }
    }

    private fun expected(case: JsonObject): CoordinateText = when {
        "number" in case -> CoordinateText.SingleNumber(case.getValue("number").jsonPrimitive.double)
        "pair" in case -> {
            val (latitude, longitude) = case.getValue("pair").jsonArray.map { it.jsonPrimitive.double }
            CoordinateText.LatLonPair(Coordinate(latitude, longitude))
        }
        "empty" in case -> CoordinateText.Empty
        else -> CoordinateText.Invalid(
            CoordinateProblem.valueOf(case.getValue("error").jsonPrimitive.content.uppercase()),
            case["character"]?.jsonPrimitive?.content,
        )
    }

    private companion object {
        val usTimeZones by lazy { parseTimeZoneData(sharedFile("timezones/us-timezones.json").readText()) }
    }
}
