package io.github.barqallayl.burkan.feature.status.ui

import android.content.Intent
import android.os.SystemClock
import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.outlined.Refresh
import com.composables.icons.materialsymbols.outlinedfilled.History
import com.composables.icons.materialsymbols.outlinedfilled.Settings
import dev.zacsweers.metrox.viewmodel.metroViewModel
import io.github.barqallayl.burkan.R
import io.github.barqallayl.burkan.core.model.AppErrorType
import io.github.barqallayl.burkan.core.model.Renderer
import io.github.barqallayl.burkan.core.model.RendererStatus
import io.github.barqallayl.burkan.core.model.type
import io.github.barqallayl.burkan.core.navigation.ExclusionsRoute
import io.github.barqallayl.burkan.core.navigation.HomeRoute
import io.github.barqallayl.burkan.core.navigation.LocalNavigator
import io.github.barqallayl.burkan.core.navigation.LocalReviewApps
import io.github.barqallayl.burkan.core.navigation.LogRoute
import io.github.barqallayl.burkan.core.navigation.SettingsRoute
import io.github.barqallayl.burkan.core.shell.PackageName
import io.github.barqallayl.burkan.core.ui.IconLoader
import io.github.barqallayl.burkan.core.ui.openSettings
import io.github.barqallayl.burkan.core.ui.wirelessDebuggingIntent
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.BurkanIcons
import io.github.barqallayl.burkan.designsystem.LocalAppStyle
import io.github.barqallayl.burkan.designsystem.PaletteStyles
import io.github.barqallayl.burkan.designsystem.SeedColors
import io.github.barqallayl.burkan.designsystem.ThemeMode
import io.github.barqallayl.burkan.designsystem.component.BarSize
import io.github.barqallayl.burkan.designsystem.component.BurkanBottomSheet
import io.github.barqallayl.burkan.designsystem.component.BurkanConfirm
import io.github.barqallayl.burkan.designsystem.component.BurkanIconButton
import io.github.barqallayl.burkan.designsystem.component.BurkanSectionTitle
import io.github.barqallayl.burkan.designsystem.component.BurkanSheetPreview
import io.github.barqallayl.burkan.designsystem.component.BurkanSnackbarHost
import io.github.barqallayl.burkan.designsystem.component.BurkanTopBar
import io.github.barqallayl.burkan.designsystem.component.ContentMargin
import io.github.barqallayl.burkan.designsystem.component.FadeRise
import io.github.barqallayl.burkan.designsystem.component.GroupGap
import io.github.barqallayl.burkan.designsystem.component.NavigationButtonsGlass
import io.github.barqallayl.burkan.designsystem.component.ScreenMargin
import io.github.barqallayl.burkan.designsystem.component.footFade
import io.github.barqallayl.burkan.designsystem.component.glassSource
import io.github.barqallayl.burkan.designsystem.component.listInset
import io.github.barqallayl.burkan.designsystem.component.listTop
import io.github.barqallayl.burkan.designsystem.component.oneUiScrollFade
import io.github.barqallayl.burkan.designsystem.component.previewSnackbar
import io.github.barqallayl.burkan.designsystem.component.readableWidth
import io.github.barqallayl.burkan.designsystem.component.rememberBurkanAppBar
import io.github.barqallayl.burkan.designsystem.component.topBarScroll
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreview
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreviewTheme
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreviewWrapper
import io.github.barqallayl.burkan.designsystem.preview.LARGE_FONT_SCALE
import io.github.barqallayl.burkan.feature.apply.data.ApplyRunState
import io.github.barqallayl.burkan.feature.apply.data.RunPhase
import io.github.barqallayl.burkan.feature.apply.model.AppProgress
import io.github.barqallayl.burkan.feature.apply.model.ApplyKind
import io.github.barqallayl.burkan.feature.apply.model.RestartScope
import io.github.barqallayl.burkan.feature.apply.model.RestoredSetting
import io.github.barqallayl.burkan.feature.apply.model.RunTrigger
import io.github.barqallayl.burkan.feature.apply.model.StepKind
import io.github.barqallayl.burkan.feature.apply.model.WaitReason
import io.github.barqallayl.burkan.feature.connection.model.ConnectionError
import io.github.barqallayl.burkan.feature.connection.rememberLocalNetworkRequest
import io.github.barqallayl.burkan.feature.log.model.LoggedStep
import io.github.barqallayl.burkan.feature.log.model.RunLogEntry
import io.github.barqallayl.burkan.feature.log.model.RunResult
import io.github.barqallayl.burkan.feature.status.model.BehindApp
import kotlinx.coroutines.flow.collectLatest
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@Composable
fun HomeScreen() {
    val viewModel = metroViewModel<HomeViewModel>()
    val state by viewModel.collectAsState()
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val activity = LocalActivity.current
    val requestLocalNetwork = rememberLocalNetworkRequest { granted -> if (granted) viewModel.refresh() }
    LifecycleResumeEffect(viewModel) {
        viewModel.onResume()
        onPauseOrDispose {
            // The activity still in front means another of the app's screens took Home's place.
            val stayingInApp = (activity as? LifecycleOwner)?.lifecycle?.currentState == Lifecycle.State.RESUMED
            viewModel.onPause(leavingApp = !stayingInApp)
        }
    }
    val review = LocalReviewApps.current
    val onHome = navigator.entries.lastOrNull() == HomeRoute
    LaunchedEffect(review?.value, onHome) {
        if (onHome && review?.value == true) {
            review.value = false
            viewModel.reviewApps()
        }
    }
    viewModel.collectSideEffect { effect ->
        when (effect) {
            HomeSideEffect.OpenLog -> navigator.push(LogRoute)
            HomeSideEffect.OpenSettings -> navigator.push(SettingsRoute)
            HomeSideEffect.OpenExclusions -> navigator.push(ExclusionsRoute)
            HomeSideEffect.OpenDeveloperOptions -> context.openSettings(wirelessDebuggingIntent())
            HomeSideEffect.ChooseKeyboard ->
                context.getSystemService(InputMethodManager::class.java).showInputMethodPicker()

            is HomeSideEffect.OpenSetting -> context.openSettings(Intent(effect.page))
        }
    }
    RunOutcomeHaptics(state)
    val timeout = LocalViewConfiguration.current.doubleTapTimeoutMillis
    val taps = remember(timeout) { HomeActionGuard(timeout, SystemClock::elapsedRealtime) }
    HomeContent(
        state = state,
        zone = ZoneId.systemDefault(),
        icon = remember(viewModel) { IconLoader(viewModel::cachedIcon, viewModel::icon) },
        actions = HomeActions(
            // A phone set up before Android 17 has never been asked for the permission it now needs.
            onRetry = taps.guard {
                val failed = state.status as? StatusState.Failed
                when (failed?.error?.type()) {
                    AppErrorType.LocalNetworkDenied -> requestLocalNetwork()
                    else -> viewModel.refresh()
                }
            },
            onApplyNow = taps.guard(viewModel::applyNow),
            onConfirmApply = { taps.confirmed(viewModel::confirmApply) },
            onDismissApply = viewModel::dismissApply,
            onRestartAll = taps.guard(viewModel::requestRestartAll),
            onRestartScope = viewModel::chooseRestartScope,
            onConfirmRestartAll = { taps.confirmed(viewModel::confirmRestartAll) },
            onDismissRestartAll = viewModel::dismissRestartAll,
            onShowBehind = taps.guard(viewModel::showBehind),
            onConfirmRestartBehind = { apps -> taps.confirmed { viewModel.confirmRestartBehind(apps) } },
            onDismissBehind = viewModel::dismissBehind,
            onOpenExclusions = viewModel::openExclusions,
            onKeep = { viewModel.keep(it) },
            onUndoKeep = viewModel::undoKeep,
            onSettleKeep = viewModel::settleKeep,
            onRevert = viewModel::requestRevert,
            onConfirmRevert = { taps.confirmed(viewModel::confirmRevert) },
            onDismissRevert = viewModel::dismissRevert,
            onCancelRun = taps.guard(viewModel::cancelRun),
            onDismissRun = taps.guard(viewModel::dismissRun),
            onOpenLog = viewModel::openLog,
            onOpenSettings = viewModel::openSettings,
            onApplyOnBoot = viewModel::setApplyOnBoot,
            onOpenDeveloperOptions = viewModel::openDeveloperOptions,
            onKeepPairing = viewModel::keepPairing,
            onChooseKeyboard = taps.guard(viewModel::chooseKeyboard),
            onOpenSetting = { setting -> taps.perform { viewModel.openSetting(setting) } },
        ),
    )
}

