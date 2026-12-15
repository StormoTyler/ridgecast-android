package com.ridgecast.core.name

import com.ridgecast.core.text.firstCharacterNotIn
import com.ridgecast.core.text.plainText
import com.ridgecast.core.text.spaceRun

const val MAX_TRACKER_NAME_LENGTH = 10

private const val ALLOWED = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789 '.#&()/-"

// Phone keyboards and pasted text often have one of these in place of "'": left and right single quote
private val apostrophes = Regex("[\u2018\u2019]")

/** Why a tracker name cannot be sent. */
sealed interface TrackerNameProblem {
    data object Empty : TrackerNameProblem

    /** Over [MAX_TRACKER_NAME_LENGTH]. Never the case for a name from [trackerNameInput]. */
    data object TooLong : TrackerNameProblem

    /** [character] is the first one that is not allowed. */
    data class InvalidCharacter(val character: String) : TrackerNameProblem
}

/**
 * What the name field should hold after the user types or pastes [text].
 *
 * Curly apostrophes, long dashes and unusual spaces become plain ones, spaces at the start are
 * dropped, runs of spaces become one, and the rest is cut off at [MAX_TRACKER_NAME_LENGTH]. A space
 * at the end stays, since the user may be about to type the next word. Characters that are not
 * allowed stay too, for [trackerNameProblem] to report.
 */
fun trackerNameInput(text: String): String {
    val name = singleSpaced(text).trimStart(' ')
    // counted in whole characters, so the cut never leaves half of an emoji
    val length = minOf(name.codePointCount(0, name.length), MAX_TRACKER_NAME_LENGTH)
    return name.substring(0, name.offsetByCodePoints(0, length))
}

/** The name as it is sent: as in [trackerNameInput], but with no space at the end and not cut off. */
fun normalizeTrackerName(name: String): String = singleSpaced(name).trim(' ')

/** What is wrong with the name once normalized, or null if it can be sent. */
fun trackerNameProblem(name: String): TrackerNameProblem? {
    val normalized = normalizeTrackerName(name)
    val invalid = firstCharacterNotIn(ALLOWED, normalized)
    return when {
        normalized.isEmpty() -> TrackerNameProblem.Empty
        invalid != null -> TrackerNameProblem.InvalidCharacter(invalid)
        normalized.length > MAX_TRACKER_NAME_LENGTH -> TrackerNameProblem.TooLong
        else -> null
    }
}

private fun singleSpaced(text: String): String =
    plainText(text).replace(apostrophes, "'").replace(spaceRun, " ")
