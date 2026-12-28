package io.github.barqallayl.burkan.designsystem

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

/**
 * How things move, in the style the app is drawn in.
 *
 * In the Material style what moves, changes size or changes colour rides one of the theme's motion scheme's
 * springs, which is what Material's own components move on, so the app's own animations keep time with them. A
 * spatial spring is for what moves or changes size and may overshoot; an effects spring is for colour and never
 * does. A fade that makes way for another is timed instead: the second has to wait for the first, and a spring
 * cannot be made to wait. One UI has no such scheme: its motion is quick off the mark and long in settling, on a
 * fixed curve.
 *
 * Take it once at the top of a composable (`val motion = burkanMotion`); its specs can then be asked for anywhere,
 * a transition's own lambda included.
 */
@Stable
class BurkanMotion internal constructor(private val scheme: MotionScheme?) {

    /** For what moves or changes size as part of a deliberate change: a step opening, one screen giving way. */
    fun <T> move(): FiniteAnimationSpec<T> = scheme?.defaultSpatialSpec() ?: tween(ONE_UI_MILLIS, easing = OneUiEasing)

    /** For a part of a list making or giving up its room: a notice coming in, a run's steps opening. */
    fun <T> settle(): FiniteAnimationSpec<T> =
        scheme?.defaultSpatialSpec() ?: tween(LIST_MILLIS, easing = OneUiEasing)

    /** Short travel inside a control, and the longer change in width when search takes focus. */
    fun switchThumb(): FiniteAnimationSpec<Float> =
        scheme?.fastSpatialSpec() ?: tween(SWITCH_MILLIS, easing = FastOutSlowInEasing)

    fun searchWidth(): FiniteAnimationSpec<Float> =
        scheme?.defaultSpatialSpec() ?: tween(SEARCH_MILLIS, easing = OneUiEasing)

    /** A section giving way to another of a different height, as on Home during a run. */
    fun replaceSection() = ContentTransform(
        targetContentEnter = fadeIn(appear()),
        initialContentExit = fadeOut(vanish()),
        sizeTransform = SizeTransform(clip = false) { _, _ -> settle() },
    )

    /** For a colour changing, and for a fade that keeps time with [move]. */
    fun <T> tint(): FiniteAnimationSpec<T> = scheme?.defaultEffectsSpec() ?: tween(ONE_UI_MILLIS, easing = OneUiEasing)

    /** For what fades in where something else has just faded out: it waits for [vanish] to have finished. */
    fun <T> appear(): FiniteAnimationSpec<T> = if (scheme != null) {
        tween(MATERIAL_FADE_IN_MILLIS, delayMillis = MATERIAL_FADE_OUT_MILLIS, easing = LinearOutSlowInEasing)
    } else {
        tween(FADE_IN_MILLIS, delayMillis = FADE_OUT_MILLIS)
    }

    /** For what fades out to make way: quick, so that it has gone before its room has. */
    fun <T> vanish(): FiniteAnimationSpec<T> = if (scheme != null) {
        tween(MATERIAL_FADE_OUT_MILLIS, easing = FastOutLinearInEasing)
    } else {
        tween(FADE_OUT_MILLIS)
    }

    /**
     * For a row of a list gliding to its new place when the rows before it come or go: a filter, a search. It is
     * the scheme's default spatial spring, ended within a pixel of the place.
     */
    fun placement(): FiniteAnimationSpec<IntOffset> {
        val spec = scheme?.defaultSpatialSpec<IntOffset>() ?: return tween(ONE_UI_MILLIS, easing = OneUiEasing)
        return if (spec is SpringSpec<IntOffset>) {
            spring(spec.dampingRatio, spec.stiffness, IntOffset.VisibilityThreshold)
        } else {
            spec
        }
    }

    /**
     * One small thing swapped for another in its place, an icon or an indicator: the old one shrinks away as the
     * new one grows in, on the fast springs, so the swap reads as the control answering rather than as a cut. One
     * UI cross-fades.
     */
    fun swapInPlace(): ContentTransform = if (scheme != null) {
        ContentTransform(
            targetContentEnter = scaleIn(scheme.fastSpatialSpec(), initialScale = SWAP_SCALE) +
                fadeIn(scheme.fastEffectsSpec()),
            initialContentExit = scaleOut(scheme.fastSpatialSpec(), targetScale = SWAP_SCALE) +
                fadeOut(scheme.fastEffectsSpec()),
            sizeTransform = null,
        )
    } else {
        ContentTransform(fadeIn(tint()), fadeOut(tint()), sizeTransform = null)
    }

    /** Something that opens a line of its own under what is there: it grows to its height as it fades in. */
    fun expandInPlace(): EnterTransition = expandVertically(settle(), expandFrom = Alignment.Top) + fadeIn(tint())

    /** [expandInPlace] in reverse. */
    fun shrinkInPlace(): ExitTransition = shrinkVertically(settle(), shrinkTowards = Alignment.Top) + fadeOut(tint())

    private companion object {
        /** How small a swapped thing starts, and ends, in [swapInPlace]. */
        const val SWAP_SCALE = 0.6f

        const val ONE_UI_MILLIS = 420
        const val LIST_MILLIS = 320
        const val SWITCH_MILLIS = 240
        const val SEARCH_MILLIS = 300
        const val FADE_OUT_MILLIS = 110
        const val FADE_IN_MILLIS = 260

        /** Material's own split of a change of content: the first three tenths to go, the rest to arrive. */
        const val MATERIAL_FADE_OUT_MILLIS = 90
        const val MATERIAL_FADE_IN_MILLIS = 210
    }
}

/** Quick off the mark and long in settling, like One UI's own: its motion, and its screens sliding in and out. */
val OneUiEasing = CubicBezierEasing(0.22f, 0.25f, 0f, 1f)

/**
 * A [row] of a lazy list that fades in when it arrives, fades out when it goes and, when [glides], moves to its new
 * place when the rows before it change. A list whose rows open in place leaves gliding off: the rows under an
 * opening one would chase each new height on springs of their own and trail it.
 *
 * A list that glides passes [rememberGlidesAfter] of what it shows, so its rows glide only just after that changes:
 * a filter, a search. Anything else that moves every row at once, as the room kept for a title shrinking into its
 * bar does, must not glide them: each row would spring after its new place on its own and slide over the next.
 */
fun Modifier.listRowMotion(row: LazyItemScope, motion: BurkanMotion, glides: Boolean = true): Modifier =
    with(row) {
        this@listRowMotion.animateItem(
            fadeInSpec = motion.tint(),
            placementSpec = if (glides) motion.placement() else null,
            fadeOutSpec = motion.vanish(),
        )
    }

val burkanMotion: BurkanMotion
    @Composable
    get() {
        val scheme = if (LocalAppStyle.current == AppStyle.OneUi) null else MaterialTheme.motionScheme
        return remember(scheme) { BurkanMotion(scheme) }
    }

/**
 * Whether a list showing [shown] should glide its rows now: from the moment [shown] changes, in the same frame, for
 * as long as a glide takes, and not otherwise. So a filter or a search glides the rows to their new places, and a
 * scroll, a flick or a title folding into its bar, however fast, moves them as one.
 */
@Composable
fun rememberGlidesAfter(shown: Any?): Boolean {
    val gliding = remember(shown) { mutableStateOf(true) }
    LaunchedEffect(shown) {
        delay(GLIDE_WINDOW)
        gliding.value = false
    }
    return gliding.value
}

/** Long enough for the spatial spring to bring a row to its place. */
private val GLIDE_WINDOW = 700.milliseconds

