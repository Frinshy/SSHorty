package de.frinshy.sshorty.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.navigation3.runtime.NavKey
import de.frinshy.sshorty.R
import kotlinx.serialization.Serializable

/**
 * The app's top-level destinations, in the order they appear in the navigation component. Each one
 * is also the navigation key of its screen.
 *
 * @param primaryAction label of the destination's main action, shown as the floating action
 *   button; null if the destination has none.
 */
@Serializable
enum class TopLevelDestination(
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
    @StringRes val primaryAction: Int? = null,
) : NavKey {
    Snippets(R.string.destination_snippets, R.drawable.ic_terminal, R.string.snippet_new),
    Servers(R.string.destination_servers, R.drawable.ic_dns, R.string.server_new),
    Settings(R.string.destination_settings, R.drawable.ic_settings),
}
