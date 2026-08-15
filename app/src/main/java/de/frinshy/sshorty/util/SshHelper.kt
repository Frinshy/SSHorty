package de.frinshy.sshorty.util

import com.jcraft.jsch.ChannelExec
import com.jcraft.jsch.JSch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

/**
 * Result of a remote command execution.
 */
data class SshCommandResult(
    val exitCode: Int,
    val stdout: String,
    val stderr: String
)

/**
 * Connects to [host]:[port] as [user], runs a single [command] over SSH,
 * and returns its exit code plus captured stdout/stderr.
 *
 * Uses mwiede/jsch. Runs on Dispatchers.IO so it's safe to call from
 * a ViewModel/coroutine scope on Android without blocking the main thread.
 */
suspend fun executeSshCommand(
    host: String,
    port: Int = 22,
    user: String,
    password: String? = null,
    privateKeyPath: String? = null,
    command: String,
    connectTimeoutMs: Int = 10_000,
    commandTimeoutMs: Long = 15_000
): SshCommandResult = withContext(Dispatchers.IO) {
    val jsch = JSch()
    privateKeyPath?.let { jsch.addIdentity(it) }

    val session = jsch.getSession(user, host, port).apply {
        password?.let { setPassword(it) }
        // In production, load known_hosts instead of disabling this check.
        setConfig("StrictHostKeyChecking", "no")
        connect(connectTimeoutMs)
    }

    val stdoutStream = ByteArrayOutputStream()
    val stderrStream = ByteArrayOutputStream()

    val channel = session.openChannel("exec") as ChannelExec
    channel.setCommand(command)
    channel.outputStream = stdoutStream
    channel.setErrStream(stderrStream)

    try {
        channel.connect(connectTimeoutMs)

        val deadline = System.currentTimeMillis() + commandTimeoutMs
        while (!channel.isClosed) {
            if (System.currentTimeMillis() > deadline) {
                throw RuntimeException("SSH command timed out after ${commandTimeoutMs}ms")
            }
            Thread.sleep(50)
        }

        SshCommandResult(
            exitCode = channel.exitStatus,
            stdout = stdoutStream.toString(Charsets.UTF_8.name()),
            stderr = stderrStream.toString(Charsets.UTF_8.name())
        )
    } finally {
        channel.disconnect()
        session.disconnect()
    }
}