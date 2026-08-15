package de.frinshy.sshorty.data.models

import kotlinx.serialization.Serializable

@Serializable
data class Settings(
    var darkMode: Boolean? = null,
    var dynamicColors: Boolean = true,
)