package io.github.barqallayl.burkan.core.navigation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.MutableContentTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.unveilIn
import androidx.compose.animation.veilOut
import androidx.compose.material3.HorizontalSharedAxisNavigationTransitions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEvent
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.LocalAppStyle
import io.github.barqallayl.burkan.designsystem.OneUiEasing
import kotlin.math.abs
import kotlin.math.sign

/**
 * How a style changes screen. [transition] is a change forward or back. [swipe] places both screens while a finger
 * holds the back gesture, and [transition] takes over from there as it lifts.
 */
@Immutable
class ScreenMotion(
    val transition: (forward: Boolean) -> ContentTransform,
    val swipe: (backEvent: () -> NavigationEvent) -> MutableContentTransform,
    val roundsCorners: Boolean,
)

@Composable
fun rememberScreenMotion(): ScreenMotion {
    val style = LocalAppStyle.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val density = LocalDensity.current
    val scrim = HorizontalSharedAxisNavigationTransitions.scrimColor
    return remember(style, rtl, density, scrim) {
        when (style) {
            AppStyle.Material -> {
                val margin = with(density) { SwipeMargin.toPx() }
                ScreenMotion(
                    transition = { forward -> slideTransition(forward, rtl) },
                    swipe = { backEvent -> slideSwipe(backEvent, margin, scrim, rtl) },
                    roundsCorners = true,
                )
            }

            AppStyle.OneUi -> {
                val covered = with(density) { OneUiCoveredDistance.roundToPx() }
                ScreenMotion(
                    transition = { forward -> oneUiTransition(forward, covered, rtl) },
                    swipe = { backEvent -> oneUiSwipe(backEvent, covered, rtl) },
                    roundsCorners = false,
                )
            }
        }
    }
}

/**
 * Material's `HorizontalSharedAxisNavigationTransitions`, written out because that slides the same way right to left.
 * `MaterialTransitionTest` runs the two and compares every frame.
 *
 * Both screens fade at once, so what is behind them shows for a moment: the app's surface has to be the colour of its
 * screens.
 */
fun slideTransition(forward: Boolean, rtl: Boolean = false): ContentTransform {
    val side = if (rtl) -1 else 1
    return if (forward) {
        slideInHorizontally { width -> side * (width * SCREEN_SLIDE).toInt() } + fadeIn(screenFade) togetherWith
            slideOutHorizontally { width -> -side * (width * SCREEN_SLIDE).toInt() } + fadeOut(screenFade)
    } else {
        val returning = slideInHorizontally { width -> -side * (width * SCREEN_SLIDE).toInt() } + fadeIn(screenFade)
        // Only for a swipe, which has shrunk the screen: it grows back as it leaves.
        val leaving = slideOutHorizontally { width -> side * (width * SCREEN_SLIDE).toInt() } +
            scaleOut(targetScale = 1f) + fadeOut(screenFade)
        (returning togetherWith leaving).apply { targetContentZIndex = -1f }
    }
}

/**
 * [slideTransition] under the finger. A swipe from the edge the screen came over does not lean it. [margin] is in
 * pixels.
 */
fun slideSwipe(
    backEvent: () -> NavigationEvent,
    margin: Float,
    scrim: Color,
    rtl: Boolean = false,
): MutableContentTransform {
    val side = if (rtl) -1 else 1
    val cameOver = if (rtl) NavigationEvent.EDGE_LEFT else NavigationEvent.EDGE_RIGHT
    val startY = backEvent().touchY
    fun shrunk(): Float = 1f - SHRINK * SwipeEasing.transform(backEvent().progress)
    fun drift(height: Int, scale: Float): Int =
        dampedDrift(backEvent().touchY - startY, height.toFloat(), scale, margin).toInt()
    return MutableContentTransform(targetVeilMatchParentSize = true) {
        initialContentTransform { size ->
            val small = shrunk()
            val lean = if (backEvent().swipeEdge == cameOver) 0f else side * LEAN
            alpha = 1f
            scale = small
            offset = IntOffset(((1f - small) * lean * size.width).toInt(), drift(size.height, small))
        }
        targetContentTransform { size ->
            val small = shrunk()
            alpha = 1f
            veil = scrim
            scale = small - BEHIND
            offset = IntOffset(-side * (size.width * SCREEN_SLIDE).toInt(), drift(size.height, small))
        }
    }
}

