package com.ridgecast.app.request.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ridgecast.app.R
import com.ridgecast.app.request.FormField
import com.ridgecast.app.request.RequestEntry
import com.ridgecast.app.request.editTrackerName
import com.ridgecast.app.request.withFocus
import com.ridgecast.app.request.withOption
import com.ridgecast.core.name.MAX_TRACKER_NAME_LENGTH
import com.ridgecast.core.request.FormProblem
import com.ridgecast.core.request.MAX_TRACKER_HOURS
import com.ridgecast.core.request.RequestOption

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
