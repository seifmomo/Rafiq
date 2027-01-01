package com.rafiq.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.rafiq.app.data.local.TokenManager
import com.rafiq.app.data.local.UserPreferences
import com.rafiq.app.presentation.navigation.RafiqNavigation
import com.rafiq.app.presentation.navigation.Screen
import com.rafiq.app.ui.theme.RAFIQTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var userPreferences: UserPreferences

    @Inject
    lateinit var tokenManager: TokenManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val darkThemePref by userPreferences.darkTheme.collectAsState(initial = "system")
            val fontSizePref by userPreferences.fontSize.collectAsState(initial = "normal")
            val fontFamilyPref by userPreferences.fontFamily.collectAsState(initial = "default")
            val introCompleted by userPreferences.introCompleted.collectAsState(initial = null)
            val token by tokenManager.getToken.collectAsState(initial = null)

            val useDarkTheme = when (darkThemePref) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
            }

            val tokenValue = token
            val introValue = introCompleted
            val startDestination = when {
                tokenValue == null || introValue == null -> null
                tokenValue.isEmpty() -> Screen.Login.route
                !introValue -> Screen.Intro.route
                else -> Screen.Home.route
            }

            RAFIQTheme(darkTheme = useDarkTheme, fontSize = fontSizePref, fontFamily = fontFamilyPref) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    if (startDestination == null) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    } else {
                        RafiqNavigation(startDestination = startDestination)
                    }
                }
            }
        }
    }
}
