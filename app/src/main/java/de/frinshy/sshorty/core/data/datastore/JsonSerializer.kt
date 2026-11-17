package de.frinshy.sshorty.core.data.datastore

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.io.OutputStream

/** A DataStore [Serializer] that stores [T] as JSON using kotlinx.serialization. */
class JsonSerializer<T>(
    private val serializer: KSerializer<T>,
    override val defaultValue: T,
    private val json: Json = DataStoreJson,
) : Serializer<T> {

    override suspend fun readFrom(input: InputStream): T = try {
        json.decodeFromString(serializer, input.readBytes().decodeToString())
    } catch (exception: SerializationException) {
        throw CorruptionException("Unable to read DataStore", exception)
    }

    override suspend fun writeTo(t: T, output: OutputStream) {
        output.write(json.encodeToString(serializer, t).encodeToByteArray())
    }
}

/** Tolerates fields added or removed between app versions. */
val DataStoreJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}
