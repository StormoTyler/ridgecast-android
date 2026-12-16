package app.ridgecast.android

import app.ridgecast.android.timezone.TimeZoneState
import app.ridgecast.android.timezone.loadTimeZones
import app.ridgecast.core.timezone.timeZoneAt
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Test
import java.io.File
import java.io.IOException
import java.io.InputStream

class TimeZoneLoaderTest {

    @Test
    fun `the bundled data starts loading on its own and becomes ready`() = runTest {
        var reads = 0
        val state = loadTimeZones(backgroundScope) {
            reads++
            File(System.getProperty("ridgecast.timezones"), "us-timezones.json").inputStream()
        }
        assertEquals(TimeZoneState.Loading, state.value)

        val ready = assertInstanceOf(TimeZoneState.Ready::class.java, state.loaded())
        assertEquals("America/Los_Angeles", timeZoneAt(ready.data, 45.3735, -121.6959)?.id)
        assertEquals(1, reads)
    }

    @Test
    fun `a missing file fails instead of crashing`() = runTest {
        assertFails { throw IOException("no such asset") }
    }

    @Test
    fun `a file cut short or with the wrong contents fails instead of crashing`() = runTest {
        assertFails { """{"format_version":1,"zones":[{"id":"Etc/GMT+1",""".byteInputStream() }
        assertFails { "".byteInputStream() }
        assertFails { """{"format_version":2,"zones":[]}""".byteInputStream() }
    }

    private suspend fun TestScope.assertFails(open: () -> InputStream) {
        assertInstanceOf(TimeZoneState.Failed::class.java, loadTimeZones(backgroundScope, open).loaded())
    }

    private suspend fun StateFlow<TimeZoneState>.loaded(): TimeZoneState = first { it != TimeZoneState.Loading }
}
