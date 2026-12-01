package de.frinshy.sshorty.util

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
import java.net.SocketTimeoutException
import kotlin.time.Duration.Companion.milliseconds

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
 * Checks if an SSH server is reachable on [host]:[port].
 *
 * Opens a TCP connection and reads the server's identification banner
 * (`SSH-2.0-...`, sent immediately by SSH servers per RFC 4253). A port that is
 * open but answers with something else (proxy, captive portal, other service)
 * counts as offline. If the TCP connect succeeds but no banner arrives in time,
 * the server is still treated as reachable. A failed attempt is retried
 * [attempts] times so a single dropped packet doesn't flip the status.
 */
suspend fun isServerReachable(
    host: String, port: Int = 22, timeoutMs: Int = 3000, attempts: Int = 2
): Boolean = withContext(Dispatchers.IO) {
    repeat(attempts) { attempt ->
        if (attempt > 0) delay(300.milliseconds)
        if (probeSsh(host, port, timeoutMs)) return@withContext true
    }
    false
}

private fun probeSsh(host: String, port: Int, timeoutMs: Int): Boolean = try {
    Socket().use { socket ->
        socket.soTimeout = timeoutMs
        socket.connect(InetSocketAddress(host, port), timeoutMs)
        try {
            val banner = socket.getInputStream().bufferedReader(Charsets.ISO_8859_1).readLine()
            banner?.startsWith("SSH-") == true
        } catch (e: SocketTimeoutException) {
            true // TCP is open, server just hasn't sent a banner yet
        }
    }
} catch (e: Exception) {
    false
}

/** sudo's default prompt (`[sudo] password for user: `), or the plain `Password:` some systems use. */
private val SudoPrompt = Regex("""^(\[sudo] password for [^:]*|Password): ?$""")

/** Highest number of sudo prompts answered per command; sudo itself gives up after three wrong tries. */
private const val MAX_SUDO_ANSWERS = 3

/**
 * Whether [line], the output after the last line break, is sudo asking for a password. Only sudo's
 * own prompts count, so the password is never typed into another program's prompt.
 */
internal fun isSudoPrompt(line: String): Boolean = SudoPrompt.matches(line.trimStart('\r'))

/**
 * Connects to [host]:[port], authenticates as [user] with [password], runs [command] and
 * returns its exit code plus the captured output.
 *
 * The command runs in a pseudo terminal, like when typed into an SSH session, so `sudo` works:
 * when it asks for a password, [password] is sent. With a terminal, stderr is merged into stdout.
 *
 * Host keys are not verified (see [AllowAllHostKeyVerifier]). Runs on [Dispatchers.IO].
 *
 * @throws IllegalStateException if connecting, authenticating or starting the command fails.
 */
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
            // "dumb" keeps programs from drawing colors and progress bars into the captured output.
            check(session.requestPty("dumb", 120, 40, 0, 0, byteArrayOf())) { "Server rejected terminal request" }
            check(session.requestExec(command)) { "Server rejected exec request" }

            val stdout = ByteArrayOutputStream()
            val stderr = ByteArrayOutputStream()

            coroutineScope {
                launch {
                    var currentLine = ""
                    var sudoAnswers = 0
                    for (chunk in session.stdout) {
                        stdout.write(chunk)
                        // Prompts are ASCII, so decoding chunk by chunk can't split one.
                        val text = currentLine + String(chunk, Charsets.UTF_8)
                        currentLine = text.substringAfterLast('\n').takeLast(200)
                        if (sudoAnswers < MAX_SUDO_ANSWERS && isSudoPrompt(currentLine)) {
                            sudoAnswers++
                            currentLine = ""
                            session.write("$password\n".toByteArray())
                        }
                    }
                }
                launch {
                    for (chunk in session.stderr) stderr.write(chunk)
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
                stdout = stdout.toString(Charsets.UTF_8.name()),
                stderr = stderr.toString(Charsets.UTF_8.name())
            )
        }
    } finally {
        client.disconnect()
    }
}
