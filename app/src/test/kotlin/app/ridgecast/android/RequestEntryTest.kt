package app.ridgecast.android

import app.ridgecast.android.location.LocationFix
import app.ridgecast.android.request.FormField
import app.ridgecast.android.request.FormView
import app.ridgecast.android.request.Preview
import app.ridgecast.android.request.RequestEntry
import app.ridgecast.android.request.components.feetRoundedUp
import app.ridgecast.android.request.components.isHidden
import app.ridgecast.android.request.editTrackerName
import app.ridgecast.android.request.phoneNumberToKeep
import app.ridgecast.android.request.savedEntry
import app.ridgecast.android.request.shownPhoneProblem
import app.ridgecast.android.request.toForm
import app.ridgecast.android.request.toSaved
import app.ridgecast.android.request.viewEntry
import app.ridgecast.android.request.withFocus
import app.ridgecast.android.request.withLocation
import app.ridgecast.android.request.withOption
import app.ridgecast.android.request.withoutCoordinates
import app.ridgecast.android.send.DEFAULT_PHONE_NUMBER
import app.ridgecast.android.timezone.TimeZoneState
import app.ridgecast.core.phone.PhoneNumberText
import app.ridgecast.core.phone.parsePhoneNumber
import app.ridgecast.core.request.FormProblem
import app.ridgecast.core.request.RequestOption
import app.ridgecast.core.timezone.parseTimeZoneData
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File
import java.io.IOException
import java.time.Instant
import java.time.OffsetDateTime

class RequestEntryTest {

    private val located = RequestEntry(coordinates = "45.3735, -121.6959")

    private fun message(entry: RequestEntry) = (view(entry).preview as? Preview.Message)?.text

    private fun view(entry: RequestEntry, now: Instant = EVENING): FormView = viewEntry(entry, zones, now)

    @Test
    fun `a new form asks for a 1-day forecast once it has coordinates`() {
        assertEquals(Preview.Incomplete, view(RequestEntry()).preview)
        assertEquals("RC1 45.3735 -121.6959 0000 0 1", message(located))
    }

    @Test
    fun `each switch sets its own flag`() {
        assertEquals("RC1 45.3735 -121.6959 0002 0 1", message(located.copy(forecast = false)))
        for (option in RequestOption.entries - RequestOption.NO_FORECAST) {
            val flags = message(located.copy(trackerName = "Camp").withOption(option, true))?.split(" ")?.get(3)
            assertEquals("%04X".format(option.mask), flags, option.name)
        }
    }

    @Test
    fun `forecast options are sent while any forecast is, and kept while none is`() {
        val details = located.copy(forecast = false, trackerName = "Camp").withOption(RequestOption.WIND_GUST, true)
        assertEquals("RC1 45.3735 -121.6959 0002 0 1", message(details))
        assertEquals("RC1 45.3735 -121.6959 2802 24 1 Camp", message(details.withOption(RequestOption.DAILY_FORECAST, true)))
        assertEquals("RC1 45.3735 -121.6959 0800 0 1", message(details.copy(forecast = true)))
    }

    @Test
    fun `brief is sent without a forecast, since it shortens every message`() {
        val brief = located.copy(forecast = false).withOption(RequestOption.BRIEF, true)
        assertEquals(setOf(RequestOption.BRIEF, RequestOption.NO_FORECAST), brief.toForm().options)
    }

    @Test
    fun `a problem shows after the box is left, and stays while it is being fixed`() {
        val typing = RequestEntry().withFocus(FormField.COORDINATES, true).copy(coordinates = "45.")
        assertEquals(emptyMap<FormField, FormProblem>(), view(typing).problems)
        val left = typing.withFocus(FormField.COORDINATES, false)
        assertEquals(setOf(FormField.COORDINATES), view(left).problems.keys)
        val fixing = left.withFocus(FormField.COORDINATES, true).copy(coordinates = "45.3")
        assertEquals(mapOf(FormField.COORDINATES to FormProblem.OnlyOneCoordinate), view(fixing).problems)
        assertEquals(FormView(Preview.Message("RC1 45.3735 -121.6959 0000 0 1")), view(fixing.copy(coordinates = "45.3735 -121.6959")))
    }

