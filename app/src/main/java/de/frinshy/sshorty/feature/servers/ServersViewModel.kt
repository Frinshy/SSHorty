package de.frinshy.sshorty.feature.servers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.frinshy.sshorty.core.data.repository.ServerRepository
import de.frinshy.sshorty.core.model.Server
import de.frinshy.sshorty.core.ssh.ReachabilityChecker
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ServersViewModel @Inject constructor(
    private val serverRepository: ServerRepository,
    private val reachabilityChecker: ReachabilityChecker,
) : ViewModel() {

    private val reachability = MutableStateFlow<Map<Endpoint, Boolean>>(emptyMap())
    private val isRefreshing = MutableStateFlow(false)
    private val concurrentChecks = Semaphore(MAX_CONCURRENT_CHECKS)

    private val endpoints: Flow<Set<Endpoint>> = serverRepository.servers
        .map { servers -> servers.mapTo(mutableSetOf()) { it.endpoint } }
        .distinctUntilChanged()

    /**
     * Re-checks every server periodically. It emits nothing; it is merged into [uiState] only so
     * that polling runs exactly as long as the screen is observing, and stops in the background.
     */
    private val polling: Flow<Nothing> = endpoints.transformLatest { endpoints ->
        while (true) {
            check(endpoints)
            delay(POLL_INTERVAL)
        }
    }

    private val state: Flow<ServersUiState> = combine(
        serverRepository.servers,
        reachability,
        isRefreshing,
    ) { servers, reachability, isRefreshing ->
        ServersUiState.Success(
            servers = servers.map { server ->
                ServerListItem(
                    server = server,
                    status = when (reachability[server.endpoint]) {
                        true -> ServerStatus.Online
                        false -> ServerStatus.Offline
                        null -> ServerStatus.Checking
                    },
                )
            },
            isRefreshing = isRefreshing,
        )
    }

    val uiState: StateFlow<ServersUiState> = merge(state, polling).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ServersUiState.Loading,
    )

    /** Re-checks all servers right now, on the user's request. */
    fun refresh() {
        if (isRefreshing.value) return
        isRefreshing.value = true
        viewModelScope.launch {
            try {
                check(endpoints.first())
            } finally {
                isRefreshing.value = false
            }
        }
    }

    fun saveServer(server: Server) {
        viewModelScope.launch { serverRepository.upsertServer(server) }
    }

    fun deleteServer(id: Uuid) {
        viewModelScope.launch { serverRepository.deleteServer(id) }
    }

    private suspend fun check(endpoints: Set<Endpoint>) = coroutineScope {
        // Forget endpoints that no longer exist so an edited server starts over as "checking".
        reachability.update { known -> known.filterKeys { it in endpoints } }
        for (endpoint in endpoints) {
            launch {
                val reachable = concurrentChecks.withPermit {
                    reachabilityChecker.isReachable(endpoint.host, endpoint.port)
                }
                reachability.update { it + (endpoint to reachable) }
            }
        }
    }

    private data class Endpoint(val host: String, val port: Int)

    private val Server.endpoint get() = Endpoint(host, port)

    private companion object {
        val POLL_INTERVAL = 30.seconds
        const val MAX_CONCURRENT_CHECKS = 3
    }
}
