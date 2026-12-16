package com.ridgecast.app.request

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.ridgecast.app.location.LocationFailure
import com.ridgecast.app.location.LocationSearch
import com.ridgecast.app.location.findFix
import com.ridgecast.app.location.gpsFixes
import com.ridgecast.app.location.gpsProblem
import com.ridgecast.app.send.loadPhoneNumber
import com.ridgecast.app.send.savePhoneNumber
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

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

    var search: LocationSearch by mutableStateOf(LocationSearch.Idle)
        private set

    private var searchJob: Job? = null

    fun update(change: RequestEntry.() -> RequestEntry) {
        val before = entry
        entry = entry.change()
        entry.toSaved().forEach { (key, value) -> saved[key] = value }
        phoneNumberToKeep(before, entry)?.let { savePhoneNumber(app, it) }
        // a location found later must not replace what the user has typed since
        if (entry.coordinates != before.coordinates) stopSearch()
    }

    /** Puts the phone's location in the coordinates box, once it is found. */
    fun findLocation() {
        stopSearch()
        val problem = gpsProblem(app)
        if (problem != null) {
            search = LocationSearch.Failed(problem)
            return
        }
        // the old coordinates must not be sent while the user waits for the new ones
        update { withoutCoordinates() }
        search = LocationSearch.Searching
        searchJob = viewModelScope.launch {
            val fix = findFix(gpsFixes(app))
            if (fix == null) search = LocationSearch.Failed(LocationFailure.NOT_FOUND)
            else update { withLocation(fix) }
        }
    }

    fun stopSearch() {
        searchJob?.cancel()
        searchJob = null
        search = LocationSearch.Idle
    }
}
