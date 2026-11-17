package de.frinshy.sshorty.feature.snippets

import de.frinshy.sshorty.core.model.CommandResult
import de.frinshy.sshorty.core.model.Server
import de.frinshy.sshorty.core.model.Snippet
import de.frinshy.sshorty.core.ssh.SshFailure
import kotlin.uuid.Uuid

data class SnippetListItem(
    val snippet: Snippet,
    /** The server the snippet runs on, or null if that server has been deleted. */
    val server: Server?,
    val isRunning: Boolean,
)

sealed interface SnippetRunOutcome {
    /** The command ran; it may still have exited with an error code. */
    data class Finished(val result: CommandResult) : SnippetRunOutcome

    /** The command never ran. [detail] is the technical reason, if the SSH layer gave one. */
    data class Failed(val failure: SshFailure, val detail: String?) : SnippetRunOutcome
}

/** A finished run the user hasn't been told about yet. */
data class SnippetRunResult(
    val snippetName: String,
    val serverName: String,
    val outcome: SnippetRunOutcome,
    val id: Uuid = Uuid.random(),
)

sealed interface SnippetsUiState {
    data object Loading : SnippetsUiState

    data class Success(
        val snippets: List<SnippetListItem>,
        val servers: List<Server>,
        /** Oldest first; each is removed once the UI reports it as shown. */
        val runResults: List<SnippetRunResult> = emptyList(),
    ) : SnippetsUiState
}
