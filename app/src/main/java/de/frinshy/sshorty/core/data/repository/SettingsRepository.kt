package de.frinshy.sshorty.core.data.repository

import androidx.datastore.core.DataStore
import de.frinshy.sshorty.core.model.Settings
import de.frinshy.sshorty.core.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface SettingsRepository {
    val settings: Flow<Settings>

    suspend fun setThemeMode(mode: ThemeMode)

    suspend fun setDynamicColors(enabled: Boolean)
}

class DataStoreSettingsRepository @Inject constructor(
    private val dataStore: DataStore<Settings>,
) : SettingsRepository {

    override val settings: Flow<Settings> = dataStore.data.orDefaultOnReadError(Settings())

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.updateData { it.withThemeMode(mode) }
    }

    override suspend fun setDynamicColors(enabled: Boolean) {
        dataStore.updateData { it.copy(dynamicColors = enabled) }
    }
}
