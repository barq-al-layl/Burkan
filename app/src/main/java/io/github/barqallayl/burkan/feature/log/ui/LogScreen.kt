package io.github.barqallayl.burkan.feature.log.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.outlined.Check_circle
import com.composables.icons.materialsymbols.outlined.Error
import com.composables.icons.materialsymbols.outlined.Expand_more
import com.composables.icons.materialsymbols.outlined.Share
import dev.zacsweers.metrox.viewmodel.metroViewModel
import io.github.barqallayl.burkan.R
import io.github.barqallayl.burkan.core.model.AppErrorType
import io.github.barqallayl.burkan.core.model.Renderer
import io.github.barqallayl.burkan.core.model.RendererStatus
import io.github.barqallayl.burkan.core.navigation.LocalNavigator
import io.github.barqallayl.burkan.core.ui.LocalToday
import io.github.barqallayl.burkan.core.ui.dayHeading
import io.github.barqallayl.burkan.core.ui.dayOf
import io.github.barqallayl.burkan.core.ui.durationText
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.LocalAppStyle
import io.github.barqallayl.burkan.designsystem.ThemeMode
import io.github.barqallayl.burkan.designsystem.burkanMotion
import io.github.barqallayl.burkan.designsystem.component.BarSize
import io.github.barqallayl.burkan.designsystem.component.BurkanFilterRow
import io.github.barqallayl.burkan.designsystem.component.BurkanIconButton
import io.github.barqallayl.burkan.designsystem.component.BurkanLoadingIndicator
import io.github.barqallayl.burkan.designsystem.component.BurkanMessage
import io.github.barqallayl.burkan.designsystem.component.BurkanSectionTitle
import io.github.barqallayl.burkan.designsystem.component.BurkanSegment
import io.github.barqallayl.burkan.designsystem.component.BurkanTextButton
import io.github.barqallayl.burkan.designsystem.component.BurkanTopBar
import io.github.barqallayl.burkan.designsystem.component.GroupGap
import io.github.barqallayl.burkan.designsystem.component.NavigationButtonsGlass
import io.github.barqallayl.burkan.designsystem.component.ScreenMargin
import io.github.barqallayl.burkan.designsystem.component.SegmentGap
import io.github.barqallayl.burkan.designsystem.component.glassSource
import io.github.barqallayl.burkan.designsystem.component.listInset
import io.github.barqallayl.burkan.designsystem.component.listTop
import io.github.barqallayl.burkan.designsystem.component.oneUiScrollFade
import io.github.barqallayl.burkan.designsystem.component.readableWidth
import io.github.barqallayl.burkan.designsystem.component.rememberBurkanAppBar
import io.github.barqallayl.burkan.designsystem.component.scrolledPx
import io.github.barqallayl.burkan.designsystem.component.topBarScroll
import io.github.barqallayl.burkan.designsystem.component.waitedLongEnough
import io.github.barqallayl.burkan.designsystem.illustration.Illustration
import io.github.barqallayl.burkan.designsystem.listRowMotion
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreview
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreviewTheme
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreviewWrapper
import io.github.barqallayl.burkan.designsystem.preview.LARGE_FONT_SCALE
import io.github.barqallayl.burkan.feature.apply.model.ApplyKind
import io.github.barqallayl.burkan.feature.apply.model.RestoredSetting
import io.github.barqallayl.burkan.feature.apply.model.RunTrigger
import io.github.barqallayl.burkan.feature.apply.model.StepKind
import io.github.barqallayl.burkan.feature.apply.ui.label
import io.github.barqallayl.burkan.feature.apply.ui.text
import io.github.barqallayl.burkan.feature.connection.model.ConnectionRoute
import io.github.barqallayl.burkan.feature.log.model.LoggedStep
import io.github.barqallayl.burkan.feature.log.model.RunLogEntry
import io.github.barqallayl.burkan.feature.log.model.RunResult
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@Composable
fun LogScreen() {
    val viewModel = metroViewModel<LogViewModel>()
    val state by viewModel.collectAsState()
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val zone = ZoneId.systemDefault()
    viewModel.collectSideEffect { effect ->
        when (effect) {
            LogSideEffect.Back -> navigator.pop()
            is LogSideEffect.Share -> context.shareLogFile(effect.runs, zone, Clock.System.now())
        }
    }
    var filter by rememberSaveable { mutableStateOf(LogFilter.All) }
    LogContent(
        state = state,
        zone = zone,
        filter = filter,
        onFilter = { filter = it },
        onToggle = viewModel::toggle,
        onShare = viewModel::share,
        onBack = viewModel::back,
    )
}

