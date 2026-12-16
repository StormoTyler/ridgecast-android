package app.ridgecast.android.request

import app.ridgecast.android.location.LocationFix
import app.ridgecast.android.location.coordinateText
import app.ridgecast.android.send.DEFAULT_PHONE_NUMBER
import app.ridgecast.android.timezone.TimeZoneState
import app.ridgecast.core.name.MAX_TRACKER_NAME_LENGTH
import app.ridgecast.core.name.normalizeTrackerName
import app.ridgecast.core.name.trackerNameInput
import app.ridgecast.core.phone.PhoneNumberText
import app.ridgecast.core.phone.parsePhoneNumber
import app.ridgecast.core.request.FormCheck
import app.ridgecast.core.request.FormProblem
import app.ridgecast.core.request.RequestForm
import app.ridgecast.core.request.RequestOption
import app.ridgecast.core.request.checkForm
import app.ridgecast.core.request.encodeRequest
import java.time.Instant

/** The text boxes of the form. */
enum class FormField { COORDINATES, TRACKER_HOURS, TRACKER_NAME, PHONE_NUMBER }

/**
 * Everything the user has entered or switched on the main screen.
 *
 * Choices that do not apply are kept, so switching the forecast or a tracker off and on again does
 * not lose them. [toForm] leaves them out of the request.
 */
data class RequestEntry(
    val coordinates: String = "",
    /** The last location found by the phone. [phoneLocation] is it while it is still in use. */
    val located: LocationFix? = null,
    val forecast: Boolean = true,
    val forecastDays: Int = 1,
    /** Every option switched on, except NO_FORECAST, which is [forecast] switched off. */
    val choices: Set<RequestOption> = emptySet(),
    val trackerHours: String = "24",
    val trackerName: String = "",
    /** Where the message is sent. It is not part of the request. */
    val phoneNumber: String = DEFAULT_PHONE_NUMBER,
    /** The box being typed in, if any. */
    val focused: FormField? = null,
    /** The boxes the user has been in and left, whose problems are shown from then on. */
    val left: Set<FormField> = emptySet(),
) {
    /** The phone's location if that is what [coordinates] holds, and not something typed since. */
    val phoneLocation: LocationFix? get() = located?.takeIf { coordinateText(it) == coordinates }

    val createsTracker: Boolean get() = choices.any { it.isTracker }

    /** Whether any forecast is sent, in the reply or daily, so the forecast options apply. */
    val sendsForecasts: Boolean get() = forecast || RequestOption.DAILY_FORECAST in choices
}

fun RequestEntry.withOption(option: RequestOption, on: Boolean): RequestEntry =
    copy(choices = if (on) choices + option else choices - option)

fun RequestEntry.withFocus(field: FormField, focused: Boolean): RequestEntry = when {
    focused -> copy(focused = field)
    this.focused == field -> copy(focused = null, left = left + field)
    else -> this
}

/** Starts the coordinates over, so an empty box is not a problem until the user leaves it again. */
fun RequestEntry.withoutCoordinates(): RequestEntry = copy(coordinates = "", left = left - FormField.COORDINATES)

/** Fills in the phone's location. A problem with it shows at once, since nothing is left to type. */
fun RequestEntry.withLocation(fix: LocationFix): RequestEntry =
    copy(coordinates = coordinateText(fix), located = fix, left = left + FormField.COORDINATES)

/** The form as it is checked and sent, without the choices that do nothing. */
fun RequestEntry.toForm(): RequestForm = RequestForm(
    coordinates = coordinates,
    options = choices -
        (if (sendsForecasts) emptySet() else RequestOption.forecastProperties) +
        (if (forecast) emptySet() else setOf(RequestOption.NO_FORECAST)),
    trackerHours = trackerHours,
    forecastDays = forecastDays,
    trackerName = trackerName,
)

/** What the bottom of the screen shows. */
sealed interface Preview {
    /** The exact text to copy or send. */
    data class Message(val text: String) : Preview
    data object Incomplete : Preview
    data object Loading : Preview

    /** The time zone data could not be read, so no location can be checked. */
    data object Unavailable : Preview
}

data class FormView(val preview: Preview, val problems: Map<FormField, FormProblem> = emptyMap())

/** The problem to show with the phone number, which like any other waits until the user leaves the box. */
fun shownPhoneProblem(entry: RequestEntry): PhoneNumberText? =
    parsePhoneNumber(entry.phoneNumber).takeIf { it !is PhoneNumberText.Valid && FormField.PHONE_NUMBER in entry.left }

/**
 * The phone number to keep for the next start after a change, or null if there is nothing to keep.
 *
 * A number still being typed is not kept, since the start of a long number can be a valid short one.
 */
fun phoneNumberToKeep(before: RequestEntry, after: RequestEntry): String? {
    val typing = after.focused == FormField.PHONE_NUMBER
    val changed = before.phoneNumber != after.phoneNumber || before.focused == FormField.PHONE_NUMBER
    val valid = parsePhoneNumber(after.phoneNumber) is PhoneNumberText.Valid
    return after.phoneNumber.takeIf { !typing && changed && valid }
}

/** The preview of the entry at [now], and the problems to mark its boxes with and explain in place of the message. */
fun viewEntry(entry: RequestEntry, zones: TimeZoneState, now: Instant): FormView = when (zones) {
    TimeZoneState.Loading -> FormView(Preview.Loading)
    is TimeZoneState.Failed -> FormView(Preview.Unavailable)
    is TimeZoneState.Ready -> when (val check = checkForm(entry.toForm(), zones.data, now)) {
        is FormCheck.Ready -> FormView(Preview.Message(encodeRequest(check.request)))
        is FormCheck.NotReady -> FormView(Preview.Incomplete, shownProblems(entry, check.problems))
    }
}

/** The problems in boxes the user has left, so none appear while a value is first being typed. */
private fun shownProblems(entry: RequestEntry, problems: List<FormProblem>): Map<FormField, FormProblem> =
    problems.mapNotNull { problem -> fieldOf(problem)?.let { it to problem } }
        .filter { (field, problem) ->
            // switching the daily forecast on can make hours too short that the user never typed
            field in entry.left || (problem is FormProblem.EndsBeforeDailyForecast && entry.focused != field)
        }
        .toMap()

private fun fieldOf(problem: FormProblem): FormField? = when (problem) {
    FormProblem.MissingCoordinates, FormProblem.OnlyOneCoordinate, FormProblem.OutsideCoverage,
    is FormProblem.InvalidCoordinates -> FormField.COORDINATES
    FormProblem.MissingTrackerHours, FormProblem.InvalidTrackerHours,
    is FormProblem.EndsBeforeDailyForecast -> FormField.TRACKER_HOURS
    is FormProblem.InvalidTrackerName -> FormField.TRACKER_NAME
    // the screen only offers valid numbers of days
    FormProblem.InvalidForecastDays -> null
}

/**
 * What the name box holds after the user changes [old] to [new].
 *
 * The name is cut off at its maximum length, but text added before the end of a name is refused if
 * it does not fit, since cutting would drop letters from the end that the user did not touch.
 */
fun editTrackerName(old: String, new: String): String {
    val before = old.commonPrefixWith(new).length
    val after = old.commonSuffixWith(new).length
    val addedBeforeEnd = new.length > old.length && before < old.length && before + after >= old.length
    val name = normalizeTrackerName(new)
    val tooLong = name.codePointCount(0, name.length) > MAX_TRACKER_NAME_LENGTH
    return if (addedBeforeEnd && tooLong) old else trackerNameInput(new)
}
