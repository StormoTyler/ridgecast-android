package com.ridgecast.app.request.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import com.ridgecast.app.R
import com.ridgecast.app.request.FormView
import com.ridgecast.app.request.Preview
import com.ridgecast.app.request.RequestEntry
import com.ridgecast.core.request.FormProblem

/**
 * The message exactly as it will be copied or sent, or the problems that keep it from being made.
 *
 * [onCopy] can only be tapped while there is a message.
 */
@Composable
fun MessagePreview(view: FormView, entry: RequestEntry, onCopy: () -> Unit) {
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
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.message), style = MaterialTheme.typography.labelMedium)
                Button(onClick = onCopy, enabled = view.preview is Preview.Message) { Text(stringResource(R.string.copy)) }
            }
            when (val preview = view.preview) {
                is Preview.Message ->
                    Text(preview.text, style = MaterialTheme.typography.bodyLarge, fontFamily = FontFamily.Monospace)
                Preview.Incomplete -> Problems(view.problems.values, entry)
                Preview.Loading -> Text(stringResource(R.string.preview_loading))
                Preview.Unavailable ->
                    Text(stringResource(R.string.preview_unavailable), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

/** Scrolls when tall, since with large text several problems could cover the boxes to fix. */
@Composable
private fun Problems(problems: Collection<FormProblem>, entry: RequestEntry) {
    val maxHeight = LocalWindowInfo.current.containerDpSize.height / 4
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.heightIn(max = maxHeight).verticalScroll(rememberScrollState()),
    ) {
        for (problem in problems) Text(problemText(problem, entry), color = MaterialTheme.colorScheme.error)
    }
}
