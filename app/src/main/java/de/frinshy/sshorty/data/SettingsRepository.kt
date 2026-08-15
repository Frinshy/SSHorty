package de.frinshy.sshorty.data

import de.frinshy.sshorty.data.models.Settings
import de.frinshy.sshorty.util.JsonDataStore
import javax.inject.Inject
import javax.inject.Singleton

/**
 * SettingsRepository handles all app-wide settings logic.
 */
@Singleton
class SettingsRepository @Inject constructor(
    dataStore: JsonDataStore<Settings>
) : BaseRepository<Settings>(dataStore)
