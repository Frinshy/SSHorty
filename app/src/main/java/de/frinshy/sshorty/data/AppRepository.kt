package de.frinshy.sshorty.data

import de.frinshy.sshorty.data.models.AppData
import de.frinshy.sshorty.util.JsonDataStore
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Repository for general app data.
 */
@Singleton
class AppRepository @Inject constructor(
    dataStore: JsonDataStore<AppData>
) : BaseRepository<AppData>(dataStore)
