package de.frinshy.sshorty.settings

import kotlinx.serialization.Serializable

@Serializable
data class Settings(
    val darkMode: Boolean? = null,
    val dynamicColors: Boolean = true,
)
