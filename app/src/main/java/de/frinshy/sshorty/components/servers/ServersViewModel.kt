package de.frinshy.sshorty.components.servers

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import de.frinshy.sshorty.data.DataRepository
import de.frinshy.sshorty.data.models.Data
import de.frinshy.sshorty.data.models.Server
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class ServersViewModel @Inject constructor(
    private val repository: DataRepository
) : ViewModel() {

    val data: StateFlow<Data> = repository.data

    fun addServer(server: Server) {
        repository.updateAsync {
            servers = servers + server
        }
    }

    fun updateServer(server: Server) {
        repository.updateAsync {
            servers = servers.map { if (it.id == server.id) server else it }
        }
    }
}
