package de.frinshy.sshorty.util

import android.content.Context
import androidx.datastore.core.DataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import java.io.IOException

/**
 * Default Json configuration used for DataStore.
 */
val DefaultJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

/**
 * A wrapper around DataStore to provide easy access and scalability.
 */
class JsonDataStore<T>(
    private val dataStore: DataStore<T>,
    val scope: CoroutineScope,
    private val defaultValue: T,
    val serializer: KSerializer<T>,
    val json: Json = DefaultJson
) {
    /**
     * The current state of the data as a StateFlow.
     * Accessible via `.value` or by collecting it.
     */
    val flow: StateFlow<T> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(defaultValue)
            } else {
                throw exception
            }
        }
        .stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = defaultValue
        )

    /**
     * The current value (shorthand for flow.value).
     */
    val value: T get() = flow.value

    /**
     * Updates the data asynchronously.
     */
    suspend fun update(transform: (T) -> T) {
        dataStore.updateData { transform(it) }
    }
}

/**
 * Helper to create a JsonDataStore easily.
 */
fun <T> createJsonDataStore(
    context: Context,
    fileName: String,
    serializer: KSerializer<T>,
    defaultValue: T,
    scope: CoroutineScope
): JsonDataStore<T> {
    // We can't use the 'dataStore' delegate here directly as a property, 
    // but we can create a DataStore instance.
    // However, DataStore instances should be singletons per file.
    // For simplicity in this pattern, we rely on the user providing the DataStore instance 
    // or using a factory that ensures singletons.
    
    // A better way is to define the delegate and then wrap it.
    return JsonDataStore(
        dataStore = DataStoreFactory.getOrCreate(context, fileName, serializer, defaultValue),
        scope = scope,
        defaultValue = defaultValue,
        serializer = serializer
    )
}

/**
 * Internal factory to ensure we don't create multiple DataStore instances for the same file.
 */
private object DataStoreFactory {
    private val instances = mutableMapOf<String, DataStore<*>>()

    @Suppress("UNCHECKED_CAST")
    fun <T> getOrCreate(
        context: Context,
        fileName: String,
        serializer: KSerializer<T>,
        defaultValue: T
    ): DataStore<T> {
        return instances.getOrPut(fileName) {
            // Using a simple file-based DataStore creation
            androidx.datastore.core.DataStoreFactory.create(
                serializer = JsonSerializer(serializer, defaultValue),
                produceFile = { context.filesDir.resolve("datastore/$fileName") }
            )
        } as DataStore<T>
    }
}
