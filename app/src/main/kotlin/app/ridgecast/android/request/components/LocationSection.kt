package app.ridgecast.android.request.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.ridgecast.android.R
import app.ridgecast.android.request.FormField
import app.ridgecast.android.request.RequestEntry
import app.ridgecast.android.request.withFocus
import app.ridgecast.android.request.withoutCoordinates
import app.ridgecast.core.request.FormProblem

/** The coordinates box, with when and how exactly they were found if they are the phone's location. */
@Composable
fun LocationSection(entry: RequestEntry, problem: FormProblem?, update: (RequestEntry.() -> RequestEntry) -> Unit) {
    val focus = remember { FocusRequester() }
    // The ordinary keyboard, since number keyboards on some phones have no minus sign, and every
    // longitude in the 50 states but the far Aleutians needs one
    FormTextField(
        label = stringResource(R.string.coordinates),
        value = entry.coordinates,
        onChange = { update { copy(coordinates = it) } },
        onFocus = { update { withFocus(FormField.COORDINATES, it) } },
        problem = problem?.let { problemText(it, entry) },
        hint = entry.phoneLocation?.let { phoneLocationText(it) } ?: stringResource(R.string.coordinates_hint),
        modifier = Modifier.fillMaxWidth().focusRequester(focus),
        trailingIcon = if (entry.coordinates.isEmpty()) null else {
            {
                IconButton(
                    onClick = {
                        update { withoutCoordinates() }
                        focus.requestFocus()
                    },
                ) {
                    Icon(painterResource(R.drawable.ic_clear), stringResource(R.string.coordinates_clear))
                }
            }
        },
    )
}
