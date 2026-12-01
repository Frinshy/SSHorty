package de.frinshy.sshorty.core.ssh

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress
import java.net.ServerSocket
import kotlin.concurrent.thread

class SudoPromptTest {

    @Test
    fun `sudo prompts are recognized`() {
        assertTrue(isSudoPrompt("[sudo] password for admin: "))
        assertTrue(isSudoPrompt("\r[sudo] password for pi:"))
        assertTrue(isSudoPrompt("Password: "))
    }

    @Test
    fun `other prompts and output are not sudo prompts`() {
        assertFalse(isSudoPrompt("Enter password: "))
        assertFalse(isSudoPrompt("Enter passphrase for key '/root/.ssh/id_ed25519': "))
        assertFalse(isSudoPrompt("[sudo] password for admin: Sorry, try again."))
        assertFalse(isSudoPrompt("Reading package lists..."))
        assertFalse(isSudoPrompt(""))
    }
}

class SocketReachabilityCheckerTest {

    private val checker = SocketReachabilityChecker(Dispatchers.IO)

    /** Runs [block] against a local server that answers each connection with [banner] (or nothing). */
    private fun withServer(banner: String?, block: (port: Int) -> Unit) {
        ServerSocket(0, 50, InetAddress.getLoopbackAddress()).use { server ->
            thread(isDaemon = true) {
                runCatching {
                    while (true) {
                        val socket = server.accept()
                        if (banner != null) {
                            socket.getOutputStream().apply { write(banner.toByteArray()); flush() }
                            socket.close()
                        }
                        // Without a banner the socket stays open, like a slow SSH server.
                    }
                }
            }
            block(server.localPort)
        }
    }

    @Test
    fun `server sending an SSH banner is reachable`() = withServer("SSH-2.0-OpenSSH_9.9\r\n") { port ->
        assertTrue(runBlocking { checker.isReachable("127.0.0.1", port) })
    }

    @Test
    fun `server sending another protocol is not reachable`() =
        withServer("HTTP/1.1 400 Bad Request\r\n") { port ->
            assertFalse(runBlocking { checker.isReachable("127.0.0.1", port) })
        }

    @Test
    fun `open port without banner counts as reachable`() = withServer(null) { port ->
        assertTrue(runBlocking { checker.isReachable("127.0.0.1", port) })
    }

    @Test
    fun `closed port is not reachable`() {
        val port = ServerSocket(0).use { it.localPort }
        assertFalse(runBlocking { checker.isReachable("127.0.0.1", port) })
    }
}
