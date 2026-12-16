package com.ridgecast.app.request

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel

/**
 * Keeps the form while the screen is rebuilt, such as when the phone is turned sideways, and in
 * [saved] for when Android closes the app in the background.
 */
class RequestViewModel(private val saved: SavedStateHandle) : ViewModel() {
    var entry by mutableStateOf(savedEntry { saved.get<Any>(it) } ?: RequestEntry())
        private set

    fun update(change: RequestEntry.() -> RequestEntry) {
        entry = entry.change()
        entry.toSaved().forEach { (key, value) -> saved[key] = value }
    }
}
