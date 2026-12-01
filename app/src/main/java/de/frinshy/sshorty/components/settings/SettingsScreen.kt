@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package de.frinshy.sshorty.components.settings

import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.frinshy.sshorty.BuildConfig
import de.frinshy.sshorty.R
import de.frinshy.sshorty.components.SectionTitle
import de.frinshy.sshorty.components.ShapedIcon
import de.frinshy.sshorty.components.segmentedItemColors
import de.frinshy.sshorty.components.segmentedListPadding

/** Theme choices; `darkMode == null` means "follow the system". */
private enum class ThemeOption(@StringRes val label: Int, val darkMode: Boolean?) {
    SYSTEM(R.string.settings_theme_system, null),
    LIGHT(R.string.settings_theme_light, false),
    DARK(R.string.settings_theme_dark, true),
}

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val dynamicColorsSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = segmentedListPadding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
    ) {
        item { SectionTitle(stringResource(R.string.settings_section_appearance)) }

        item {
            ThemeSelector(
                selected = settings.darkMode,
                onSelect = viewModel::setDarkMode,
                shapes = ListItemDefaults.segmentedShapes(index = 0, count = 2)
            )
        }

        item {
            SwitchSettingItem(
                title = stringResource(R.string.settings_dynamic_colors),
                subtitle = stringResource(
                    if (dynamicColorsSupported) R.string.settings_dynamic_colors_summary
                    else R.string.settings_dynamic_colors_unavailable
                ),
                icon = R.drawable.ic_palette,
                iconShape = MaterialShapes.Flower,
                checked = dynamicColorsSupported && settings.dynamicColors,
                enabled = dynamicColorsSupported,
                onCheckedChange = viewModel::setDynamicColors,
                shapes = ListItemDefaults.segmentedShapes(index = 1, count = 2)
            )
        }

        item { SectionTitle(stringResource(R.string.settings_section_about)) }

        item {
            SegmentedListItem(
                shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
                colors = segmentedItemColors(),
                leadingContent = { SettingIcon(R.drawable.ic_info, MaterialShapes.Cookie12Sided) },
                supportingContent = {
                    Text(stringResource(R.string.settings_version, BuildConfig.VERSION_NAME))
                }
            ) {
                Text(stringResource(R.string.app_name))
            }
        }
    }
}

@Composable
private fun SettingIcon(icon: Int, shape: RoundedPolygon) {
    ShapedIcon(
        icon = icon,
        shape = shape,
        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
    )
}

@Composable
private fun ThemeSelector(
    selected: Boolean?,
    onSelect: (Boolean?) -> Unit,
    shapes: ListItemShapes,
) {
    SegmentedListItem(
        shapes = shapes,
        colors = segmentedItemColors(),
        leadingContent = { SettingIcon(R.drawable.ic_brightness, MaterialShapes.Sunny) },
        supportingContent = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
            ) {
                val options = ThemeOption.entries
                options.forEachIndexed { index, option ->
                    ToggleButton(
                        checked = selected == option.darkMode,
                        onCheckedChange = { onSelect(option.darkMode) },
                        shapes = when (index) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .semantics { role = Role.RadioButton }
                    ) {
                        Text(text = stringResource(option.label), maxLines = 1)
                    }
                }
            }
        }
    ) {
        Text(stringResource(R.string.settings_theme))
    }
}

@Composable
private fun SwitchSettingItem(
    title: String,
    subtitle: String,
    icon: Int,
    iconShape: RoundedPolygon,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    shapes: ListItemShapes,
    enabled: Boolean = true,
) {
    SegmentedListItem(
        onClick = { onCheckedChange(!checked) },
        shapes = shapes,
        enabled = enabled,
        colors = segmentedItemColors(),
        // The whole row is the switch; the Switch itself is only its visual state.
        modifier = Modifier.semantics {
            role = Role.Switch
            toggleableState = ToggleableState(checked)
        },
        leadingContent = { SettingIcon(icon, iconShape) },
        trailingContent = {
            Switch(
                checked = checked,
                onCheckedChange = null,
                enabled = enabled,
                thumbContent = if (checked) {
                    {
                        Icon(
                            painter = painterResource(R.drawable.ic_check),
                            contentDescription = null,
                            modifier = Modifier.size(SwitchDefaults.IconSize)
                        )
                    }
                } else {
                    null
                }
            )
        },
        supportingContent = { Text(subtitle) }
    ) {
        Text(title)
    }
}
