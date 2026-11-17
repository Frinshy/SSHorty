package de.frinshy.sshorty.core.data.datastore

import de.frinshy.sshorty.core.model.Server
import de.frinshy.sshorty.core.model.Snippet
import kotlinx.serialization.Serializable

/** Everything the user has saved, as stored in `data.json`. */
@Serializable
data class UserData(
    val servers: List<Server> = emptyList(),
    val snippets: List<Snippet> = emptyList(),
)