/** The finger's [drift], eased off so that the screen comes no nearer than [margin] to the top or the foot. */
private fun dampedDrift(drift: Float, height: Float, scale: Float, margin: Float): Float {
    if (height <= 0f) return 0f
    val room = ((height - height * scale) / 2f - margin).coerceAtLeast(0f)
    val left = 1f - (abs(drift) / (height / 2f)).coerceAtMost(1f)
    return room * (1f - left * left) * sign(drift)
}

private const val SCREEN_SLIDE = 0.2f

private val screenFade = tween<Float>(durationMillis = 90, delayMillis = 50, easing = LinearEasing)

internal val SwipeEasing = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)

private const val SHRINK = 0.15f
private const val BEHIND = 0.05f
private const val LEAN = 0.4f

private val SwipeMargin = 8.dp

/**
 * The phone's own change of screen, measured in its Settings and Clock (`docs/device-notes.md`, section 18). [covered]
 * is [OneUiCoveredDistance] in pixels: a length and not a share of the width, so on a wide screen the covered one moves
 * no further than on a phone.
 */
fun oneUiTransition(forward: Boolean, covered: Int, rtl: Boolean = false): ContentTransform {
    val side = if (rtl) -1 else 1
    return if (forward) {
        slideInHorizontally(oneUiOpen) { width -> side * width } togetherWith
            (slideOutHorizontally(oneUiOpen) { -side * covered } + veilOut(oneUiDimming, targetColor = OneUiDim))
    } else {
        val returning = slideInHorizontally(oneUiBack) { -side * covered } +
            unveilIn(oneUiDimming, initialColor = OneUiDim)
        (returning togetherWith slideOutHorizontally(oneUiBack) { width -> side * width }).apply {
            targetContentZIndex = -1f
        }
    }
}

/** [oneUiTransition] under the finger, measured in the same place. */
fun oneUiSwipe(backEvent: () -> NavigationEvent, covered: Int, rtl: Boolean = false): MutableContentTransform {
    val side = if (rtl) -1 else 1
    return MutableContentTransform {
        initialContentTransform { size ->
            offset = IntOffset(side * (size.width * oneUiSwipedAbove(backEvent().progress)).toInt(), 0)
        }
        targetContentTransform {
            veil = OneUiDim
            offset = IntOffset(-side * (covered * (1f - oneUiSwipedBehind(backEvent().progress))).toInt(), 0)
        }
    }
}

private fun oneUiSwipedAbove(progress: Float): Float =
    minOf(progress, 0.5f) + (progress - 0.5f).coerceAtLeast(0f) * 0.2f

private fun oneUiSwipedBehind(progress: Float): Float =
    minOf(progress, 0.5f) * 0.5f + (progress - 0.5f).coerceAtLeast(0f) * 0.15f

val OneUiCoveredDistance: Dp = 120.dp

private val OneUiDim = Color.Black.copy(alpha = 0.18f)

internal val OneUiOpenEasing = CubicBezierEasing(0.22f, 0.5f, 0f, 1f)
internal const val ONE_UI_OPEN_MILLIS = 450
internal const val ONE_UI_BACK_MILLIS = 400
private val oneUiOpen = tween<IntOffset>(ONE_UI_OPEN_MILLIS, easing = OneUiOpenEasing)
private val oneUiBack = tween<IntOffset>(ONE_UI_BACK_MILLIS, easing = OneUiEasing)

private val oneUiDimming = tween<Color>(150, easing = LinearEasing)
