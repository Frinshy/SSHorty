package de.frinshy.sshorty.core.data.repository

import androidx.datastore.core.DataStore
import de.frinshy.sshorty.core.data.datastore.UserData
import de.frinshy.sshorty.core.model.Server
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import kotlin.uuid.Uuid

interface ServerRepository {
    val servers: Flow<List<Server>>

    /** Replaces the server with the same id, or adds it if there is none. */
    suspend fun upsertServer(server: Server)

    /** Deletes the server. Snippets that target it are kept so they can be reassigned. */
    suspend fun deleteServer(id: Uuid)
}

class DataStoreServerRepository @Inject constructor(
    private val dataStore: DataStore<UserData>,
) : ServerRepository {

    override val servers: Flow<List<Server>> =
        dataStore.data.orDefaultOnReadError(UserData()).map { it.servers }.distinctUntilChanged()

    override suspend fun upsertServer(server: Server) {
        dataStore.updateData { it.copy(servers = it.servers.upsert(server, Server::id)) }
    }

    override suspend fun deleteServer(id: Uuid) {
        dataStore.updateData { data -> data.copy(servers = data.servers.filterNot { it.id == id }) }
    }
}