internal class HomeActions(
    val onRetry: () -> Unit = {},
    val onApplyNow: () -> Unit = {},
    val onConfirmApply: () -> Unit = {},
    val onDismissApply: () -> Unit = {},
    val onRestartAll: () -> Unit = {},
    val onRestartScope: (RestartScope) -> Unit = {},
    val onConfirmRestartAll: () -> Unit = {},
    val onDismissRestartAll: () -> Unit = {},
    val onShowBehind: () -> Unit = {},
    val onConfirmRestartBehind: (Set<PackageName>) -> Unit = {},
    val onDismissBehind: () -> Unit = {},
    val onOpenExclusions: () -> Unit = {},
    val onKeep: (PackageName) -> Unit = {},
    val onUndoKeep: () -> Unit = {},
    val onSettleKeep: (BehindApp) -> Unit = {},
    val onRevert: () -> Unit = {},
    val onConfirmRevert: () -> Unit = {},
    val onDismissRevert: () -> Unit = {},
    val onCancelRun: () -> Unit = {},
    val onDismissRun: () -> Unit = {},
    val onOpenLog: () -> Unit = {},
    val onOpenSettings: () -> Unit = {},
    val onApplyOnBoot: (Boolean) -> Unit = {},
    val onOpenDeveloperOptions: () -> Unit = {},
    val onKeepPairing: () -> Unit = {},
    val onChooseKeyboard: () -> Unit = {},
    val onOpenSetting: (RestoredSetting) -> Unit = {},
)

/**
 * The phone answers the end of a run the user watched here: a confirming tick when it went as it should, a rejecting
 * one when it failed. Only a run seen under way on this screen does: coming back to Home after a run that ended
 * elsewhere is silent, and so is one the user stopped or that was left for later.
 */
@Composable
private fun RunOutcomeHaptics(state: HomeState) {
    val haptics = LocalHapticFeedback.current
    var watching by remember { mutableStateOf(false) }
    LaunchedEffect(state.run, state.finishedRun) {
        if (state.run is ApplyRunState.Running) {
            watching = true
            return@LaunchedEffect
        }
        val outcome = state.finishedRun?.result ?: return@LaunchedEffect
        if (!watching) return@LaunchedEffect
        watching = false
        when (outcome) {
            RunResult.Succeeded, RunResult.AlreadyApplied -> haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            RunResult.Failed -> haptics.performHapticFeedback(HapticFeedbackType.Reject)
            RunResult.Cancelled, RunResult.Postponed -> Unit
        }
    }
}

