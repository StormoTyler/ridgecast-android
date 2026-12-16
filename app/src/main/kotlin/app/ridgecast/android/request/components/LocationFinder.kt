package app.ridgecast.android.request.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import app.ridgecast.android.R
import app.ridgecast.android.location.LocationFailure
import app.ridgecast.android.location.LocationSearch

/** The button that looks for the phone's location, and how that is going. */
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
            OutlinedButton(onClick = onFind) { Text(stringResource(R.string.use_my_location)) }
            if (search is LocationSearch.Failed) Failure(search.reason)
        }
    }
}

@Composable
private fun Failure(reason: LocationFailure) {
    val context = LocalContext.current
    Text(stringResource(failureText(reason)), color = MaterialTheme.colorScheme.error)
    if (reason != LocationFailure.NOT_FOUND && reason != LocationFailure.NO_GPS) {
        TextButton(onClick = { openSettings(context, reason) }) { Text(stringResource(R.string.open_settings)) }
    }
}

private fun failureText(reason: LocationFailure): Int = when (reason) {
    LocationFailure.NO_GPS -> R.string.location_no_gps
    LocationFailure.NOT_ALLOWED -> R.string.location_not_allowed
    LocationFailure.ONLY_APPROXIMATE -> R.string.location_only_approximate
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