    @Test
    fun `clearing the coordinates starts them over without a problem`() {
        val wrong = RequestEntry(coordinates = "45.", left = setOf(FormField.COORDINATES, FormField.TRACKER_NAME))
        val cleared = wrong.withoutCoordinates()
        assertEquals(wrong.copy(coordinates = "", left = setOf(FormField.TRACKER_NAME)), cleared)
        assertEquals(FormView(Preview.Incomplete), view(cleared))
        val leftEmpty = cleared.withFocus(FormField.COORDINATES, true).withFocus(FormField.COORDINATES, false)
        assertEquals(mapOf(FormField.COORDINATES to FormProblem.MissingCoordinates), view(leftEmpty).problems)
    }

    @Test
    fun `the form comes back as it was after Android closes the app`() {
        val full = RequestEntry(
            coordinates = "45.3735, -121.6959",
            forecast = false,
            forecastDays = 3,
            choices = RequestOption.entries.toSet() - RequestOption.NO_FORECAST,
            trackerHours = "48",
            trackerName = "Camp ",
            phoneNumber = "503 555 0100",
            located = LocationFix(45.37351, -121.69592, 12.5f, EVENING),
            left = setOf(FormField.TRACKER_NAME),
        )
        for (entry in listOf(RequestEntry(), full)) assertEquals(entry, savedEntry(entry.toSaved()::get))
        for (option in RequestOption.entries) {
            assertEquals(setOf(option), savedEntry(RequestEntry(choices = setOf(option)).toSaved()::get)?.choices)
        }
    }

    @Test
    fun `the box being typed in counts as left after Android closes the app`() {
        val typing = RequestEntry(coordinates = "45.").withFocus(FormField.COORDINATES, true)
        assertEquals(typing.copy(focused = null, left = setOf(FormField.COORDINATES)), savedEntry(typing.toSaved()::get))
    }

    @Test
    fun `a saved form that cannot be read in full is not used`() {
        val saved = located.withOption(RequestOption.TRACK_AVY, true).toSaved()
        assertNull(savedEntry { null })
        for (key in saved.keys) {
            assertNull(savedEntry((saved - key)::get), key)
            assertNull(savedEntry((saved + (key to 1.5))::get), key)
        }
        assertNull(savedEntry((saved + ("choices" to arrayListOf("TRACK_AVY", "RENAMED")))::get))
    }

    @Test
    fun `a box that was never used shows no problem`() {
        // Compose reports every box as not focused when it first appears
        val started = FormField.entries.fold(located.withOption(RequestOption.TRACK_AVY, true)) { e, f -> e.withFocus(f, false) }
        assertEquals(FormView(Preview.Incomplete), view(started))
    }

    @Test
    fun `hours too short for a daily forecast show without using the hours box, but not while typing in it`() {
        val short = located.copy(trackerHours = "5", trackerName = "Camp").withOption(RequestOption.DAILY_FORECAST, true)
        assertEquals(mapOf(FormField.TRACKER_HOURS to FormProblem.EndsBeforeDailyForecast(12)), view(short).problems)
        assertEquals(emptyMap<FormField, FormProblem>(), view(short.withFocus(FormField.TRACKER_HOURS, true)).problems)
    }

    @Test
    fun `nothing can be sent until the time zone data is loaded, or if it fails`() {
        assertEquals(FormView(Preview.Loading), viewEntry(located, TimeZoneState.Loading, EVENING))
        assertEquals(FormView(Preview.Unavailable), viewEntry(located, TimeZoneState.Failed(IOException()), EVENING))
    }

    @Test
    fun `the phone's location is sent as it was found, until the coordinates are changed`() {
        val fix = LocationFix(45.37346, -121.69594, 12f, EVENING)
        val found = RequestEntry(coordinates = "1").withLocation(fix)
        assertEquals("RC1 45.3735 -121.6959 0000 0 1", message(found))
        assertEquals(fix, found.phoneLocation)
        assertNull(found.copy(coordinates = "45.3735, -121.6958").phoneLocation)
        assertNull(found.withoutCoordinates().phoneLocation)
    }

