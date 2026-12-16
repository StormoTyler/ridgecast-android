package app.ridgecast.android.request.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.locationbutton.compose.LocationButton
import androidx.core.locationbutton.compose.LocationButtonTextType
import androidx.core.net.toUri
import app.ridgecast.android.R
import app.ridgecast.android.location.LocationFailure
import app.ridgecast.android.location.LocationSearch
import app.ridgecast.android.location.rememberLocationPermission

/**
 * The button that looks for the phone's location, and how that is going.
 *
 * [onFind] runs after any question about permission, whatever the answer.
 */
@Composable
fun LocationFinder(search: LocationSearch, onFind: () -> Unit, onStop: () -> Unit) {
    if (search == LocationSearch.Searching) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(Modifier.size(24.dp))
            Text(stringResource(R.string.location_searching), Modifier.weight(1f))
            TextButton(onClick = onStop) { Text(stringResource(R.string.cancel)) }
        }
    } else {
        Column {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN) SystemLocationButton(onFind) else AskingLocationButton(onFind)
            if (search is LocationSearch.Failed) Failure(search.reason)
        }
    }
}

/** Asks for permission if needed, in Android's usual way. */
@Composable
private fun AskingLocationButton(onFind: () -> Unit) {
    OutlinedButton(onClick = rememberLocationPermission(then = onFind)) { Text(stringResource(R.string.use_my_location)) }
}

/**
 * Android's own location button, which Google Play requires from Android 17.
 *
 * Android draws it and sees the taps, not the app. It allows the precise location only until the
 * user closes the app, and tells the app once the user has decided.
 *
 * It is drawn on top of the whole app, so it is only there while all of it is in view. Otherwise it
 * would cover the buttons at the bottom of the screen when the form is scrolled.
 */
@Composable
private fun SystemLocationButton(onFind: () -> Unit) {
    var failed by remember { mutableStateOf(false) }
    var inView by remember { mutableStateOf(false) }
    if (failed) {
        Text(stringResource(R.string.location_button_failed), color = MaterialTheme.colorScheme.error)
        TextButton(onClick = { failed = false }) { Text(stringResource(R.string.try_again)) }
    } else {
        Box(
            Modifier.fillMaxWidth().height(56.dp).onGloballyPositioned {
                // the bounds leave out any part that is scrolled out of view
                inView = it.boundsInWindow().height >= it.size.height
            },
        ) {
            if (inView) {
                LocationButton(
                    modifier = Modifier.fillMaxSize(),
                    textType = LocationButtonTextType.UsePreciseLocation,
                    onError = { failed = true },
                    // a refusal is found by the search, which checks the permission first
                    onPermissionResult = { onFind() },
                )
            }
        }
    }
}

@Composable
private fun Failure(reason: LocationFailure) {
    val context = LocalContext.current
    Text(stringResource(failureText(reason)), color = MaterialTheme.colorScheme.error)
    // from Android 17 the button itself asks again, and settings cannot allow the precise location
    val buttonAsks = Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN && reason != LocationFailure.TURNED_OFF
    if (reason != LocationFailure.NOT_FOUND && reason != LocationFailure.NO_GPS && !buttonAsks) {
        TextButton(onClick = { openSettings(context, reason) }) { Text(stringResource(R.string.open_settings)) }
    }
}

private fun failureText(reason: LocationFailure): Int = when (reason) {
    LocationFailure.NO_GPS -> R.string.location_no_gps
    LocationFailure.NOT_ALLOWED, LocationFailure.ONLY_APPROXIMATE -> when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN -> R.string.location_button_refused
        reason == LocationFailure.NOT_ALLOWED -> R.string.location_not_allowed
        else -> R.string.location_only_approximate
    }
    LocationFailure.TURNED_OFF -> R.string.location_turned_off
    LocationFailure.NOT_FOUND -> R.string.location_not_found
}

/** Opens this app's settings to allow the location, or the phone's to turn it on. */
private fun openSettings(context: Context, reason: LocationFailure) {
    val intent =
        if (reason == LocationFailure.TURNED_OFF) Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
        else Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri())
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // a few devices have no such screen, and the text already says what to change
    }
}
