package de.frinshy.sshorty

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import de.frinshy.sshorty.navigation.NavigationBarExample
import de.frinshy.sshorty.ui.theme.SSHortyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SSHortyTheme {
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