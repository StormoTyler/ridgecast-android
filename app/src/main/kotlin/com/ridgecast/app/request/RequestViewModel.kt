package com.ridgecast.app.request

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import com.ridgecast.app.send.loadPhoneNumber
import com.ridgecast.app.send.savePhoneNumber

/**
 * Keeps the form while the screen is rebuilt, such as when the phone is turned sideways, and in
 * [saved] for when Android closes the app in the background.
 *
 * Only the phone number is kept after the user closes the app.
 */
class RequestViewModel(private val app: Application, private val saved: SavedStateHandle) : AndroidViewModel(app) {
    var entry by mutableStateOf(
        savedEntry { saved.get<Any>(it) } ?: RequestEntry(phoneNumber = loadPhoneNumber(app)),
    )
        private set

    fun update(change: RequestEntry.() -> RequestEntry) {
        val before = entry
        entry = entry.change()
        entry.toSaved().forEach { (key, value) -> saved[key] = value }
        phoneNumberToKeep(before, entry)?.let { savePhoneNumber(app, it) }
    }
}
