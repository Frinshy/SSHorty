package de.frinshy.sshorty.data.models

import kotlinx.serialization.Serializable

@Serializable
data class Settings(
    val darkMode: Boolean? = null,
    val dynamicColors: Boolean = true,
)