@Composable
internal fun HomeContent(state: HomeState, zone: ZoneId, actions: HomeActions, icon: IconLoader = IconLoader.None) {
    val oneUi = LocalAppStyle.current == AppStyle.OneUi
    val appBar = rememberBurkanAppBar(BarSize.Medium)
    val scrollState = rememberScrollState()
    val answerScroll = rememberScrollState()
    // In a wide window, or one too short for the answer and the lists one above the other, Material sets them side by
    // side, the actions under the answer.
    val sideBySide = !oneUi && sideBySideWindow()
    // The run can move between panes on resize. Its expansion belongs to Home, above that choice.
    val expansion = rememberSaveable(state.runSteps.isNotEmpty()) { mutableStateOf<Boolean?>(null) }
    val behind = state.behind
    val newApps = (state.status as? StatusState.Loaded)?.status?.newApps
    val showingBehind = state.isShowingBehind && !behind.isNullOrEmpty() && newApps != null
    val follow = followsRun(state, scrollState, fromTheTop = !oneUi)
    // In Material the current step is the last row on the screen. The row is measured before the
    // checklist has opened, so follow the growing scroll range until the user takes over.
    if (!oneUi && follow && state.run is ApplyRunState.Running && expansion.value == true) {
        LaunchedEffect(scrollState) {
            snapshotFlow { scrollState.maxValue }.collectLatest { end ->
                if (end != Int.MAX_VALUE) scrollState.animateScrollTo(end)
            }
        }
    }
    val snackbars = remember { SnackbarHostState() }
    KeptSnackbar(state.justKept, snackbars, actions)
    Scaffold(
        modifier = Modifier.topBarScroll(appBar),
        // While the sheet of apps behind is open, the word on an app just kept shows in it instead.
        snackbarHost = { if (!showingBehind) BurkanSnackbarHost(snackbars) },
        topBar = {
            BurkanTopBar(
                appBar = appBar,
                contentScroll = { if (sideBySide) maxOf(scrollState.value, answerScroll.value) else scrollState.value },
                title = stringResource(R.string.app_name),
                actions = {
                    // Filled, as a bar's actions are when they stand alone at the top of an app's first screen.
                    BurkanIconButton(
                        icon = MaterialSymbols.OutlinedFilled.History,
                        label = stringResource(R.string.home_open_log),
                        onClick = actions.onOpenLog,
                    )
                    BurkanIconButton(
                        icon = MaterialSymbols.OutlinedFilled.Settings,
                        label = stringResource(R.string.home_open_settings),
                        onClick = actions.onOpenSettings,
                    )
                },
            )
        },
        // Material keeps every action at the bottom, in reach of the thumb, where it never moves whatever the state
        // above is: the main one, which follows what there is to do (see MainAction), and beside it a menu of the
        // rarer ones. One UI docks nothing: its actions are in the summary card, as Samsung's own apps have them.
        bottomBar = {
            if (oneUi || sideBySide) {
                NavigationButtonsGlass(appBar)
            } else {
                Box {
                    NavigationButtonsGlass(appBar, Modifier.align(Alignment.BottomCenter))
                    // The screen's colour, fading in behind the button: what scrolls under it is gone where the button
                    // ends, rather than coming out below it cut in half.
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .footFade(below = GroupGap)
                            .navigationBarsPadding()
                            .padding(horizontal = ContentMargin)
                            .padding(top = FadeRise, bottom = GroupGap)
                            .readableWidth(),
                    ) {
                        HomeActionButton(state, actions)
                    }
                }
            }
        },
    ) { innerPadding ->
        val showError = state.showLastRunError
        if (sideBySide) {
            SideBySideHome(
                state,
                zone,
                actions,
                innerPadding,
                appBar,
                scrollState,
                answerScroll,
                showError = showError,
                follow = follow,
                expansion = expansion,
            )
            return@Scaffold
        }
        Column(
            // Only the top is kept clear: the content scrolls on under the bar's fade, and its own bottom padding
            // brings the last of it up above the buttons.
            modifier = Modifier
                .fillMaxSize()
                .glassSource(appBar)
                .padding(top = innerPadding.listTop())
                // Material's bar over the buttons already fades the lower edge.
                .oneUiScrollFade(scrollState, bottom = oneUi)
                .verticalScroll(scrollState)
                .padding(top = innerPadding.listInset())
                .padding(horizontal = ScreenMargin)
                .padding(bottom = innerPadding.calculateBottomPadding())
                .readableWidth(),
        ) {
            val covered = innerPadding.calculateBottomPadding()
            // The status is always first, whatever it has to say: checking, a run under way, an answer, or none.
            // Nothing above it comes and goes, and where it grows or shrinks with a run what follows glides, so
            // nothing on the screen jumps. What the automatic apply is waiting for comes in under it, opening the
            // room it needs.
            if (oneUi) {
                // One UI's own arrangement: a summary card that carries the action, then labelled lists. While a
                // run is under way, and until the user has seen how it went, its steps take the surfaces' place.
                OneUiSummary(state, actions, follow, covered)
                Notices(state, actions.onOpenDeveloperOptions, actions.onKeepPairing)
                OneUiBootSetting(state.applyOnBoot, actions.onOpenSettings)
                OneUiProgress(state, follow, covered, actions.onShowBehind)
                SectionLabel(R.string.home_section_runs)
                Details(state, zone, actions, showError)
            } else {
                // Material's arrangement: the answer, then lists. The surfaces are a list like any other, read
                // down one edge, and what can be done about them closes the screen.
                val height = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
                StatusGroup(state, homeHeroSize(height))
                Notices(state, actions.onOpenDeveloperOptions, actions.onKeepPairing)
                Spacer(Modifier.height(GroupGap))
                MaterialProgress(state, follow, covered, actions.onShowBehind, expansion, quiet = state.allOnVulkan)
                MaterialDetails(state, zone, actions, showError)
            }
            Spacer(Modifier.height(GroupGap))
        }
    }
    if (state.isConfirmingApply) {
        BurkanConfirm(
            icon = MaterialSymbols.Outlined.Refresh,
            title = stringResource(R.string.home_confirm_apply_title),
            text = stringResource(R.string.home_confirm_apply_text),
            confirm = stringResource(R.string.home_apply_now),
            dismiss = stringResource(R.string.home_confirm_dismiss),
            onConfirm = actions.onConfirmApply,
            onDismiss = actions.onDismissApply,
        )
    }
    if (state.isConfirmingFullApply) {
        BurkanBottomSheet(onDismiss = actions.onDismissRestartAll) { hide ->
            RestartAllSheet(
                scope = state.restartScope,
                keptCount = state.keptCount,
                // System UI is restarted, and the screen locks, only when it is not on Vulkan already. Not
                // knowing, say it: a lock nobody was told about is the worse surprise.
                locks = (state.status as? StatusState.Loaded)?.status?.systemUi != Renderer.Vulkan,
                onScope = actions.onRestartScope,
                onConfirm = { hide(actions.onConfirmRestartAll) },
                onDismiss = { hide(actions.onDismissRestartAll) },
                onOpenKept = { hide(actions.onOpenExclusions) },
            )
        }
    }
    if (showingBehind) {
        BurkanBottomSheet(onDismiss = actions.onDismissBehind) { hide ->
            BehindSheet(
                apps = behind,
                renderer = newApps.other(),
                icon = icon,
                snackbarHost = { BurkanSnackbarHost(snackbars, it) },
                // Keeping the last of them leaves nothing to show: the sheet goes as it does for its own buttons.
                onKeep = { app -> if (behind.size == 1) hide { actions.onKeep(app) } else actions.onKeep(app) },
                onConfirm = { ticked -> hide { actions.onConfirmRestartBehind(ticked) } },
                onDismiss = { hide(actions.onDismissBehind) },
            )
        }
    }
    if (state.isConfirmingRevert) {
        BurkanConfirm(
            icon = BurkanIcons.Undo,
            title = stringResource(R.string.home_revert_title),
            text = stringResource(R.string.home_revert_confirm_text),
            confirm = stringResource(R.string.home_revert_action),
            dismiss = stringResource(R.string.home_confirm_dismiss),
            onConfirm = actions.onConfirmRevert,
            onDismiss = actions.onDismissRevert,
        )
    }
}

