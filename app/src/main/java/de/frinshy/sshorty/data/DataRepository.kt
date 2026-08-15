package de.frinshy.sshorty.data

import de.frinshy.sshorty.data.models.Data
import de.frinshy.sshorty.util.JsonDataStore
import javax.inject.Inject
import javax.inject.Singleton

/**
 * DataRepository handles server configurations.
 */
@Singleton
class DataRepository @Inject constructor(
    dataStore: JsonDataStore<Data>
) : BaseRepository<Data>(dataStore)
