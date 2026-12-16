package app.ridgecast.android.consent

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import app.ridgecast.android.content.Policy
import app.ridgecast.android.content.effectiveLine
import app.ridgecast.android.content.readPolicy

/** The "Effective" line of each policy. */
typealias PolicyVersions = Map<Policy, String>

/** The versions bundled with the app. */
fun currentVersions(context: Context): PolicyVersions =
    Policy.entries.associateWith { effectiveLine(readPolicy(context, it)) }

/** The versions that the user last agreed to, without any policy they never agreed to. */
fun loadAgreedVersions(context: Context): PolicyVersions = Policy.entries.mapNotNull { policy ->
    consent(context).getString(policy.fileName, null)?.let { policy to it }
}.toMap()

fun saveAgreedVersions(context: Context, versions: PolicyVersions) = consent(context).edit {
    versions.forEach { (policy, version) -> putString(policy.fileName, version) }
}

/** The policies that the user must agree to before going on: those new to them or changed since. */
fun policiesToAgreeTo(current: PolicyVersions, agreed: PolicyVersions): Set<Policy> =
    current.keys.filter { current[it] != agreed[it] }.toSet()

// left out of backups by name in res/xml
private fun consent(context: Context): SharedPreferences =
    context.getSharedPreferences("consent", Context.MODE_PRIVATE)
