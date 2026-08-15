package de.frinshy.sshorty.data.models

import kotlinx.serialization.Serializable

@Serializable
data class Data(
    var servers: List<Server> = emptyList(),
    var snippets: List<Snippet> = emptyList()
)


