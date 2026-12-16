package app.ridgecast.android.request.components

import android.text.format.DateUtils
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.ridgecast.android.R
import app.ridgecast.android.location.LocationFix
import app.ridgecast.android.request.RequestEntry
import app.ridgecast.core.location.CoordinateProblem
import app.ridgecast.core.location.CoordinateText
import app.ridgecast.core.location.parseCoordinateText
import app.ridgecast.core.name.MAX_TRACKER_NAME_LENGTH
import app.ridgecast.core.name.TrackerNameProblem
import app.ridgecast.core.phone.PhoneNumberText
import app.ridgecast.core.request.FormProblem
import app.ridgecast.core.request.MAX_FORECAST_DAYS
import app.ridgecast.core.request.MAX_TRACKER_HOURS
import app.ridgecast.core.request.RequestOption
import java.math.BigDecimal
import kotlin.math.abs
import kotlin.math.ceil

@StringRes
fun optionLabel(option: RequestOption): Int = when (option) {
    RequestOption.TRACK_ALERTS -> R.string.track_alerts
    RequestOption.NO_FORECAST -> R.string.no_forecast
    RequestOption.TRACK_AVY -> R.string.track_avy
    RequestOption.ELEVATION -> R.string.elevation
    RequestOption.WET_BULB_GLOBE_TEMPERATURE -> R.string.wet_bulb_globe_temperature
    RequestOption.HEAT_RISK -> R.string.heat_risk
    RequestOption.RELATIVE_HUMIDITY -> R.string.relative_humidity
    RequestOption.VISIBILITY -> R.string.visibility
    RequestOption.CEILING_HEIGHT -> R.string.ceiling_height
    RequestOption.PRESSURE -> R.string.pressure
    RequestOption.SNOW_LEVEL -> R.string.snow_level
    RequestOption.WIND_GUST -> R.string.wind_gust
    RequestOption.BRIEF -> R.string.brief
    RequestOption.DAILY_FORECAST -> R.string.daily_forecast
}

/** What to tell the user about a problem with [entry]. */
@Composable
fun problemText(problem: FormProblem, entry: RequestEntry): String = when (problem) {
    FormProblem.MissingCoordinates -> stringResource(R.string.coordinates_missing)
    FormProblem.OnlyOneCoordinate -> stringResource(R.string.coordinates_only_one)
    is FormProblem.InvalidCoordinates -> coordinateProblemText(problem.reason)
    FormProblem.OutsideCoverage ->
        if (entry.phoneLocation != null) stringResource(R.string.location_outside_coverage)
        else outsideCoverageText(entry.coordinates)
    FormProblem.MissingTrackerHours, FormProblem.InvalidTrackerHours ->
        stringResource(R.string.tracker_hours_invalid, MAX_TRACKER_HOURS)
    is FormProblem.EndsBeforeDailyForecast ->
        pluralStringResource(R.plurals.ends_before_daily_forecast, problem.minimumHours, problem.minimumHours)
    FormProblem.InvalidForecastDays -> stringResource(R.string.forecast_days_invalid, MAX_FORECAST_DAYS)
    is FormProblem.InvalidTrackerName -> when (val reason = problem.reason) {
        TrackerNameProblem.Empty -> stringResource(R.string.tracker_name_missing)
        TrackerNameProblem.TooLong -> stringResource(R.string.tracker_name_too_long, MAX_TRACKER_NAME_LENGTH)
        is TrackerNameProblem.InvalidCharacter ->
            if (isHidden(reason.character)) stringResource(R.string.tracker_name_hidden_character)
            else stringResource(R.string.tracker_name_character, reason.character)
    }
}

/** When the phone's location was found, and how exact it is, so the user can tell if it is good enough. */
@Composable
fun phoneLocationText(fix: LocationFix): String {
    val context = LocalContext.current
    val millis = fix.at.toEpochMilli()
    val date = if (DateUtils.isToday(millis)) 0 else DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_ALL
    val time = DateUtils.formatDateTime(context, millis, DateUtils.FORMAT_SHOW_TIME or date)
    return stringResource(R.string.location_found, time, feetRoundedUp(fix.accuracyMeters))
}

/** To the next 10 feet, so the location never seems more exact than it is. */
internal fun feetRoundedUp(meters: Float): Int = ceil(meters / 0.3048 / 10).toInt() * 10

/** What to tell the user about a phone number that cannot be sent to. */
@Composable
fun phoneProblemText(problem: PhoneNumberText): String = when (problem) {
    PhoneNumberText.Empty -> stringResource(R.string.phone_number_missing)
    is PhoneNumberText.InvalidCharacter ->
        if (isHidden(problem.character)) stringResource(R.string.phone_number_hidden_character)
        else stringResource(R.string.phone_number_character, problem.character)
    PhoneNumberText.InvalidNumber, is PhoneNumberText.Valid -> stringResource(R.string.phone_number_invalid)
}

@Composable
private fun coordinateProblemText(reason: CoordinateText.Invalid): String = when (reason.problem) {
    CoordinateProblem.INVALID_CHARACTER -> {
        val character = reason.character.orEmpty()
        if (isHidden(character)) stringResource(R.string.coordinates_hidden_character)
        else stringResource(R.string.coordinates_character, character)
    }
    CoordinateProblem.INVALID_PAIR -> stringResource(R.string.coordinates_pair)
    CoordinateProblem.SPACE_AFTER_MINUS -> stringResource(R.string.coordinates_space_after_minus)
    CoordinateProblem.MISPLACED_MINUS -> stringResource(R.string.coordinates_misplaced_minus)
    CoordinateProblem.INCOMPLETE_NUMBER -> stringResource(R.string.coordinates_incomplete)
}

/** Says how the coordinates were read, which shows a swap, a lost minus sign or a split number. */
@Composable
private fun outsideCoverageText(coordinates: String): String {
    val pair = (parseCoordinateText(coordinates) as? CoordinateText.LatLonPair)?.coordinate
    return if (pair == null || abs(pair.latitude) >= READABLE_LIMIT || abs(pair.longitude) >= READABLE_LIMIT) {
        stringResource(R.string.outside_coverage)
    } else {
        stringResource(R.string.outside_coverage_read_as, plainNumber(pair.latitude), plainNumber(pair.longitude))
    }
}

// larger numbers are long or infinite, and there is no use in repeating them
private const val READABLE_LIMIT = 100_000

private fun plainNumber(value: Double): String = BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()

/** Whether the user could not see the character, so naming it would not help them find it. */
internal fun isHidden(character: String): Boolean =
    character.isNotEmpty() && Character.getType(character.codePointAt(0)).toByte() in hiddenTypes

private val hiddenTypes = setOf(
    Character.CONTROL, Character.FORMAT, Character.SPACE_SEPARATOR, Character.LINE_SEPARATOR,
    Character.PARAGRAPH_SEPARATOR, Character.NON_SPACING_MARK, Character.ENCLOSING_MARK,
    Character.PRIVATE_USE, Character.SURROGATE, Character.UNASSIGNED,
)
