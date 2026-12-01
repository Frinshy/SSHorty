package de.frinshy.sshorty.feature.settings

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.frinshy.sshorty.BuildConfig
import de.frinshy.sshorty.R
import de.frinshy.sshorty.core.designsystem.component.GroupedListArrangement
import de.frinshy.sshorty.core.designsystem.component.SectionHeader
import de.frinshy.sshorty.core.designsystem.component.TopLevelScaffold
import de.frinshy.sshorty.core.designsystem.component.groupedListItemColors
import de.frinshy.sshorty.core.designsystem.theme.SSHortyTheme
import de.frinshy.sshorty.core.designsystem.theme.supportsDynamicColor
import de.frinshy.sshorty.core.model.Settings
import de.frinshy.sshorty.core.model.ThemeMode

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    bottomBarSpace: Dp = 0.dp,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SettingsContent(
        uiState = uiState,
        onThemeModeChange = viewModel::setThemeMode,
        onDynamicColorsChange = viewModel::setDynamicColors,
        modifier = modifier,
        bottomBarSpace = bottomBarSpace,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsContent(
    uiState: SettingsUiState,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorsChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    bottomBarSpace: Dp = 0.dp,
) {
    TopLevelScaffold(
        title = stringResource(R.string.destination_settings),
        modifier = modifier,
        bottomBarSpace = bottomBarSpace,
    ) { contentPadding ->
        if (uiState !is SettingsUiState.Success) return@TopLevelScaffold
        val settings = uiState.settings
        val haptics = LocalHapticFeedback.current

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = GroupedListArrangement,
        ) {
            item { SectionHeader(stringResource(R.string.settings_section_appearance)) }

            item {
                ThemeModeSelector(
                    selected = settings.themeMode,
                    onSelect = onThemeModeChange,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }

            item {
                val supported = supportsDynamicColor()
                val checked = settings.dynamicColors && supported
                SegmentedListItem(
                    checked = checked,
                    onCheckedChange = {
                        haptics.performHapticFeedback(
                            if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff
                        )
                        onDynamicColorsChange(it)
                    },
                    enabled = supported,
                    shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
                    colors = groupedListItemColors(),
                    leadingContent = {
                        Icon(painterResource(R.drawable.ic_palette), contentDescription = null)
                    },
                    supportingContent = {
                        Text(
                            stringResource(
                                if (supported) {
                                    R.string.settings_dynamic_colors_description
                                } else {
                                    R.string.settings_dynamic_colors_unsupported
                                }
                            )
                        )
                    },
                    trailingContent = {
                        Switch(
                            checked = checked,
                            onCheckedChange = null,
                            enabled = supported,
                            thumbContent = if (checked) {
                                {
                                    Icon(
                                        painterResource(R.drawable.ic_check),
                                        contentDescription = null,
                                        modifier = Modifier.size(SwitchDefaults.IconSize),
                                    )
                                }
                            } else {
                                null
                            },
                        )
                    },
                ) {
                    Text(stringResource(R.string.settings_dynamic_colors))
                }
            }

            item { SectionHeader(stringResource(R.string.settings_section_about)) }

            item {
                SegmentedListItem(
                    shapes = ListItemDefaults.segmentedShapes(index = 0, count = 3),
                    colors = groupedListItemColors(),
                    leadingContent = {
                        Icon(painterResource(R.drawable.ic_info), contentDescription = null)
                    },
                    supportingContent = {
                        Text(stringResource(R.string.settings_version, BuildConfig.VERSION_NAME))
                    },
                ) {
                    Text(stringResource(R.string.app_name))
                }
            }

            item {
                LinkItem(
                    title = stringResource(R.string.settings_developer),
                    subtitle = stringResource(R.string.settings_developer_name),
                    icon = R.drawable.ic_person,
                    url = DEVELOPER_URL,
                    index = 1,
                )
            }

            item {
                LinkItem(
                    title = stringResource(R.string.settings_source_code),
                    subtitle = stringResource(R.string.settings_source_code_link),
                    icon = R.drawable.ic_code,
                    url = SOURCE_CODE_URL,
                    index = 2,
                )
            }
        }
    }
}

private const val DEVELOPER_URL = "https://github.com/Frinshy"
private const val SOURCE_CODE_URL = "https://github.com/Frinshy/SSHorty"

/** A row of the About group that opens [url] in the browser. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LinkItem(
    title: String,
    subtitle: String,
    @DrawableRes icon: Int,
    url: String,
    index: Int,
) {
    val uriHandler = LocalUriHandler.current
    SegmentedListItem(
        onClick = { uriHandler.openUri(url) },
        shapes = ListItemDefaults.segmentedShapes(index = index, count = 3),
        colors = groupedListItemColors(),
        leadingContent = { Icon(painterResource(icon), contentDescription = null) },
        trailingContent = {
            Icon(
                painterResource(R.drawable.ic_open_in_new),
                contentDescription = stringResource(R.string.settings_opens_in_browser),
            )
        },
        supportingContent = { Text(subtitle) },
    ) {
        Text(title)
    }
}

private enum class ThemeModeOption(
    val mode: ThemeMode,
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
) {
    System(ThemeMode.System, R.string.settings_theme_system, R.drawable.ic_brightness_auto),
    Light(ThemeMode.Light, R.string.settings_theme_light, R.drawable.ic_light_mode),
    Dark(ThemeMode.Dark, R.string.settings_theme_dark, R.drawable.ic_dark_mode),
}

/** A connected button group: the expressive replacement for a segmented button. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ThemeModeSelector(
    selected: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = ThemeModeOption.entries
    Row(
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        options.forEachIndexed { index, option ->
            ToggleButton(
                checked = selected == option.mode,
                onCheckedChange = { onSelect(option.mode) },
                // Unselected options get the same bright surface as list items, so they stay
                // visible as buttons against the screen background.
                colors = ToggleButtonDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.surfaceBright,
                ),
                shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                modifier = Modifier
                    .weight(1f)
                    .semantics { role = Role.RadioButton },
            ) {
                Icon(
                    painterResource(option.icon),
                    contentDescription = null,
                    modifier = Modifier.size(ToggleButtonDefaults.IconSize),
                )
                Spacer(Modifier.width(ToggleButtonDefaults.IconSpacing))
                Text(stringResource(option.label), maxLines = 1)
            }
        }
    }
}

@Preview
@Composable
private fun SettingsContentPreview() {
    SSHortyTheme {
        SettingsContent(
            uiState = SettingsUiState.Success(Settings()),
            onThemeModeChange = {},
            onDynamicColorsChange = {},
        )
    }
}
