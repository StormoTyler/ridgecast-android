package app.ridgecast.android.location

import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.Manifest.permission.ACCESS_FINE_LOCATION
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

/**
 * A function that asks to use the location if needed, and then calls [then], whatever the answer.
 *
 * Android stops asking after the user has refused twice, and then this calls [then] at once.
 */
@Composable
fun rememberLocationPermission(then: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(RequestMultiplePermissions()) { then() }
    return {
        // Android only offers the precise location together with the approximate one
        when (gpsProblem(context)) {
            LocationFailure.NOT_ALLOWED, LocationFailure.ONLY_APPROXIMATE ->
                launcher.launch(arrayOf(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION))
            else -> then()
        }
    }
}
