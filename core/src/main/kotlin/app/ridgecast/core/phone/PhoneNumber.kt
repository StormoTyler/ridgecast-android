package app.ridgecast.core.phone

import app.ridgecast.core.text.firstCharacterNotIn
import app.ridgecast.core.text.plainText

/** What the text of the phone number box holds, from [parsePhoneNumber]. */
sealed interface PhoneNumberText {
    data object Empty : PhoneNumberText

    /** [number] is a plus sign, the country code and the rest, with digits only: "+18886880230". */
    data class Valid(val number: String) : PhoneNumberText

    /** [character] is the first one that is not allowed. */
    data class InvalidCharacter(val character: String) : PhoneNumberText

    /** Too short or too long, a plus sign after the start, or a US number that cannot exist. */
    data object InvalidNumber : PhoneNumberText
}

private const val ALLOWED = "0123456789+-.() "

// An area code and the three digits after it never start with 0 or 1, which catches a digit too
// many or too few that happens to leave the right length
private val usNumber = Regex("[2-9][0-9]{2}[2-9][0-9]{6}")

// 15 digits is the international limit
private val otherNumber = Regex("[2-9][0-9]{6,14}")

/**
 * Reads the text of the phone number box.
 *
 * A number with a plus sign has its country code. One without is a US number, with or without the 1
 * in front. Nothing checks that the number is in use or belongs to a RidgeCast server.
 */
fun parsePhoneNumber(text: String): PhoneNumberText {
    val plain = plainText(text).trim()
    if (plain.isEmpty()) return PhoneNumberText.Empty
    firstCharacterNotIn(ALLOWED, plain)?.let { return PhoneNumberText.InvalidCharacter(it) }

    val hasCountryCode = plain.startsWith('+')
    val digits = plain.removePrefix("+").filterNot { it in "-.() " }
    val us = if (hasCountryCode && !digits.startsWith('1')) null else digits.removePrefix("1")
    return when {
        us != null && usNumber.matches(us) -> PhoneNumberText.Valid("+1$us")
        hasCountryCode && otherNumber.matches(digits) -> PhoneNumberText.Valid("+$digits")
        else -> PhoneNumberText.InvalidNumber
    }
}
