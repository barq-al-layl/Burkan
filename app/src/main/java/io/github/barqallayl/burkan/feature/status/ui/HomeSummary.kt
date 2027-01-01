package io.github.barqallayl.burkan.feature.status.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.barqallayl.burkan.R
import io.github.barqallayl.burkan.designsystem.burkanMotion
import io.github.barqallayl.burkan.designsystem.burkanStatusColors
import io.github.barqallayl.burkan.designsystem.component.ActionPair
import io.github.barqallayl.burkan.designsystem.component.BurkanLoadingIndicator
import io.github.barqallayl.burkan.designsystem.component.BurkanSegment
import io.github.barqallayl.burkan.designsystem.component.Tone
import io.github.barqallayl.burkan.designsystem.component.burkanButtonColors
import io.github.barqallayl.burkan.designsystem.component.orLastShown
import io.github.barqallayl.burkan.feature.apply.data.ApplyRunState
import io.github.barqallayl.burkan.feature.status.model.Headline

/**
 * The status as One UI heads a screen with it: the answer in a few large words in its tone's colour, two lines of
 * explanation, and the action as a pill, all centred. It keeps this arrangement in every state; only its picture is
 * smaller at rest, which brings what follows within reach, and grows for a run. During a run the words
 * are the run and its current step and the pill stops it; when the run has ended the pill says so and puts the
 * screen back. A glow of the state's colour spreads from under the card.
 */
@Composable
internal fun OneUiSummary(state: HomeState, actions: HomeActions, follow: Boolean, covered: Dp) {
    val headline = state.headline
    val run = state.run as? ApplyRunState.Running
    val tone = if (run != null) Tone.Neutral else headline?.tone ?: Tone.Neutral
    val accent = MaterialTheme.colorScheme.primary
    // The glow keeps its last colour while it fades out, so it dims away and does not turn grey on the way.
    val motion = burkanMotion
    val phoneHeight by animateDpAsState(
        if (state.showsRun) PHONE_HEIGHT else RESTING_PHONE_HEIGHT,
        motion.settle(),
        label = "summary phone",
    )
    val glowTarget = when {
        run != null -> accent
        tone == Tone.Good -> StatusGreen
        tone == Tone.HeldUp || tone == Tone.Bad -> StatusOrange
        else -> null
    }
    var lastGlow by remember { mutableStateOf(glowTarget ?: accent) }
    if (glowTarget != null) lastGlow = glowTarget
    val glow by animateColorAsState(lastGlow, motion.tint(), label = "summary glow")
    val glowStrength by animateFloatAsState(
        if (glowTarget == null) 0f else 1f,
        motion.tint(),
        label = "summary glow strength",
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                if (glowStrength == 0f) return@drawBehind
                // Half an oval under the card's lower edge: the card covers the upper half.
                val center = Offset(size.width / 2, size.height)
                val radius = size.width * GLOW_REACH
                scale(scaleX = 1f, scaleY = GLOW_FLATNESS, pivot = center) {
                    drawCircle(
                        Brush.radialGradient(
                            listOf(glow.copy(alpha = GLOW_ALPHA * glowStrength), Color.Transparent),
                            center = center,
                            radius = radius,
                        ),
                        radius = radius,
                        center = center,
                    )
                }
            },
    ) {
        BurkanSegment(index = 0, count = 1) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                HomePhone(
                    state,
                    Modifier
                        .padding(bottom = 12.dp)
                        .fillMaxWidth()
                        .height(phoneHeight),
                )
                // Centre the answer without moving the actions when a count arrives.
                val note = statusNote(state)
                val type = MaterialTheme.typography
                val answerHeight = with(LocalDensity.current) {
                    type.headlineMedium.lineHeight.toDp() + 6.dp + type.bodyMedium.lineHeight.toDp() * 2
                }
                Column(
                    modifier = Modifier.heightIn(min = answerHeight)
                        .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        statusTitle(state),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        // The answer in its tone's colour, as One UI writes the title of a card that reports a state.
                        color = when {
                            run != null -> accent
                            tone == Tone.Good -> statusGreenText
                            tone == Tone.HeldUp -> burkanStatusColors.heldUp
                            tone == Tone.Bad -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                    )
                    if (note.isNotEmpty()) {
                        Text(
                            note,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            minLines = 2,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
                RunOutcome(state)
                SummaryAction(
                    action = when (state.mainAction) {
                        MainAction.Cancel -> SummaryActions.Cancel
                        MainAction.Done -> SummaryActions.Done
                        MainAction.ChooseKeyboard -> SummaryActions.ChooseKeyboard
                        is MainAction.OpenSetting -> SummaryActions.OpenSetting
                        MainAction.Retry -> SummaryActions.Retry
                        MainAction.Apply, MainAction.ApplyQuietly, is MainAction.RestartBehind -> SummaryActions.Apply
                    },
                    state = state,
                    actions = actions,
                    modifier = Modifier
                        .keptInView(follow && state.runLine is RunLine.FailedAt, covered)
                        .padding(top = 16.dp),
                )
            }
        }
    }
}

/**
 * What the last attempt came to, where the answer over it does not say so: why it failed, that it was cancelled, or
 * that System UI is left for the next lock. It opens and closes its own room, so the button under it glides.
 */