@Composable
internal fun LogContent(
    state: LogState,
    zone: ZoneId,
    onToggle: (RunLogEntry) -> Unit,
    onShare: (List<RunLogEntry>) -> Unit,
    onBack: () -> Unit,
    filter: LogFilter = LogFilter.All,
    onFilter: (LogFilter) -> Unit = {},
) {
    val appBar = rememberBurkanAppBar(BarSize.Medium)
    val listState = rememberLazyListState()
    val found = remember(state.runs, filter) { state.runs.orEmpty().filter { filter.accepts(it.result) } }
    Scaffold(
        modifier = Modifier.topBarScroll(appBar),
        topBar = {
            BurkanTopBar(
                onBack = onBack,
                appBar = appBar,
                contentScroll = { listState.scrolledPx() },
                // How many runs there are, under the title: the list is long and this is its size. With a filter on,
                // how many of them are shown.
                title = stringResource(R.string.log_title),
                subtitle = (state.runs?.size ?: 0).takeIf { it > 0 }?.let { count ->
                    if (filter == LogFilter.All) {
                        pluralStringResource(R.plurals.log_run_count, count, count)
                    } else {
                        pluralStringResource(R.plurals.log_run_count_filtered, count, found.size, count)
                    }
                },
                actions = {
                    if (found.isNotEmpty()) {
                        BurkanIconButton(
                            icon = MaterialSymbols.Outlined.Share,
                            label = stringResource(R.string.log_share),
                            onClick = { onShare(found) },
                        )
                    }
                },
            )
        },
        bottomBar = { NavigationButtonsGlass(appBar) },
    ) { innerPadding ->
        val runs = state.runs
        // The log is read from the phone in a frame or two: an indicator shows only if it takes longer.
        val slow = waitedLongEnough(runs == null)
        when {
            runs == null -> Box(
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                if (slow) BurkanLoadingIndicator()
            }

            runs.isEmpty() && state.isUnreadable -> BurkanMessage(
                picture = Illustration.Unreadable,
                title = stringResource(R.string.log_unreadable_title),
                text = stringResource(R.string.log_unreadable_text),
                modifier = Modifier.padding(innerPadding),
                fullScreen = true,
            )

            runs.isEmpty() -> BurkanMessage(
                picture = Illustration.History,
                title = stringResource(R.string.log_empty_title),
                text = stringResource(R.string.log_empty_text),
                modifier = Modifier.padding(innerPadding),
                fullScreen = true,
            )

            else -> {
                // Under a heading for each day, newest first: what happened after last night's restart is found by
                // its day, and each run says only its time.
                val today = LocalToday.current
                val days = remember(found, zone) { found.groupBy { dayOf(it.startedAt, zone) }.toList() }
                val resources = LocalResources.current
                val barInset = innerPadding.listInset()
                LazyColumn(
                    // The margin is content padding, so the row of chips can run to the screen's edges. The bar's
                    // height is kept clear here instead, so the fade starts under it.
                    modifier = Modifier
                        .fillMaxSize()
                        .glassSource(appBar)
                        .padding(top = innerPadding.listTop())
                        .oneUiScrollFade(listState)
                        .readableWidth(),
                    state = listState,
                    contentPadding = PaddingValues(
                        start = ScreenMargin,
                        end = ScreenMargin,
                        bottom = innerPadding.calculateBottomPadding() + GroupGap,
                    ),
                    verticalArrangement = Arrangement.spacedBy(SegmentGap),
                ) {
                    // In One UI the list runs under the bar: this keeps its start below it, and measures the scroll for it.
                    if (barInset > 0.dp) item(key = "bar") { Spacer(Modifier.height(barInset)) }
                    // Only when there is something to tell apart: a log of one kind of result needs no filter.
                    val present =
                        LogFilter.entries.filter { option -> runs.any { option.accepts(it.result) } }
                    if (present.size > 2) {
                        item(key = "filters") { Filters(runs, present, filter, onFilter) }
                    }
                    days.forEach { (day, dayRuns) ->
                        item(key = "day:$day") {
                            BurkanSectionTitle(
                                resources.dayHeading(day, today),
                                modifier = Modifier
                                    .listRowMotion(this, burkanMotion, glides = false)
                                    .padding(top = if (day == days.first().first) 0.dp else 8.dp),
                            )
                        }
                        itemsIndexed(
                            dayRuns,
                            key = { _, run -> run.startedAt.toEpochMilliseconds() },
                        ) { index, run ->
                            // A run opens in place, so the runs under it do not glide: they would trail it.
                            Box(Modifier.listRowMotion(this, burkanMotion, glides = false)) {
                                RunItem(
                                    run = run,
                                    index = index,
                                    count = dayRuns.size,
                                    expanded = run.startedAt in state.expanded,
                                    zone = zone,
                                    onClick = { onToggle(run) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Which runs the log shows, by how they ended. */
enum class LogFilter {
    All,
    Failed,
    Succeeded,
    Other,
    ;

    fun accepts(result: RunResult): Boolean = when (this) {
        All -> true
        Failed -> result == RunResult.Failed
        Succeeded -> result == RunResult.Succeeded || result == RunResult.AlreadyApplied
        Other -> result == RunResult.Postponed || result == RunResult.Cancelled
    }
}

private val LogFilter.label: Int
    get() = when (this) {
        LogFilter.All -> R.string.log_filter_all
        LogFilter.Failed -> R.string.result_failed
        LogFilter.Succeeded -> R.string.result_succeeded
        LogFilter.Other -> R.string.log_filter_other
    }

/** One button for each kind of result the log holds, with how many runs ended that way. */
@Composable
private fun Filters(
    runs: List<RunLogEntry>,
    present: List<LogFilter>,
    selected: LogFilter,
    onSelect: (LogFilter) -> Unit,
) {
    BurkanFilterRow(
        options = present,
        selected = selected,
        onSelect = onSelect,
        label = { option ->
            stringResource(
                R.string.filter_with_count,
                stringResource(option.label),
                runs.count { option.accepts(it.result) },
            )
        },
        modifier = Modifier.padding(bottom = 8.dp),
    )
}

/**
 * One run. Its header is the result, then when and how it ran, with the result's icon level with the two lines. A
 * run that recorded steps or an error opens on a tap to show them, and says so with a chevron; a run that changed
 * nothing has nothing to open and does not react.
 */
@Composable
private fun RunItem(
    run: RunLogEntry,
    index: Int,
    count: Int,
    expanded: Boolean,
    zone: ZoneId,
    onClick: () -> Unit,
) {
    val motion = burkanMotion
    // A run that changed nothing still has something to open: what the phone was found running on.
    val hasDetail = run.steps.isNotEmpty() || run.error != null || run.before != null || run.after != null
    BurkanSegment(index = index, count = count, onClick = onClick.takeIf { hasDetail }) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RunResultBadge(run.result)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                // Why it failed, without opening it: what the Log is most often opened for. Opened, the steps say it.
                val reason = run.failureMessage
                RunSummary(run, zone, timeOnly = true, reasonShown = reason != null)
                AnimatedVisibility(
                    visible = reason != null && !expanded,
                    enter = motion.expandInPlace(),
                    exit = motion.shrinkInPlace(),
                ) {
                    if (reason != null) {
                        Text(
                            stringResource(reason),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
            if (hasDetail) {
                val turn by animateFloatAsState(if (expanded) HALF_TURN else 0f, motion.move(), label = "chevron")
                Icon(
                    MaterialSymbols.Outlined.Expand_more,
                    contentDescription = stringResource(if (expanded) R.string.log_collapse else R.string.log_expand),
                    modifier = Modifier.rotate(turn),
                )
            }
        }
        // Under the header, so opening a run moves nothing in it: the card only grows.
        AnimatedVisibility(
            visible = expanded && hasDetail,
            enter = motion.expandInPlace(),
            exit = motion.shrinkInPlace(),
        ) {
            RunSteps(run)
        }
    }
}

@Composable
private fun RunSteps(run: RunLogEntry) {
    // The steps are the log proper. In Material they go on in the run's own segment, under its header, as one more
    // part of the same thing; One UI sets them on a panel of the screen's own colour inside its card. They are
    // sentences, so they are set in the body face; the durations use figures of one width, so they line up down
    // their column.
    if (LocalAppStyle.current == AppStyle.OneUi) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface,
        ) {
            RunStepLines(run, Modifier.padding(14.dp))
        }
    } else {
        RunStepLines(run, Modifier.padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 16.dp))
    }
}

/** A run's error, its steps with their durations, and what stands behind them, one under the other. */
@Composable
private fun RunStepLines(run: RunLogEntry, modifier: Modifier) {
    ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val small = LocalTextStyle.current.merge(MaterialTheme.typography.bodySmall)
            val figures = small.copy(fontFeatureSettings = "tnum")
            val quiet = MaterialTheme.colorScheme.onSurfaceVariant
            val resources = LocalResources.current
            if (run.result == RunResult.Failed && run.error == null) {
                run.steps.firstOrNull { it.error != null }?.let {
                    Text(
                        stringResource(R.string.log_failed_operation, it.kind.label().text()),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            run.error?.let {
                Text(
                    stringResource(it.logResource),
                    color = MaterialTheme.colorScheme.error,
                )
            }
            run.detail?.let { Text(it, style = small, color = quiet) }
            RendererChanges(resources.rendererSummary(run))
            run.steps.forEach { step ->
                Column {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        RunResultIcon(failed = step.error != null, modifier = Modifier.size(20.dp))
                        Text(step.kind.label().text(), modifier = Modifier.weight(1f))
                        // How long the step took, at the end of its line where the eye can run down them.
                        step.duration?.let { Text(durationText(it), style = figures, color = quiet) }
                    }
                    // Under the step's line and as wide as the card, level with its name: beside the
                    // duration, a sentence was squeezed into a few words a line.
                    Column(modifier = Modifier.padding(start = 30.dp)) {
                        step.errorMessage?.let {
                            Text(
                                stringResource(it),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        step.detail?.let { Text(it, style = small, color = quiet) }
                    }
                }
            }
            val lines = resources.runDetailLines(run, includeReadings = false)
            if (lines.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    lines.forEach { Text(it, style = small, color = quiet) }
                }
            }
            val readings = resources.runReadings(run)
            if (readings.isNotEmpty()) ReadingDetails(readings)
        }
    }
}

@Composable
private fun RendererChanges(lines: List<String>) {
    if (lines.isEmpty()) return
    if (LocalAppStyle.current == AppStyle.OneUi) {
        Text(lines.joinToString(" "), color = MaterialTheme.colorScheme.onSurfaceVariant)
    } else {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                lines.forEach { Text(it) }
            }
        }
    }
}

@Composable
private fun ReadingDetails(readings: List<String>) {
    var open by rememberSaveable { mutableStateOf(false) }
    val motion = burkanMotion
    val turn by animateFloatAsState(if (open) HALF_TURN else 0f, motion.move(), label = "readings")
    Column {
        BurkanTextButton(onClick = { open = !open }) {
            Text(stringResource(R.string.log_details))
            Icon(MaterialSymbols.Outlined.Expand_more, contentDescription = null, modifier = Modifier.rotate(turn))
        }
        AnimatedVisibility(visible = open, enter = motion.expandInPlace(), exit = motion.shrinkInPlace()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                readings.forEach {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private const val HALF_TURN = 180f

/** A run's or a step's result. The words beside it carry the result too: never colour alone. */
@Composable
fun RunResultIcon(failed: Boolean, modifier: Modifier = Modifier) {
    if (failed) {
        Icon(
            MaterialSymbols.Outlined.Error,
            contentDescription = stringResource(R.string.result_failed),
            modifier = modifier,
            tint = MaterialTheme.colorScheme.error,
        )
    } else {
        Icon(
            MaterialSymbols.Outlined.Check_circle,
            contentDescription = null,
            modifier = modifier,
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}

private val sampleRuns = listOf(
    RunLogEntry(
        startedAt = Instant.parse("2026-10-01T09:30:00Z"),
        trigger = RunTrigger.Manual,
        kind = ApplyKind.Full,
        result = RunResult.Failed,
        duration = 73.seconds,
        steps = listOf(
            LoggedStep(StepKind.SetRenderer, duration = 300.milliseconds),
            LoggedStep(StepKind.StopApps(612), duration = 41.seconds),
            LoggedStep(StepKind.RestartSystemUi, duration = 6.seconds),
            LoggedStep(StepKind.RestartLauncher, duration = 3.seconds),
            LoggedStep(StepKind.RelaunchApps(110), AppErrorType.CommandTimedOut, duration = 3.minutes),
            LoggedStep(StepKind.RestoreSetting(RestoredSetting.AutoRotation), duration = 1.seconds),
            LoggedStep(StepKind.RestoreSetting(RestoredSetting.AccessibilityServices), duration = 1.seconds),
        ),
        before = RendererStatus(Renderer.OpenGL, Renderer.OpenGL, Renderer.OpenGL, Renderer.OpenGL),
        after = RendererStatus(Renderer.Vulkan, Renderer.Vulkan, Renderer.Vulkan, Renderer.OpenGL),
        preparing = 4.seconds,
        behind = 3,
    ),
    RunLogEntry(
        startedAt = Instant.parse("2026-10-01T08:02:00Z"),
        trigger = RunTrigger.Boot,
        kind = ApplyKind.Light,
        result = RunResult.Failed,
        duration = 4.seconds,
        steps = emptyList(),
        error = AppErrorType.NoWifi,
    ),
    // The run after a restart leaves System UI for the next lock, and the run at the lock continues it.
    RunLogEntry(
        startedAt = Instant.parse("2026-09-30T23:10:00Z"),
        trigger = RunTrigger.AtLock,
        kind = ApplyKind.Light,
        result = RunResult.Succeeded,
        duration = 9.seconds,
        steps = listOf(LoggedStep(StepKind.RestartSystemUi)),
    ),
    RunLogEntry(
        startedAt = Instant.parse("2026-09-30T23:05:00Z"),
        trigger = RunTrigger.Boot,
        kind = ApplyKind.Light,
        result = RunResult.Succeeded,
        duration = 9.seconds,
        steps = listOf(
            LoggedStep(StepKind.SetRenderer),
            LoggedStep(StepKind.RestartLauncher),
            LoggedStep(StepKind.RestartKeyboard),
        ),
    ),
    RunLogEntry(
        startedAt = Instant.parse("2026-09-30T22:15:00Z"),
        trigger = RunTrigger.Manual,
        kind = ApplyKind.Light,
        result = RunResult.Succeeded,
        duration = 6.seconds,
        steps = listOf(
            LoggedStep(StepKind.SetRenderer),
            LoggedStep(StepKind.RestartSystemUi),
            LoggedStep(StepKind.RestartLauncher),
            LoggedStep(StepKind.RestartKeyboard),
        ),
    ),
)

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun LogPreview() {
    LogContent(LogState(sampleRuns), ZoneOffset.UTC, onToggle = {}, onShare = {}, onBack = {})
}

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun LogExpandedPreview() {
    val state =
        LogState(sampleRuns, expanded = setOf(sampleRuns[0].startedAt, sampleRuns[1].startedAt))
    LogContent(state, ZoneOffset.UTC, onToggle = {}, onShare = {}, onBack = {})
}

/** Every run came through, with Restart all apps open: the picture of the log in the store listing. */
@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun LogSucceededPreview() {
    // The steps in the order a run takes them, and the times about those measured on a Galaxy S23.
    val run = sampleRuns.first().copy(
        result = RunResult.Succeeded,
        duration = 43.seconds,
        steps = listOf(
            LoggedStep(StepKind.SetRenderer, duration = 1.seconds),
            LoggedStep(StepKind.StopApps(612), duration = 24.seconds),
            LoggedStep(StepKind.RestartLauncher, duration = 3.seconds),
            LoggedStep(StepKind.RelaunchApps(3), duration = 2.seconds),
            LoggedStep(StepKind.RestartKeyboard, duration = 1.seconds),
            LoggedStep(StepKind.RestoreSetting(RestoredSetting.AutoRotation), duration = 1.seconds),
            LoggedStep(StepKind.RestoreSetting(RestoredSetting.AccessibilityServices), duration = 1.seconds),
            LoggedStep(StepKind.RestartSystemUi, duration = 6.seconds),
        ),
        after = RendererStatus(Renderer.Vulkan, Renderer.Vulkan, Renderer.Vulkan, Renderer.Vulkan),
        behind = 0,
        route = ConnectionRoute.Loopback,
    )
    val state = LogState(listOf(run) + sampleRuns.drop(2), expanded = setOf(run.startedAt))
    LogContent(state, ZoneOffset.UTC, onToggle = {}, onShare = {}, onBack = {})
}

/** Vulkan crashed the launcher after System UI had come up well on it, so the run went back but for System UI. */
@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun LogWentBackPreview() {
    val run = sampleRuns.first().copy(
        kind = ApplyKind.Light,
        duration = 24.seconds,
        steps = listOf(
            LoggedStep(StepKind.SetRenderer, duration = 1.seconds),
            LoggedStep(StepKind.RestartLauncher, duration = 3.seconds),
            LoggedStep(StepKind.RestartSystemUi, duration = 6.seconds),
            LoggedStep(StepKind.GoBack, AppErrorType.SystemUiLeftOnVulkan, duration = 5.seconds),
        ),
        error = AppErrorType.CrashesOnVulkan,
        after = RendererStatus(Renderer.OpenGL, Renderer.Vulkan, Renderer.OpenGL, Renderer.OpenGL),
        behind = null,
    )
    val state = LogState(listOf(run) + sampleRuns.drop(2), expanded = setOf(run.startedAt))
    LogContent(state, ZoneOffset.UTC, onToggle = {}, onShare = {}, onBack = {})
}

@Preview(showBackground = true, widthDp = 320, heightDp = 900)
@Composable
private fun LogChangesLargeTextPreview() {
    BurkanPreviewTheme(fontScale = 1.5f) {
        val run = sampleRuns.first().copy(
            result = RunResult.Postponed,
            steps = listOf(LoggedStep(StepKind.RestartLauncher, duration = 3.seconds)),
            after = RendererStatus(Renderer.Vulkan, Renderer.OpenGL, Renderer.Vulkan, Renderer.NotDrawn),
        )
        val state = LogState(listOf(run), expanded = setOf(run.startedAt))
        LogContent(state, ZoneOffset.UTC, onToggle = {}, onShare = {}, onBack = {})
    }
}

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun LogLoadingPreview() {
    LogContent(LogState(), ZoneOffset.UTC, onToggle = {}, onShare = {}, onBack = {})
}

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun LogUnreadablePreview() {
    LogContent(
        LogState(emptyList(), isUnreadable = true),
        ZoneOffset.UTC,
        onToggle = {},
        onShare = {},
        onBack = {},
    )
}

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun LogEmptyPreview() {
    LogContent(LogState(emptyList()), ZoneOffset.UTC, onToggle = {}, onShare = {}, onBack = {})
}

@BurkanPreview
@Composable
private fun LogExpandedDarkPreview() {
    BurkanPreviewTheme(themeMode = ThemeMode.Dark) {
        val state = LogState(sampleRuns, expanded = setOf(sampleRuns[0].startedAt))
        LogContent(state, ZoneOffset.UTC, onToggle = {}, onShare = {}, onBack = {})
    }
}

@BurkanPreview
@Composable
private fun LogExpandedLargeTextPreview() {
    BurkanPreviewTheme(fontScale = LARGE_FONT_SCALE) {
        val state = LogState(sampleRuns, expanded = setOf(sampleRuns[0].startedAt))
        LogContent(state, ZoneOffset.UTC, onToggle = {}, onShare = {}, onBack = {})
    }
}

@BurkanPreview
@Composable
private fun LogExpandedOneUiPreview() {
    BurkanPreviewTheme(appStyle = AppStyle.OneUi) {
        val state = LogState(sampleRuns, expanded = setOf(sampleRuns[0].startedAt))
        LogContent(state, ZoneOffset.UTC, onToggle = {}, onShare = {}, onBack = {})
    }
}

@BurkanPreview
@Composable
private fun LogExpandedOneUiDarkPreview() {
    BurkanPreviewTheme(themeMode = ThemeMode.Dark, appStyle = AppStyle.OneUi) {
        val state = LogState(sampleRuns, expanded = setOf(sampleRuns[0].startedAt))
        LogContent(state, ZoneOffset.UTC, onToggle = {}, onShare = {}, onBack = {})
    }
}
