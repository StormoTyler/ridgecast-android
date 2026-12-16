package app.ridgecast.android.request.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.ridgecast.android.R
import app.ridgecast.android.request.FormField
import app.ridgecast.android.request.RequestEntry
import app.ridgecast.android.request.editTrackerName
import app.ridgecast.android.request.withFocus
import app.ridgecast.android.request.withOption
import app.ridgecast.core.name.MAX_TRACKER_NAME_LENGTH
import app.ridgecast.core.request.FormProblem
import app.ridgecast.core.request.MAX_TRACKER_HOURS
import app.ridgecast.core.request.RequestOption

private val trackerOptions = RequestOption.entries.filter { it.isTracker }

/** The tracker switches, and the hours and name once one of them is on. */
@Composable
fun TrackerSection(
    entry: RequestEntry,
    problems: Map<FormField, FormProblem>,
    update: (RequestEntry.() -> RequestEntry) -> Unit,
    choose: (RequestEntry.() -> RequestEntry) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SectionTitle(stringResource(R.string.tracker))
        for (option in trackerOptions) {
            SwitchRow(
                label = stringResource(optionLabel(option)),
                checked = option in entry.choices,
                onChange = { choose { withOption(option, it) } },
            )
        }
        if (entry.createsTracker) {
            FormTextField(
                label = stringResource(R.string.tracker_hours),
                value = entry.trackerHours,
                onChange = { update { copy(trackerHours = it) } },
                onFocus = { update { withFocus(FormField.TRACKER_HOURS, it) } },
                problem = problems[FormField.TRACKER_HOURS]?.let { problemText(it, entry) },
                hint = stringResource(R.string.tracker_hours_hint, MAX_TRACKER_HOURS),
                keyboardType = KeyboardType.Number,
                modifier = Modifier.fillMaxWidth(),
            )
            FormTextField(
                label = stringResource(R.string.tracker_name),
                value = entry.trackerName,
                onChange = { update { copy(trackerName = editTrackerName(trackerName, it)) } },
                onFocus = { update { withFocus(FormField.TRACKER_NAME, it) } },
                problem = problems[FormField.TRACKER_NAME]?.let { problemText(it, entry) },
                hint = stringResource(R.string.tracker_name_hint, MAX_TRACKER_NAME_LENGTH),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
