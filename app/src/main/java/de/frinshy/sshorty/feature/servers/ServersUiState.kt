package de.frinshy.sshorty.feature.servers

import de.frinshy.sshorty.core.model.Server

enum class ServerStatus { Checking, Online, Offline }

data class ServerListItem(
    val server: Server,
    val status: ServerStatus,
)

sealed interface ServersUiState {
    data object Loading : ServersUiState

    data class Success(
        val servers: List<ServerListItem>,
        /** A refresh the user asked for is in progress. */
        val isRefreshing: Boolean = false,
    ) : ServersUiState
}
