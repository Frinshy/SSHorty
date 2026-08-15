package de.frinshy.sshorty.settings

import de.frinshy.sshorty.data.models.Settings
import de.frinshy.sshorty.util.JsonDataStore
import kotlinx.coroutines.flow.StateFlow

/**
 * SettingsRepository handles all app-wide settings logic.
 * It is decoupled from the Android Context and managed by a Dependency Container.
 */
class SettingsRepository(
    private val dataStore: JsonDataStore<Settings>
) {
    /**
     * The full settings object as a StateFlow.
     * Use .value for immediate access or collect it in the UI.
     */
    val settings: StateFlow<Settings> = dataStore.flow

    /**
     * Easy access to individual values (snapshot).
     */
    val darkMode get() = settings.value.darkMode
    val dynamicColors get() = settings.value.dynamicColors

    /**
     * Updates
     */
    suspend fun update(block: (Settings) -> Settings) = dataStore.update(block)

    suspend fun setDarkMode(enabled: Boolean?) = update { it.copy(darkMode = enabled) }
    suspend fun setDynamicColors(enabled: Boolean) = update { it.copy(dynamicColors = enabled) }
}
