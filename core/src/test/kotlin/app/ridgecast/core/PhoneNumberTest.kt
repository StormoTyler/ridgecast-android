package app.ridgecast.core

import app.ridgecast.core.phone.PhoneNumberText
import app.ridgecast.core.phone.parsePhoneNumber
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.TestFactory

class PhoneNumberTest {

    // shared/fixtures/phone-numbers.json, which the iOS app runs too

    @TestFactory
    fun `a number is read in full or not at all`(): List<DynamicTest> =
        fixtureCases("phone-numbers.json").map { case ->
            DynamicTest.dynamicTest(case.text("name")) {
                val read = parsePhoneNumber(case.text("input"))
                assertEquals(expected(case), read)
                // the number it gives must be read as itself
                if (read is PhoneNumberText.Valid) assertEquals(read, parsePhoneNumber(read.number))
            }
        }

    private fun expected(case: JsonObject): PhoneNumberText = when (case["error"]?.jsonPrimitive?.content) {
        null -> PhoneNumberText.Valid(case.text("number"))
        "empty" -> PhoneNumberText.Empty
        "invalid_number" -> PhoneNumberText.InvalidNumber
        "invalid_character" -> PhoneNumberText.InvalidCharacter(case.text("character"))
        else -> error("unknown error in fixture: $case")
    }

    private fun JsonObject.text(key: String): String = getValue(key).jsonPrimitive.content
}
