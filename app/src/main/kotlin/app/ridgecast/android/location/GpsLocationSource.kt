package app.ridgecast.android.location

import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.location.Location
import android.location.LocationManager
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.core.location.LocationListenerCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.location.LocationRequestCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.time.Instant
import kotlin.time.Duration.Companion.nanoseconds

private const val UPDATE_INTERVAL_MILLIS = 1000L

/**
 * What keeps GPS from being used, or null if nothing does.
 *
 * The approximate location is not enough. Android moves it by a mile or so on purpose, and can hand
 * over one that is 10 minutes old instead of looking for a new one.
 */
fun gpsProblem(context: Context): LocationFailure? {
    val manager = context.getSystemService(LocationManager::class.java)
    return when {
        LocationManager.GPS_PROVIDER !in manager.allProviders -> LocationFailure.NO_GPS
        !isGranted(context, ACCESS_FINE_LOCATION) ->
            if (isGranted(context, ACCESS_COARSE_LOCATION)) LocationFailure.ONLY_APPROXIMATE
            else LocationFailure.NOT_ALLOWED
        !manager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationFailure.TURNED_OFF
        else -> null
    }
}

private fun isGranted(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PERMISSION_GRANTED

/**
 * Fresh GPS fixes for as long as they are collected. Only use it while there is no [gpsProblem].
 *
 * Android's other sources use Wi-Fi and cell towers. Those look up where a router or tower is said
 * to be, so one that has moved gives a wrong place that still claims to be accurate.
 */
@SuppressLint("MissingPermission")
fun gpsFixes(context: Context): Flow<LocationFix> = callbackFlow {
    val manager = context.getSystemService(LocationManager::class.java)
    val listener = LocationListenerCompat { location -> fixOf(location)?.let { trySend(it) } }
    val request = LocationRequestCompat.Builder(UPDATE_INTERVAL_MILLIS)
        .setQuality(LocationRequestCompat.QUALITY_HIGH_ACCURACY)
        .build()
    LocationManagerCompat.requestLocationUpdates(
        manager, LocationManager.GPS_PROVIDER, request, ContextCompat.getMainExecutor(context), listener,
    )
    awaitClose { LocationManagerCompat.removeUpdates(manager, listener) }
}

private fun fixOf(location: Location): LocationFix? = freshFix(
    latitude = location.latitude,
    longitude = location.longitude,
    accuracyMeters = if (location.hasAccuracy()) location.accuracy else null,
    // not location.time, since the phone's clock can be wrong or change
    age = (SystemClock.elapsedRealtimeNanos() - location.elapsedRealtimeNanos).nanoseconds,
    now = Instant.now(),
)
