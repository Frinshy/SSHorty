package de.frinshy.sshorty.components.settings

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import de.frinshy.sshorty.data.SettingsRepository
import de.frinshy.sshorty.data.models.Settings
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: SettingsRepository
) : ViewModel() {

    val settings: StateFlow<Settings> = repository.data

    fun setDarkMode(enabled: Boolean?) {
        repository.updateAsync { darkMode = enabled }
    }

    fun setDynamicColors(enabled: Boolean) {
        repository.updateAsync { dynamicColors = enabled }
    }
}
