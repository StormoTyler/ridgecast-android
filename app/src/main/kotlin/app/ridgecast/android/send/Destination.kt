package app.ridgecast.android.send

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/** The RidgeCast server's number, as it is shown. */
const val DEFAULT_PHONE_NUMBER = "+1 (888) 688-0230"

private const val PHONE_NUMBER = "phoneNumber"

/** The number the user last chose, or the default. */
fun loadPhoneNumber(context: Context): String =
    destination(context).getString(PHONE_NUMBER, null) ?: DEFAULT_PHONE_NUMBER

/**
 * Keeps [text] for the next time the app starts.
 *
 * The default itself is not kept, so anyone who uses it gets the new one if an update changes it.
 */
fun savePhoneNumber(context: Context, text: String) = destination(context).edit {
    if (text == DEFAULT_PHONE_NUMBER) remove(PHONE_NUMBER) else putString(PHONE_NUMBER, text)
}

private fun destination(context: Context): SharedPreferences =
    context.getSharedPreferences("destination", Context.MODE_PRIVATE)
