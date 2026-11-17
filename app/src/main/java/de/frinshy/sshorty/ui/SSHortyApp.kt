package de.frinshy.sshorty.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import androidx.window.core.layout.WindowSizeClass
import de.frinshy.sshorty.feature.servers.ServersScreen
import de.frinshy.sshorty.feature.settings.SettingsScreen
import de.frinshy.sshorty.feature.snippets.SnippetsScreen
import de.frinshy.sshorty.navigation.Navigator
import de.frinshy.sshorty.navigation.TopLevelDestination
import de.frinshy.sshorty.navigation.rememberNavigationState
import de.frinshy.sshorty.navigation.toEntries

/**
 * The app shell: the current top-level screen plus navigation that adapts to the window. Compact
 * windows get a floating toolbar with the screen's primary action attached; wider ones a
 * navigation rail with the action at its top.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SSHortyApp(modifier: Modifier = Modifier) {
    val navigationState = rememberNavigationState(
        startRoute = TopLevelDestination.Snippets,
        topLevelRoutes = TopLevelDestination.entries.toSet(),
    )
    val navigator = remember(navigationState) { Navigator(navigationState) }
    val currentDestination = navigationState.topLevelRoute as TopLevelDestination

    // The primary action lives in the app-level navigation, but what it creates belongs to the
    // screen. The tap is recorded here and the matching screen picks it up and acknowledges it.
    var createRequest by rememberSaveable { mutableStateOf<TopLevelDestination?>(null) }
    val consumeCreateRequest = { createRequest = null }

    val useNavigationRail = currentWindowAdaptiveInfo().windowSizeClass
        .isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    val bottomBarSpace = if (useNavigationRail) 0.dp else NavigationToolbarSpace

    val entryProvider = entryProvider<NavKey> {
        entry<TopLevelDestination> { destination ->
            when (destination) {
                TopLevelDestination.Snippets -> SnippetsScreen(
                    createRequested = createRequest == destination,
                    onCreateRequestConsumed = consumeCreateRequest,
                    onAddServer = {
                        navigator.navigate(TopLevelDestination.Servers)
                        createRequest = TopLevelDestination.Servers
                    },
                    bottomBarSpace = bottomBarSpace,
                )

                TopLevelDestination.Servers -> ServersScreen(
                    createRequested = createRequest == destination,
                    onCreateRequestConsumed = consumeCreateRequest,
                    bottomBarSpace = bottomBarSpace,
                )

                TopLevelDestination.Settings -> SettingsScreen(bottomBarSpace = bottomBarSpace)
            }
        }
    }

    val onPrimaryAction = { createRequest = currentDestination }
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surfaceContainer) {
        Row {
            if (useNavigationRail) {
                SSHortyNavigationRail(
                    currentDestination = currentDestination,
                    onNavigate = navigator::navigate,
                    onPrimaryAction = onPrimaryAction,
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .then(
                        if (useNavigationRail) {
                            // The rail already keeps clear of the start edge.
                            Modifier.consumeWindowInsets(
                                WindowInsets.safeDrawing.only(WindowInsetsSides.Start)
                            )
                        } else {
                            Modifier
                        }
                    )
            ) {
                NavDisplay(
                    entries = navigationState.toEntries(entryProvider),
                    onBack = navigator::goBack,
                    // Top-level destinations are peers, so they cross-fade rather than slide.
                    transitionSpec = { fadeIn(effects) togetherWith fadeOut(effects) },
                    popTransitionSpec = { fadeIn(effects) togetherWith fadeOut(effects) },
                    predictivePopTransitionSpec = { fadeIn(effects) togetherWith fadeOut(effects) },
                )
                if (!useNavigationRail) {
                    SSHortyNavigationToolbar(
                        currentDestination = currentDestination,
                        onNavigate = navigator::navigate,
                        onPrimaryAction = onPrimaryAction,
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
            }
        }
    }
}
