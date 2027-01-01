package io.github.barqallayl.burkan.core.navigation

import android.view.RoundedCorner
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.navigationevent.NavigationEvent
import kotlinx.coroutines.flow.collectLatest

/**
 * Rounds the corners of a screen while a back swipe takes it away, which a transition cannot do. [backEvent] is null
 * while no finger swipes these screens.
 */
@Composable
fun SwipedCorners(
    backEvent: () -> NavigationEvent?,
    transition: Transition<EnterExitState>,
    content: @Composable () -> Unit,
) {
    val rounding = remember { Animatable(0f) }
    val latest = rememberUpdatedState(backEvent)
    LaunchedEffect(transition) {
        snapshotFlow {
            val isTheScreen =
                transition.currentState == EnterExitState.Visible && transition.targetState == EnterExitState.Visible
            isTheScreen to latest.value()
        }.collectLatest { (isTheScreen, event) ->
            when {
                !isTheScreen -> Unit
                event != null -> rounding.snapTo(SwipeEasing.transform(event.progress))
                else -> rounding.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
            }
        }
    }
    val view = LocalView.current
    Box(
        Modifier.graphicsLayer {
            val amount = rounding.value
            if (amount <= 0f) return@graphicsLayer
            val display = view.rootWindowInsets?.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius ?: 0
            val round = maxOf(display.toFloat(), SwipedCorner.toPx())
            shape = RoundedCornerShape(lerp(display.toFloat(), round, amount))
            clip = true
        },
        propagateMinConstraints = true,
    ) { content() }
}

/** Material's extra-large corner. */
private val SwipedCorner = 28.dp
