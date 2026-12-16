package app.ridgecast.android.timezone

import app.ridgecast.core.timezone.TimeZoneData
import app.ridgecast.core.timezone.parseTimeZoneData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import java.io.IOException
import java.io.InputStream

/** Whether the time zone data is ready. Without it no location can be checked, so nothing can be sent. */
sealed interface TimeZoneState {
    data object Loading : TimeZoneState
    data class Ready(val data: TimeZoneData) : TimeZoneState

    /** The bundled data could not be read. Trying again would read the same file, so there is no retry. */
    data class Failed(val cause: Exception) : TimeZoneState
}

/**
 * Starts reading the time zone data right away in [scope], which should use a background thread.
 *
 * The result is [TimeZoneState.Loading] at first, then [TimeZoneState.Ready] or
 * [TimeZoneState.Failed], which it stays for as long as the app runs.
 */
fun loadTimeZones(scope: CoroutineScope, open: () -> InputStream): StateFlow<TimeZoneState> =
    flow { emit(readTimeZones(open)) }.stateIn(scope, SharingStarted.Eagerly, TimeZoneState.Loading)

private fun readTimeZones(open: () -> InputStream): TimeZoneState =
    try {
        TimeZoneState.Ready(parseTimeZoneData(open().bufferedReader().use { it.readText() }))
    } catch (e: IOException) {
        TimeZoneState.Failed(e)
    } catch (e: IllegalArgumentException) {
        TimeZoneState.Failed(e)
    }
