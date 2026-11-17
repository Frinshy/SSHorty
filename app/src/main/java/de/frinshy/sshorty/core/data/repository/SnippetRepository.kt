package de.frinshy.sshorty.core.data.repository

import androidx.datastore.core.DataStore
import de.frinshy.sshorty.core.data.datastore.UserData
import de.frinshy.sshorty.core.model.Snippet
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import kotlin.uuid.Uuid

interface SnippetRepository {
    val snippets: Flow<List<Snippet>>

    /** Replaces the snippet with the same id, or adds it if there is none. */
    suspend fun upsertSnippet(snippet: Snippet)

    suspend fun deleteSnippet(id: Uuid)
}

class DataStoreSnippetRepository @Inject constructor(
    private val dataStore: DataStore<UserData>,
) : SnippetRepository {

    override val snippets: Flow<List<Snippet>> =
        dataStore.data.orDefaultOnReadError(UserData()).map { it.snippets }.distinctUntilChanged()

    override suspend fun upsertSnippet(snippet: Snippet) {
        dataStore.updateData { it.copy(snippets = it.snippets.upsert(snippet, Snippet::id)) }
    }

    override suspend fun deleteSnippet(id: Uuid) {
        dataStore.updateData { data -> data.copy(snippets = data.snippets.filterNot { it.id == id }) }
    }
}
