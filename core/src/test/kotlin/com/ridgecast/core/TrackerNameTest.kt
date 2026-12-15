package com.ridgecast.core

import com.ridgecast.core.name.TrackerNameProblem
import com.ridgecast.core.name.trackerNameInput
import com.ridgecast.core.name.trackerNameProblem
import com.ridgecast.core.request.InvalidRequestException
import com.ridgecast.core.request.Request
import com.ridgecast.core.request.RequestOption
import com.ridgecast.core.request.encodeRequest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import org.junit.jupiter.api.assertThrows

class TrackerNameTest {

    // shared/fixtures/tracker-names.json, which the iOS app runs too

    @TestFactory
    fun `the name field holds the tidied text, cut off at 10 characters`(): List<DynamicTest> =
        cases { case ->
            val field = trackerNameInput(case.text("input"))
            assertEquals(case.text("field"), field)
            assertEquals(field, trackerNameInput(field), "tidying the field's own text must not change it")
        }

    // The form and the encoder must agree, or the form could accept a name that cannot be sent

    @TestFactory
    fun `a name is sent exactly when the form finds no problem`(): List<DynamicTest> =
        cases { case ->
            val name = case.text("field")
            val request = Request(44.0512, -123.0921, setOf(RequestOption.TRACK_ALERTS), trackerHours = 24, trackerName = name)
            assertEquals(problem(case), trackerNameProblem(name))
            if ("sent" in case) {
                assertEquals("RC1 44.0512 -123.0921 0001 24 1 " + case.text("sent"), encodeRequest(request))
            } else {
                assertThrows<InvalidRequestException> { encodeRequest(request) }
            }
        }

    @Test
    fun `a name over 10 characters that skipped the field is too long, not cut off`() {
        assertEquals(TrackerNameProblem.TooLong, trackerNameProblem("ABCDEFGHIJK"))
    }

    private fun cases(check: (JsonObject) -> Unit): List<DynamicTest> =
        fixtureCases("tracker-names.json").map { case -> DynamicTest.dynamicTest(case.text("name")) { check(case) } }

    private fun problem(case: JsonObject): TrackerNameProblem? = when (case["error"]?.jsonPrimitive?.content) {
        null -> null
        "empty" -> TrackerNameProblem.Empty
        "invalid_character" -> TrackerNameProblem.InvalidCharacter(case.text("character"))
        else -> error("unknown error in fixture: $case")
    }

    private fun JsonObject.text(key: String): String = getValue(key).jsonPrimitive.content
}
