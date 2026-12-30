package io.github.barqallayl.burkan.feature.status.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.barqallayl.burkan.R
import io.github.barqallayl.burkan.core.model.AppError
import io.github.barqallayl.burkan.core.model.AppErrorType
import io.github.barqallayl.burkan.core.model.Renderer
import io.github.barqallayl.burkan.core.model.messageRes
import io.github.barqallayl.burkan.core.model.type
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.LocalAppStyle
import io.github.barqallayl.burkan.designsystem.component.Tone
import io.github.barqallayl.burkan.feature.apply.data.ApplyRunState
import io.github.barqallayl.burkan.feature.apply.data.RunPhase
import io.github.barqallayl.burkan.feature.apply.model.ApplyKind
import io.github.barqallayl.burkan.feature.apply.model.RunTrigger
import io.github.barqallayl.burkan.feature.apply.model.StepKind
import io.github.barqallayl.burkan.feature.apply.model.WaitReason
import io.github.barqallayl.burkan.feature.apply.ui.label
import io.github.barqallayl.burkan.feature.apply.ui.text
import io.github.barqallayl.burkan.feature.log.model.RunLogEntry
import io.github.barqallayl.burkan.feature.log.model.RunResult
import io.github.barqallayl.burkan.feature.log.ui.runningLabel
import io.github.barqallayl.burkan.feature.status.model.Headline

/**
 * The answer, first on the screen and always the same size: the phone on a shape of the state ([HomeHero]), then the
 * answer in words.
 */
@Composable
internal fun StatusGroup(state: HomeState, size: Dp, inPane: Boolean = false) {
    val titleStyle = MaterialTheme.typography.headlineMediumEmphasized
    val noteStyle = MaterialTheme.typography.bodyLarge
    val note = statusNote(state)
    val tight = !inPane && size < HERO_SIZE
    // Centre a lone answer in the same space as a title and two lines of guidance. Allow longer answers to grow.
    val titleInset = if (tight) 0.dp else 12.dp
    val answerHeight = with(LocalDensity.current) {
        titleInset + titleStyle.lineHeight.toDp() + 8.dp + noteStyle.lineHeight.toDp() * 2
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = if (tight) 0.dp else 8.dp, bottom = if (tight) 0.dp else 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HomeHero(state, size = size)
        // The answer changes by itself, as the phone is read and as a run goes on. The headline and its note are
        // one thing to TalkBack, read out once when either changes, without taking over from what is being read.
        Column(
            modifier = Modifier
                .heightIn(min = answerHeight)
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                statusTitle(state),
                style = titleStyle,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = titleInset, start = 8.dp, end = 8.dp),
            )
            if (note.isNotEmpty()) Text(
                note,
                style = noteStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                minLines = 2,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
    }
}

/** The picture's size: room around the phone for its shape to be seen as one. */
private val HERO_SIZE = 184.dp

/** Leave room for the latest run above the fixed action on shorter phones. */
internal fun homeHeroSize(height: Dp): Dp = when {
    height < SIDE_BY_SIDE_HEIGHT -> HERO_SIZE_COMPACT
    height < 840.dp -> 160.dp
    else -> HERO_SIZE
}

/** Its size beside the lists in a short window, where the answer and the actions share its height. */
internal val HERO_SIZE_COMPACT = 128.dp

/** The status card's headline: what is happening, why the phone cannot be asked, or the answer. */
@Composable
internal fun statusTitle(state: HomeState): String {
    val run = state.run as? ApplyRunState.Running
    val failed = state.status as? StatusState.Failed
    val headline = state.headline
    return when {
        // What is happening, not the name of the button that started it.
        run != null -> stringResource(run.kind.runningLabel)
        failed != null -> stringResource(failed.error.failureTitle())
        headline == null -> stringResource(R.string.home_checking)
        else -> stringResource(headline.title)
    }
}

/**
 * The status card's note: the run's current step, the reason the phone cannot be asked, said here and nowhere else
 * on the screen, or what the answer means.
 */
