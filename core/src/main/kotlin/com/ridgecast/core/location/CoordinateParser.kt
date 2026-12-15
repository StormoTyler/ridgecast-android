package com.ridgecast.core.location

import com.ridgecast.core.text.firstCharacterNotIn
import com.ridgecast.core.text.plainText
import com.ridgecast.core.text.spaceRun

/** What the text of the coordinates box holds, from [parseCoordinateText]. */
sealed interface CoordinateText {
    /** Nothing typed yet. Not an error, but there is no location to use. */
    data object Empty : CoordinateText

    /** Only one number, so there is no location yet. */
    data class SingleNumber(val value: Double) : CoordinateText

    /** A latitude and longitude pair. */
    data class LatLonPair(val coordinate: Coordinate) : CoordinateText

    /** Text that cannot be used. [character] is the first one not allowed, for [CoordinateProblem.INVALID_CHARACTER]. */
    data class Invalid(val problem: CoordinateProblem, val character: String? = null) : CoordinateText
}

/** Why the text of the coordinates box was rejected. */
enum class CoordinateProblem {
    /** It has a character other than digits, a comma, a period, a minus sign or a space. */
    INVALID_CHARACTER,

    /** A comma without a number on each side, or more than two numbers. */
    INVALID_PAIR,

    /** A space between a minus sign and its number. */
    SPACE_AFTER_MINUS,

    /** A minus sign anywhere but the start of a number. */
    MISPLACED_MINUS,

    /** Not a whole number or a decimal with digits on both sides of one period, such as "45." or "-". */
    INCOMPLETE_NUMBER,
}

private const val ALLOWED = "0123456789,.- "

private val numberPattern = Regex("-?[0-9]+(\\.[0-9]+)?")

/**
 * Reads the text of the coordinates box: a latitude and longitude pair separated by a comma or by
 * spaces, or a single number while the pair is unfinished.
 *
 * It never guesses. Text it cannot read exactly is [CoordinateText.Invalid]: nothing is skipped,
 * reordered or given a sign. The result is only read, not checked: a coordinate must still pass
 * [coveredLocation], which is also what catches swapped values, a missing minus sign and "45 3735"
 * typed for 45.3735, which reads as a pair.
 */
fun parseCoordinateText(text: String): CoordinateText {
    val plain = plainText(text)
    firstCharacterNotIn(ALLOWED, plain)?.let {
        return CoordinateText.Invalid(CoordinateProblem.INVALID_CHARACTER, it)
    }

    val trimmed = plain.trim()
    if (trimmed.isEmpty()) return CoordinateText.Empty
    // the parts on each side of a comma, or one side when there is none
    val sides = trimmed.split(",").map { it.trim().split(spaceRun) }
    pairProblem(sides)?.let { return CoordinateText.Invalid(it) }
    val parts = sides.flatten()
    parts.firstNotNullOfOrNull(::numberProblem)?.let { return CoordinateText.Invalid(it) }

    val numbers = parts.map { it.toDouble() }
    return when (numbers.size) {
        1 -> CoordinateText.SingleNumber(numbers[0])
        else -> CoordinateText.LatLonPair(Coordinate(latitude = numbers[0], longitude = numbers[1]))
    }
}

/** What is wrong with how the text splits into numbers, or null if it is one number or a pair. */
private fun pairProblem(sides: List<List<String>>): CoordinateProblem? = when {
    sides.size > 2 || listOf("") in sides -> CoordinateProblem.INVALID_PAIR
    // a minus split from the number after it: "- 121"; one at the end is a number not finished yet
    sides.any { "-" in it.dropLast(1) } -> CoordinateProblem.SPACE_AFTER_MINUS
    sides.sumOf { it.size } > 2 -> CoordinateProblem.INVALID_PAIR
    else -> null
}

/** What is wrong with the number, or null if [String.toDouble] can read it. */
private fun numberProblem(number: String): CoordinateProblem? = when {
    number.lastIndexOf('-') > 0 -> CoordinateProblem.MISPLACED_MINUS
    !numberPattern.matches(number) -> CoordinateProblem.INCOMPLETE_NUMBER
    else -> null
}