/**
 * Says that [kept] will stay running from now on, with Undo, for as long as Android's snackbars last (longer with a
 * screen reader). Undo puts it back among the apps a run restarts; letting the word go settles it.
 */
@Composable
private fun KeptSnackbar(kept: BehindApp?, snackbars: SnackbarHostState, actions: HomeActions) {
    val message = kept?.let { stringResource(R.string.home_behind_kept, it.label) }
    val undo = stringResource(R.string.home_behind_kept_undo)
    LaunchedEffect(kept) {
        if (kept == null || message == null) return@LaunchedEffect
        when (snackbars.showSnackbar(message, actionLabel = undo, duration = SnackbarDuration.Long)) {
            SnackbarResult.ActionPerformed -> actions.onUndoKeep()
            SnackbarResult.Dismissed -> actions.onSettleKeep(kept)
        }
    }
}

/** A group's label, with the gap above it that parts the group from the one before. */
@Composable
internal fun SectionLabel(text: Int) {
    BurkanSectionTitle(stringResource(text), modifier = Modifier.padding(top = GroupGap - 8.dp))
}

private val sampleTime = Instant.parse("2026-10-01T09:30:00Z")

private val sampleLightRun = RunLogEntry(
    startedAt = sampleTime,
    trigger = RunTrigger.Manual,
    kind = ApplyKind.Light,
    result = RunResult.Succeeded,
    duration = 6.seconds,
    steps = emptyList(),
)

private fun sample(
    status: StatusState = StatusState.Loaded(
        RendererStatus(Renderer.OpenGL, Renderer.OpenGL, Renderer.OpenGL, Renderer.OpenGL),
    ),
    lastRun: RunLogEntry? = null,
    run: ApplyRunState = ApplyRunState.Idle,
    confirming: Boolean = false,
    waitingFor: WaitReason? = null,
    runSteps: List<RunPhase> = emptyList(),
    finishedRun: RunLogEntry? = null,
    // Read, with nothing behind, wherever there is a status to compare the open apps with.
    behind: List<BehindApp>? = emptyList<BehindApp>().takeIf { status is StatusState.Loaded },
) = HomeState(
    status = status,
    behind = behind,
    lastRun = lastRun,
    run = run,
    runSteps = runSteps.ifEmpty { listOfNotNull((run as? ApplyRunState.Running)?.phase) },
    finishedRun = finishedRun,
    isConfirmingFullApply = confirming,
    waitingFor = waitingFor,
    applyOnBoot = true,
)

@Composable
private fun HomePreviewContent(state: HomeState) {
    HomeContent(state = state, zone = ZoneOffset.UTC, actions = HomeActions())
}

private val sampleBehind = listOf(
    BehindApp(PackageName.known("org.example.chat"), "Chat"),
    BehindApp(PackageName.known("com.example.maps.navigation"), "Maps"),
    BehindApp(PackageName.known("com.example.notes"), "Notes"),
)

private val vulkanEverywhere = StatusState.Loaded(
    RendererStatus(Renderer.Vulkan, Renderer.Vulkan, Renderer.Vulkan, Renderer.Vulkan),
)

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun HomeAppsBehindPreview() =
    HomePreviewContent(sample(status = vulkanEverywhere, lastRun = sampleLightRun, behind = sampleBehind))

@BurkanPreview
@Composable
private fun HomeAppsBehindOneUiDarkPreview() {
    BurkanPreviewTheme(themeMode = ThemeMode.Dark, appStyle = AppStyle.OneUi) {
        HomePreviewContent(sample(status = vulkanEverywhere, lastRun = sampleLightRun, behind = sampleBehind))
    }
}

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun HomeBehindSheetPreview() =
    BurkanSheetPreview { BehindSheet(sampleBehind, Renderer.OpenGL, onConfirm = {}, onDismiss = {}) }

@BurkanPreview
@Composable
private fun HomeBehindSheetOneUiDarkPreview() {
    BurkanPreviewTheme(themeMode = ThemeMode.Dark, appStyle = AppStyle.OneUi) {
        BurkanSheetPreview { BehindSheet(sampleBehind, Renderer.OpenGL, onConfirm = {}, onDismiss = {}) }
    }
}

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun HomeBehindSheetKeptPreview() = BehindSheetKept()

