package app.ridgecast.android.request

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.ridgecast.android.R
import app.ridgecast.android.location.LocationSearch
import app.ridgecast.android.location.rememberLocationPermission
import app.ridgecast.android.navigation.AppHeader
import app.ridgecast.android.request.components.DestinationSection
import app.ridgecast.android.request.components.ForecastSection
import app.ridgecast.android.request.components.LocationFinder
import app.ridgecast.android.request.components.LocationSection
import app.ridgecast.android.request.components.MessagePreview
import app.ridgecast.android.request.components.SmsTerms
import app.ridgecast.android.request.components.SwitchRow
import app.ridgecast.android.request.components.TrackerSection
import app.ridgecast.android.send.copyMessage
import app.ridgecast.android.send.openInMessages
import app.ridgecast.android.timezone.TimeZoneState
import app.ridgecast.core.phone.PhoneNumberText
import app.ridgecast.core.phone.parsePhoneNumber
import app.ridgecast.core.request.RequestOption
import java.time.Instant

// phones turned sideways are shorter than this, and upright phones are taller
private val SHORT_SCREEN = 480.dp

/** The main screen: the request form, with the message it makes fixed at the bottom. */
@Composable
fun RequestScreen(
    entry: RequestEntry,
    search: LocationSearch,
    zones: TimeZoneState,
    update: (RequestEntry.() -> RequestEntry) -> Unit,
    onFindLocation: () -> Unit,
    onStopSearch: () -> Unit,
    onLink: (String) -> Unit,
) {
    // a daily forecast depends on the time, which has moved on when the user comes back to the app
    var checkedAt by remember { mutableStateOf(Instant.now()) }
    LifecycleResumeEffect(Unit) {
        checkedAt = Instant.now()
        onPauseOrDispose { }
    }
    val view = remember(entry, zones, checkedAt) { viewEntry(entry, zones, Instant.now()) }

    // a switch does not take the focus from a box by itself, so the user would never leave the box
    val focusManager = LocalFocusManager.current
    val choose: (RequestEntry.() -> RequestEntry) -> Unit = { change ->
        focusManager.clearFocus()
        update(change)
    }

    // the time has moved on since the preview was made, so the form is checked again
    val context = LocalContext.current
    val withMessage: ((String) -> Unit) -> Unit = { use ->
        focusManager.clearFocus()
        val now = Instant.now()
        checkedAt = now
        val preview = viewEntry(entry, zones, now).preview
        if (preview is Preview.Message) use(preview.text)
    }
    val copy = { withMessage { copyMessage(context, it) } }
    val open = {
        withMessage { message ->
            val phone = parsePhoneNumber(entry.phoneNumber)
            if (phone is PhoneNumberText.Valid) openInMessages(context, phone.number, message)
        }
    }

    val askAndFind = rememberLocationPermission(then = onFindLocation)
    val find = {
        focusManager.clearFocus()
        askAndFind()
    }

    // on a phone turned sideways, the message and the keyboard together would hide the box being typed in
    val keyboardOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val coversForm = keyboardOpen && LocalWindowInfo.current.containerDpSize.height < SHORT_SCREEN

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = { if (!coversForm) MessagePreview(view, entry, onCopy = copy, onOpen = open) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            AppHeader(onOpen = onLink)
            LocationSection(entry, view.problems[FormField.COORDINATES], update)
            LocationFinder(search, onFind = find, onStop = onStopSearch)
            ForecastSection(entry, choose)
            TrackerSection(entry, view.problems, update, choose)
            SwitchRow(
                label = stringResource(R.string.brief),
                detail = stringResource(R.string.brief_detail),
                checked = RequestOption.BRIEF in entry.choices,
                onChange = { on -> choose { withOption(RequestOption.BRIEF, on) } },
            )
            DestinationSection(entry, shownPhoneProblem(entry), update, choose)
            SmsTerms(entry.phoneNumber, onLink)
        }
    }
}
