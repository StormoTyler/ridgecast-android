package app.ridgecast.android.consent

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.ridgecast.android.R
import app.ridgecast.android.content.MarkdownView
import app.ridgecast.android.content.Policy

/**
 * Asks the user to agree to the [policies] before they can use the app.
 *
 * [isUpdate] is whether they have agreed to an earlier version.
 */
@Composable
fun ConsentScreen(policies: Set<Policy>, isUpdate: Boolean, onLink: (String) -> Unit, onAgree: () -> Unit) {
    val intro = when {
        !isUpdate -> R.string.consent_welcome
        policies == setOf(Policy.TERMS) -> R.string.consent_terms_changed
        policies == setOf(Policy.PRIVACY) -> R.string.consent_privacy_changed
        else -> R.string.consent_both_changed
    }
    Scaffold { padding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(24.dp),
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
        ) {
            MarkdownView(stringResource(intro) + "\n" + stringResource(R.string.consent_statement), onLink)
            Button(onClick = onAgree, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.agree)) }
        }
    }
}
