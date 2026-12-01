package de.frinshy.sshorty.components.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.staticCompositionLocalOf

/** A screen's main action, shown as the FAB of the floating navigation bar. */
class PrimaryAction(
    @DrawableRes val icon: Int,
    @StringRes val contentDescription: Int,
    val onClick: () -> Unit,
)

internal val LocalPrimaryActionHost = staticCompositionLocalOf<(PrimaryAction?) -> Unit> { {} }

/**
 * Shows [action] in the floating navigation bar while this screen is composed.
 * Pass a remembered instance (or null to show none) so it isn't re-registered on every recomposition.
 */
@Composable
fun PrimaryActionEffect(action: PrimaryAction?) {
    val host = LocalPrimaryActionHost.current
    DisposableEffect(host, action) {
        host(action)
        onDispose { host(null) }
    }
}