@BurkanPreview
@Composable
private fun HomeBehindSheetKeptOneUiDarkPreview() {
    BurkanPreviewTheme(themeMode = ThemeMode.Dark, appStyle = AppStyle.OneUi) { BehindSheetKept() }
}

/** The sheet of apps behind just after one was kept from it, with the offer to undo that. */
@Composable
private fun BehindSheetKept() {
    val kept = previewSnackbar(
        stringResource(R.string.home_behind_kept, "Notes"),
        stringResource(R.string.home_behind_kept_undo),
    )
    BurkanSheetPreview {
        BehindSheet(
            // The app just kept has left the list.
            sampleBehind.filterNot { it.label == "Notes" },
            Renderer.OpenGL,
            onConfirm = {},
            onDismiss = {},
            snackbarHost = { BurkanSnackbarHost(kept, it) },
        )
    }
}

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun HomeConfirmRevertPreview() =
    HomePreviewContent(sample(status = vulkanEverywhere, lastRun = sampleLightRun).copy(isConfirmingRevert = true))

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun HomeRestartAllSheetPreview() =
    BurkanSheetPreview {
        RestartAllSheet(
            scope = RestartScope.All,
            keptCount = 0,
            locks = true,
            onScope = {},
            onConfirm = {},
            onDismiss = {},
        )
    }

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun HomeRestartAllSheetLimitedPreview() =
    BurkanSheetPreview {
        RestartAllSheet(
            scope = RestartScope.Recent30,
            keptCount = 3,
            locks = false,
            onScope = {},
            onConfirm = {},
            onDismiss = {},
        )
    }

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun HomeNotAppliedPreview() = HomePreviewContent(sample())

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun HomeActivePreview() = HomePreviewContent(
    sample(
        status = StatusState.Loaded(
            RendererStatus(Renderer.Vulkan, Renderer.Vulkan, Renderer.Vulkan, Renderer.Vulkan),
        ),
        lastRun = sampleLightRun,
    ),
)

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun HomePartlyAppliedPreview() = HomePreviewContent(
    sample(
        status = StatusState.Loaded(
            RendererStatus(Renderer.Vulkan, Renderer.Vulkan, Renderer.OpenGL, Renderer.Unknown),
        ),
        lastRun = sampleLightRun.copy(trigger = RunTrigger.Boot, result = RunResult.Failed),
    ),
)

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun HomeLoadingPreview() = HomePreviewContent(sample(status = StatusState.Loading))

/** The surfaces have their room while they are read, so what is under them stays where it is. */
@BurkanPreview
@Composable
private fun HomeLoadingOneUiPreview() {
    BurkanPreviewTheme(appStyle = AppStyle.OneUi) {
        HomePreviewContent(sample(status = StatusState.Loading, lastRun = sampleLightRun))
    }
}

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun HomeCannotConnectPreview() = HomePreviewContent(
    sample(
        status = StatusState.Failed(ConnectionError.WirelessDebuggingRefused),
        lastRun = sampleLightRun.copy(result = RunResult.Failed, error = AppErrorType.NoWifi),
        // Left by the last run after a restart: with nothing read, it must not bring up its notice.
    ).copy(systemUiAtNextLock = true),
)

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun HomeRunningPreview() = HomePreviewContent(
    sample(
        run = ApplyRunState.Running(ApplyKind.Light, RunTrigger.Manual, sampleSteps.last(), sampleLightPlan),
        runSteps = sampleSteps,
        lastRun = sampleLightRun,
    ),
)

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun HomeNoWifiPreview() = HomePreviewContent(sample(status = StatusState.Failed(ConnectionError.NoWifi)))

@BurkanPreview
@Composable
private fun HomeNoWifiOneUiPreview() {
    BurkanPreviewTheme(appStyle = AppStyle.OneUi) {
        HomePreviewContent(sample(status = StatusState.Failed(ConnectionError.NoWifi)))
    }
}

private val sampleSteps = listOf(
    RunPhase.Connecting,
    RunPhase.Reading,
    RunPhase.Step(StepKind.SetRenderer),
    RunPhase.Step(StepKind.RestartLauncher),
)

private val sampleLightPlan = listOf(
    StepKind.SetRenderer,
    StepKind.RestartLauncher,
    StepKind.RestartKeyboard,
    StepKind.RestartSystemUi,
)

private val sampleFullPlan = listOf(
    StepKind.SetRenderer,
    StepKind.StopApps(612),
    StepKind.RestartLauncher,
    StepKind.RelaunchApps(110),
)

/** Restart all apps, a fifth of the way through closing them: the bar and the count in place of the spinner. */
private val sampleClosingSteps = listOf(
    RunPhase.Connecting,
    RunPhase.Reading,
    RunPhase.Step(StepKind.SetRenderer),
    RunPhase.Step(StepKind.StopApps(612), AppProgress(125, 612)),
)

@Composable
private fun ClosingAppsPreview() = HomePreviewContent(
    sample(
        run = ApplyRunState.Running(ApplyKind.Full, RunTrigger.Manual, sampleClosingSteps.last(), sampleFullPlan),
        runSteps = sampleClosingSteps,
    ),
)

@BurkanPreview
@Composable
private fun HomeClosingAppsPreview() {
    BurkanPreviewTheme { ClosingAppsPreview() }
}

@BurkanPreview
@Composable
private fun HomeClosingAppsDarkPreview() {
    BurkanPreviewTheme(themeMode = ThemeMode.Dark) { ClosingAppsPreview() }
}

@BurkanPreview
@Composable
private fun HomeClosingAppsLargeTextPreview() {
    BurkanPreviewTheme(fontScale = LARGE_FONT_SCALE) { ClosingAppsPreview() }
}

@BurkanPreview
@Composable
private fun HomeClosingAppsOneUiPreview() {
    BurkanPreviewTheme(appStyle = AppStyle.OneUi) { ClosingAppsPreview() }
}

