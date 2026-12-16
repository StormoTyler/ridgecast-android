package app.ridgecast.android.location

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Instant
import java.util.Locale
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/** Where the phone was [at] a time. The true place is probably within [accuracyMeters] of it. */
data class LocationFix(val latitude: Double, val longitude: Double, val accuracyMeters: Float, val at: Instant)

/** The search for the phone's location, as the screen shows it. */
sealed interface LocationSearch {
    /** Not looking, either because nobody asked or because the location was found. */
    data object Idle : LocationSearch
    data object Searching : LocationSearch
    data class Failed(val reason: LocationFailure) : LocationSearch
}

enum class LocationFailure { NO_GPS, NOT_ALLOWED, ONLY_APPROXIMATE, TURNED_OFF, NOT_FOUND }

/** Phones first hand over the last location they had, which can be from another place. */
private val MAX_AGE = 10.seconds

/** With no signal to help it, GPS can take over a minute to start. */
private val TIME_LIMIT = 2.minutes

/** The fix, or null if it is older than [MAX_AGE] or has no accuracy to show the user. */
fun freshFix(latitude: Double, longitude: Double, accuracyMeters: Float?, age: Duration, now: Instant): LocationFix? =
    if (accuracyMeters == null || age > MAX_AGE) null
    else LocationFix(latitude, longitude, accuracyMeters, now.minusMillis(age.inWholeMilliseconds))

/**
 * The first fix that is accurate enough at the time it comes, or null if none is before [TIME_LIMIT].
 *
 * One that was not accurate enough is never gone back to, since the phone may have moved since.
 */
suspend fun findFix(fixes: Flow<LocationFix>, clock: TimeSource = TimeSource.Monotonic): LocationFix? {
    val start = clock.markNow()
    return withTimeoutOrNull(TIME_LIMIT) {
        fixes.first { it.accuracyMeters <= largestErrorMeters(start.elapsedNow()) }
    }
}

/** The largest error in meters accepted after searching for this long. GPS usually gets more accurate as it runs. */
private fun largestErrorMeters(searched: Duration): Float = when {
    searched < 10.seconds -> 10f
    searched < 20.seconds -> 20f
    searched < 30.seconds -> 50f
    else -> 100f
}

/** The fix as it is put in the coordinates box, with the 4 decimals that a request can hold. */
fun coordinateText(fix: LocationFix): String =
    // not the phone's own language, which could write a decimal comma or other digits
    String.format(Locale.ROOT, "%.4f, %.4f", fix.latitude, fix.longitude)
