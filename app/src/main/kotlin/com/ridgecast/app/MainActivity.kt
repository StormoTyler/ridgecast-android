package com.ridgecast.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ridgecast.app.navigation.AppScreens
import com.ridgecast.app.request.RequestScreen
import com.ridgecast.app.request.RequestViewModel
import com.ridgecast.app.ui.theme.RidgeCastTheme

class MainActivity : ComponentActivity() {
    private val requestViewModel: RequestViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val timeZones = (application as RidgeCastApp).timeZones
        setContent {
            RidgeCastTheme {
                val zones by timeZones.collectAsStateWithLifecycle()
                AppScreens { onLink ->
                    RequestScreen(
                        entry = requestViewModel.entry,
                        search = requestViewModel.search,
                        zones = zones,
                        update = requestViewModel::update,
                        onFindLocation = requestViewModel::findLocation,
                        onStopSearch = requestViewModel::stopSearch,
                        onLink = onLink,
                    )
                }
            }
        }
    }
}
