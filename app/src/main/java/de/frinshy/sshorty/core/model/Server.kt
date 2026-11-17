package de.frinshy.sshorty.core.model

import kotlinx.serialization.Serializable
import kotlin.uuid.Uuid

const val DEFAULT_SSH_PORT = 22

/** Highest port number a TCP endpoint can have. */
const val MAX_PORT = 65_535

@Serializable
data class Server(
    val id: Uuid = Uuid.random(),
    val name: String,
    val host: String,
    val port: Int = DEFAULT_SSH_PORT,
    val user: String,
    val password: String = "",
) {
    /** `user@host:port`, the way the server is addressed on a command line. */
    val address: String get() = "$user@$host:$port"
}
