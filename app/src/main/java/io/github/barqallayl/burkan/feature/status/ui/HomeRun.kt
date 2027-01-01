package io.github.barqallayl.burkan.feature.status.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.outlined.Apps
import com.composables.icons.materialsymbols.outlined.Block
import com.composables.icons.materialsymbols.outlined.Check
import com.composables.icons.materialsymbols.outlined.Done_all
import com.composables.icons.materialsymbols.outlined.Expand_more
import com.composables.icons.materialsymbols.outlined.Home
import com.composables.icons.materialsymbols.outlined.Keyboard
import com.composables.icons.materialsymbols.outlined.Layers
import com.composables.icons.materialsymbols.outlined.Manage_search
import com.composables.icons.materialsymbols.outlined.Plug_connect
import com.composables.icons.materialsymbols.outlined.Schedule
import com.composables.icons.materialsymbols.outlined.Settings
import com.composables.icons.materialsymbols.outlined.Warning
import io.github.barqallayl.burkan.R
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.BurkanIcons
import io.github.barqallayl.burkan.designsystem.LocalAppStyle
import io.github.barqallayl.burkan.designsystem.burkanMotion
import io.github.barqallayl.burkan.designsystem.burkanStatusColors
import io.github.barqallayl.burkan.designsystem.component.BurkanIconBadge
import io.github.barqallayl.burkan.designsystem.component.BurkanLoadingIndicator
import io.github.barqallayl.burkan.designsystem.component.BurkanSegment
import io.github.barqallayl.burkan.designsystem.component.Tone
import io.github.barqallayl.burkan.designsystem.component.animationsRemoved
import io.github.barqallayl.burkan.feature.apply.data.ApplyRunState
import io.github.barqallayl.burkan.feature.apply.data.RunPhase
import io.github.barqallayl.burkan.feature.apply.model.AppProgress
import io.github.barqallayl.burkan.feature.apply.model.StepKind
import io.github.barqallayl.burkan.feature.apply.ui.label
import io.github.barqallayl.burkan.feature.apply.ui.stepLabel
import io.github.barqallayl.burkan.feature.apply.ui.text
import io.github.barqallayl.burkan.feature.status.model.Headline
import kotlinx.coroutines.flow.first

/**
 * Material's middle of Home: what the phone is made of, as one strip of its four parts and a row for its open apps,
 * or, from the start of a run until the user has seen how it went and pressed Done, the run's steps in their place.
 * The two swap as one content giving way to another.
 */
@Composable
internal fun MaterialProgress(
    state: HomeState,
    follow: Boolean,
    covered: Dp,
    onShowBehind: () -> Unit,
    expansion: MutableState<Boolean?>,
    quiet: Boolean = false,
) {
    val motion = burkanMotion
    AnimatedContent(
        targetState = state.runSteps.isNotEmpty(),
        transitionSpec = { motion.replaceSection() },
        label = "surfaces or steps",
    ) { steps ->
        if (steps) FoldedRun(state, follow, covered, expansion) else Surfaces(state, onShowBehind, quiet)
    }
}

/** A run's steps in the Material style, folded to one line so that the picture and the answer above keep the screen. */
@Composable
private fun FoldedRun(state: HomeState, follow: Boolean, covered: Dp, expansion: MutableState<Boolean?>) {
    val motion = burkanMotion
    // Kept over the moment between a run's end and its result, and while the line gives way to the surfaces.
    var line by remember { mutableStateOf(state.runLine) }
    state.runLine?.let { line = it }
    var phase by remember { mutableStateOf(state.runSteps.lastOrNull()) }
    state.runSteps.lastOrNull()?.let { phase = it }
    var chosen by expansion
    val open = chosen ?: (line is RunLine.FailedAt)
    BurkanSegment(index = 0, count = 1, onClick = { chosen = !open }) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .keptInView(follow && line is RunLine.FailedAt, covered)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(RunBadgeGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimatedContent(
                targetState = line.mark(phase),
                transitionSpec = { motion.swapInPlace() },
                contentAlignment = Alignment.Center,
                label = "run mark",
            ) { (icon, tone) -> BurkanIconBadge(icon, tone = tone) }
            Column(modifier = Modifier.weight(1f)) {
                Text(line.text(state), style = MaterialTheme.typography.titleMedium)
                if (line is RunLine.FailedAt) RunFailureReason(state)
            }
            val turn by animateFloatAsState(if (open) HALF_TURN else 0f, motion.move(), label = "chevron")
            Icon(
                MaterialSymbols.Outlined.Expand_more,
                contentDescription = stringResource(if (open) R.string.log_collapse else R.string.log_expand),
                modifier = Modifier.rotate(turn),
            )
        }
        AnimatedVisibility(visible = open, enter = motion.expandInPlace(), exit = motion.shrinkInPlace()) {
            ChecklistRows(state, follow = false, covered = covered)
        }
    }
}

