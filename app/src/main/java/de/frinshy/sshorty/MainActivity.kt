package de.frinshy.sshorty

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import de.frinshy.sshorty.components.navigation.AppNavigation
import de.frinshy.sshorty.data.SettingsRepository
import de.frinshy.sshorty.ui.theme.SSHortyTheme
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val settings by settingsRepository.data.collectAsStateWithLifecycle()
            SSHortyTheme(
                darkTheme = settings.darkMode ?: isSystemInDarkTheme(),
                dynamicColor = settings.dynamicColors
            ) {
                AppNavigation(modifier = Modifier.fillMaxSize())
            }
        }
    }
}
