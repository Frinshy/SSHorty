package de.frinshy.sshorty.data.models

import kotlinx.serialization.Serializable

@Serializable
data class AppData(
    var lastSync: Long = 0L,
    var items: List<String> = emptyList()
)
