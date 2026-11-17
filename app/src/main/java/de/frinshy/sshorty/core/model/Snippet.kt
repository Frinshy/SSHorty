package de.frinshy.sshorty.core.model

import kotlinx.serialization.Serializable
import kotlin.uuid.Uuid

/** A saved command that runs on the server identified by [serverId]. */
@Serializable
data class Snippet(
    val id: Uuid = Uuid.random(),
    val name: String,
    val description: String? = null,
    val serverId: Uuid,
    val command: String,
)
