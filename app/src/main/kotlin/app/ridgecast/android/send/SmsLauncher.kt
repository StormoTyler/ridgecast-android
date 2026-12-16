package app.ridgecast.android.send

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.net.toUri
import app.ridgecast.android.R

/**
 * Opens the phone's messaging app with [message] written to [number], which must come from a
 * PhoneNumberText.Valid.
 *
 * Only the user can send it, there, and Android does not say whether they did.
 */
fun openInMessages(context: Context, number: String, message: String) {
    val intent = Intent(Intent.ACTION_SENDTO, "smsto:$number".toUri()).putExtra("sms_body", message)
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, R.string.no_messaging_app, Toast.LENGTH_LONG).show()
    }
}
