package de.frinshy.sshorty.navigation

import androidx.navigation3.runtime.NavKey

/** Handles navigation events by updating a [NavigationState]. */
class Navigator(private val state: NavigationState) {

    /** Switches to [route] if it is top-level, otherwise opens it on top of the current stack. */
    fun navigate(route: NavKey) {
        if (route in state.backStacks.keys) {
            state.topLevelRoute = route
        } else {
            state.backStacks[state.topLevelRoute]?.add(route)
        }
    }

    fun goBack() {
        val currentStack = state.backStacks[state.topLevelRoute]
            ?: error("No back stack for ${state.topLevelRoute}")

        // At the root of a top-level route, back returns to the start route.
        if (currentStack.last() == state.topLevelRoute) {
            state.topLevelRoute = state.startRoute
        } else {
            currentStack.removeLastOrNull()
        }
    }
}
