package de.frinshy.sshorty.core.model

/** How a remote command ended. */
sealed interface CommandExit {
    /** The process exited on its own with [code]; `0` means success. */
    data class Code(val code: Long) : CommandExit

    /** The process was killed by [signal] (name without the `SIG` prefix, e.g. `KILL`). */
    data class Signal(val signal: String) : CommandExit

    /** The server closed the channel without reporting an exit status. */
    data object Unknown : CommandExit
}

/** Outcome of a remote command that ran to completion. */
data class CommandResult(
    val exit: CommandExit,
    val stdout: String,
    val stderr: String,
) {
    val isSuccess: Boolean get() = exit == CommandExit.Code(0)
}
