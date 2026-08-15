@file:OptIn(ExperimentalMaterial3Api::class)

package de.frinshy.sshorty.components.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.metadata
import androidx.navigation3.ui.NavDisplay
import de.frinshy.sshorty.components.servers.ServersScreen
import de.frinshy.sshorty.components.settings.SettingsScreen
import de.frinshy.sshorty.components.snippets.SnippetsScreen
import kotlinx.serialization.Serializable

@Serializable
enum class Destination(
    val label: String,
    val icon: ImageVector,
    val contentDescription: String,
    val screen: @Composable (Modifier) -> Unit,
) : NavKey {
    SNIPPETS(
        label = "Snippets",
        icon = Icons.Default.Terminal,
        contentDescription = "Snippets",
        screen = { modifier -> SnippetsScreen(modifier = modifier) }),
    SERVERS(
        label = "Servers",
        icon = Icons.Default.Dns,
        contentDescription = "Servers",
        screen = { modifier -> ServersScreen(modifier = modifier) }),
    SETTINGS(
        label = "Settings",
        icon = Icons.Default.Settings,
        contentDescription = "Settings",
        screen = { modifier -> SettingsScreen(modifier = modifier) });
}

@Preview()
@Composable
fun NavigationBarExample(modifier: Modifier = Modifier) {
    val startDestination = Destination.SNIPPETS
    val navigationState = rememberNavigationState(
        startRoute = startDestination,
        topLevelRoutes = Destination.entries.toSet()
    )
    val navigator = remember { Navigator(navigationState) }

    val entryProvider = entryProvider<NavKey> {
        entry<Destination>(
            metadata = metadata {
                put(NavDisplay.TransitionKey) { fadeIn() togetherWith fadeOut() }
            }
        ) { dest ->
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                topBar = {
                    TopAppBar(
                        title = { Text(dest.label) }
                    )
                }
            ) { innerPadding ->
                // Pass the padding to the screen modifier
                dest.screen(Modifier.padding(innerPadding))
            }
        }
    }

    NavigationSuiteScaffold(
        modifier = modifier,
        navigationSuiteItems = {
            Destination.entries.forEach { destination ->
                item(
                    selected = navigationState.topLevelRoute == destination,
                    onClick = {
                        navigator.navigate(destination)
                    },
                    icon = {
                        Icon(
                            destination.icon,
                            contentDescription = destination.contentDescription
                        )
                    },
                    label = { Text(destination.label) }
                )
            }
        }
    ) {
        NavDisplay(
            entries = navigationState.toEntries(entryProvider),
            onBack = { navigator.goBack() }
        )
    }
}