@BurkanPreview
@Composable
private fun HomeClosingAppsOneUiDarkPreview() {
    BurkanPreviewTheme(themeMode = ThemeMode.Dark, appStyle = AppStyle.OneUi) { ClosingAppsPreview() }
}

@BurkanPreview
@Composable
private fun HomeActiveOneUiDarkPreview() {
    BurkanPreviewTheme(themeMode = ThemeMode.Dark, appStyle = AppStyle.OneUi) {
        HomePreviewContent(
            sample(
                status = StatusState.Loaded(
                    RendererStatus(Renderer.Vulkan, Renderer.Vulkan, Renderer.Vulkan, Renderer.Vulkan),
                ),
                lastRun = sampleLightRun.copy(kind = ApplyKind.Full, duration = 73.seconds),
            ),
        )
    }
}

@BurkanPreview
@Composable
private fun HomeRunningDarkPreview() {
    BurkanPreviewTheme(themeMode = ThemeMode.Dark) {
        HomePreviewContent(
            sample(
                run = ApplyRunState.Running(ApplyKind.Light, RunTrigger.Manual, sampleSteps.last(), sampleLightPlan),
                runSteps = sampleSteps,
            ),
        )
    }
}

@BurkanPreview
@Composable
private fun HomeRunningOneUiDarkPreview() {
    BurkanPreviewTheme(themeMode = ThemeMode.Dark, appStyle = AppStyle.OneUi) {
        HomePreviewContent(
            sample(
                run = ApplyRunState.Running(ApplyKind.Light, RunTrigger.Manual, sampleSteps.last()),
                runSteps = sampleSteps,
            ),
        )
    }
}

@BurkanPreview
@Composable
private fun HomeRunFinishedOneUiDarkPreview() {
    BurkanPreviewTheme(themeMode = ThemeMode.Dark, appStyle = AppStyle.OneUi) {
        HomePreviewContent(
            sample(
                status = StatusState.Loaded(
                    RendererStatus(Renderer.Vulkan, Renderer.Vulkan, Renderer.Vulkan, Renderer.Vulkan),
                ),
                lastRun = sampleLightRun,
                runSteps = sampleSteps + RunPhase.Step(StepKind.RestartKeyboard) + RunPhase.Checking,
                finishedRun = sampleLightRun,
            ),
        )
    }
}

@BurkanPreview
@Composable
private fun HomeCancelledPreview() {
    val stopped = sampleLightRun.copy(result = RunResult.Cancelled)
    BurkanPreviewTheme {
        HomePreviewContent(sample(lastRun = stopped, runSteps = sampleSteps, finishedRun = stopped))
    }
}

@BurkanPreview
@Composable
private fun HomeCancelledOneUiPreview() {
    val stopped = sampleLightRun.copy(result = RunResult.Cancelled)
    BurkanPreviewTheme(appStyle = AppStyle.OneUi) {
        HomePreviewContent(sample(lastRun = stopped, runSteps = sampleSteps, finishedRun = stopped))
    }
}

/** A failed run opens its steps with the failed step marked and the ring gone. */
@BurkanPreview
@Composable
private fun HomeRunFailedPreview() {
    BurkanPreviewTheme { HomePreviewContent(failedRunSample()) }
}

@BurkanPreview
@Composable
private fun HomeRunFailedOneUiPreview() {
    BurkanPreviewTheme(appStyle = AppStyle.OneUi) { HomePreviewContent(failedRunSample()) }
}

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun HomeWentBackPreview() = HomePreviewContent(wentBackSample())

@BurkanPreview
@Composable
private fun HomeWentBackOneUiPreview() {
    BurkanPreviewTheme(appStyle = AppStyle.OneUi) { HomePreviewContent(wentBackSample()) }
}

/** The launcher crashed on Vulkan, and the run went back to OpenGL. */
private fun wentBackSample(): HomeState {
    val wentBack = sampleLightRun.copy(
        trigger = RunTrigger.Boot,
        result = RunResult.Failed,
        steps = listOf(
            LoggedStep(StepKind.SetRenderer),
            LoggedStep(StepKind.RestartLauncher, AppErrorType.CrashesOnVulkan),
            LoggedStep(StepKind.GoBack),
        ),
    )
    return sample(
        lastRun = wentBack,
        runSteps = sampleSteps + RunPhase.Step(StepKind.GoBack),
        finishedRun = wentBack,
    ).copy(applyOnBoot = false)
}

private fun failedRunSample(): HomeState {
    val failed = sampleLightRun.copy(
        result = RunResult.Failed,
        steps = listOf(
            LoggedStep(StepKind.SetRenderer),
            LoggedStep(StepKind.RestartLauncher, AppErrorType.CommandTimedOut),
        ),
    )
    return sample(
        status = StatusState.Loaded(
            RendererStatus(Renderer.Vulkan, Renderer.OpenGL, Renderer.OpenGL, Renderer.OpenGL),
        ),
        lastRun = failed,
        runSteps = sampleSteps,
        finishedRun = failed,
    )
}

private fun postponedSample(): HomeState {
    val postponed = sampleLightRun.copy(trigger = RunTrigger.AtLock, result = RunResult.Postponed)
    return sample(
        status = StatusState.Loaded(
            RendererStatus(Renderer.Vulkan, Renderer.OpenGL, Renderer.Vulkan, Renderer.Vulkan),
        ),
        lastRun = postponed,
        runSteps = listOf(RunPhase.Reading, RunPhase.Checking),
        finishedRun = postponed,
    ).copy(systemUiAtNextLock = true)
}

@BurkanPreview
@Composable
private fun HomeRunPostponedPreview() {
    BurkanPreviewTheme { HomePreviewContent(postponedSample()) }
}

@BurkanPreview
@Composable
private fun HomeRunPostponedOneUiPreview() {
    BurkanPreviewTheme(appStyle = AppStyle.OneUi, themeMode = ThemeMode.Dark) { HomePreviewContent(postponedSample()) }
}

