package de.frinshy.sshorty.components.servers

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import de.frinshy.sshorty.data.DataRepository
import de.frinshy.sshorty.data.models.Data
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class ServersViewModel @Inject constructor(
    private val repository: DataRepository
) : ViewModel() {

    val data: StateFlow<Data> = repository.data
}
