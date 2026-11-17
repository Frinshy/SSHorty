package de.frinshy.sshorty.core.ssh

import de.frinshy.sshorty.core.common.IoDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

/** Tells whether an SSH server is answering. */
interface ReachabilityChecker {
    suspend fun isReachable(host: String, port: Int): Boolean
}

/**
 * Opens a TCP connection and reads the server's identification banner (`SSH-2.0-...`, sent
 * immediately by SSH servers per RFC 4253).
 *
 * A port that is open but answers with something else (proxy, captive portal, another service)
 * counts as unreachable. If the connection succeeds but no banner arrives in time, the server is
 * still treated as reachable. A failed attempt is retried so a single dropped packet doesn't flip
 * the status.
 */
class SocketReachabilityChecker @Inject constructor(
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ReachabilityChecker {

    override suspend fun isReachable(host: String, port: Int): Boolean = withContext(ioDispatcher) {
        repeat(ATTEMPTS) { attempt ->
            if (attempt > 0) delay(RETRY_DELAY)
            if (probe(host, port)) return@withContext true
        }
        false
    }

    private fun probe(host: String, port: Int): Boolean = try {
        Socket().use { socket ->
            socket.soTimeout = TIMEOUT_MS
            socket.connect(InetSocketAddress(host, port), TIMEOUT_MS)
            try {
                val banner = socket.getInputStream().bufferedReader(Charsets.ISO_8859_1).readLine()
                banner?.startsWith("SSH-") == true
            } catch (_: SocketTimeoutException) {
                true
            }
        }
    } catch (_: IOException) {
        false
    } catch (_: IllegalArgumentException) {
        // Port out of range or otherwise unusable address.
        false
    } catch (_: SecurityException) {
        false
    }

    private companion object {
        const val ATTEMPTS = 2
        const val TIMEOUT_MS = 3000
        val RETRY_DELAY = 300.milliseconds
    }
}
