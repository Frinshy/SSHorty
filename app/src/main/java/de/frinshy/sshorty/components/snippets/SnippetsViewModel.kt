package de.frinshy.sshorty.components.snippets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.frinshy.sshorty.data.DataRepository
import de.frinshy.sshorty.data.models.Data
import de.frinshy.sshorty.data.models.Snippet
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SnippetsViewModel @Inject constructor(
    private val repository: DataRepository
) : ViewModel() {

    val data: StateFlow<Data> = repository.data

    fun addSnippet(snippet: Snippet) {
        viewModelScope.launch {
            repository.update {
                snippets = snippets + snippet
            }
        }
    }

    fun updateSnippet(snippet: Snippet) {
        viewModelScope.launch {
            repository.update {
                snippets = snippets.map { if (it.id == snippet.id) snippet else it }
            }
        }
    }

    fun deleteSnippet(snippet: Snippet) {
        viewModelScope.launch {
            repository.update {
                snippets = snippets.filter { it.id != snippet.id }
            }
        }
    }
}