    @Test
    fun `a location outside coverage shows at once`() {
        val abroad = RequestEntry().withLocation(LocationFix(51.0, 0.0, 12f, EVENING))
        assertEquals(mapOf(FormField.COORDINATES to FormProblem.OutsideCoverage), view(abroad).problems)
    }

    @Test
    fun `accuracy is rounded up to 10 feet`() {
        assertEquals(listOf(10, 10, 20, 330), listOf(1f, 3.04f, 3.06f, 100f).map(::feetRoundedUp))
    }

    @Test
    fun `the default number can be sent to`() {
        assertEquals(PhoneNumberText.Valid("+18886880230"), parsePhoneNumber(RequestEntry().phoneNumber))
    }

    @Test
    fun `a wrong phone number shows after its box is left, and does not stop the message being copied`() {
        val typing = located.withFocus(FormField.PHONE_NUMBER, true).copy(phoneNumber = "888")
        assertNull(shownPhoneProblem(typing))
        val left = typing.withFocus(FormField.PHONE_NUMBER, false)
        assertEquals(PhoneNumberText.InvalidNumber, shownPhoneProblem(left))
        assertEquals(FormView(Preview.Message("RC1 45.3735 -121.6959 0000 0 1")), view(left))
        assertNull(shownPhoneProblem(left.copy(phoneNumber = "503 555 0100")))
    }

    @Test
    fun `a phone number is kept once the user is done with it, if it is valid`() {
        val typing = located.withFocus(FormField.PHONE_NUMBER, true).copy(phoneNumber = "+44 20 7946 0958")
        assertNull(phoneNumberToKeep(located, typing))
        assertEquals("+44 20 7946 0958", phoneNumberToKeep(typing, typing.withFocus(FormField.PHONE_NUMBER, false)))
        val wrong = typing.copy(phoneNumber = "888")
        assertNull(phoneNumberToKeep(wrong, wrong.withFocus(FormField.PHONE_NUMBER, false)))
        // the Reset button, with the box not in use
        assertEquals(DEFAULT_PHONE_NUMBER, phoneNumberToKeep(located.copy(phoneNumber = "503 555 0100"), located))
        assertNull(phoneNumberToKeep(located, located.copy(coordinates = "")))
    }

    @Test
    fun `a name is cut off at the end but never loses letters the user did not touch`() {
        assertEquals("ABCDEFGHIJ", editTrackerName("ABCDEFGHIJ", "ABCDEFGHIJK"))
        assertEquals("ABCDEFGHIJ", editTrackerName("ABCDEFGHIJ", "ABCxDEFGHIJ"))
        assertEquals("ABCDEFGHIJ", editTrackerName("ABCDEFGHIJ", "xABCDEFGHIJ"))
        assertEquals("ABCDEFGH", editTrackerName("ABCDEFGH", "ABxyzCDEFGH"))
        assertEquals("ABxCDEFGH", editTrackerName("ABCDEFGH", "ABxCDEFGH"))
        assertEquals("Basecamp b", editTrackerName("", "Basecamp by the lake"))
        assertEquals("Basecamp b", editTrackerName("ABCDEFGHIJ", "Basecamp by the lake"))
        assertEquals("ABCDEFGHI", editTrackerName("ABCDEFGHIJ", "ABCDEFGHI"))
        assertEquals("Camp ", editTrackerName("Camp", "Camp  "))
    }

    @Test
    fun `characters the user cannot see are told apart`() {
        for (hidden in listOf("\u200B", "\u200E", "\uFEFF", "\u2003", "\uFE0F")) assertTrue(isHidden(hidden), "U+%04X".format(hidden[0].code))
        for (seen in listOf("N", "\u00B0", "+", "\uD83C\uDFD5", "\u00E9")) assertFalse(isHidden(seen), seen)
    }

    private companion object {
        val EVENING: Instant = OffsetDateTime.parse("2026-06-15T18:00:00-07:00").toInstant()
        val zones by lazy {
            TimeZoneState.Ready(parseTimeZoneData(File(System.getProperty("ridgecast.timezones"), "us-timezones.json").readText()))
        }
    }
}
