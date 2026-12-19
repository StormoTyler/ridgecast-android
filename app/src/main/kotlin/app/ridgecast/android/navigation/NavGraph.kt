package app.ridgecast.android.navigation

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import app.ridgecast.android.R
import app.ridgecast.android.consent.ConsentScreen
import app.ridgecast.android.consent.currentVersions
import app.ridgecast.android.consent.loadAgreedVersions
import app.ridgecast.android.consent.policiesToAgreeTo
import app.ridgecast.android.consent.saveAgreedVersions
import app.ridgecast.android.content.Policy
import app.ridgecast.android.content.TextScreen
import app.ridgecast.android.content.readAbout
import app.ridgecast.android.content.readLicenses
import app.ridgecast.android.content.readPolicy

/** The addresses of the pages that are only inside the app. The policies have their web addresses. */
const val ABOUT = "about"
const val LICENSES = "licenses"

/**
 * Shows the page being read, or else the agreement until the user agrees, or else [main], which is
 * given a function that opens a link.
 */
@Composable
fun AppScreens(main: @Composable (onLink: (String) -> Unit) -> Unit) {
    val context = LocalContext.current
    val current = remember { currentVersions(context) }
    var agreed by remember { mutableStateOf(loadAgreedVersions(context)) }
    val toAgreeTo = policiesToAgreeTo(current, agreed)

    // the pages opened from one another, so going back returns to the one before
    var reading by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val address = reading.lastOrNull()
    val page = remember(address) { address?.let { readPage(context, it) } }
    val onLink: (String) -> Unit = { url ->
        if (url == ABOUT || url == LICENSES || policyAt(url) != null) reading = reading + url else openLink(context, url)
    }

    // keeps where each screen was scrolled to while another one is shown
    val screens = rememberSaveableStateHolder()
    when {
        page != null -> screens.SaveableStateProvider("page ${reading.size} $address") {
            TextScreen(page, onLink, onBack = { reading = reading.dropLast(1) })
        }
        toAgreeTo.isNotEmpty() -> screens.SaveableStateProvider("consent") {
            ConsentScreen(toAgreeTo, isUpdate = agreed.isNotEmpty(), onLink) {
                saveAgreedVersions(context, current)
                agreed = current
            }
        }
        else -> screens.SaveableStateProvider("main") { main(onLink) }
    }
}

/** The text of a page in the app, or null if there is none at [address]. */
private fun readPage(context: Context, address: String): String? = when (address) {
    ABOUT -> readAbout(context, LICENSES)
    LICENSES -> readLicenses(context)
    else -> policyAt(address)?.let { readPolicy(context, it) }
}

/** The bundled policy for a link to its web address, so it opens in the app without a connection. */
private fun policyAt(url: String): Policy? = Policy.entries.find { it.url == url }

private fun openLink(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
    } catch (_: ActivityNotFoundException) {
        // such as an email address on a phone without an email app
        Toast.makeText(context, context.getString(R.string.no_app_for_link, url), Toast.LENGTH_LONG).show()
    }
}
