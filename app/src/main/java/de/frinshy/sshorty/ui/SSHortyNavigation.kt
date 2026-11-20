package de.frinshy.sshorty.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.frinshy.sshorty.R
import de.frinshy.sshorty.core.designsystem.theme.SSHortyTheme
import de.frinshy.sshorty.navigation.TopLevelDestination

/** Height a screen must leave free at the bottom so content can scroll clear of the toolbar. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal val NavigationToolbarSpace =
    FloatingToolbarDefaults.ContainerSize + FloatingToolbarDefaults.ScreenOffset

/**
 * Navigation for compact windows: a floating toolbar holding the destinations, with the current
 * destination's primary action as a floating action button beside it.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SSHortyNavigationToolbar(
    currentDestination: TopLevelDestination,
    onNavigate: (TopLevelDestination) -> Unit,
    onPrimaryAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = MaterialTheme.motionScheme
    val toolbarColors = FloatingToolbarDefaults.standardFloatingToolbarColors()

    // Keeps the button's label while it animates away on a destination without an action.
    var lastPrimaryAction by remember { mutableStateOf(currentDestination.primaryAction) }
    currentDestination.primaryAction?.let { lastPrimaryAction = it }

    Row(
        modifier = modifier
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
            )
            .padding(
                horizontal = FloatingToolbarDefaults.ScreenOffset,
                vertical = FloatingToolbarDefaults.ScreenOffset,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HorizontalFloatingToolbar(
            expanded = true,
            colors = toolbarColors,
            modifier = Modifier.selectableGroup(),
        ) {
            TopLevelDestination.entries.forEach { destination ->
                val selected = destination == currentDestination
                val label = stringResource(destination.label)
                ToggleButton(
                    checked = selected,
                    onCheckedChange = { onNavigate(destination) },
                    colors = ToggleButtonDefaults.colors(
                        containerColor = Color.Transparent,
                        contentColor = toolbarColors.toolbarContentColor,
                        checkedContainerColor = MaterialTheme.colorScheme.primary,
                        checkedContentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier.semantics { role = Role.Tab },
                ) {
                    Icon(
                        painterResource(destination.icon),
                        // The visible label names the selected tab; the others need a description.
                        contentDescription = if (selected) null else label,
                    )
                    AnimatedVisibility(
                        visible = selected,
                        enter = fadeIn(motion.fastEffectsSpec()) +
                                expandHorizontally(motion.fastSpatialSpec()),
                        exit = fadeOut(motion.fastEffectsSpec()) +
                                shrinkHorizontally(motion.fastSpatialSpec()),
                    ) {
                        Row {
                            Spacer(Modifier.width(ToggleButtonDefaults.IconSpacing))
                            Text(label, maxLines = 1)
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = currentDestination.primaryAction != null,
            enter = fadeIn(motion.fastEffectsSpec()) + scaleIn(motion.fastSpatialSpec()) +
                    expandHorizontally(motion.fastSpatialSpec()),
            exit = fadeOut(motion.fastEffectsSpec()) + scaleOut(motion.fastSpatialSpec()) +
                    shrinkHorizontally(motion.fastSpatialSpec()),
        ) {
            Box(
                Modifier
                    .padding(start = 8.dp)
                    .size(56.dp)
            ) {
                FloatingToolbarDefaults.StandardFloatingActionButton(onClick = onPrimaryAction) {
                    Icon(
                        painterResource(R.drawable.ic_add),
                        contentDescription = lastPrimaryAction?.let { stringResource(it) },
                    )
                }
            }
        }
    }
}

/** Navigation for medium and larger windows. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SSHortyNavigationRail(
    currentDestination: TopLevelDestination,
    onNavigate: (TopLevelDestination) -> Unit,
    onPrimaryAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primaryAction = currentDestination.primaryAction
    WideNavigationRail(
        modifier = modifier,
        header = {
            // Kept in the layout on destinations without an action so the items don't jump, and
            // inset so the button is centered over the items of the collapsed rail.
            Box(
                Modifier
                    .padding(start = 20.dp)
                    .size(56.dp)
            ) {
                if (primaryAction != null) {
                    FloatingActionButton(
                        onClick = onPrimaryAction,
                        elevation = FloatingActionButtonDefaults.bottomAppBarFabElevation(),
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_add),
                            contentDescription = stringResource(primaryAction),
                        )
                    }
                }
            }
        },
    ) {
        TopLevelDestination.entries.forEach { destination ->
            WideNavigationRailItem(
                selected = destination == currentDestination,
                onClick = { onNavigate(destination) },
                icon = { Icon(painterResource(destination.icon), contentDescription = null) },
                label = { Text(stringResource(destination.label)) },
                railExpanded = false,
            )
        }
    }
}

@Preview
@Composable
private fun NavigationToolbarPreview() {
    SSHortyTheme {
        SSHortyNavigationToolbar(
            currentDestination = TopLevelDestination.Snippets,
            onNavigate = {},
            onPrimaryAction = {},
        )
    }
}

@Preview
@Composable
private fun NavigationRailPreview() {
    SSHortyTheme {
        SSHortyNavigationRail(
            currentDestination = TopLevelDestination.Servers,
            onNavigate = {},
            onPrimaryAction = {},
        )
    }
}