/** A run that has ended: its steps stay, folded, and the docked button is Done. */
@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun HomeRunFinishedPreview() = HomePreviewContent(
    sample(
        status = StatusState.Loaded(
            RendererStatus(Renderer.Vulkan, Renderer.Vulkan, Renderer.Vulkan, Renderer.Vulkan),
        ),
        lastRun = sampleLightRun,
        runSteps = sampleSteps + RunPhase.Step(StepKind.RestartKeyboard) + RunPhase.Checking,
        finishedRun = sampleLightRun,
    ),
)

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun HomeWaitingForWifiPreview() = HomePreviewContent(
    sample(status = StatusState.Failed(ConnectionError.NoWifi), waitingFor = WaitReason.Wifi),
)

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun HomeWaitingForTrustedNetworkPreview() = HomePreviewContent(
    sample(
        status = StatusState.Failed(ConnectionError.WirelessDebuggingRefused),
        lastRun = sampleLightRun.copy(
            trigger = RunTrigger.Boot,
            result = RunResult.Failed,
            error = AppErrorType.WirelessDebuggingRefused,
        ),
        waitingFor = WaitReason.TrustedNetwork,
    ),
)

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun HomeWaitingForAnotherNetworkPreview() = HomePreviewContent(
    sample(
        status = StatusState.Failed(ConnectionError.WirelessDebuggingNotStarted),
        lastRun = sampleLightRun.copy(
            trigger = RunTrigger.Boot,
            result = RunResult.Failed,
            error = AppErrorType.WirelessDebuggingNotStarted,
        ),
        waitingFor = WaitReason.AnotherNetwork,
    ),
)

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun HomeSystemUiAtNextLockPreview() = HomePreviewContent(
    sample(
        status = StatusState.Loaded(
            RendererStatus(Renderer.Vulkan, Renderer.OpenGL, Renderer.Vulkan, Renderer.Vulkan),
        ),
        lastRun = sampleLightRun.copy(trigger = RunTrigger.Boot),
    ).copy(systemUiAtNextLock = true),
)

@BurkanPreview
@Composable
private fun HomeWaitingForLockOneUiPreview() {
    BurkanPreviewTheme(appStyle = AppStyle.OneUi) {
        HomePreviewContent(
            sample(
                status = StatusState.Loaded(
                    RendererStatus(Renderer.Vulkan, Renderer.OpenGL, Renderer.Vulkan, Renderer.Vulkan),
                ),
                lastRun = sampleLightRun.copy(trigger = RunTrigger.Boot),
            ).copy(systemUiAtNextLock = true),
        )
    }
}

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun HomePairingCanLapsePreview() = HomePreviewContent(
    sample(status = vulkanEverywhere, lastRun = sampleLightRun.copy(trigger = RunTrigger.Boot))
        .copy(pairingCanLapse = true),
)

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun HomeConfirmApplyPreview() = HomePreviewContent(sample().copy(isConfirmingApply = true))

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun HomeRestartingSystemUiPreview() = HomePreviewContent(
    sample(
        run = ApplyRunState.Running(
            ApplyKind.Light,
            RunTrigger.Manual,
            RunPhase.Step(StepKind.RestartSystemUi),
            sampleLightPlan,
        ),
        runSteps = sampleSteps + RunPhase.Step(StepKind.RestartKeyboard) + RunPhase.Step(StepKind.RestartSystemUi),
        lastRun = sampleLightRun,
    ),
)

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun HomeConfirmRestartAllPreview() = HomePreviewContent(sample(confirming = true))

@BurkanPreview
@Composable
private fun HomeActiveDarkPreview() {
    BurkanPreviewTheme(themeMode = ThemeMode.Dark) {
        HomePreviewContent(
            sample(
                status = StatusState.Loaded(
                    RendererStatus(
                        Renderer.Vulkan,
                        Renderer.Vulkan,
                        Renderer.Vulkan,
                        Renderer.Vulkan,
                    ),
                ),
                lastRun = sampleLightRun.copy(kind = ApplyKind.Full, duration = 73.seconds),
            ),
        )
    }
}

/** In a colour of the user's own and another palette style, to show the screen takes its colours from the scheme. */
@BurkanPreview
@Composable
private fun HomeActiveTealPreview() {
    BurkanPreviewTheme(seedColor = SeedColors.Teal, paletteStyle = PaletteStyles.Vibrant) {
        HomePreviewContent(
            sample(
                status = StatusState.Loaded(
                    RendererStatus(Renderer.Vulkan, Renderer.Vulkan, Renderer.Vulkan, Renderer.Vulkan),
                ),
                lastRun = sampleLightRun,
            ),
        )
    }
}

@BurkanPreview
@Composable
private fun HomeNotAppliedTealDarkPreview() {
    BurkanPreviewTheme(themeMode = ThemeMode.Dark, seedColor = SeedColors.Teal, paletteStyle = PaletteStyles.Vibrant) {
        HomePreviewContent(
            sample(
                status = StatusState.Loaded(
                    RendererStatus(Renderer.OpenGL, Renderer.OpenGL, Renderer.OpenGL, Renderer.OpenGL),
                ),
            ),
        )
    }
}

