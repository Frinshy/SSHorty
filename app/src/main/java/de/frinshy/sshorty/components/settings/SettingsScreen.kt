@file:OptIn(ExperimentalMaterial3Api::class)

package de.frinshy.sshorty.components.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.frinshy.sshorty.BuildConfig

/**
 * SettingsScreen uses Hilt's hiltViewModel() to get the SettingsViewModel.
 */
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    onAboutClick: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    // The 'modifier' here contains the padding from the Scaffold's top bar
    LazyColumn(
        modifier = modifier.fillMaxSize()
    ) {
        item { SettingsSectionTitle("Appearance") }

        item {
            SwitchSettingItem(
                title = "Dark theme",
                subtitle = when (settings.darkMode ?: isSystemInDarkTheme()) {
                    true -> "On"
                    false -> "Off"
                },
                checked = settings.darkMode == true,
                onCheckedChange = { isChecked ->
                    viewModel.setDarkMode(isChecked)
                }
            )
        }

        item {
            SwitchSettingItem(
                title = "Dynamic colors",
                subtitle = "Use colors from your wallpaper",
                checked = settings.dynamicColors,
                onCheckedChange = { isChecked ->
                    viewModel.setDynamicColors(isChecked)
                }
            )
        }

        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            SettingsSectionTitle("About")
        }

        item {
            ListItem(
                headlineContent = { Text("About this app") },
                supportingContent = { Text("Version ${BuildConfig.VERSION_NAME}") },
                modifier = Modifier.clickable(onClick = onAboutClick)
            )
        }
    }
}

@Composable
private fun SettingsSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, top = 20.dp, bottom = 8.dp)
    )
}

@Composable
private fun SwitchSettingItem(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(subtitle) },
        trailingContent = {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
        },
        modifier = Modifier.clickable { onCheckedChange(!checked) }
    )
}
