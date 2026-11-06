package de.frinshy.sshorty.components.servers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.frinshy.sshorty.data.DataRepository
import de.frinshy.sshorty.data.models.Data
import de.frinshy.sshorty.data.models.Server
import de.frinshy.sshorty.util.isServerReachable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds
import kotlin.uuid.Uuid

@HiltViewModel
class ServersViewModel @Inject constructor(
    private val repository: DataRepository
) : ViewModel() {

    val data: StateFlow<Data> = repository.data

    private val _serverReachability = MutableStateFlow<Map<Uuid, Boolean>>(emptyMap())
    val serverReachability: StateFlow<Map<Uuid, Boolean>> = _serverReachability.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val reachabilitySemaphore = Semaphore(3)

    init {
        viewModelScope.launch {
            data.map { it.servers }.distinctUntilChanged().collect { servers ->
                servers.forEachIndexed { index, server ->
                    if (index > 0) delay((index * 100L).milliseconds)
                    refreshReachability(server)
                }
            }
        }
    }

    /** User-initiated refresh (shows the pull-to-refresh indicator). */
    fun refreshAll() {
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                checkAll()
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    /** Background refresh without the indicator; also drops state of deleted servers. */
    fun refreshQuietly() {
        viewModelScope.launch { checkAll() }
    }

    private suspend fun checkAll() = coroutineScope {
        val servers = data.value.servers
        val ids = servers.map { it.id }.toSet()
        _serverReachability.update { map -> map.filterKeys { it in ids } }
        servers.map { server -> launch { refreshReachabilityInternal(server) } }.joinAll()
    }

    private suspend fun refreshReachabilityInternal(server: Server) {
        reachabilitySemaphore.withPermit {
            val reachable = isServerReachable(server.host, server.port)
            _serverReachability.update { it + (server.id to reachable) }
        }
    }

    fun refreshReachability(server: Server) {
        viewModelScope.launch {
            refreshReachabilityInternal(server)
        }
    }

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

    fun deleteServer(server: Server) {
        repository.updateAsync {
            servers = servers.filter { it.id != server.id }
        }
    }
}