@BurkanPreview
@Composable
private fun HomeRunningLargeTextPreview() {
    BurkanPreviewTheme(fontScale = LARGE_FONT_SCALE) {
        HomePreviewContent(
            sample(
                run = ApplyRunState.Running(
                    ApplyKind.Light,
                    RunTrigger.Boot,
                    RunPhase.Step(StepKind.RestartSystemUi),
                    sampleLightPlan,
                ),
                runSteps = sampleSteps + RunPhase.Step(StepKind.RestartKeyboard) +
                    RunPhase.Step(StepKind.RestartSystemUi),
                lastRun = sampleLightRun,
                waitingFor = WaitReason.Wifi,
            ),
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 780)
@Composable
private fun HomeCompactPreview() {
    BurkanPreviewTheme {
        HomePreviewContent(sample(status = vulkanEverywhere, lastRun = sampleLightRun))
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 780)
@Composable
private fun HomeCompactLargeTextPreview() {
    BurkanPreviewTheme(fontScale = 1.3f) {
        HomePreviewContent(sample(status = vulkanEverywhere, lastRun = sampleLightRun))
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 780)
@Composable
private fun HomeCompactOneUiPreview() {
    BurkanPreviewTheme(appStyle = AppStyle.OneUi) {
        HomePreviewContent(sample(status = vulkanEverywhere, lastRun = sampleLightRun))
    }
}

@BurkanPreview
@Composable
private fun HomeMixedOneUiPreview() {
    BurkanPreviewTheme(appStyle = AppStyle.OneUi) {
        val mixed = RendererStatus(Renderer.Vulkan, Renderer.Vulkan, Renderer.OpenGL, Renderer.NotDrawn)
        HomePreviewContent(sample(status = StatusState.Loaded(mixed), behind = sampleBehind))
    }
}

@BurkanPreview
@Composable
private fun HomeActiveOneUiPreview() {
    BurkanPreviewTheme(appStyle = AppStyle.OneUi) {
        HomePreviewContent(
            sample(
                status = StatusState.Loaded(
                    RendererStatus(
                        Renderer.Vulkan,
                        Renderer.Vulkan,
                        Renderer.Vulkan,
                        Renderer.Vulkan,
                    ),
                ),
                lastRun = sampleLightRun,
            ),
        )
    }
}

@BurkanPreview
@Composable
private fun HomePartlyAppliedOneUiDarkPreview() {
    BurkanPreviewTheme(themeMode = ThemeMode.Dark, appStyle = AppStyle.OneUi) {
        HomePreviewContent(
            sample(
                status = StatusState.Loaded(
                    RendererStatus(
                        Renderer.Vulkan,
                        Renderer.OpenGL,
                        Renderer.Vulkan,
                        Renderer.Vulkan,
                    ),
                ),
                lastRun = sampleLightRun.copy(trigger = RunTrigger.Boot),
            ).copy(systemUiAtNextLock = true),
        )
    }
}

@BurkanPreview
@Composable
private fun HomeRestartAllSheetOneUiPreview() {
    BurkanPreviewTheme(appStyle = AppStyle.OneUi) {
        BurkanSheetPreview {
            RestartAllSheet(
                scope = RestartScope.All,
                keptCount = 3,
                locks = true,
                onScope = {},
                onConfirm = {},
                onDismiss = {},
            )
        }
    }
}

@BurkanPreview
@Composable
private fun HomeRunningOneUiLargeTextPreview() {
    BurkanPreviewTheme(appStyle = AppStyle.OneUi, fontScale = LARGE_FONT_SCALE) {
        HomePreviewContent(
            sample(
                run = ApplyRunState.Running(
                    ApplyKind.Light,
                    RunTrigger.Manual,
                    RunPhase.Step(StepKind.RestartSystemUi),
                ),
                lastRun = sampleLightRun,
            ),
        )
    }
}

@BurkanPreview
@Composable
private fun HomeNotAppliedOneUiLargeTextPreview() {
    BurkanPreviewTheme(appStyle = AppStyle.OneUi, fontScale = LARGE_FONT_SCALE) {
        HomePreviewContent(sample())
    }
}

@BurkanPreview
@Composable
private fun HomeRunningOneUiPreview() {
    BurkanPreviewTheme(appStyle = AppStyle.OneUi) {
        HomePreviewContent(
            sample(
                run = ApplyRunState.Running(ApplyKind.Full, RunTrigger.Manual, RunPhase.Step(StepKind.StopApps(612))),
                lastRun = sampleLightRun,
            ),
        )
    }
}

@BurkanPreview
@Composable
private fun HomeCannotConnectOneUiDarkPreview() {
    BurkanPreviewTheme(themeMode = ThemeMode.Dark, appStyle = AppStyle.OneUi) {
        HomePreviewContent(
            sample(
                status = StatusState.Failed(ConnectionError.WirelessDebuggingRefused),
                lastRun = sampleLightRun.copy(result = RunResult.Failed, error = AppErrorType.NoWifi),
            ),
        )
    }
}

/** Tall enough to include the renderer rows and Open apps at twice the usual text size. */
@Preview(showBackground = true, widthDp = 320, heightDp = 1280)
@Composable
private fun HomeNarrowPreview() {
    BurkanPreviewTheme(fontScale = 2f) { HomePreviewContent(sample(status = vulkanEverywhere)) }
}

@Preview(showBackground = true, widthDp = 320, heightDp = 850)
@Composable
private fun HomeNarrowOneUiPreview() {
    BurkanPreviewTheme(appStyle = AppStyle.OneUi, fontScale = 2f) {
        HomePreviewContent(sample(status = vulkanEverywhere, behind = List(125) { sampleBehind.first() }))
    }
}

@Preview(showBackground = true, widthDp = 320, heightDp = 850)
@Composable
private fun HomeKeyboardRecoveryPreview() {
    val failed = sampleLightRun.copy(result = RunResult.Failed, error = AppErrorType.KeyboardNotRestored)
    BurkanPreviewTheme(fontScale = 2f) {
        HomePreviewContent(
            sample(
                status = vulkanEverywhere,
                lastRun = failed,
                runSteps = sampleSteps,
                finishedRun = failed,
            ),
        )
    }
}

/** A phone held sideways: the content keeps to a width that reads, and the bars still span the screen. */
@Preview(showBackground = true, widthDp = 900, heightDp = 420)
@Composable
private fun HomeActiveSidewaysPreview() {
    BurkanPreviewTheme {
        HomePreviewContent(
            sample(
                status = StatusState.Loaded(
                    RendererStatus(Renderer.Vulkan, Renderer.Vulkan, Renderer.Vulkan, Renderer.Vulkan),
                ),
                lastRun = sampleLightRun,
            ),
        )
    }
}
