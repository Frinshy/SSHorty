@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package de.frinshy.sshorty.components.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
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
 * A top level screen. [screen] receives a [Modifier] carrying the top/side insets and the
 * [PaddingValues] its scrolling content should apply so it can scroll behind the floating bar.
 */
@Serializable
enum class Destination(
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
    val screen: @Composable (Modifier, PaddingValues) -> Unit,
) : NavKey {
    SNIPPETS(
        label = R.string.nav_snippets,
        icon = R.drawable.ic_terminal,
        screen = { modifier, padding -> SnippetsScreen(modifier, padding) }),
    SERVERS(
        label = R.string.nav_servers,
        icon = R.drawable.ic_dns,
        screen = { modifier, padding -> ServersScreen(modifier, padding) }),
    SETTINGS(
        label = R.string.nav_settings,
        icon = R.drawable.ic_settings,
        screen = { modifier, padding -> SettingsScreen(modifier, padding) });
}

/**
 * Space reserved below scrolling content so its last item can scroll clear of the floating bar.
 * 80dp is the height of the toolbar when it hosts a FAB (the medium FAB size).
 */
private val FloatingNavBarSpace = 80.dp + FloatingToolbarDefaults.ScreenOffset

@Composable
fun AppNavigation(modifier: Modifier = Modifier) {
    val startDestination = Destination.SNIPPETS
    val navigationState = rememberNavigationState(
        startRoute = startDestination,
        topLevelRoutes = Destination.entries.toSet()
    )
    val navigator = remember { Navigator(navigationState) }

    // The primary action each screen currently wants to show in the floating bar.
    val actions = remember { mutableStateMapOf<Destination, PrimaryAction>() }

    // Screens and their app bar share one tinted background; list items sit on it as tiles.
    val backgroundColor = MaterialTheme.colorScheme.surfaceContainer
    val motion = MaterialTheme.motionScheme
    val enterFade = motion.defaultEffectsSpec<Float>()
    val exitFade = motion.fastEffectsSpec<Float>()
    val enterScale = motion.defaultSpatialSpec<Float>()

    val entryProvider = entryProvider<NavKey> {
        entry<Destination>(
            metadata = metadata {
                put(NavDisplay.TransitionKey) {
                    fadeIn(enterFade) + scaleIn(enterScale, initialScale = 0.94f) togetherWith
                            fadeOut(exitFade)
                }
            }
        ) { dest ->
            val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
            val setAction = remember(dest) {
                { action: PrimaryAction? ->
                    if (action == null) actions.remove(dest) else actions[dest] = action
                    Unit
                }
            }
            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                containerColor = backgroundColor,
                topBar = {
                    LargeFlexibleTopAppBar(
                        title = { Text(stringResource(dest.label)) },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = backgroundColor,
                            scrolledContainerColor = backgroundColor
                        ),
                        scrollBehavior = scrollBehavior
                    )
                }
            ) { innerPadding ->
                val layoutDirection = LocalLayoutDirection.current
                CompositionLocalProvider(LocalPrimaryActionHost provides setAction) {
                    dest.screen(
                        Modifier.padding(
                            start = innerPadding.calculateStartPadding(layoutDirection),
                            top = innerPadding.calculateTopPadding(),
                            end = innerPadding.calculateEndPadding(layoutDirection)
                        ),
                        PaddingValues(
                            bottom = innerPadding.calculateBottomPadding() + FloatingNavBarSpace
                        )
                    )
                }
            }
        }
    }

    Box(modifier = modifier) {
        NavDisplay(
            entries = navigationState.toEntries(entryProvider),
            onBack = { navigator.goBack() }
        )

        val toolbarModifier = Modifier
            .align(Alignment.BottomCenter)
            .navigationBarsPadding()
            .padding(bottom = FloatingToolbarDefaults.ScreenOffset)
        val colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors()
        val items: @Composable RowScope.() -> Unit = {
            Row(Modifier.selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
                Destination.entries.forEach { destination ->
                    FloatingNavItem(
                        selected = navigationState.topLevelRoute == destination,
                        onClick = { navigator.navigate(destination) },
                        icon = destination.icon,
                        label = stringResource(destination.label)
                    )
                }
            }
        }

        val action = actions[navigationState.topLevelRoute]
        if (action != null) {
            HorizontalFloatingToolbar(
                expanded = true,
                floatingActionButton = {
                    FloatingToolbarDefaults.VibrantFloatingActionButton(onClick = action.onClick) {
                        Icon(
                            painterResource(action.icon),
                            contentDescription = stringResource(action.contentDescription)
                        )
                    }
                },
                colors = colors,
                modifier = toolbarModifier,
                content = items
            )
        } else {
            HorizontalFloatingToolbar(
                expanded = true,
                colors = colors,
                modifier = toolbarModifier,
                content = items
            )
        }
    }
}

/**
 * Item of the floating navigation bar. The selected item expands into a pill showing its label,
 * unselected items collapse to just their icon.
 */
@Composable
private fun FloatingNavItem(
    selected: Boolean,
    onClick: () -> Unit,
    @DrawableRes icon: Int,
    label: String,
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val containerColor by animateColorAsState(
        targetValue = if (selected) colors.primary else Color.Transparent,
        animationSpec = motion.defaultEffectsSpec(),
        label = "navItemContainer"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) colors.onPrimary else colors.onPrimaryContainer,
        animationSpec = motion.defaultEffectsSpec(),
        label = "navItemContent"
    )

    Surface(
        selected = selected,
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        modifier = Modifier.semantics { role = Role.Tab },
    ) {
        Row(
            modifier = Modifier
                .height(48.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // The visible label is only shown when selected, so the icon carries the name otherwise.
            Icon(painterResource(icon), contentDescription = if (selected) null else label)
            AnimatedVisibility(
                visible = selected,
                enter = fadeIn(motion.defaultEffectsSpec()) +
                        expandHorizontally(motion.defaultSpatialSpec()),
                exit = fadeOut(motion.fastEffectsSpec()) +
                        shrinkHorizontally(motion.fastSpatialSpec())
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }
    }
}
