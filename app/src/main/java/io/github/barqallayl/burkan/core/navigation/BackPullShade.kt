package io.github.barqallayl.burkan.core.navigation

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner

/**
 * The shade on a screen coming out from under one the back gesture pulls away ([pullAwayTransition]): it starts a
 * little dark, as if in the other's shadow, and clears as it comes out, at the pace of the pull so it follows the
 * finger too. [transition] is the screen's own coming and going; only a screen that is [pulled] out is shaded, so a
 * screen arriving any other way looks as it always has.
 */
@Composable
fun BackPullShade(transition: Transition<EnterExitState>, pulled: Boolean, content: @Composable () -> Unit) {
    val shade by transition.animateFloat(
        transitionSpec = { tween(PULL_MILLIS, easing = LinearEasing) },
        label = "back pull shade",
    ) { state -> if (pulled && state == EnterExitState.PreEnter) PULL_SHADE else 0f }
    val scrim = MaterialTheme.colorScheme.scrim
    Box(
        Modifier.drawWithContent {
            drawContent()
            if (shade > 0f) drawRect(scrim, alpha = shade)
        },
        propagateMinConstraints = true,
    ) { content() }
}

/**
 * Puts [BackPullShade] on every screen of a NavDisplay, for a style whose back gesture is [pullAwayTransition]; with
 * [shaded] false it does nothing. A screen counts as pulled out when it first appears while a back gesture is going
 * on: one brought back by the arrow or the back button appears with no gesture and is left alone.
 */
@Composable
fun <T : Any> rememberBackPullShadeDecorator(shaded: Boolean): NavEntryDecorator<T> {
    val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
    return remember(shaded, dispatcher) {
        NavEntryDecorator { entry ->
            // Read once, as the screen first appears: what matters is how it came, not what happens after.
            val pulled = remember {
                shaded && dispatcher?.transitionState?.value is NavigationEventTransitionState.InProgress
            }
            BackPullShade(LocalNavAnimatedContentScope.current.transition, pulled) { entry.Content() }
        }
    }
}

/** How dark the screen underneath starts, as the alpha of the theme's scrim over it. */
private const val PULL_SHADE = 0.2f
