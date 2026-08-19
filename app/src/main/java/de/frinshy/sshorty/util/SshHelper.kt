package de.frinshy.sshorty.util

import com.jcraft.jsch.ChannelExec
import com.jcraft.jsch.JSch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.connectbot.sshlib.AuthResult
import org.connectbot.sshlib.ConnectResult
import org.connectbot.sshlib.HostKeyVerifier
import org.connectbot.sshlib.SessionExit
import org.connectbot.sshlib.SshClient
import org.connectbot.sshlib.SshClientConfig
import java.io.ByteArrayOutputStream
import java.net.InetSocketAddress
import java.net.Socket

/**
 * A [HostKeyVerifier] that trusts all server host keys.
 */
private object AllowAllHostKeyVerifier : HostKeyVerifier {
    override suspend fun verify(key: org.connectbot.sshlib.PublicKey): Boolean = true
}

/**
 * Result of a remote command execution.
 */
data class SshCommandResult(
    val exitCode: String, val stdout: String, val stderr: String
)

/**
 * Checks if a server is reachable on the given [host] and [port].
 * Performs a simple TCP connection attempt.
 */
suspend fun isServerReachable(
    host: String, port: Int = 22, timeoutMs: Int = 5000
): Boolean = withContext(Dispatchers.IO) {
    try {
        Socket().use { socket ->
            socket.connect(InetSocketAddress(host, port), timeoutMs)
            true
        }
    } catch (e: Exception) {
        false
    }
}

suspend fun executeSshCommand(
    host: String,
    port: Int = 22,
    user: String,
    password: String = "",
    command: String
): SshCommandResult = withContext(Dispatchers.IO) {
    val client = SshClient(SshClientConfig {
        this.host = host
        this.port = port
        this.preferPasswordAuth = true
        this.hostKeyVerifier = AllowAllHostKeyVerifier
    })

    try {
        check(client.connect() is ConnectResult.Success) { "SSH connection failed" }
        val authResult = client.authenticatePassword(user, password)
        check(authResult is AuthResult.Success) {
            "SSH authentication failed: $authResult"
        }

        val session = checkNotNull(client.openSession()) { "Failed to open SSH session" }
        session.use {
            check(session.requestExec(command)) { "Server rejected exec request" }

            val stdoutBuilder = StringBuilder()
            val stderrBuilder = StringBuilder()

            coroutineScope {
                launch {
                    for (chunk in session.stdout) {
                        stdoutBuilder.append(String(chunk, Charsets.UTF_8))
                    }
                }
                launch {
                    for (chunk in session.stderr) {
                        stderrBuilder.append(String(chunk, Charsets.UTF_8))
                    }
                }
            }

            val exitInfo = session.exitInfo.await()
            val exitCode = when (exitInfo) {
                is SessionExit.Status -> exitInfo.code.toString()
                is SessionExit.Signal -> "Signal: ${exitInfo.signalName}"
                null -> "unknown"
            }

            SshCommandResult(
                exitCode = exitCode,
                stdout = stdoutBuilder.toString(),
                stderr = stderrBuilder.toString()
            )
        }
    } finally {
        client.disconnect()
    }
}

/**
 * Connects to [host]:[port] as [user], runs a single [command] over SSH,
 * and returns its exit code plus captured stdout/stderr.
 *
 * Uses mwiede/jsch. Runs on Dispatchers.IO so it's safe to call from
 * a ViewModel/coroutine scope on Android without blocking the main thread.
 */
suspend fun executeSshCommand2(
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
        timeout = connectTimeoutMs
    }

    try {
        session.connect(connectTimeoutMs)

        val stdoutStream = ByteArrayOutputStream()
        val stderrStream = ByteArrayOutputStream()

        val channel = session.openChannel("exec") as ChannelExec
        channel.setCommand(command)
        channel.setOutputStream(stdoutStream)
        channel.setErrStream(stderrStream)

        try {
            channel.connect(connectTimeoutMs)

            val deadline = System.currentTimeMillis() + commandTimeoutMs
            while (!channel.isClosed) {
                if (System.currentTimeMillis() > deadline) {
                    throw RuntimeException("SSH command timed out after ${commandTimeoutMs}ms")
                }
                delay(50)
            }

            SshCommandResult(
                exitCode = channel.exitStatus.toString(),
                stdout = stdoutStream.toString(Charsets.UTF_8.name()),
                stderr = stderrStream.toString(Charsets.UTF_8.name())
            )
        } finally {
            channel.disconnect()
        }
    } finally {
        session.disconnect()
    }
}