@Composable
private fun ColumnScope.RunOutcome(state: HomeState) {
    val failed = state.runLine is RunLine.FailedAt
    val text = when (state.runLine) {
        is RunLine.FailedAt -> state.runFailureMessage
        is RunLine.CancelledAt -> R.string.result_cancelled
        RunLine.Postponed -> R.string.home_run_postponed.takeIf { state.headline != Headline.WaitingForLock }
        is RunLine.At, RunLine.Done, null -> null
    }
    val outcome = text?.let { it to failed }.orLastShown()
    val motion = burkanMotion
    AnimatedVisibility(visible = text != null, enter = motion.expandInPlace(), exit = motion.shrinkInPlace()) {
        outcome?.let { (shown, isFailure) ->
            Text(
                stringResource(shown),
                style = MaterialTheme.typography.bodyMedium,
                color = if (isFailure) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

/** The summary card's picture at rest. With a run it is as tall as everywhere else, [PHONE_HEIGHT]. */
private val RESTING_PHONE_HEIGHT = 80.dp

private const val GLOW_ALPHA = 0.3f

/** How far the glow reaches to each side, as a share of the card's width, and how flat its oval is. */
private const val GLOW_REACH = 0.5f
private const val GLOW_FLATNESS = 0.3f

/**
 * What the summary card's buttons do: start a run, stop it, put away a run that has ended, choose the keyboard again
 * or open the setting when a run could not put it back, or try the phone again when it could not be asked.
 */
private enum class SummaryActions { Apply, Cancel, Done, ChooseKeyboard, OpenSetting, Retry }

/**
 * The summary card's buttons. At rest they are the main action (see MainAction), in the accent when there is
 * something to do and grey when there is not, and Restart all apps in grey beside it. During a run there is one, which
 * stops it; after it one, "Done", in the accent: the one thing left to do. When the phone cannot be asked there is
 * one, Try again: nothing can be applied until it can, so the card offers nothing else. A lone button is only as wide
 * as its word needs.
 */
@Composable
private fun SummaryAction(
    action: SummaryActions,
    state: HomeState,
    actions: HomeActions,
    modifier: Modifier = Modifier,
) {
    val shape = Modifier
        .heightIn(min = SUMMARY_ACTION_HEIGHT)
        .widthIn(min = SUMMARY_ACTION_MIN_WIDTH)
    val style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
    val motion = burkanMotion
    AnimatedContent(
        targetState = action,
        modifier = modifier,
        transitionSpec = { motion.replaceSection() },
        contentAlignment = Alignment.Center,
        label = "summary action",
    ) { shown ->
        // A button on its way out no longer does anything: a second tap must not land on the one replacing it.
        val live = shown == action
        val filled = burkanButtonColors()
        val grey = ButtonDefaults.filledTonalButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurface,
        )
        when (shown) {
            SummaryActions.Done -> Button(
                onClick = { if (live) actions.onDismissRun() },
                modifier = shape,
                colors = filled,
            ) {
                Text(stringResource(R.string.home_done), style = style)
            }

            // In place of Done, as Choose keyboard is: the setting is the one thing left to look at.
            SummaryActions.OpenSetting -> Button(
                colors = filled,
                onClick = {
                    val open = state.mainAction as? MainAction.OpenSetting
                    if (live && open != null) actions.onOpenSetting(open.setting)
                },
                modifier = shape,
            ) {
                Text(stringResource(R.string.home_open_setting), style = style, textAlign = TextAlign.Center)
            }

            // In place of Done: choosing it is the one thing left to do, and puts the run away as Done would.
            SummaryActions.ChooseKeyboard -> Button(
                colors = filled,
                onClick = { if (live) actions.onChooseKeyboard() },
                modifier = shape,
            ) {
                Text(stringResource(R.string.home_choose_keyboard), style = style, textAlign = TextAlign.Center)
            }

            SummaryActions.Retry -> {
                val failed = state.status as? StatusState.Failed
                Button(
                    colors = filled,
                    onClick = { if (live) actions.onRetry() },
                    enabled = !state.isRefreshing,
                    modifier = shape,
                ) {
                    if (state.isRefreshing) {
                        BurkanLoadingIndicator(modifier = Modifier.size(24.dp), tinted = true)
                    } else {
                        Text(stringResource(failed?.error?.retryLabel() ?: R.string.home_retry), style = style)
                    }
                }
            }

            SummaryActions.Cancel -> FilledTonalButton(
                onClick = { if (live) actions.onCancelRun() },
                modifier = shape,
                colors = grey,
            ) {
                Text(stringResource(R.string.home_cancel_run), style = style)
            }

            SummaryActions.Apply -> {
                val main = state.mainAction
                val behind = main as? MainAction.RestartBehind
                val label = if (behind != null) {
                    stringResource(R.string.home_behind_action)
                } else {
                    stringResource(state.applyLabel)
                }
                val apply = if (behind != null) actions.onShowBehind else actions.onApplyNow
                val size = Modifier.heightIn(min = SUMMARY_ACTION_HEIGHT)
                val padding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                ActionPair(gap = 8.dp, primaryAtStart = true) {
                    Button(
                        onClick = { if (live) apply() },
                        modifier = size,
                        colors = if (main == MainAction.ApplyQuietly) grey else filled,
                        contentPadding = padding,
                    ) {
                        Text(label, style = style, textAlign = TextAlign.Center)
                    }
                    Button(
                        onClick = { if (live) actions.onRestartAll() },
                        modifier = size,
                        colors = grey,
                        contentPadding = padding,
                    ) {
                        Text(stringResource(R.string.home_restart_all), style = style, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

private val SUMMARY_ACTION_HEIGHT = 52.dp
private val SUMMARY_ACTION_MIN_WIDTH = 160.dp
