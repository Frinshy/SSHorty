package de.frinshy.sshorty.data.models

import kotlinx.serialization.Serializable
import kotlin.uuid.Uuid

@Serializable
data class Snippet(
    val id: Uuid = Uuid.random(),
    var name: String,
    var description: String?,
    var serverId: Uuid,
    var command: String,
    /** Show a confirmation with the command before running it. */
    var confirmBeforeRun: Boolean = true,
)