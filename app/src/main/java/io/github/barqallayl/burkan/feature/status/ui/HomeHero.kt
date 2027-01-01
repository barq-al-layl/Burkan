package io.github.barqallayl.burkan.feature.status.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.barqallayl.burkan.designsystem.burkanMotion
import io.github.barqallayl.burkan.designsystem.burkanStatusColors
import io.github.barqallayl.burkan.designsystem.component.PhoneHero
import io.github.barqallayl.burkan.designsystem.component.PhoneShapes
import io.github.barqallayl.burkan.designsystem.component.ShapeLook
import io.github.barqallayl.burkan.designsystem.component.animationsRemoved
import io.github.barqallayl.burkan.feature.apply.data.ApplyRunState
import io.github.barqallayl.burkan.feature.apply.data.count
import io.github.barqallayl.burkan.feature.log.model.RunResult
import io.github.barqallayl.burkan.feature.status.model.Headline
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

/** Home's picture in the Material style, with a ring round it that fills during a run. */
@Composable
internal fun HomeHero(state: HomeState, size: Dp) {
    val ring = rememberRunRing(state)
    PhoneHero(
        // The result waits for the ring to close.
        look = if (ring.isHeld) PhoneShapes.busy else heroLook(state),
        size = size,
        shapeScale = { 1f - ring.presence.value * RING_ROOM },
        around = { if (ring.isDrawn) RunRing(ring) },
    ) { modifier -> HomePhone(state, modifier) }
}

@Composable
private fun heroLook(state: HomeState): ShapeLook = when {
    state.status is StatusState.Failed ->
        ShapeLook(MaterialShapes.Cookie4Sided, MaterialTheme.colorScheme.errorContainer)

    state.isPhoneBusy -> PhoneShapes.busy
    else -> when (state.headline) {
        Headline.VulkanActive -> PhoneShapes.good
        Headline.PartlyApplied -> ShapeLook(MaterialShapes.Cookie9Sided, burkanStatusColors.heldUpContainer)
        // The same shape, as System UI is all that is left, but calm: nothing is asked of the user.
        Headline.WaitingForLock ->
            ShapeLook(MaterialShapes.Cookie9Sided, MaterialTheme.colorScheme.surfaceContainerHigh)

        Headline.NotApplied -> PhoneShapes.notApplied
        Headline.Unknown, null -> PhoneShapes.busy
    }
}

@Stable
private class RunRingState(running: Boolean, share: Float) {
    val share = Animatable(share)

    val presence = Animatable(if (running) 1f else 0f)

    /** From the start of a run until its ring has closed. */
    var isHeld by mutableStateOf(running)

    val isDrawn by derivedStateOf { isHeld || presence.value > 0f }
}

@Composable
private fun rememberRunRing(state: HomeState): RunRingState {
    val run = state.run as? ApplyRunState.Running
    val running = run != null
    val share = run?.count?.share ?: 0f
    val ring = remember { RunRingState(running, share) }
    val motion = burkanMotion
    val result = state.finishedRun?.result
    val still = animationsRemoved()
    LaunchedEffect(running, result, still) {
        if (still) {
            ring.isHeld = running
            ring.presence.snapTo(if (running) 1f else 0f)
            return@LaunchedEffect
        }
        if (running) {
            if (!ring.isHeld) {
                ring.share.snapTo(0f)
                ring.isHeld = true
            }
            ring.presence.animateTo(1f, motion.move())
        } else {
            if (ring.isHeld) {
                // How the run went arrives just after its end, and starts this again.
                if (result == null) delay(RESULT_WAIT)
                if (result.closesTheRing) ring.share.animateTo(1f, WavyProgressIndicatorDefaults.ProgressAnimationSpec)
                ring.isHeld = false
            }
            ring.presence.animateTo(0f, motion.move())
        }
    }
    LaunchedEffect(running, share, still) {
        if (running) {
            if (still) {
                ring.share.snapTo(share)
            } else {
                ring.share.animateTo(share, WavyProgressIndicatorDefaults.ProgressAnimationSpec)
            }
        }
    }
    return ring
}

private val RunResult?.closesTheRing: Boolean
    get() = when (this) {
        RunResult.Succeeded, RunResult.AlreadyApplied -> true
        RunResult.Postponed, RunResult.Failed, RunResult.Cancelled, null -> false
    }

@Composable
private fun RunRing(ring: RunRingState) {
    val stroke = with(LocalDensity.current) { Stroke(RingStroke.toPx(), cap = StrokeCap.Round) }
    CircularWavyProgressIndicator(
        progress = { ring.share.value },
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = ring.presence.value.coerceIn(0f, 1f) },
        stroke = stroke,
        trackStroke = stroke,
        gapSize = RingStroke,
        wavelength = RingWave,
        waveSpeed = if (animationsRemoved()) 0.dp else RingWave,
    )
}

private const val RING_ROOM = 0.24f

private val RingStroke = 6.dp
private val RingWave = 32.dp

/** Longer than a run's entry in the log takes to be written. */
private val RESULT_WAIT = 2.seconds
