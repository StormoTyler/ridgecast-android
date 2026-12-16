package com.ridgecast.app.content

import android.content.Context
import androidx.annotation.StringRes
import com.ridgecast.app.R

/** A policy bundled with the app from shared/policies, so it can be read without a connection. */
enum class Policy(val fileName: String, val url: String, @StringRes val title: Int) {
    TERMS("terms.md", "https://ridgecast.app/terms", R.string.terms),
    PRIVACY("privacy.md", "https://ridgecast.app/privacy", R.string.privacy_policy),
}

fun readPolicy(context: Context, policy: Policy): String =
    context.assets.open(policy.fileName).bufferedReader().use { it.readText() }

/** The policy's "Effective" line, which changes whenever users must agree to it again. */
fun effectiveLine(policyText: String): String =
    policyText.lineSequence().first { it.startsWith("Effective ") }
