package de.frinshy.sshorty.core.ssh

import de.frinshy.sshorty.core.model.CommandResult
import de.frinshy.sshorty.core.model.Server

/** Runs single commands on remote servers. */
interface SshExecutor {

    /**
     * Connects to [server], runs [command] and waits for it to finish.
     *
     * @throws SshException if the command could not be started.
     */
    suspend fun execute(server: Server, command: String): CommandResult
}

/** Why a command never got to run. */
enum class SshFailure { Connection, Authentication, Rejected }

class SshException(
    val failure: SshFailure,
    message: String? = null,
    cause: Throwable? = null,
) : Exception(message, cause)
