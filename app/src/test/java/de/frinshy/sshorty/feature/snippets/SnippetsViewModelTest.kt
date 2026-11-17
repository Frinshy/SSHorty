package de.frinshy.sshorty.feature.snippets

import de.frinshy.sshorty.core.model.CommandExit
import de.frinshy.sshorty.core.model.CommandResult
import de.frinshy.sshorty.core.model.Server
import de.frinshy.sshorty.core.model.Snippet
import de.frinshy.sshorty.core.ssh.SshException
import de.frinshy.sshorty.core.ssh.SshFailure
import de.frinshy.sshorty.testing.FakeServerRepository
import de.frinshy.sshorty.testing.FakeSnippetRepository
import de.frinshy.sshorty.testing.FakeSshExecutor
import de.frinshy.sshorty.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SnippetsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val server = Server(name = "Homelab", host = "home.example", user = "root")
    private val snippet = Snippet(name = "Uptime", serverId = server.id, command = "uptime")

    private val servers = FakeServerRepository(listOf(server))
    private val snippets = FakeSnippetRepository(listOf(snippet))
    private val executor = FakeSshExecutor()

    // Created on first use, after the rule has replaced the main dispatcher.
    private val viewModel by lazy { SnippetsViewModel(servers, snippets, executor) }

    private fun TestScope.observe() {
        backgroundScope.launch { viewModel.uiState.collect() }
        runCurrent()
    }

    private fun state() = viewModel.uiState.value as SnippetsUiState.Success

    @Test
    fun `lists snippets with the server they run on`() = runTest {
        observe()

        val item = state().snippets.single()
        assertEquals(snippet, item.snippet)
        assertEquals(server, item.server)
        assertEquals(false, item.isRunning)
    }

    @Test
    fun `a snippet whose server was deleted has no server`() = runTest {
        observe()

        servers.deleteServer(server.id)
        runCurrent()

        assertNull(state().snippets.single().server)
    }

    @Test
    fun `running a snippet executes its command and queues the result`() = runTest {
        observe()

        viewModel.runSnippet(snippet.id)
        runCurrent()

        assertEquals(listOf(server to "uptime"), executor.executed)
        val result = state().runResults.single()
        assertEquals("Uptime", result.snippetName)
        assertEquals(
            SnippetRunOutcome.Finished(CommandResult(CommandExit.Code(0), "ok\n", "")),
            result.outcome,
        )
        assertEquals(false, state().snippets.single().isRunning)
    }

    @Test
    fun `a failed connection is reported instead of thrown`() = runTest {
        observe()
        executor.error = SshException(SshFailure.Authentication, "bad password")

        viewModel.runSnippet(snippet.id)
        runCurrent()

        assertEquals(
            SnippetRunOutcome.Failed(SshFailure.Authentication, "bad password"),
            state().runResults.single().outcome,
        )
    }

    @Test
    fun `a shown result is removed from the queue`() = runTest {
        observe()
        viewModel.runSnippet(snippet.id)
        runCurrent()

        viewModel.onRunResultShown(state().runResults.single().id)
        runCurrent()

        assertTrue(state().runResults.isEmpty())
    }

    @Test
    fun `a snippet without a server is not run`() = runTest {
        observe()
        servers.deleteServer(server.id)
        runCurrent()

        viewModel.runSnippet(snippet.id)
        runCurrent()

        assertTrue(executor.executed.isEmpty())
        assertTrue(state().runResults.isEmpty())
    }
}
