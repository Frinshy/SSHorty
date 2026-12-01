package de.frinshy.sshorty.core.ssh

import de.frinshy.sshorty.core.common.IoDispatcher
import de.frinshy.sshorty.core.model.CommandExit
import de.frinshy.sshorty.core.model.CommandResult
import de.frinshy.sshorty.core.model.Server
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.connectbot.sshlib.AuthResult
import org.connectbot.sshlib.ConnectResult
import org.connectbot.sshlib.HostKeyVerifier
import org.connectbot.sshlib.PublicKey
import org.connectbot.sshlib.SessionExit
import org.connectbot.sshlib.SshClient
import org.connectbot.sshlib.SshClientConfig
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

/**
 * [SshExecutor] backed by ConnectBot's sshlib, using password authentication. Commands run in a
 * pseudo terminal, and the server's password is entered when sudo asks for it.
 */
class SshlibExecutor @Inject constructor(
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : SshExecutor {

    override suspend fun execute(server: Server, command: String): CommandResult =
        withContext(ioDispatcher) {
            val client = SshClient(SshClientConfig {
                host = server.host
                port = server.port
                preferPasswordAuth = true
                hostKeyVerifier = TrustAllHostKeys
            })
            try {
                client.run(server, command)
            } catch (e: CancellationException) {
                throw e
            } catch (e: SshException) {
                throw e
            } catch (e: Exception) {
                throw SshException(SshFailure.Connection, e.message, e)
            } finally {
                client.disconnect()
            }
        }

    private suspend fun SshClient.run(server: Server, command: String): CommandResult {
        // The command itself may run as long as it needs, but an unreachable host must not leave
        // the caller waiting on the operating system's TCP timeout.
        val connected = withTimeoutOrNull(CONNECT_TIMEOUT) {
            val connection = connect()
            if (connection !is ConnectResult.Success) {
                throw SshException(SshFailure.Connection, connection.describe())
            }
            when (val auth = authenticatePassword(server.user, server.password)) {
                is AuthResult.Success -> Unit
                is AuthResult.Error ->
                    throw SshException(SshFailure.Authentication, auth.message, auth.cause)

                else -> throw SshException(SshFailure.Authentication)
            }
        }
        if (connected == null) throw SshException(SshFailure.Connection)

        val session = openSession() ?: throw SshException(SshFailure.Rejected)
        return session.use {
            // A pseudo terminal makes the command behave like one typed into an SSH session, so
            // sudo can ask for the password (answered below). Its output then all arrives on
            // stdout. "dumb" keeps programs from drawing colors and progress bars.
            if (!session.requestPty(TERMINAL, COLUMNS, ROWS, 0, 0, byteArrayOf())) {
                throw SshException(SshFailure.Rejected)
            }
            if (!session.requestExec(command)) throw SshException(SshFailure.Rejected)

            val stdout = StringBuilder()
            val stderr = StringBuilder()
            // Both streams must be drained concurrently or a chatty command stalls on a full window.
            coroutineScope {
                launch {
                    var currentLine = ""
                    var sudoAnswers = 0
                    for (chunk in session.stdout) {
                        // Prompts are ASCII, so decoding chunk by chunk can't split one.
                        val text = String(chunk, Charsets.UTF_8)
                        stdout.append(text)
                        currentLine = (currentLine + text).substringAfterLast('\n').takeLast(MAX_LINE)
                        if (sudoAnswers < MAX_SUDO_ANSWERS && isSudoPrompt(currentLine)) {
                            sudoAnswers++
                            currentLine = ""
                            session.write("${server.password}\n".toByteArray())
                        }
                    }
                }
                launch { session.stderr.collectInto(stderr) }
            }

            CommandResult(
                exit = when (val exit = session.exitInfo.await()) {
                    is SessionExit.Status -> CommandExit.Code(exit.code)
                    is SessionExit.Signal -> CommandExit.Signal(exit.signalName)
                    null -> CommandExit.Unknown
                },
                stdout = stdout.toString(),
                stderr = stderr.toString(),
            )
        }
    }

    private suspend fun ReceiveChannel<ByteArray>.collectInto(target: StringBuilder) {
        for (chunk in this) target.append(String(chunk, Charsets.UTF_8))
    }

    private companion object {
        val CONNECT_TIMEOUT = 15.seconds
        const val TERMINAL = "dumb"
        const val COLUMNS = 120
        const val ROWS = 40

        /** Enough to hold any prompt; long output without line breaks is cut to this. */
        const val MAX_LINE = 200

        /** sudo itself gives up after three wrong tries. */
        const val MAX_SUDO_ANSWERS = 3
    }

    private fun ConnectResult.describe(): String? = when (this) {
        is ConnectResult.TransportError -> cause.message
        is ConnectResult.ProtocolError -> message
        is ConnectResult.AlgorithmMismatch -> message
        else -> null
    }
}

/**
 * Accepts every host key, so connections are encrypted but the server's identity is not verified.
 */
private object TrustAllHostKeys : HostKeyVerifier {
    override suspend fun verify(key: PublicKey): Boolean = true
}
