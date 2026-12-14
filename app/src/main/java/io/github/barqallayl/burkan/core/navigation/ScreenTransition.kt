package io.github.barqallayl.burkan.core.navigation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.unit.IntOffset
import io.github.barqallayl.burkan.designsystem.BurkanMotion
import io.github.barqallayl.burkan.designsystem.OneUiEasing
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * A change of screen in the Material style, as Material has it on Android for going forward and back: the two
 * screens slide a short way in the direction of travel while one fades into the other, so neither has to cross the
 * whole width. Going back by the arrow or the back button reverses the direction; the back gesture has a motion of
 * its own, [pullAwayTransition]. The slide rides the theme's spring for what fills the screen; the fades are
 * timed, the new screen's waiting for the old one's.
 *
 * Forward is towards the end of a line of text: [rtl] turns the whole movement round, as it does in
 * [oneUiTransition].
 */
fun slideTransition(forward: Boolean, motion: BurkanMotion, rtl: Boolean = false): ContentTransform {
    val sign = (if (forward) 1 else -1) * (if (rtl) -1 else 1)
    return (slideInHorizontally(motion.slide()) { width -> sign * width / SLIDE_SHARE } + fadeIn(motion.appear())) togetherWith
        (slideOutHorizontally(motion.slide()) { width -> -sign * width / SLIDE_SHARE } + fadeOut(motion.vanish()))
}

/** How far a screen slides, as one part in this many of its width: about 40 dp on a phone. */
private const val SLIDE_SHARE = 10

/**
 * The back gesture in the Material style. The screen being left stays whole and goes with the finger, and the one
 * before comes out from under it, travelling a shorter way and out of a shade ([BackPullShade]). Let go early, and
 * the screen slides back into place. Neither fades, so the screen in hand is always the one the finger holds.
 *
 * Both move at an even rate against the gesture's progress, which the system has already shaped, so the screen keeps
 * pace with the finger. What is left once the finger lifts plays out over [pullFinish].
 */
fun pullAwayTransition(rtl: Boolean = false): ContentTransform {
    val side = if (rtl) -1 else 1
    return (
        slideInHorizontally(pullSlide) { width -> -side * (width * PULL_GIVE).toInt() } togetherWith
            slideOutHorizontally(pullSlide) { width -> side * width }
        ).apply {
            // The screen being left is the one on top, so it stays above the one coming back.
            targetContentZIndex = -1f
        }
}

/**
 * The rest of a [pullAwayTransition] once the finger lifts, as the share of the transition run [from] one point
 * [to] another: the time that much of a pull takes, easing to rest. Short when the finger has done most of the way.
 */
fun pullFinish(from: Float, to: Float): FiniteAnimationSpec<Float> =
    tween((abs(to - from) * PULL_MILLIS).roundToInt())

/** How far the screen underneath moves, as a share of the screen's width. */
private const val PULL_GIVE = 0.3f

/** How long a whole pull takes, which sets the pace of the shade and the rest of the way once let go. */
internal const val PULL_MILLIS = 400
private val pullSlide = tween<IntOffset>(PULL_MILLIS, easing = LinearEasing)

/**
 * A change of screen in the One UI style, as the phone's own apps do it: the new screen slides in over the old one,
 * which gives way a short distance behind it. Neither fades: One UI only slides. Going back runs it the other way,
 * the old screen returning from where it waited as the top one slides off.
 */
fun oneUiTransition(forward: Boolean, rtl: Boolean = false): ContentTransform {
    val side = if (rtl) -1 else 1
    return if (forward) {
        slideInHorizontally(oneUiSlide) { width -> side * width } togetherWith
            slideOutHorizontally(oneUiSlide) { width -> -side * (width * ONE_UI_GIVE).toInt() }
    } else {
        (
            slideInHorizontally(oneUiSlide) { width -> -side * (width * ONE_UI_GIVE).toInt() } togetherWith
                slideOutHorizontally(oneUiSlide) { width -> side * width }
            ).apply {
                // The screen being left is the one on top, so it stays above the one coming back.
                targetContentZIndex = -1f
            }
    }
}

/** How far the screen underneath moves, as a share of the screen's width. */
private const val ONE_UI_GIVE = 0.25f
private const val ONE_UI_MILLIS = 400
private val oneUiSlide = tween<IntOffset>(ONE_UI_MILLIS, easing = OneUiEasing)
