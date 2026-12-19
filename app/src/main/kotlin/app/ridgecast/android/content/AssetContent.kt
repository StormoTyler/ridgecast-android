package app.ridgecast.android.content

import android.content.Context
import androidx.annotation.StringRes
import app.ridgecast.android.R

/** A policy bundled with the app from shared/policies, so it can be read without a connection. */
enum class Policy(val fileName: String, val url: String, @StringRes val title: Int) {
    TERMS("terms.md", "https://ridgecast.app/terms", R.string.terms),
    PRIVACY("privacy.md", "https://ridgecast.app/privacy", R.string.privacy_policy),
}

fun readPolicy(context: Context, policy: Policy): String = readAsset(context, policy.fileName)

/**
 * The About page from shared/about, followed by a link to the licenses at [licensesAddress] and the
 * app's version.
 */
fun readAbout(context: Context, licensesAddress: String): String {
    val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName
    val licenses = "[${context.getString(R.string.licenses)}]($licensesAddress)"
    return readAsset(context, "about.md") + "\n" + licenses + "\n" + context.getString(R.string.version, version)
}

/** The licenses of the libraries in this app. Only the Android app has this page. */
fun readLicenses(context: Context): String = readAsset(context, "licenses.md")

private fun readAsset(context: Context, fileName: String): String =
    context.assets.open(fileName).bufferedReader().use { it.readText() }

/** The policy's "Effective" line, which changes whenever users must agree to it again. */
fun effectiveLine(policyText: String): String =
    policyText.lineSequence().first { it.startsWith("Effective ") }
