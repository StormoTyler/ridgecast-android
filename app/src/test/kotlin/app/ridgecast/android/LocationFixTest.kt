package app.ridgecast.android

import app.ridgecast.android.location.LocationFix
import app.ridgecast.android.location.coordinateText
import app.ridgecast.android.location.findFix
import app.ridgecast.android.location.freshFix
import app.ridgecast.core.location.Coordinate
import app.ridgecast.core.location.CoordinateText
import app.ridgecast.core.location.parseCoordinateText
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.testTimeSource
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.Instant
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class) // the test clock
class LocationFixTest {

    private val now = Instant.parse("2026-06-15T18:00:00Z")

    private fun fix(accuracy: Float) = LocationFix(45.0, -121.0, accuracy, now)

    /** Each fix after the given seconds, counted from the start, and then nothing more, as a phone does. */
    private fun fixes(vararg at: Pair<Int, Float>): Flow<LocationFix> = flow {
        var passed = 0
        for ((second, accuracy) in at) {
            delay((second - passed).seconds)
            passed = second
            emit(fix(accuracy))
        }
        awaitCancellation()
    }

    @Test
    fun `an old location is not used`() {
        assertNull(freshFix(45.0, -121.0, 5f, age = 10.seconds + 1.milliseconds, now))
        assertEquals(LocationFix(45.0, -121.0, 5f, now.minusSeconds(10)), freshFix(45.0, -121.0, 5f, age = 10.seconds, now))
    }

    @Test
    fun `a location that does not say how accurate it is is not used`() {
        assertNull(freshFix(45.0, -121.0, null, age = 0.seconds, now))
    }

    @Test
    fun `a fix within the limit is taken at once`() = runTest {
        assertEquals(fix(10f), findFix(fixes(1 to 900f, 3 to 10f, 4 to 5f), testTimeSource))
        assertEquals(3_000, currentTime)
    }

    @Test
    fun `the limit is 10 meters, then 20, 50 and 100 after 10, 20 and 30 seconds`() = runTest {
        for ((second, limit) in listOf(0 to 10f, 9 to 10f, 10 to 20f, 19 to 20f, 20 to 50f, 29 to 50f, 30 to 100f, 119 to 100f)) {
            assertEquals(fix(limit), findFix(fixes(second to limit), testTimeSource), "at $second s")
            assertNull(findFix(fixes(second to limit + 0.1f), testTimeSource), "at $second s")
        }
    }

    @Test
    fun `an earlier fix is not gone back to`() = runTest {
        assertNull(findFix(fixes(5 to 15f), testTimeSource))
    }

    @Test
    fun `a fix over 100 meters is never taken`() = runTest {
        assertNull(findFix(fixes(1 to 100.1f, 31 to 100.1f, 119 to 2000f), testTimeSource))
        assertEquals(120_000, currentTime)
    }

    @Test
    fun `the search gives up after 2 minutes`() = runTest {
        assertNull(findFix(fixes(121 to 5f), testTimeSource))
        assertEquals(120_000, currentTime)
    }

    @Test
    fun `the text in the box reads back as the same place, whatever language the phone uses`() {
        val usual = Locale.getDefault()
        try {
            for (language in listOf("en-US", "de-DE", "ar-EG", "fa-IR")) {
                Locale.setDefault(Locale.forLanguageTag(language))
                val text = coordinateText(LocationFix(45.37346, -121.69594, 5f, now))
                assertEquals("45.3735, -121.6959", text, language)
                assertEquals(CoordinateText.LatLonPair(Coordinate(45.3735, -121.6959)), parseCoordinateText(text))
            }
        } finally {
            Locale.setDefault(usual)
        }
    }
}
