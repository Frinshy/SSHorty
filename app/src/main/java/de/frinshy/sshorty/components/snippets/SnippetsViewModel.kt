package de.frinshy.sshorty.components.snippets

import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import de.frinshy.sshorty.data.DataRepository
import de.frinshy.sshorty.data.models.Data
import de.frinshy.sshorty.data.models.Server
import de.frinshy.sshorty.data.models.Snippet
import de.frinshy.sshorty.util.executeSshCommand
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.uuid.Uuid

@HiltViewModel
class SnippetsViewModel @Inject constructor(
    private val repository: DataRepository, @ApplicationContext private val context: Context
) : ViewModel() {

    val data: StateFlow<Data> = repository.data

    private val _runningSnippets = MutableStateFlow<Set<Uuid>>(emptySet())
    val runningSnippets: StateFlow<Set<Uuid>> = _runningSnippets.asStateFlow()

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
        val server: Server = data.value.servers.find { it.id == snippet.serverId } ?: return
        if (snippet.id in _runningSnippets.value) return
        _runningSnippets.update { it + snippet.id }

        viewModelScope.launch {
            try {
                val result = executeSshCommand(
                    host = server.host,
                    port = server.port,
                    user = server.user,
                    password = server.password,
                    command = snippet.command
                )
                Toast.makeText(context, "Code ${result.exitCode}", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Log.e("SnippetsViewModel", "SSH execution failed", e)
                Toast.makeText(context, "SSH Error: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                _runningSnippets.update { it - snippet.id }
            }
        }
    }
}
