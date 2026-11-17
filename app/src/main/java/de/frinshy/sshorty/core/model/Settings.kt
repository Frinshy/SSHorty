package de.frinshy.sshorty.core.model

import kotlinx.serialization.Serializable

enum class ThemeMode { System, Light, Dark }

/**
 * User preferences.
 *
 * [darkMode] keeps its original nullable form (`null` = follow the system) so settings files
 * written by earlier versions still load; use [themeMode] to read it.
 */
@Serializable
data class Settings(
    val darkMode: Boolean? = null,
    val dynamicColors: Boolean = true,
) {
    val themeMode: ThemeMode
        get() = when (darkMode) {
            null -> ThemeMode.System
            false -> ThemeMode.Light
            true -> ThemeMode.Dark
        }

    fun withThemeMode(mode: ThemeMode): Settings = copy(
        darkMode = when (mode) {
            ThemeMode.System -> null
            ThemeMode.Light -> false
            ThemeMode.Dark -> true
        }
    )
}
