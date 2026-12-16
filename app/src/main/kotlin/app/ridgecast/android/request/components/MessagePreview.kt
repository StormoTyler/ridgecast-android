package app.ridgecast.android.request.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import app.ridgecast.android.R
import app.ridgecast.android.request.FormView
import app.ridgecast.android.request.Preview
import app.ridgecast.android.request.RequestEntry
import app.ridgecast.android.request.shownPhoneProblem
import app.ridgecast.core.phone.PhoneNumberText
import app.ridgecast.core.phone.parsePhoneNumber

/**
 * The message exactly as it will be copied or sent, or the problems that keep it from being made.
 *
 * [onCopy] can only be tapped while there is a message, and [onOpen] while there is also a number to
 * send it to.
 */
@Composable
fun MessagePreview(view: FormView, entry: RequestEntry, onCopy: () -> Unit, onOpen: () -> Unit) {
    val focusManager = LocalFocusManager.current
    Surface(
        tonalElevation = 3.dp,
        // A tap anywhere here leaves the box being typed in, so that its problem shows. The greyed
        // out button keeps taps to itself, so they are watched for on their way to it (Initial).
        modifier = Modifier.fillMaxWidth().pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                if (waitForUpOrCancellation(PointerEventPass.Initial) != null) focusManager.clearFocus()
            }
        },
    ) {
        Column(
            Modifier
                // above the keyboard when it is open
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            val ready = view.preview is Preview.Message
            val hasNumber = parsePhoneNumber(entry.phoneNumber) is PhoneNumberText.Valid
            // a FlowRow moves the buttons to more lines when large text makes them too wide for one
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    stringResource(R.string.message),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.weight(1f),
                )
                OutlinedButton(onClick = onCopy, enabled = ready) { Text(stringResource(R.string.copy)) }
                Button(onClick = onOpen, enabled = ready && hasNumber) { Text(stringResource(R.string.open_in_messages)) }
            }
            when (val preview = view.preview) {
                is Preview.Message ->
                    Text(preview.text, style = MaterialTheme.typography.bodyLarge, fontFamily = FontFamily.Monospace)
                Preview.Incomplete -> Unit
                Preview.Loading -> Text(stringResource(R.string.preview_loading))
                Preview.Unavailable ->
                    Text(stringResource(R.string.preview_unavailable), color = MaterialTheme.colorScheme.error)
            }
            Problems(
                view.problems.values.map { problemText(it, entry) } +
                    listOfNotNull(shownPhoneProblem(entry)?.let { phoneProblemText(it) }),
            )
        }
    }
}

/** Scrolls when tall, since with large text several problems could cover the boxes to fix. */
@Composable
private fun Problems(problems: List<String>) {
    if (problems.isEmpty()) return
    val maxHeight = LocalWindowInfo.current.containerDpSize.height / 4
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.heightIn(max = maxHeight).verticalScroll(rememberScrollState()),
    ) {
        for (problem in problems) Text(problem, color = MaterialTheme.colorScheme.error)
    }
}
