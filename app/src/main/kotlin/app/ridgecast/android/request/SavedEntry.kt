package app.ridgecast.android.request

import app.ridgecast.android.location.LocationFix
import app.ridgecast.core.request.RequestOption
import java.time.Instant

private const val COORDINATES = "coordinates"
private const val LOCATED = "located"
private const val FORECAST = "forecast"
private const val FORECAST_DAYS = "forecastDays"
private const val CHOICES = "choices"
private const val TRACKER_HOURS = "trackerHours"
private const val TRACKER_NAME = "trackerName"
private const val PHONE_NUMBER = "phoneNumber"
private const val LEFT = "left"

/**
 * The entry as plain values, which Android keeps when it closes the app in the background.
 *
 * Options are kept by name, since an app update could change their order.
 */
fun RequestEntry.toSaved(): Map<String, Any> = mapOf(
    COORDINATES to coordinates,
    LOCATED to numbersOf(located),
    FORECAST to forecast,
    FORECAST_DAYS to forecastDays,
    CHOICES to ArrayList(choices.map { it.name }),
    TRACKER_HOURS to trackerHours,
    TRACKER_NAME to trackerName,
    PHONE_NUMBER to phoneNumber,
    // the box being typed in has been left by the time the app comes back
    LEFT to ArrayList((left + setOfNotNull(focused)).map { it.name }),
)

/**
 * The entry that [toSaved] made the values from, or null if [saved] gives any value it cannot read.
 *
 * Half a form is never returned, since a lost option would change the request without a word.
 */
fun savedEntry(saved: (String) -> Any?): RequestEntry? {
    return RequestEntry(
        coordinates = saved(COORDINATES) as? String ?: return null,
        located = (saved(LOCATED) as? DoubleArray ?: return null).let(::fixFrom),
        forecast = saved(FORECAST) as? Boolean ?: return null,
        forecastDays = saved(FORECAST_DAYS) as? Int ?: return null,
        choices = named(saved(CHOICES), RequestOption.entries) ?: return null,
        trackerHours = saved(TRACKER_HOURS) as? String ?: return null,
        trackerName = saved(TRACKER_NAME) as? String ?: return null,
        phoneNumber = saved(PHONE_NUMBER) as? String ?: return null,
        left = named(saved(LEFT), FormField.entries) ?: return null,
    )
}

private fun numbersOf(fix: LocationFix?): DoubleArray =
    if (fix == null) doubleArrayOf()
    else doubleArrayOf(fix.latitude, fix.longitude, fix.accuracyMeters.toDouble(), fix.at.toEpochMilli().toDouble())

private fun fixFrom(numbers: DoubleArray): LocationFix? {
    if (numbers.size != 4) return null
    val (latitude, longitude, accuracy, millis) = numbers
    return LocationFix(latitude, longitude, accuracy.toFloat(), Instant.ofEpochMilli(millis.toLong()))
}

/** The values with the given names, or null if any name is unknown. */
private fun <T : Enum<T>> named(names: Any?, values: List<T>): Set<T>? =
    (names as? List<*>)?.map { name -> values.find { it.name == name } ?: return null }?.toSet()
