package de.frinshy.sshorty.feature.servers

import de.frinshy.sshorty.core.model.Server
import de.frinshy.sshorty.testing.FakeReachabilityChecker
import de.frinshy.sshorty.testing.FakeServerRepository
import de.frinshy.sshorty.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ServersViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val online = Server(name = "Online", host = "up.example", user = "root")
    private val offline = Server(name = "Offline", host = "down.example", user = "root")

    private val repository = FakeServerRepository(listOf(online, offline))
    private val checker = FakeReachabilityChecker(reachableHosts = setOf("up.example"))

    // Created on first use, after the rule has replaced the main dispatcher.
    private val viewModel by lazy { ServersViewModel(repository, checker) }

    private fun statuses(): Map<String, ServerStatus> =
        (viewModel.uiState.value as ServersUiState.Success).servers
            .associate { it.server.name to it.status }

    @Test
    fun `starts in loading state until observed`() {
        assertEquals(ServersUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun `reports reachability of each server once observed`() = runTest {
        backgroundScope.launch { viewModel.uiState.collect() }
        runCurrent()

        assertEquals(
            mapOf("Online" to ServerStatus.Online, "Offline" to ServerStatus.Offline),
            statuses(),
        )
    }

    @Test
    fun `checks again after the poll interval`() = runTest {
        backgroundScope.launch { viewModel.uiState.collect() }
        runCurrent()
        checker.reachableHosts = setOf("up.example", "down.example")

        advanceTimeBy(31_000)

        assertEquals(ServerStatus.Online, statuses()["Offline"])
    }

    @Test
    fun `does not check while nobody is observing`() = runTest {
        runCurrent()
        advanceTimeBy(120_000)

        assertEquals(0, checker.checks)
    }

    @Test
    fun `refresh re-checks immediately and clears the refreshing flag`() = runTest {
        backgroundScope.launch { viewModel.uiState.collect() }
        runCurrent()
        checker.reachableHosts = emptySet()

        viewModel.refresh()
        runCurrent()

        val state = viewModel.uiState.value as ServersUiState.Success
        assertEquals(false, state.isRefreshing)
        assertEquals(ServerStatus.Offline, statuses()["Online"])
    }

    @Test
    fun `a server whose address changed is checked again`() = runTest {
        backgroundScope.launch { viewModel.uiState.collect() }
        runCurrent()

        viewModel.saveServer(offline.copy(host = "up.example"))
        runCurrent()

        assertEquals(ServerStatus.Online, statuses()["Offline"])
    }

    @Test
    fun `deleting a server removes it from the list`() = runTest {
        backgroundScope.launch { viewModel.uiState.collect() }
        runCurrent()

        viewModel.deleteServer(offline.id)
        runCurrent()

        assertEquals(setOf("Online"), statuses().keys)
    }
}
