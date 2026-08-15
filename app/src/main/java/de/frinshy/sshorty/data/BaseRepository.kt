package de.frinshy.sshorty.data

import de.frinshy.sshorty.util.JsonDataStore
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * BaseRepository provides a common interface for all repositories managing DataStore.
 */
abstract class BaseRepository<T>(
    private val dataStore: JsonDataStore<T>
) {
    /**
     * The current state of the data as a StateFlow.
     */
    val data: StateFlow<T> = dataStore.flow

    /**
     * Snapshot of the current data value.
     */
    val current: T get() = data.value

    /**
     * Updates the data using a lambda with receiver.
     * This allows updating properties directly: update { property = value }
     * Internally, it creates a copy to comply with DataStore's immutability requirements.
     */
    suspend fun update(block: T.() -> Unit) {
        dataStore.update { current ->
            val copy = clone(current)
            copy.apply(block)
            copy
        }
    }

    /**
     * Asynchronously updates the data on the repository's scope.
     * Convenient for fire-and-forget updates from UI or ViewModels.
     */
    fun updateAsync(block: T.() -> Unit) {
        dataStore.scope.launch {
            update(block)
        }
    }

    private fun clone(value: T): T {
        val string = dataStore.json.encodeToString(dataStore.serializer, value)
        return dataStore.json.decodeFromString(dataStore.serializer, string)
    }
}
