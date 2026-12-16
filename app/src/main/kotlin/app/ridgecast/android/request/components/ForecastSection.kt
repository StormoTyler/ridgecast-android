package app.ridgecast.android.request.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.ridgecast.android.R
import app.ridgecast.android.request.RequestEntry
import app.ridgecast.android.request.withOption
import app.ridgecast.core.request.MAX_FORECAST_DAYS
import app.ridgecast.core.request.RequestOption

@Composable
fun ForecastSection(entry: RequestEntry, choose: (RequestEntry.() -> RequestEntry) -> Unit) {
    Column {
        SwitchRow(
            label = stringResource(R.string.forecast),
            detail = stringResource(R.string.forecast_detail),
            checked = entry.forecast,
            onChange = { choose { copy(forecast = it) } },
        )
        if (entry.forecast) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.selectableGroup(),
            ) {
                for (days in 1..MAX_FORECAST_DAYS) {
                    FilterChip(
                        selected = entry.forecastDays == days,
                        onClick = { choose { copy(forecastDays = days) } },
                        label = { Text(pluralStringResource(R.plurals.days, days, days)) },
                    )
                }
            }
        }
        if (entry.sendsForecasts) ForecastOptions(entry, choose)
    }
}

/** The optional forecast fields, folded away. The title counts those on, so none is on unseen. */
@Composable
private fun ForecastOptions(entry: RequestEntry, choose: (RequestEntry.() -> RequestEntry) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    val on = RequestOption.forecastProperties.count { it in entry.choices }
    val action = stringResource(if (open) R.string.hide else R.string.show)
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable(onClickLabel = action) { open = !open }.heightIn(min = 48.dp),
    ) {
        Text(
            if (on == 0) stringResource(R.string.forecast_options) else stringResource(R.string.forecast_options_on, on),
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(action, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    }
    if (open) {
        for (option in RequestOption.forecastProperties) {
            SwitchRow(
                label = stringResource(optionLabel(option)),
                checked = option in entry.choices,
                onChange = { choose { withOption(option, it) } },
            )
        }
    }
}
