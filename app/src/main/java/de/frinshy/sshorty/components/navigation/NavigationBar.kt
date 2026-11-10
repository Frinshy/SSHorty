@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package de.frinshy.sshorty.components.navigation

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.metadata
import androidx.navigation3.ui.NavDisplay
import de.frinshy.sshorty.R
import de.frinshy.sshorty.components.servers.ServersScreen
import de.frinshy.sshorty.components.settings.SettingsScreen
import de.frinshy.sshorty.components.snippets.SnippetsScreen
import kotlinx.serialization.Serializable

/**
 * Top-level destinations. Each screen receives a [Modifier] (already offset below the top app bar)
 * and [PaddingValues] it should apply as list content padding so content can scroll beneath the
 * floating toolbar.
 */
@Serializable
enum class Destination(
    val label: String,
    @DrawableRes val icon: Int,
    val screen: @Composable (Modifier, PaddingValues) -> Unit,
) : NavKey {
    SNIPPETS(
        label = "Snippets",
        icon = R.drawable.ic_terminal,
        screen = { modifier, padding ->
            SnippetsScreen(
                modifier = modifier,
                contentPadding = padding
            )
        }),
    SERVERS(
        label = "Servers",
        icon = R.drawable.ic_dns,
        screen = { modifier, padding ->
            ServersScreen(
                modifier = modifier,
                contentPadding = padding
            )
        }),
    SETTINGS(
        label = "Settings",
        icon = R.drawable.ic_settings,
        screen = { modifier, padding ->
            SettingsScreen(
                modifier = modifier,
                contentPadding = padding
            )
        });
}

@Preview
@Composable
fun NavigationBarExample(modifier: Modifier = Modifier) {
    val startDestination = Destination.SNIPPETS
    val navigationState = rememberNavigationState(
        startRoute = startDestination,
        topLevelRoutes = Destination.entries.toSet()
    )
    val navigator = remember { Navigator(navigationState) }

    // Screens sit on surfaceContainer so the brighter grouped list items stand out from it.
    val screenColor = MaterialTheme.colorScheme.surfaceContainer
    // Animations take their specs from the theme's expressive motion scheme.
    val motion = MaterialTheme.motionScheme

    val entryProvider = entryProvider<NavKey> {
        entry<Destination>(
            metadata = metadata {
                put(NavDisplay.TransitionKey) {
                    fadeIn(motion.defaultEffectsSpec()) togetherWith fadeOut(motion.defaultEffectsSpec())
                }
            }
        ) { dest ->
            val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                containerColor = screenColor,
                topBar = {
                    LargeFlexibleTopAppBar(
                        title = { Text(dest.label) },
                        scrollBehavior = scrollBehavior,
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = screenColor,
                            scrolledContainerColor = screenColor,
                        ),
                    )
                }
            ) { innerPadding ->
                dest.screen(
                    Modifier.padding(top = innerPadding.calculateTopPadding()),
                    PaddingValues(bottom = innerPadding.calculateBottomPadding() + FloatingToolbarSpace)
                )
            }
        }
    }

    Box(modifier = modifier) {
        NavDisplay(
            entries = navigationState.toEntries(entryProvider),
            onBack = { navigator.goBack() }
        )

        HorizontalFloatingToolbar(
            expanded = true,
            colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .offset(y = -FloatingToolbarDefaults.ScreenOffset),
        ) {
            Destination.entries.forEach { destination ->
                val selected = navigationState.topLevelRoute == destination
                ToggleButton(
                    checked = selected,
                    onCheckedChange = { navigator.navigate(destination) },
                    colors = ToggleButtonDefaults.colors(
                        containerColor = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        checkedContainerColor = MaterialTheme.colorScheme.primary,
                        checkedContentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier.semantics { role = Role.Tab },
                ) {
                    Icon(
                        painterResource(destination.icon),
                        contentDescription = if (selected) null else destination.label
                    )
                    AnimatedVisibility(
                        visible = selected,
                        enter = fadeIn(motion.fastEffectsSpec()) + expandHorizontally(motion.fastSpatialSpec()),
                        exit = fadeOut(motion.fastEffectsSpec()) + shrinkHorizontally(motion.fastSpatialSpec()),
                    ) {
                        Row {
                            Spacer(Modifier.width(ToggleButtonDefaults.IconSpacing))
                            Text(destination.label, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

/** Room lists leave at the bottom so their last item can scroll clear of the floating toolbar. */
private val FloatingToolbarSpace =
    FloatingToolbarDefaults.ContainerSize + FloatingToolbarDefaults.ScreenOffset