/** Why a run failed, under its line in the Material style. */
@Composable
private fun RunFailureReason(state: HomeState) {
    state.runFailureMessage?.let {
        Text(
            text = stringResource(it),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun RunLine?.text(state: HomeState): String = when (this) {
    null -> ""
    is RunLine.At -> if (total == null) {
        stringResource(R.string.home_run_step, step)
    } else {
        stringResource(R.string.step_of, step, total)
    }

    RunLine.Done -> stringResource(R.string.home_run_done)
    RunLine.Postponed -> stringResource(
        if (state.headline == Headline.WaitingForLock) R.string.result_postponed else R.string.home_run_postponed,
    )
    is RunLine.FailedAt -> {
        val operation = state.finishedRun?.steps?.firstOrNull { it.error != null }?.kind
        if (operation == null) {
            stringResource(R.string.home_run_failed_at, step)
        } else {
            stringResource(R.string.home_run_failed_step, step, operation.label().text())
        }
    }
    is RunLine.CancelledAt -> if (step == null) {
        stringResource(R.string.result_cancelled)
    } else {
        stringResource(R.string.home_run_cancelled_at, step)
    }
}

private fun RunLine?.mark(phase: RunPhase?): Pair<ImageVector, Tone> = when (this) {
    RunLine.Done -> MaterialSymbols.Outlined.Check to Tone.Good
    RunLine.Postponed -> MaterialSymbols.Outlined.Schedule to Tone.HeldUp
    is RunLine.FailedAt -> MaterialSymbols.Outlined.Warning to Tone.Bad
    is RunLine.CancelledAt -> MaterialSymbols.Outlined.Block to Tone.Neutral
    is RunLine.At, null -> (phase ?: RunPhase.Connecting).icon to Tone.Neutral
}

/** What stands under One UI's summary. [Nothing] when the phone could not be read: the summary says why. */
private enum class OneUiSection { Surfaces, Steps, Nothing }

/**
 * Under the summary: the surfaces, or, from the start of a run until the user has seen how it went, the run's steps.
 * One gives way to the other, with its label, and what is below follows the change in height. While the phone is
 * being read the surfaces have their room already, so nothing jumps when they arrive.
 */
@Composable
internal fun OneUiProgress(state: HomeState, follow: Boolean, covered: Dp, onShowBehind: () -> Unit) {
    val motion = burkanMotion
    AnimatedContent(
        targetState = when {
            state.showsRun -> OneUiSection.Steps
            state.status is StatusState.Failed || state.headline == Headline.Unknown -> OneUiSection.Nothing
            else -> OneUiSection.Surfaces
        },
        transitionSpec = { motion.replaceSection() },
        label = "surfaces or steps",
    ) { section ->
        Column(modifier = Modifier.fillMaxWidth()) {
            when (section) {
                OneUiSection.Surfaces -> {
                    SectionLabel(R.string.home_section_surfaces)
                    OneUiSurfaces(state, onShowBehind)
                }

                OneUiSection.Steps -> {
                    SectionLabel(R.string.home_section_steps)
                    RunChecklist(state, follow, covered)
                }

                OneUiSection.Nothing -> Unit
            }
        }
    }
}

@Composable
private fun RunChecklist(state: HomeState, follow: Boolean = false, covered: Dp = 0.dp) {
    BurkanSegment(index = 0, count = 1) { ChecklistRows(state, follow, covered) }
}

/**
 * A run's steps, one under the other: one row for each thing the run has done, in order, the last
 * of them turning until it is done too. When a run has failed, the step that failed says so: the one the log
 * records the failure against, or the last when it failed before or after its steps. A run that was cancelled has the
 * step it was stopped at marked so, and what it finished or put back ticked.
 *
 * While [follow] says so, the step under way is kept in view, clear of the [covered] foot of the screen, where the
 * buttons float over the list.
 */
@Composable
private fun ChecklistRows(state: HomeState, follow: Boolean, covered: Dp) {
    // The steps are kept while the list gives way to the surfaces, so it does not empty before it has gone.
    var steps by remember { mutableStateOf(state.runSteps) }
    if (state.runSteps.isNotEmpty()) steps = state.runSteps
    val running = state.run is ApplyRunState.Running
    val finished = state.finishedRun
    val failedRow = steps.failedRow(finished)
    val stoppedRow = steps.stoppedRow(finished)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .animateContentSize(burkanMotion.settle()),
    ) {
        steps.forEachIndexed { index, phase ->
            key(index) {
                ChecklistRow(
                    phase = phase,
                    modifier = Modifier.keptInView(follow && running && index == steps.lastIndex, covered),
                    mark = when {
                        index == failedRow -> StepMarks.Failed
                        index == stoppedRow -> StepMarks.Stopped
                        index != steps.lastIndex -> StepMarks.Done
                        // Also for the moment between the run ending and its result arriving: no tick
                        // before it is known that the step earned one.
                        running || finished == null -> StepMarks.Working
                        else -> StepMarks.Done
                    },
                )
            }
        }
    }
}

/**
 * Scrolls what this is on into view when [keep] turns true and whenever it grows, with [covered] more under it: the
 * part of the screen that something floats over.
 */
@Composable
internal fun Modifier.keptInView(keep: Boolean, covered: Dp): Modifier {
    val requester = remember { BringIntoViewRequester() }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val coveredPx = with(LocalDensity.current) { covered.toPx() }
    LaunchedEffect(keep, size, coveredPx) {
        if (keep && size != IntSize.Zero) {
            requester.bringIntoView(Rect(0f, 0f, size.width.toFloat(), size.height + coveredPx))
        }
    }
    return bringIntoViewRequester(requester).onSizeChanged { size = it }
}

/**
 * Follow the current step until the user drags. On failure the header or recovery action brings itself into
 * view instead of scrolling past the reason to the picture. A late result still respects a manual scroll.
 */
@Composable
internal fun followsRun(state: HomeState, scroll: ScrollState, fromTheTop: Boolean): Boolean {
    val running = state.run is ApplyRunState.Running
    val failed = state.runLine is RunLine.FailedAt
    // Saved, as the scroll is: when System UI restarts, Android rebuilds this screen, and the run can be over by then.
    var following by rememberSaveable { mutableStateOf(false) }
    var dragged by rememberSaveable(state.showsRun) { mutableStateOf(false) }
    LaunchedEffect(scroll, state.showsRun) {
        if (state.showsRun) {
            scroll.interactionSource.interactions.first { it is DragInteraction.Start }
            dragged = true
        }
    }
    LaunchedEffect(running, failed, dragged) {
        if (!dragged && running) {
            if (fromTheTop) scroll.animateScrollTo(0)
            following = true
        } else if (following) {
            following = false
            if (!dragged && !failed) scroll.animateScrollTo(0)
        }
    }
    return !dragged && (following || failed)
}

private enum class StepMarks(val label: Int) {
    Working(R.string.home_step_working),
    Done(R.string.home_step_done),
    Failed(R.string.home_step_failed),
    Stopped(R.string.result_cancelled),
}

@Composable
private fun ChecklistRow(phase: RunPhase, mark: StepMarks, modifier: Modifier = Modifier) {
    val motion = burkanMotion
    val doneTint = if (LocalAppStyle.current == AppStyle.OneUi) statusGreenText else burkanStatusColors.good
    val markLabel = stringResource(mark.label)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = CHECKLIST_ROW_HEIGHT)
            .padding(horizontal = 18.dp, vertical = 6.dp)
            .semantics(mergeDescendants = true) { },
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            phase.icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        // How far a step over many apps has got, while it runs. The bar says it in place of the spinner.
        val progress = (phase as? RunPhase.Step)?.progress?.takeIf { mark == StepMarks.Working }
        Column(modifier = Modifier.weight(1f)) {
            // The step by its short name: the longer sentence about the one under way is in the summary card.
            Text(phase.stepLabel().text(), style = MaterialTheme.typography.bodyLarge)
            if (progress != null) StepProgress(progress)
        }
        // The spinner gives way to the mark in place. A glyph for each: never colour alone.
        AnimatedContent(
            targetState = mark.takeIf { progress == null },
            modifier = Modifier
                .size(24.dp)
                .semantics { contentDescription = markLabel },
            transitionSpec = { motion.swapInPlace() },
            contentAlignment = Alignment.Center,
            label = "step mark",
        ) { shown ->
            when (shown) {
                null -> Unit
                StepMarks.Working -> BurkanLoadingIndicator(modifier = Modifier.size(24.dp))
                StepMarks.Done -> Icon(MaterialSymbols.Outlined.Check, contentDescription = null, tint = doneTint)
                StepMarks.Failed -> Icon(
                    MaterialSymbols.Outlined.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                )

                StepMarks.Stopped -> Icon(
                    MaterialSymbols.Outlined.Block,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Between a run's badge and its words: what Material's list items leave between the two. */
internal val RunBadgeGap = 12.dp

private val CHECKLIST_ROW_HEIGHT = 56.dp

/**
 * A bar filled to the share of apps done, and the count under it. Material's is wavy, as it is for work under way;
 * One UI's is flat and thin, as Samsung's own are. Both tell TalkBack the share, read when the row is.
 */
@Composable
private fun StepProgress(progress: AppProgress) {
    val still = animationsRemoved()
    val shown = if (still) {
        null
    } else {
        animateFloatAsState(
            progress.fraction,
            animationSpec = ProgressIndicatorDefaults.ProgressAnimationSpec,
            label = "apps done",
        )
    }
    Spacer(Modifier.height(8.dp))
    if (LocalAppStyle.current == AppStyle.OneUi) {
        LinearProgressIndicator(
            progress = { shown?.value ?: progress.fraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.outlineVariant,
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
            drawStopIndicator = {},
        )
    } else {
        LinearWavyProgressIndicator(
            progress = { shown?.value ?: progress.fraction },
            modifier = Modifier.fillMaxWidth(),
            waveSpeed = if (still) 0.dp else WavyProgressIndicatorDefaults.LinearDeterminateWavelength,
        )
    }
    Spacer(Modifier.height(4.dp))
    Text(
        stringResource(R.string.home_step_progress, progress.done, progress.total),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private val RunPhase.icon: ImageVector
    get() = when (this) {
        RunPhase.Connecting, RunPhase.ConnectingToShizuku -> MaterialSymbols.Outlined.Plug_connect
        RunPhase.Reading -> MaterialSymbols.Outlined.Manage_search
        RunPhase.Checking -> MaterialSymbols.Outlined.Done_all
        is RunPhase.Step -> when (kind) {
            StepKind.RestartSystemUi -> MaterialSymbols.Outlined.Layers
            StepKind.RestartLauncher -> MaterialSymbols.Outlined.Home
            StepKind.RestartKeyboard -> MaterialSymbols.Outlined.Keyboard
            StepKind.GoBack -> BurkanIcons.Undo
            is StepKind.RestoreSetting -> MaterialSymbols.Outlined.Settings
            StepKind.SetRenderer, StepKind.ClearRenderer, is StepKind.StopApps, is StepKind.RelaunchApps ->
                MaterialSymbols.Outlined.Apps
        }
    }
