package io.github.barqallayl.burkan.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.NavigationBackHandler
import androidx.navigation3.scene.SinglePaneSceneStrategy
import androidx.navigation3.scene.rememberNavigationEventState
import androidx.navigation3.scene.rememberSceneState
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventTransitionState.InProgress

/**
 * The screens of [navigator]'s back stack. NavDisplay is put together from its parts because the corners need the
 * gesture it moves the screens by: the dispatcher's own state also tells of a swipe that setup's pages have taken.
 */
@Composable
fun ScreenHost(
    navigator: Navigator,
    motion: ScreenMotion = rememberScreenMotion(),
    entryProvider: (Route) -> NavEntry<Route> = ::appEntryProvider,
) {
    val entries = rememberDecoratedNavEntries(
        backStack = navigator.entries,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
            remember { swipedCornersDecorator() },
        ),
        entryProvider = entryProvider,
    )
    val scenes = rememberSceneState(entries, listOf(SinglePaneSceneStrategy()), onBack = navigator::pop)
    val gesture = rememberNavigationEventState(scenes)
    NavigationBackHandler(scenes, gesture, onBackCompleted = navigator::pop)
    val swipe: () -> NavigationEvent? = remember(gesture, motion) {
        { (gesture.transitionState as? InProgress)?.latestEvent?.takeIf { motion.roundsCorners } }
    }
    CompositionLocalProvider(LocalScreenSwipe provides swipe) {
        NavDisplay(
            sceneState = scenes,
            navigationEventState = gesture,
            transitionSpec = { motion.transition(true) },
            popTransitionSpec = { motion.transition(false) },
            predictivePopTransformSpec = { backEvent -> motion.swipe(backEvent) },
        )
    }
}

private val LocalScreenSwipe = compositionLocalOf<() -> NavigationEvent?> { { null } }

private fun swipedCornersDecorator(): NavEntryDecorator<Route> = NavEntryDecorator { entry ->
    SwipedCorners(LocalScreenSwipe.current, LocalNavAnimatedContentScope.current.transition) { entry.Content() }
}