@Composable
internal fun statusNote(state: HomeState): String {
    val run = state.run as? ApplyRunState.Running
    val failed = state.status as? StatusState.Failed
    val headline = state.headline
    return when {
        run != null -> {
            val step = run.phase as? RunPhase.Step
            val progress = step?.progress
            if (progress != null && LocalAppStyle.current == AppStyle.Material) {
                val text =
                    if (step.kind is StepKind.StopApps) R.string.home_closing_apps else R.string.home_reopening_apps
                stringResource(text, progress.done, progress.total)
            } else {
                run.phase.label().text()
            }
        }
        failed != null -> stringResource(
            failed.error.networkNote?.takeIf { state.showsNetworkNotice } ?: failed.error.messageRes(),
        )
        headline == null -> ""
        headline == Headline.VulkanActive && !state.behind.isNullOrEmpty() ->
            pluralStringResource(R.plurals.home_apps_still_open, state.behind.size, state.behind.size)
        headline == Headline.VulkanActive && state.lastRun.isManualLightApply() && state.mayHaveAppsBehind ->
            stringResource(R.string.home_open_apps_note)
        // The headline covers the system. Only the separate Open apps check can speak for those apps.
        else -> headline.text?.let { stringResource(it) }.orEmpty()
    }
}

/** The notice about the network says what to do, so beside it the status only says what happened. */
private val AppError.networkNote: Int?
    @StringRes get() = when (type()) {
        AppErrorType.WirelessDebuggingRefused -> R.string.home_network_refused
        AppErrorType.WirelessDebuggingNotStarted -> R.string.home_network_not_started
        else -> null
    }

private val HomeState.showsNetworkNotice: Boolean
    get() = !showsRun && (waitingFor == WaitReason.TrustedNetwork || waitingFor == WaitReason.AnotherNetwork)

/** False once the open apps have been read and none is behind: there is then nothing to warn of. */
private val HomeState.mayHaveAppsBehind: Boolean get() = behind?.isEmpty() != true

/**
 * Why the status could not be read, as the card's headline: the cause by name where it is one the user can see
 * and put right, and "cannot connect" only when it is not.
 */
private fun AppError.failureTitle(): Int = when (type()) {
    AppErrorType.NoWifi -> R.string.home_headline_no_wifi
    AppErrorType.WirelessDebuggingOff, AppErrorType.WirelessDebuggingRefused -> R.string.home_headline_debugging_off
    AppErrorType.NotAuthorised -> R.string.home_headline_not_paired
    AppErrorType.LocalNetworkDenied -> R.string.home_headline_local_network
    else -> R.string.home_headline_unknown
}

/** Where the user must allow something first, the button asks for it; otherwise it tries again. */
internal fun AppError.retryLabel(): Int =
    if (type() == AppErrorType.LocalNetworkDenied) R.string.home_allow else R.string.home_retry

internal val HomeState.applyLabel: Int
    @StringRes get() = if (allOnVulkan) R.string.home_apply_again else R.string.home_apply_now

/** A missing reading or an unfinished check is never an all-clear. */
internal val HomeState.allOnVulkan: Boolean
    get() {
        val reading = (status as? StatusState.Loaded)?.status ?: return false
        return !showsRun && !isRefreshing && waitingFor == null && !isCheckingBehind && !mayHaveAppsBehind &&
            reading.newApps == Renderer.Vulkan && reading.systemUi == Renderer.Vulkan &&
            reading.launcher == Renderer.Vulkan && reading.keyboard == Renderer.Vulkan
    }

/** After a manual light apply, apps that were already open are still on OpenGL; the status must not hide that. */
private fun RunLogEntry?.isManualLightApply(): Boolean =
    this != null && kind == ApplyKind.Light && trigger == RunTrigger.Manual && result == RunResult.Succeeded

internal val Headline.tone: Tone
    get() = when (this) {
        Headline.VulkanActive -> Tone.Good
        Headline.PartlyApplied -> Tone.HeldUp
        // Nothing is wrong and nothing is asked: calm, not the amber of something to see to.
        Headline.NotApplied, Headline.WaitingForLock, Headline.Unknown -> Tone.Neutral
    }

private val Headline.title: Int
    get() = when (this) {
        Headline.VulkanActive -> R.string.home_headline_active
        Headline.NotApplied -> R.string.home_headline_not_applied
        Headline.PartlyApplied -> R.string.home_headline_partly
        Headline.WaitingForLock -> R.string.home_headline_waiting_lock
        Headline.Unknown -> R.string.home_headline_unknown
    }

private val Headline.text: Int?
    get() = when (this) {
        Headline.VulkanActive -> null
        Headline.NotApplied -> R.string.home_not_applied_text
        Headline.PartlyApplied -> R.string.home_partly_text
        Headline.WaitingForLock -> R.string.home_waiting_lock_text
        Headline.Unknown -> R.string.home_unknown_text
    }
