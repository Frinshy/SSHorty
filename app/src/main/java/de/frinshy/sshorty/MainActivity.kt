package de.frinshy.sshorty

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import de.frinshy.sshorty.components.navigation.NavigationBarExample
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
        
        // 1. Enable edge-to-edge support at the window level
        enableEdgeToEdge()
        
        setContent {
            // 2. Observe settings at the very top of the hierarchy
            // Use collectAsStateWithLifecycle for efficient, lifecycle-aware updates
            val settings by settingsRepository.data.collectAsStateWithLifecycle()
            
            // 3. Apply settings immediately to the theme
            SSHortyTheme(
                darkTheme = settings.darkMode ?: isSystemInDarkTheme(),
                dynamicColor = settings.dynamicColors
            ) {
                SSHortyApp()
            }
        }
    }
}

@PreviewScreenSizes
@Composable
fun SSHortyApp() {
    NavigationBarExample(
        modifier = Modifier.fillMaxSize()
    )
}
