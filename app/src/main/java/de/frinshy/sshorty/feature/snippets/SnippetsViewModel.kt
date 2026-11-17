package de.frinshy.sshorty.feature.snippets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.frinshy.sshorty.core.data.repository.ServerRepository
import de.frinshy.sshorty.core.data.repository.SnippetRepository
import de.frinshy.sshorty.core.model.Snippet
import de.frinshy.sshorty.core.ssh.SshException
import de.frinshy.sshorty.core.ssh.SshExecutor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.uuid.Uuid

@HiltViewModel
class SnippetsViewModel @Inject constructor(
    private val serverRepository: ServerRepository,
    private val snippetRepository: SnippetRepository,
    private val sshExecutor: SshExecutor,
) : ViewModel() {

    private val running = MutableStateFlow<Set<Uuid>>(emptySet())
    private val runResults = MutableStateFlow<List<SnippetRunResult>>(emptyList())

    val uiState: StateFlow<SnippetsUiState> = combine(
        serverRepository.servers,
        snippetRepository.snippets,
        running,
        runResults,
    ) { servers, snippets, running, runResults ->
        val serversById = servers.associateBy { it.id }
        SnippetsUiState.Success(
            snippets = snippets.map { snippet ->
                SnippetListItem(
                    snippet = snippet,
                    server = serversById[snippet.serverId],
                    isRunning = snippet.id in running,
                )
            },
            servers = servers,
            runResults = runResults,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SnippetsUiState.Loading,
    )

    fun saveSnippet(snippet: Snippet) {
        viewModelScope.launch { snippetRepository.upsertSnippet(snippet) }
    }

    fun deleteSnippet(id: Uuid) {
        viewModelScope.launch { snippetRepository.deleteSnippet(id) }
    }

    /** Runs the snippet on its server. Does nothing if it is already running. */
    fun runSnippet(id: Uuid) {
        if (id in running.value) return
        running.update { it + id }

        viewModelScope.launch {
            try {
                val snippet =
                    snippetRepository.snippets.first().find { it.id == id } ?: return@launch
                val server = serverRepository.servers.first().find { it.id == snippet.serverId }
                    ?: return@launch

                val outcome = try {
                    SnippetRunOutcome.Finished(sshExecutor.execute(server, snippet.command))
                } catch (e: SshException) {
                    SnippetRunOutcome.Failed(e.failure, e.message)
                }
                runResults.update { it + SnippetRunResult(snippet.name, server.name, outcome) }
            } finally {
                running.update { it - id }
            }
        }
    }

    /** Called once the UI has told the user about a run result. */
    fun onRunResultShown(resultId: Uuid) {
        runResults.update { results -> results.filterNot { it.id == resultId } }
    }
}
