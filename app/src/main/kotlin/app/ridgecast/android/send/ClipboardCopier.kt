package app.ridgecast.android.send

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import app.ridgecast.android.R

/** Copies [message] as it is. This does not send it. */
fun copyMessage(context: Context, message: String) {
    val label = context.getString(R.string.app_name)
    context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(label, message))
    // Android 13 and later show what was copied by themselves
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        Toast.makeText(context, R.string.copied, Toast.LENGTH_SHORT).show()
    }
}
