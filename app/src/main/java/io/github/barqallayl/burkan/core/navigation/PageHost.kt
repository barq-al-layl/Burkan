package io.github.barqallayl.burkan.core.navigation

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.DeferredAnimatedContent
import androidx.compose.animation.core.DeferredTransitionState
import androidx.compose.animation.core.rememberDeferredTransition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigationevent.NavigationEvent

/**
 * Pages within one screen, changing as the app's screens do. [onBack] is given the page before once a back swipe is let
 * go. [content] is told whether its page is the one shown, or is being brought back by the finger.
 */
@Composable
fun PageHost(
    shown: Int,
    canGoBack: Boolean,
    onBack: (page: Int) -> Unit,
    motion: ScreenMotion = rememberScreenMotion(),
    content: @Composable (page: Int, isShown: Boolean) -> Unit,
) {
    val pages = remember { DeferredTransitionState(shown) }
    // The pages are placed by the last event for a moment after the finger has lifted.
    var held by remember { mutableStateOf<NavigationEvent?>(null) }
    var last by remember { mutableStateOf(NavigationEvent()) }
    PredictiveBackHandler(enabled = canGoBack) { progress ->
        val from = shown
        try {
            progress.collect { event ->
                last = NavigationEvent(event.swipeEdge, event.progress, event.touchX, event.touchY)
                held = last
            }
            onBack(from - 1)
        } finally {
            held = null
        }
    }
    val swiping = held != null && canGoBack
    if (swiping) pages.defer(shown - 1) else pages.animateTo(shown)
    rememberDeferredTransition(pages, label = "page").DeferredAnimatedContent(
        transitionSpec = {
            // The later page on top. A page keeps the height it came with, so one gone back to would otherwise lie as
            // low as the one before it.
            motion.transition(targetState > initialState).apply { targetContentZIndex = targetState.toFloat() }
        },
        mutableTransformSpec = { if (swiping) motion.swipe { last } else null },
    ) { page ->
        SwipedCorners({ held.takeIf { motion.roundsCorners } }, this.transition) {
            content(page, page == shown || (swiping && page == shown - 1))
        }
    }
}
