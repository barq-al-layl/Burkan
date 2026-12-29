package io.github.barqallayl.burkan.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.serialization.NavBackStackSerializer

/** The back stack. Created in `App.kt` and reached through [LocalNavigator]; nothing outside the composition navigates. */
class Navigator(private val backStack: NavBackStack<Route>) {

    val entries: List<Route> get() = backStack

    /** Whether there is a destination behind this one for [pop] to go back to. Read in composition, it is observed. */
    val canPop: Boolean get() = backStack.size > 1

    /** Opens [route], unless it is the screen already on top: a button tapped twice opens its screen once. */
    fun push(route: Route) {
        if (backStack.lastOrNull() != route) backStack.add(route)
    }

    /** Leaves the last destination in place, since an empty back stack has nothing to show. */
    fun pop() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        }
    }

    fun replaceAll(route: Route) {
        Snapshot.withMutableSnapshot {
            backStack.clear()
            backStack.add(route)
        }
    }
}

val LocalNavigator = staticCompositionLocalOf<Navigator> { error("No Navigator provided") }

/** A notification asks to review the current list once, never to restart anything. */
internal val LocalReviewApps = compositionLocalOf<MutableState<Boolean>?> { null }

/**
 * A [Navigator] whose back stack survives configuration changes and process death. [start], the screen to open on
 * last and what is behind it before, is read once, when there is no stack to restore. To move somewhere else
 * altogether, use [Navigator.replaceAll]: never a new stack in place of this one, which would drop its screens without
 * taking them off it, and so without clearing their ViewModels.
 */
@Composable
fun rememberNavigator(start: List<Route>): Navigator {
    val backStack = rememberSerializable(serializer = NavBackStackSerializer(Route.serializer())) {
        NavBackStack(*start.toTypedArray())
    }
    return remember(backStack) { Navigator(backStack) }
}
