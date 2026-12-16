package app.ridgecast.android

import android.app.Application
import app.ridgecast.android.timezone.TimeZoneState
import app.ridgecast.android.timezone.loadTimeZones
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.StateFlow

/** Android creates this once, before any screen, and keeps it for as long as the app runs. */
class RidgeCastApp : Application() {
    private val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    lateinit var timeZones: StateFlow<TimeZoneState>
        private set

    override fun onCreate() {
        super.onCreate()
        timeZones = loadTimeZones(backgroundScope) { assets.open("us-timezones.json") }
    }
}
