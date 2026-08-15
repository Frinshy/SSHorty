package de.frinshy.sshorty.data.models

import kotlinx.serialization.Serializable
import kotlin.uuid.Uuid

@Serializable
data class Data(
    var servers: List<Server>
)


@Serializable
data class Server(
    val id: Uuid = Uuid.random(),
    var name: String,
    var address: String,
    var port: Int = 22,
    var user: String,
    var password: String
)