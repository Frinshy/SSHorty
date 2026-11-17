package de.frinshy.sshorty.core.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import java.io.IOException

/**
 * Shows [default] when the file can't be read instead of failing the whole stream. The file itself
 * is left untouched, so nothing is lost if the read error was temporary.
 */
internal fun <T> Flow<T>.orDefaultOnReadError(default: T): Flow<T> = catch { exception ->
    if (exception is IOException) emit(default) else throw exception
}

/** Replaces the element with the same [key] in place, or appends [item] if there is none. */
internal fun <T, K> List<T>.upsert(item: T, key: (T) -> K): List<T> {
    val index = indexOfFirst { key(it) == key(item) }
    return if (index < 0) this + item else toMutableList().also { it[index] = item }
}
