package de.frinshy.sshorty.components.snippets

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.frinshy.sshorty.data.DataRepository
import de.frinshy.sshorty.data.models.Data
import de.frinshy.sshorty.data.models.Server
import de.frinshy.sshorty.data.models.Snippet
import de.frinshy.sshorty.util.executeSshCommand
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.uuid.Uuid

/** Outcome of running a snippet, shown to the user once. */
sealed interface SnippetRunResult {
    val snippetName: String

    data class Finished(override val snippetName: String, val exitCode: String) : SnippetRunResult
    data class Failed(override val snippetName: String, val message: String?) : SnippetRunResult
    data class ServerMissing(override val snippetName: String) : SnippetRunResult
}

@HiltViewModel
class SnippetsViewModel @Inject constructor(
    private val repository: DataRepository
) : ViewModel() {

    val data: StateFlow<Data> = repository.data

    private val _running = MutableStateFlow<Set<Uuid>>(emptySet())

    /** Ids of the snippets that are currently executing. */
    val running: StateFlow<Set<Uuid>> = _running.asStateFlow()

    private val _results = Channel<SnippetRunResult>(Channel.BUFFERED)
    val results: Flow<SnippetRunResult> = _results.receiveAsFlow()

    fun addSnippet(snippet: Snippet) {
        repository.updateAsync {
            snippets = snippets + snippet
        }
    }

    fun updateSnippet(snippet: Snippet) {
        repository.updateAsync {
            snippets = snippets.map { if (it.id == snippet.id) snippet else it }
        }
    }

    fun deleteSnippet(snippet: Snippet) {
        repository.updateAsync {
            snippets = snippets.filter { it.id != snippet.id }
        }
    }

    fun executeSnippet(snippet: Snippet) {
        if (snippet.id in _running.value) return
        val server: Server = data.value.servers.find { it.id == snippet.serverId } ?: run {
            _results.trySend(SnippetRunResult.ServerMissing(snippet.name))
            return
        }

        _running.update { it + snippet.id }
        viewModelScope.launch {
            try {
                val result = executeSshCommand(
                    host = server.host,
                    port = server.port,
                    user = server.user,
                    password = server.password,
                    command = snippet.command
                )
                _results.send(SnippetRunResult.Finished(snippet.name, result.exitCode))
            } catch (e: Exception) {
                Log.e("SnippetsViewModel", "SSH execution failed", e)
                _results.send(SnippetRunResult.Failed(snippet.name, e.message))
            } finally {
                _running.update { it - snippet.id }
            }
        }
    }
}
