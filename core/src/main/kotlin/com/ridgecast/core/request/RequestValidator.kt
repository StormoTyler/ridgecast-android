package com.ridgecast.core.request

import com.ridgecast.core.location.CoordinateText
import com.ridgecast.core.location.CoveredLocation
import com.ridgecast.core.location.coveredLocation
import com.ridgecast.core.location.parseCoordinateText
import com.ridgecast.core.name.TrackerNameProblem
import com.ridgecast.core.name.normalizeTrackerName
import com.ridgecast.core.name.trackerNameProblem
import com.ridgecast.core.text.plainText
import com.ridgecast.core.timezone.TimeZoneData
import java.time.Instant
import java.time.ZoneId

/** Everything on the request form, as the user entered it. */
data class RequestForm(
    /** Latitude and longitude together, in one box. */
    val coordinates: String = "",
    val options: Set<RequestOption> = emptySet(),
    val trackerHours: String = "",
    val forecastDays: Int = 1,
    val trackerName: String = "",
)

/** Whether a form can be sent, from [checkForm]. */
sealed interface FormCheck {
    /** [encodeRequest] accepts [request], and its location is inside coverage, in [zoneId]. */
    data class Ready(val request: Request, val zoneId: ZoneId) : FormCheck

    /** At least one problem, in the order of the form's fields. */
    data class NotReady(val problems: List<FormProblem>) : FormCheck
}

/** Something to fix before the form can be sent. */
sealed interface FormProblem {
    data object MissingCoordinates : FormProblem

    /** Only one number, so the latitude or the longitude is missing. */
    data object OnlyOneCoordinate : FormProblem

    /** The coordinates cannot be read. */
    data class InvalidCoordinates(val reason: CoordinateText.Invalid) : FormProblem

    /** The location is in no US time zone. */
    data object OutsideCoverage : FormProblem

    data object MissingTrackerHours : FormProblem

    /** Not a whole number from 1 to [MAX_TRACKER_HOURS]. */
    data object InvalidTrackerHours : FormProblem

    /** The daily forecast tracker would end before its first forecast. It needs at least [minimumHours]. */
    data class EndsBeforeDailyForecast(val minimumHours: Int) : FormProblem

    /** Not from 1 to [MAX_FORECAST_DAYS]. */
    data object InvalidForecastDays : FormProblem

    data class InvalidTrackerName(val reason: TrackerNameProblem) : FormProblem
}

/**
 * Checks the whole form and builds its request, as made at [now].
 *
 * [now] only matters for a daily forecast tracker, which must last until its first forecast. A form
 * that was ready can stop being so once 6 AM passes, so check it again when the user sends it.
 *
 * The app should get every [Request] it sends from here, since [encodeRequest] does not check
 * coverage. Fields that are not sent are not checked: the tracker's without a tracker option, and
 * the forecast days with [RequestOption.NO_FORECAST]. With neither a forecast nor a tracker the
 * request is still valid: the server replies with any alerts and high avalanche danger.
 */
fun checkForm(form: RequestForm, data: TimeZoneData, now: Instant): FormCheck {
    val createsTracker = form.options.any { it.isTracker }
    val sendsForecast = RequestOption.NO_FORECAST !in form.options

    val location = checkLocation(form, data)
    val enteredHours = if (createsTracker) checkTrackerHours(form.trackerHours) else Checked.Ok(0)
    val hours = if (RequestOption.DAILY_FORECAST in form.options && location is Checked.Ok) {
        checkReachesDailyForecast(enteredHours, location.value.zoneId, now)
    } else {
        enteredHours
    }
    val days = if (sendsForecast) checkForecastDays(form.forecastDays) else Checked.Ok(1)
    val name = if (createsTracker) checkTrackerName(form.trackerName) else Checked.Ok(null)

    if (location is Checked.Ok && hours is Checked.Ok && days is Checked.Ok && name is Checked.Ok) {
        val (latitude, longitude) = location.value.coordinate
        val request = Request(latitude, longitude, form.options, hours.value, days.value, name.value)
        return FormCheck.Ready(request, location.value.zoneId)
    }
    return FormCheck.NotReady(listOf(location, hours, days, name).flatMap { it.problemList() })
}

/** A field's value, or what is wrong with it. */
private sealed interface Checked<out T> {
    data class Ok<T>(val value: T) : Checked<T>
    data class Bad(val problems: List<FormProblem>) : Checked<Nothing>
}

private fun bad(vararg problems: FormProblem) = Checked.Bad(problems.toList())

private fun Checked<*>.problemList(): List<FormProblem> = (this as? Checked.Bad)?.problems.orEmpty()

private fun checkLocation(form: RequestForm, data: TimeZoneData): Checked<CoveredLocation> =
    when (val text = parseCoordinateText(form.coordinates)) {
        is CoordinateText.Empty -> bad(FormProblem.MissingCoordinates)
        is CoordinateText.SingleNumber -> bad(FormProblem.OnlyOneCoordinate)
        is CoordinateText.Invalid -> bad(FormProblem.InvalidCoordinates(text))
        is CoordinateText.LatLonPair ->
            coveredLocation(data, text.coordinate)?.let { Checked.Ok(it) } ?: bad(FormProblem.OutsideCoverage)
    }

private val digits = Regex("[0-9]+")

private fun checkTrackerHours(text: String): Checked<Int> {
    val trimmed = plainText(text).trim(' ')
    if (trimmed.isEmpty()) return bad(FormProblem.MissingTrackerHours)
    // toIntOrNull alone would also read "+24" and digits from other scripts
    val hours = if (digits.matches(trimmed)) trimmed.toIntOrNull() else null
    return if (hours != null && hours in 1..MAX_TRACKER_HOURS) Checked.Ok(hours) else bad(FormProblem.InvalidTrackerHours)
}

/** The hours, unless they end before the first daily forecast in [zone]. */
private fun checkReachesDailyForecast(hours: Checked<Int>, zone: ZoneId, now: Instant): Checked<Int> {
    val minimum = hoursToNextDailyForecast(now, zone)
    return if (hours is Checked.Ok && hours.value < minimum) bad(FormProblem.EndsBeforeDailyForecast(minimum)) else hours
}

private fun checkForecastDays(days: Int): Checked<Int> =
    if (days in 1..MAX_FORECAST_DAYS) Checked.Ok(days) else bad(FormProblem.InvalidForecastDays)

private fun checkTrackerName(name: String): Checked<String> =
    trackerNameProblem(name)?.let { bad(FormProblem.InvalidTrackerName(it)) } ?: Checked.Ok(normalizeTrackerName(name))
