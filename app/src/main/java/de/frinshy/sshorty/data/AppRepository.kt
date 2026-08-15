package de.frinshy.sshorty.data

import de.frinshy.sshorty.util.JsonDataStore
import kotlinx.serialization.Serializable

@Serializable
data class AppData(
    val lastSync: Long = 0L,
    val items: List<String> = emptyList()
)

/**
 * Repository for general app data.
 */
class AppRepository(
    private val dataStore: JsonDataStore<AppData>
) {
    val data = dataStore.flow
    
    val items get() = data.value.items
    val lastSync get() = data.value.lastSync

    suspend fun addItem(item: String) = dataStore.update {
        it.copy(items = it.items + item)
    }

    suspend fun updateSyncTime() = dataStore.update {
        it.copy(lastSync = System.currentTimeMillis())
    }
}
