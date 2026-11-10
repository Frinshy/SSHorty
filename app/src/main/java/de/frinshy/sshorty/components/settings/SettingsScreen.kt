@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package de.frinshy.sshorty.components.settings

import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.frinshy.sshorty.BuildConfig
import de.frinshy.sshorty.R
import de.frinshy.sshorty.components.common.groupedListItemColors
import de.frinshy.sshorty.components.common.withListGutter

private enum class ThemeOption(
    val label: String,
    @DrawableRes val icon: Int,
    val darkMode: Boolean?
) {
    SYSTEM("System", R.drawable.ic_brightness_auto, null),
    LIGHT("Light", R.drawable.ic_light_mode, false),
    DARK("Dark", R.drawable.ic_dark_mode, true),
}

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val dynamicColorSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding.withListGutter(),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
    ) {
        item { SettingsSectionTitle("Theme") }

        item {
            ThemeSelector(
                selected = settings.darkMode,
                onSelect = viewModel::setDarkMode,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        item {
            val checked = settings.dynamicColors && dynamicColorSupported
            SegmentedListItem(
                checked = checked,
                onCheckedChange = viewModel::setDynamicColors,
                enabled = dynamicColorSupported,
                shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
                colors = groupedListItemColors(),
                leadingContent = {
                    Icon(
                        painterResource(R.drawable.ic_palette),
                        contentDescription = null
                    )
                },
                supportingContent = {
                    Text(
                        if (dynamicColorSupported) "Use colors from your wallpaper"
                        else "Requires Android 12 or newer"
                    )
                },
                trailingContent = {
                    Switch(
                        checked = checked,
                        onCheckedChange = null,
                        enabled = dynamicColorSupported,
                        thumbContent = if (checked) {
                            {
                                Icon(
                                    painterResource(R.drawable.ic_check),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        } else null
                    )
                },
            ) {
                Text("Dynamic colors")
            }
        }

        item { SettingsSectionTitle("About") }

        item {
            SegmentedListItem(
                shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
                colors = groupedListItemColors(),
                leadingContent = {
                    Icon(
                        painterResource(R.drawable.ic_info),
                        contentDescription = null
                    )
                },
                supportingContent = { Text("Version ${BuildConfig.VERSION_NAME}") },
            ) {
                Text("SSHorty")
            }
        }
    }
}

@Composable
private fun ThemeSelector(
    selected: Boolean?,
    onSelect: (Boolean?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = ThemeOption.entries
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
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
                    .semantics { role = Role.RadioButton },
            ) {
                Icon(
                    painterResource(option.icon),
                    contentDescription = null,
                    modifier = Modifier.size(ToggleButtonDefaults.IconSize)
                )
                Spacer(Modifier.width(ToggleButtonDefaults.IconSpacing))
                Text(option.label, maxLines = 1)
            }
        }
    }
}

@Composable
private fun SettingsSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp)
    )
}
