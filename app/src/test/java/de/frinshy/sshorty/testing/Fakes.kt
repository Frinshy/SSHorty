package de.frinshy.sshorty.testing

import de.frinshy.sshorty.core.data.repository.ServerRepository
import de.frinshy.sshorty.core.data.repository.SnippetRepository
import de.frinshy.sshorty.core.model.CommandExit
import de.frinshy.sshorty.core.model.CommandResult
import de.frinshy.sshorty.core.model.Server
import de.frinshy.sshorty.core.model.Snippet
import de.frinshy.sshorty.core.ssh.ReachabilityChecker
import de.frinshy.sshorty.core.ssh.SshExecutor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlin.uuid.Uuid

class FakeServerRepository(initial: List<Server> = emptyList()) : ServerRepository {
    override val servers = MutableStateFlow(initial)

    override suspend fun upsertServer(server: Server) {
        servers.update { list ->
            if (list.any { it.id == server.id }) {
                list.map { if (it.id == server.id) server else it }
            } else {
                list + server
            }
        }
    }

    override suspend fun deleteServer(id: Uuid) {
        servers.update { list -> list.filterNot { it.id == id } }
    }
}

class FakeSnippetRepository(initial: List<Snippet> = emptyList()) : SnippetRepository {
    override val snippets = MutableStateFlow(initial)

    override suspend fun upsertSnippet(snippet: Snippet) {
        snippets.update { list ->
            if (list.any { it.id == snippet.id }) {
                list.map { if (it.id == snippet.id) snippet else it }
            } else {
                list + snippet
            }
        }
    }

    override suspend fun deleteSnippet(id: Uuid) {
        snippets.update { list -> list.filterNot { it.id == id } }
    }
}

/** Reports the hosts in [reachableHosts] as online and counts how often it was asked. */
class FakeReachabilityChecker(var reachableHosts: Set<String> = emptySet()) : ReachabilityChecker {
    var checks = 0
        private set

    override suspend fun isReachable(host: String, port: Int): Boolean {
        checks++
        return host in reachableHosts
    }
}

/** Returns [result] for every command, or throws [error] if one is set. */
class FakeSshExecutor(
    var result: CommandResult = CommandResult(CommandExit.Code(0), stdout = "ok\n", stderr = ""),
    var error: Exception? = null,
) : SshExecutor {
    val executed = mutableListOf<Pair<Server, String>>()

    override suspend fun execute(server: Server, command: String): CommandResult {
        executed += server to command
        error?.let { throw it }
        return result
    }
}
