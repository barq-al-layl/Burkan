package io.github.barqallayl.burkan.feature.status.ui

import android.content.Intent
import android.os.SystemClock
import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.LocalActivity
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.outlined.Apps
import com.composables.icons.materialsymbols.outlined.Block
import com.composables.icons.materialsymbols.outlined.Check
import com.composables.icons.materialsymbols.outlined.Check_circle
import com.composables.icons.materialsymbols.outlined.Done_all
import com.composables.icons.materialsymbols.outlined.Error
import com.composables.icons.materialsymbols.outlined.Expand_more
import com.composables.icons.materialsymbols.outlined.Help
import com.composables.icons.materialsymbols.outlined.History
import com.composables.icons.materialsymbols.outlined.Home
import com.composables.icons.materialsymbols.outlined.Hourglass
import com.composables.icons.materialsymbols.outlined.Keyboard
import com.composables.icons.materialsymbols.outlined.Keyboard_arrow_down
import com.composables.icons.materialsymbols.outlined.Layers
import com.composables.icons.materialsymbols.outlined.Link
import com.composables.icons.materialsymbols.outlined.Lock
import com.composables.icons.materialsymbols.outlined.Manage_search
import com.composables.icons.materialsymbols.outlined.More_vert
import com.composables.icons.materialsymbols.outlined.Plug_connect
import com.composables.icons.materialsymbols.outlined.Power_settings_new
import com.composables.icons.materialsymbols.outlined.Priority_high
import com.composables.icons.materialsymbols.outlined.Question_mark
import com.composables.icons.materialsymbols.outlined.Refresh
import com.composables.icons.materialsymbols.outlined.Remove
import com.composables.icons.materialsymbols.outlined.Schedule
import com.composables.icons.materialsymbols.outlined.Settings
import com.composables.icons.materialsymbols.outlined.Verified_user
import com.composables.icons.materialsymbols.outlined.Warning
import com.composables.icons.materialsymbols.outlined.Web_asset
import com.composables.icons.materialsymbols.outlinedfilled.History
import com.composables.icons.materialsymbols.outlinedfilled.Settings
import dev.zacsweers.metrox.viewmodel.metroViewModel
import io.github.barqallayl.burkan.R
import io.github.barqallayl.burkan.core.model.AppError
import io.github.barqallayl.burkan.core.model.AppErrorType
import io.github.barqallayl.burkan.core.model.Renderer
import io.github.barqallayl.burkan.core.model.RendererStatus
import io.github.barqallayl.burkan.core.model.messageRes
import io.github.barqallayl.burkan.core.model.type
import io.github.barqallayl.burkan.core.navigation.ExclusionsRoute
import io.github.barqallayl.burkan.core.navigation.HomeRoute
import io.github.barqallayl.burkan.core.navigation.LocalNavigator
import io.github.barqallayl.burkan.core.navigation.LocalReviewApps
import io.github.barqallayl.burkan.core.navigation.LogRoute
import io.github.barqallayl.burkan.core.navigation.SettingsRoute
import io.github.barqallayl.burkan.core.shell.PackageName
import io.github.barqallayl.burkan.core.ui.AppIcon
import io.github.barqallayl.burkan.core.ui.IconLoader
import io.github.barqallayl.burkan.core.ui.openSettings
import io.github.barqallayl.burkan.core.ui.wirelessDebuggingIntent
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.BurkanIcons
import io.github.barqallayl.burkan.designsystem.LocalAppStyle
import io.github.barqallayl.burkan.designsystem.PaletteStyles
import io.github.barqallayl.burkan.designsystem.SeedColors
import io.github.barqallayl.burkan.designsystem.ThemeMode
import io.github.barqallayl.burkan.designsystem.burkanMotion
import io.github.barqallayl.burkan.designsystem.burkanStatusColors
import io.github.barqallayl.burkan.designsystem.component.ActionHeight
import io.github.barqallayl.burkan.designsystem.component.ActionPair
import io.github.barqallayl.burkan.designsystem.component.BarSize
import io.github.barqallayl.burkan.designsystem.component.BurkanAppBar
import io.github.barqallayl.burkan.designsystem.component.BurkanBottomSheet
import io.github.barqallayl.burkan.designsystem.component.BurkanConfirm
import io.github.barqallayl.burkan.designsystem.component.BurkanIconBadge
import io.github.barqallayl.burkan.designsystem.component.BurkanIconButton
import io.github.barqallayl.burkan.designsystem.component.BurkanLoadingIndicator
import io.github.barqallayl.burkan.designsystem.component.BurkanSectionTitle
import io.github.barqallayl.burkan.designsystem.component.BurkanSegment
import io.github.barqallayl.burkan.designsystem.component.BurkanSegmentChoice
import io.github.barqallayl.burkan.designsystem.component.BurkanSegmentItem
import io.github.barqallayl.burkan.designsystem.component.BurkanSheetActions
import io.github.barqallayl.burkan.designsystem.component.BurkanSheetHeader
import io.github.barqallayl.burkan.designsystem.component.BurkanSheetPreview
import io.github.barqallayl.burkan.designsystem.component.BurkanSnackbarHost
import io.github.barqallayl.burkan.designsystem.component.BurkanTonalButton
import io.github.barqallayl.burkan.designsystem.component.BurkanTooltip
import io.github.barqallayl.burkan.designsystem.component.BurkanTopBar
import io.github.barqallayl.burkan.designsystem.component.ContentMargin
import io.github.barqallayl.burkan.designsystem.component.FadeRise
import io.github.barqallayl.burkan.designsystem.component.GroupGap
import io.github.barqallayl.burkan.designsystem.component.NavigationButtonsGlass
import io.github.barqallayl.burkan.designsystem.component.ScreenMargin
import io.github.barqallayl.burkan.designsystem.component.SegmentGap
import io.github.barqallayl.burkan.designsystem.component.SegmentedColumn
import io.github.barqallayl.burkan.designsystem.component.Tone
import io.github.barqallayl.burkan.designsystem.component.accentTextColor
import io.github.barqallayl.burkan.designsystem.component.animationsRemoved
import io.github.barqallayl.burkan.designsystem.component.burkanButtonColors
import io.github.barqallayl.burkan.designsystem.component.burkanButtonShapes
import io.github.barqallayl.burkan.designsystem.component.burkanTonalButtonColors
import io.github.barqallayl.burkan.designsystem.component.footFade
import io.github.barqallayl.burkan.designsystem.component.glassSource
import io.github.barqallayl.burkan.designsystem.component.listInset
import io.github.barqallayl.burkan.designsystem.component.listTop
import io.github.barqallayl.burkan.designsystem.component.oneUiScrollFade
import io.github.barqallayl.burkan.designsystem.component.previewSnackbar
import io.github.barqallayl.burkan.designsystem.component.readableWidth
import io.github.barqallayl.burkan.designsystem.component.rememberBurkanAppBar
import io.github.barqallayl.burkan.designsystem.component.segmentContainerColor
import io.github.barqallayl.burkan.designsystem.component.topBarScroll
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreview
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreviewTheme
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreviewWrapper
import io.github.barqallayl.burkan.designsystem.preview.LargeFontScale
import io.github.barqallayl.burkan.feature.apply.data.ApplyRunState
import io.github.barqallayl.burkan.feature.apply.data.RunPhase
import io.github.barqallayl.burkan.feature.apply.model.AppProgress
import io.github.barqallayl.burkan.feature.apply.model.ApplyKind
import io.github.barqallayl.burkan.feature.apply.model.RestartScope
import io.github.barqallayl.burkan.feature.apply.model.RestoredSetting
import io.github.barqallayl.burkan.feature.apply.model.RunTrigger
import io.github.barqallayl.burkan.feature.apply.model.StepKind
import io.github.barqallayl.burkan.feature.apply.model.WaitReason
import io.github.barqallayl.burkan.feature.apply.ui.label
import io.github.barqallayl.burkan.feature.apply.ui.stepLabel
import io.github.barqallayl.burkan.feature.apply.ui.text
import io.github.barqallayl.burkan.feature.connection.model.ConnectionError
import io.github.barqallayl.burkan.feature.connection.rememberLocalNetworkRequest
import io.github.barqallayl.burkan.feature.log.model.LoggedStep
import io.github.barqallayl.burkan.feature.log.model.RunLogEntry
import io.github.barqallayl.burkan.feature.log.model.RunResult
import io.github.barqallayl.burkan.feature.log.ui.RunResultBadge
import io.github.barqallayl.burkan.feature.log.ui.RunSummary
import io.github.barqallayl.burkan.feature.log.ui.failureMessage
import io.github.barqallayl.burkan.feature.log.ui.runningLabel
import io.github.barqallayl.burkan.feature.status.model.BehindApp
import io.github.barqallayl.burkan.feature.status.model.Headline
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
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
                if (failed?.error?.type() == AppErrorType.LocalNetworkDenied) requestLocalNetwork() else viewModel.refresh()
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
                contentScroll = { scrollState.value },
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
                    // The screen's colour under the button, fading in: what scrolls under it dims away rather than
                    // being cut off at a line.
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .footFade()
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

/** The renderer an app that is behind is still on: the one new apps do not get. */
private fun Renderer.other(): Renderer = if (this == Renderer.Vulkan) Renderer.OpenGL else Renderer.Vulkan

@get:StringRes
private val Renderer.nameRes: Int
    get() = when (this) {
        Renderer.Vulkan -> R.string.renderer_vulkan
        Renderer.OpenGL -> R.string.renderer_opengl
        Renderer.NotDrawn -> R.string.renderer_not_drawn
        Renderer.Unknown -> R.string.renderer_unknown
    }

/**
 * The open apps that are behind, by name, each ticked to be restarted, and the offer to restart the ticked ones:
 * only these, where "Restart all apps" would close everything. [renderer] is the one they are still on. Nothing is
 * restarted until the button is tapped, so a tap on a row never loses what an app holds unsaved. Keeping an app out
 * of every restart is in each row's menu, in words. The list scrolls under the buttons, which stay in reach.
 */
@Composable
private fun ColumnScope.BehindSheet(
    apps: List<BehindApp>,
    renderer: Renderer,
    onConfirm: (Set<PackageName>) -> Unit,
    onDismiss: () -> Unit,
    icon: IconLoader = IconLoader.None,
    snackbarHost: @Composable (Modifier) -> Unit = {},
    onKeep: (PackageName) -> Unit = {},
) {
    // Every app is ticked to begin with; an app that leaves the list leaves the ticks with it.
    var unticked by rememberSaveable { mutableStateOf(emptySet<String>()) }
    val ticked = apps.map { it.packageName }.filterNot { it.value in unticked }.toSet()
    Column(
        modifier = Modifier
            .weight(1f, fill = false)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ScreenMargin),
        verticalArrangement = Arrangement.spacedBy(GroupGap),
    ) {
        BurkanSheetHeader(
            stringResource(R.string.home_behind_title, stringResource(renderer.nameRes)),
            modifier = Modifier.padding(horizontal = 8.dp),
            icon = MaterialSymbols.Outlined.Apps,
        )
        Text(
            stringResource(R.string.home_behind_text),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        SegmentedColumn {
            apps.forEachIndexed { index, app ->
                val isTicked = app.packageName in ticked
                BurkanSegmentItem(
                    index = index,
                    count = apps.size,
                    headline = app.label,
                    supporting = app.packageName.value,
                    supportingOneLine = true,
                    // The app is read by its name; its package name only tells rows apart on screen.
                    supportingSpoken = false,
                    checked = isTicked,
                    onCheckedChange = { tick ->
                        unticked = if (tick) unticked - app.packageName.value else unticked + app.packageName.value
                    },
                    leading = { AppIcon(app.packageName, icon) },
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = isTicked, onCheckedChange = null)
                            AppMenu(app, onKeep)
                        }
                    },
                )
            }
        }
    }
    // The word on an app just kept, between the list and the buttons, so it covers neither.
    snackbarHost(Modifier.animateContentSize(burkanMotion.settle()))
    BurkanSheetActions(
        modifier = Modifier
            .padding(horizontal = ScreenMargin)
            .padding(top = 12.dp, bottom = 8.dp),
        dismiss = stringResource(R.string.home_confirm_dismiss),
        onDismiss = onDismiss,
        confirm = pluralStringResource(R.plurals.home_restart_behind, ticked.size, ticked.size),
        onConfirm = { onConfirm(ticked) },
        confirmIcon = MaterialSymbols.Outlined.Refresh,
        confirmEnabled = ticked.isNotEmpty(),
    )
}

/** An app's own menu in the list of apps left behind: what can be done with it besides restarting it now. */
@Composable
private fun AppMenu(app: BehindApp, onKeep: (PackageName) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        BurkanIconButton(
            MaterialSymbols.Outlined.More_vert,
            stringResource(R.string.home_behind_more, app.label),
            { open = true },
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.home_behind_keep)) },
                onClick = {
                    open = false
                    onKeep(app.packageName)
                },
                leadingIcon = { Icon(MaterialSymbols.Outlined.Verified_user, contentDescription = null) },
            )
        }
    }
}

/**
 * Asks before the full apply, and how far it should go: every app, as it opens, or only the most recent few. What
 * the choice costs is said under it, and the usage access a shorter list needs only while one is chosen. The choices
 * scroll under the buttons, which stay in reach at any text size.
 */
@Composable
private fun ColumnScope.RestartAllSheet(
    scope: RestartScope,
    keptCount: Int,
    locks: Boolean,
    onScope: (RestartScope) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    onOpenKept: () -> Unit = {},
) {
    Column(
        modifier = Modifier
            .weight(1f, fill = false)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ScreenMargin),
        verticalArrangement = Arrangement.spacedBy(GroupGap),
    ) {
        BurkanSheetHeader(
            stringResource(R.string.home_confirm_title),
            modifier = Modifier.padding(horizontal = 8.dp),
            icon = MaterialSymbols.Outlined.Refresh,
        )
        Text(
            if (locks) {
                stringResource(R.string.home_confirm_text) + " " + stringResource(R.string.home_confirm_lock_text)
            } else {
                stringResource(R.string.home_confirm_text)
            },
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        // What the run leaves alone, said before it starts, and the way to the list of them.
        if (keptCount > 0) {
            SegmentedColumn {
                BurkanSegmentItem(
                    index = 0,
                    count = 1,
                    headline = pluralStringResource(R.plurals.home_confirm_kept, keptCount, keptCount),
                    onClick = onOpenKept,
                    leading = { BurkanIconBadge(MaterialSymbols.Outlined.Verified_user) },
                    trailing = { if (LocalAppStyle.current != AppStyle.OneUi) Icon(BurkanIcons.Next, null) },
                )
            }
        }
        Column {
            SegmentedColumn(modifier = Modifier.selectableGroup()) {
                RestartScope.entries.forEachIndexed { index, option ->
                    BurkanSegmentChoice(
                        index = index,
                        count = RestartScope.entries.size,
                        text = option.label(),
                        supporting = if (option == scope && option.limit != null) {
                            stringResource(R.string.home_confirm_usage_text)
                        } else null,
                        modifier = Modifier.keptInView(option == scope && option.limit != null, 16.dp),
                        selected = option == scope,
                        onClick = { onScope(option) },
                    )
                }
            }
            Text(
                stringResource(R.string.home_confirm_scope_text),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp),
            )
        }
    }
    BurkanSheetActions(
        modifier = Modifier
            .padding(horizontal = ScreenMargin)
            .padding(top = 12.dp, bottom = 8.dp),
        dismiss = stringResource(R.string.home_confirm_dismiss),
        onDismiss = onDismiss,
        confirm = stringResource(R.string.home_confirm_action),
        onConfirm = onConfirm,
        confirmIcon = MaterialSymbols.Outlined.Refresh,
    )
}

@Composable
private fun RestartScope.label(): String {
    val limit = limit ?: return stringResource(R.string.restart_scope_all)
    return pluralStringResource(R.plurals.restart_scope_recent, limit, limit)
}

/**
 * The answer, first on the screen and always the same size: the phone on a shape of the state ([HomeHero]), then the
 * answer in words.
 */
@Composable
private fun StatusGroup(state: HomeState, size: Dp, inPane: Boolean = false) {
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
private val HERO_SIZE_COMPACT = 128.dp

/** The status card's headline: what is happening, why the phone cannot be asked, or the answer. */
@Composable
private fun statusTitle(state: HomeState): String {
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
private fun statusNote(state: HomeState): String {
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

/** Whether the window is wide, or too short for Home's answer and lists one above the other. */
@Composable
private fun sideBySideWindow(): Boolean {
    val size = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.toSize().toDpSize() }
    val bars = WindowInsets.safeDrawing
    val direction = LocalLayoutDirection.current
    val inset = with(LocalDensity.current) { (bars.getLeft(this, direction) + bars.getRight(this, direction)).toDp() }
    val available = size.width - inset - (ScreenMargin + GroupGap) * 2
    return useHomePanes(size.width, size.height, available)
}

/**
 * Material's Home in a wide or short window: the answer at the start, with every action under it, and what it is
 * made of and what happened at the end, which scrolls on its own under the bar. Each pane is as wide as the other,
 * and the two together keep to twice the readable width.
 */
@Composable
private fun SideBySideHome(
    state: HomeState,
    zone: ZoneId,
    actions: HomeActions,
    innerPadding: PaddingValues,
    appBar: BurkanAppBar,
    scrollState: ScrollState,
    showError: Boolean,
    follow: Boolean,
    expansion: MutableState<Boolean?>,
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .glassSource(appBar)
            // Clear of a navigation bar or a camera cutout at the side; at the foot, each pane keeps its own room for
            // the navigation bar.
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .padding(horizontal = ScreenMargin)
            .wrapContentWidth()
            .widthIn(max = SIDE_BY_SIDE_MAX_WIDTH),
        horizontalArrangement = Arrangement.spacedBy(GroupGap * 2),
    ) {
        // The answer, in the middle of what the bar and the actions leave of the pane. If the window is too short
        // for it, it scrolls on its own, under the bar as the other pane does. The actions are docked at the foot,
        // above the navigation bar, as they are on Home in a tall window: they never move, so the main one is never
        // pushed off the screen, and what scrolls under them fades away at the edge.
        var dockHeight by remember { mutableIntStateOf(0) }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        ) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = maxHeight)
                        .padding(
                            top = innerPadding.calculateTopPadding(),
                            bottom = with(LocalDensity.current) { dockHeight.toDp() },
                        ),
                    verticalArrangement = Arrangement.Center,
                ) {
                    StatusGroup(state, HERO_SIZE_COMPACT, inPane = true)
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .onSizeChanged { dockHeight = it.height }
                    .footFade()
                    .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                    .padding(top = FadeRise, bottom = GroupGap),
            ) {
                HomeActionButton(state, actions)
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(scrollState)
                .padding(top = innerPadding.calculateTopPadding(), bottom = GroupGap)
                // Inside the scroll, so the pane runs on under the navigation bar and ends above it.
                .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)),
        ) {
            Notices(state, actions.onOpenDeveloperOptions, actions.onKeepPairing)
            Spacer(Modifier.height(GroupGap))
            MaterialProgress(state, follow, covered = 0.dp, actions.onShowBehind, expansion)
            MaterialDetails(state, zone, actions, showError)
        }
    }
}

/** Keep enough room for the compact picture and the split action in each half of a short window. */
internal fun useHomePanes(width: Dp, height: Dp, available: Dp): Boolean =
    available >= 256.dp * 2 && (width >= SIDE_BY_SIDE_WIDTH || height < SIDE_BY_SIDE_HEIGHT)

/** Material's medium width. */
private val SIDE_BY_SIDE_WIDTH = 600.dp

/** Below this height a window is compact, as a phone held sideways is. */
private val SIDE_BY_SIDE_HEIGHT = 480.dp

/** Two readable widths, side by side. */
private val SIDE_BY_SIDE_MAX_WIDTH = 1280.dp

/** At rest the menu shares the dock. While following a run the only action takes its whole width. */
@Composable
private fun HomeActionButton(state: HomeState, actions: HomeActions) {
    val main = state.mainAction
    val motion = burkanMotion
    AnimatedContent(
        targetState = main,
        modifier = Modifier.fillMaxWidth(),
        transitionSpec = { fadeIn(motion.appear()) togetherWith fadeOut(motion.vanish()) },
        label = "home action",
    ) { shown ->
        // Outgoing buttons can still be on screen when a second tap arrives.
        val live = shown == main
        val onClick: () -> Unit = {
            if (live) {
                when (shown) {
                    MainAction.Apply, MainAction.ApplyQuietly -> actions.onApplyNow()
                    is MainAction.RestartBehind -> actions.onShowBehind()
                    MainAction.Retry -> actions.onRetry()
                    MainAction.Cancel -> actions.onCancelRun()
                    MainAction.Done -> actions.onDismissRun()
                    MainAction.ChooseKeyboard -> actions.onChooseKeyboard()
                    is MainAction.OpenSetting -> actions.onOpenSetting(shown.setting)
                }
            }
        }
        val quiet = shown == MainAction.ApplyQuietly || shown == MainAction.Cancel
        val colors = if (quiet) burkanTonalButtonColors() else ButtonDefaults.buttonColors()
        val size = Modifier.fillMaxWidth().heightIn(min = ActionHeight)
        val refreshing = shown == MainAction.Retry && state.isRefreshing
        val label: @Composable () -> Unit = {
            if (refreshing) {
                BurkanLoadingIndicator(modifier = Modifier.size(24.dp), tinted = true)
            } else {
                Text(
                    text = when (shown) {
                        MainAction.Apply, MainAction.ApplyQuietly -> stringResource(state.applyLabel)
                        is MainAction.RestartBehind -> stringResource(R.string.home_behind_action)
                        MainAction.Retry -> stringResource(
                            (state.status as? StatusState.Failed)?.error?.retryLabel() ?: R.string.home_retry,
                        )
                        MainAction.Cancel -> stringResource(R.string.home_cancel_run)
                        MainAction.Done -> stringResource(R.string.home_done)
                        MainAction.ChooseKeyboard -> stringResource(R.string.home_choose_keyboard)
                        is MainAction.OpenSetting -> stringResource(R.string.home_open_setting)
                    },
                    style = ButtonDefaults.textStyleFor(ActionHeight),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 6.dp),
                )
            }
        }
        if (shown == MainAction.Cancel || shown == MainAction.Done ||
            shown == MainAction.ChooseKeyboard || shown is MainAction.OpenSetting
        ) {
            Button(
                onClick = onClick,
                modifier = size,
                shapes = burkanButtonShapes(ActionHeight),
                // Keep the same vertical padding as the split button so the tap target stays put.
                contentPadding = PaddingValues(horizontal = 24.dp),
                colors = colors,
            ) { label() }
        } else {
            val leadingShapes = SplitButtonDefaults.leadingButtonShapesFor(ActionHeight)
            SplitButtonLayout(
                modifier = Modifier.fillMaxWidth(),
                leadingButton = {
                    SplitButtonDefaults.LeadingButton(
                        onClick = onClick,
                        enabled = !refreshing,
                        shapes = leadingShapes,
                        colors = colors,
                        contentPadding = SplitButtonDefaults.leadingButtonContentPaddingFor(ActionHeight),
                        modifier = size.opaqueWhileDisabled(!refreshing, leadingShapes.shape),
                    ) { label() }
                },
                trailingButton = { HomeActionMenu(state, actions, colors, live && state.menuOpens) },
            )
        }
    }
}

/**
 * The arrow beside the main action, and its menu. Without [live] it is on its way out and does nothing. It is not
 * disabled then: a disabled button is see-through, and the rows under the dock would show in it as it goes.
 */
@Composable
private fun HomeActionMenu(state: HomeState, actions: HomeActions, colors: ButtonColors, live: Boolean) {
    val motion = burkanMotion
    var menuOpen by remember { mutableStateOf(false) }
    val label = stringResource(R.string.home_more_actions)
    val trailingShapes = SplitButtonDefaults.trailingButtonShapesFor(ActionHeight)
    Box(propagateMinConstraints = true) {
        BurkanTooltip(label) {
            SplitButtonDefaults.TrailingButton(
                checked = menuOpen,
                onCheckedChange = { if (live) menuOpen = it },
                shapes = trailingShapes,
                colors = colors,
                contentPadding = SplitButtonDefaults.trailingButtonContentPaddingFor(ActionHeight),
                modifier = Modifier
                    // The split layout measures the taller half. Carry its height through the tooltip.
                    .fillMaxHeight()
                    .semantics { contentDescription = label },
            ) {
                val turn by animateFloatAsState(if (menuOpen) HALF_TURN else 0f, motion.move(), label = "menu")
                Icon(
                    MaterialSymbols.Outlined.Keyboard_arrow_down,
                    contentDescription = null,
                    modifier = Modifier
                        .size(SplitButtonDefaults.MediumTrailingButtonIconSize)
                        .graphicsLayer { rotationZ = turn },
                )
            }
        }
        DropdownMenuPopup(expanded = menuOpen && live, onDismissRequest = { menuOpen = false }) {
            DropdownMenuGroup(shapes = MenuDefaults.groupShape(0, 1)) {
                val restartIcon = MaterialSymbols.Outlined.Refresh
                HomeMenuItem(0, R.string.home_restart_all, restartIcon, state.restartAllBlock) {
                    menuOpen = false
                    actions.onRestartAll()
                }
                HomeMenuItem(1, R.string.home_revert, BurkanIcons.Undo, state.revertBlock) {
                    menuOpen = false
                    actions.onRevert()
                }
            }
        }
    }
}

/** One of the split button's menu actions, held back with the reason under it while [block] says it cannot be taken. */
@Composable
private fun HomeMenuItem(
    index: Int,
    @StringRes label: Int,
    icon: ImageVector,
    block: MenuBlock?,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        onClick = onClick,
        text = { Text(stringResource(label)) },
        shape = MenuDefaults.itemShape(index, MENU_ITEMS).shape,
        leadingIcon = { Icon(icon, contentDescription = null) },
        supportingText = block?.let { { Text(stringResource(it.reason)) } },
        enabled = block == null,
    )
}

/** What the menu says under an action it holds back. */
private val MenuBlock.reason: Int
    @StringRes get() = when (this) {
        MenuBlock.Unreachable -> R.string.home_menu_unreachable
        MenuBlock.Reading -> R.string.home_menu_reading
        MenuBlock.NothingOnVulkan -> R.string.home_menu_nothing_on_vulkan
    }

/** Restart all apps, and Back to OpenGL. */
private const val MENU_ITEMS = 2

/**
 * The screen's colour behind a button while it is disabled. A disabled button's fill is a see-through tint, which
 * over the screen's plain colour reads as grey; but Home's buttons float over the content, and there the content
 * would show through. Not while enabled: its fill is solid, and this would show at its corners as it changes shape.
 */
@Composable
private fun Modifier.opaqueWhileDisabled(enabled: Boolean, shape: Shape): Modifier =
    if (enabled) this else background(MaterialTheme.colorScheme.surface, shape)

/** The menu arrow turned to point up while its menu is open. */
private const val HALF_TURN = 180f

/** What the surfaces were before the run that is now changing them. */
private const val STALE_ALPHA = 0.7f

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

/** A group's label, with the gap above it that parts the group from the one before. */
@Composable
private fun SectionLabel(text: Int) {
    BurkanSectionTitle(stringResource(text), modifier = Modifier.padding(top = GroupGap - 8.dp))
}

/**
 * The status as One UI heads a screen with it: the answer in a few large words in its tone's colour, two lines of
 * explanation, and the action as a pill, all centred. It keeps this arrangement in every state; only its picture is
 * smaller at rest, which brings what follows within reach, and grows for a run. During a run the words
 * are the run and its current step and the pill stops it; when the run has ended the pill says so and puts the
 * screen back. A glow of the state's colour spreads from under the card.
 */
@Composable
private fun OneUiSummary(state: HomeState, actions: HomeActions, follow: Boolean, covered: Dp) {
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
                    if (note.isNotEmpty()) Text(
                        note,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        minLines = 2,
                        modifier = Modifier.padding(top = 6.dp),
                    )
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
    // Kept while it closes.
    var last by remember { mutableStateOf(text to failed) }
    if (text != null) last = text to failed
    val motion = burkanMotion
    AnimatedVisibility(visible = text != null, enter = motion.expandInPlace(), exit = motion.shrinkInPlace()) {
        val (shown, isFailure) = last
        if (shown != null) {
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
                colors = filled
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

/**
 * Material's middle of Home: what the phone is made of, as one strip of its four parts and a row for its open apps,
 * or, from the start of a run until the user has seen how it went and pressed Done, the run's steps in their place.
 * The two swap as one content giving way to another.
 */
@Composable
private fun MaterialProgress(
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
        if (operation == null) stringResource(R.string.home_run_failed_at, step)
        else stringResource(R.string.home_run_failed_step, step, operation.label().text())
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
private fun OneUiProgress(state: HomeState, follow: Boolean, covered: Dp, onShowBehind: () -> Unit) {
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
private fun Modifier.keptInView(keep: Boolean, covered: Dp): Modifier {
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
private fun followsRun(state: HomeState, scroll: ScrollState, fromTheTop: Boolean): Boolean {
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
private val RunBadgeGap = 12.dp

private val CHECKLIST_ROW_HEIGHT = 56.dp

/**
 * A bar filled to the share of apps done, and the count under it. Material's is wavy, as it is for work under way;
 * One UI's is flat and thin, as Samsung's own are. Both tell TalkBack the share, read when the row is.
 */
@Composable
private fun StepProgress(progress: AppProgress) {
    val still = animationsRemoved()
    val shown = if (still) null else animateFloatAsState(
        progress.fraction,
        animationSpec = ProgressIndicatorDefaults.ProgressAnimationSpec,
        label = "apps done",
    )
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
            is StepKind.RestoreSetting -> MaterialSymbols.Outlined.Settings
            StepKind.SetRenderer, StepKind.ClearRenderer, is StepKind.StopApps, is StepKind.RelaunchApps ->
                MaterialSymbols.Outlined.Apps
        }
    }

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
private fun AppError.retryLabel(): Int =
    if (type() == AppErrorType.LocalNetworkDenied) R.string.home_allow else R.string.home_retry

/**
 * One UI's own colours for a state: green for what is as it should be, orange for what needs attention. They are
 * fixed, whatever accent the user has chosen, so a state never reads as a mere highlight.
 */
private val StatusGreen = Color(0xFF2DB84D)
private val StatusOrange = Color(0xFFFF9A0A)

/** Green as a title's colour: deeper on a light card, so it is still read easily. */
private val statusGreenText: Color
    @Composable
    @ReadOnlyComposable
    get() = if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) Color(0xFF4CD471) else Color(0xFF1B8A3A)

/**
 * A state as One UI marks it: a solid green or orange disc with a dark glyph. A state that is neither, unknown or
 * still being read, keeps the quiet grey badge. The glyph differs with the state too: never colour alone.
 */
@Composable
private fun StatusMark(icon: ImageVector, tone: Tone, size: Dp) {
    val fill = when (tone) {
        Tone.Good -> StatusGreen
        Tone.HeldUp, Tone.Bad -> StatusOrange
        Tone.Neutral, Tone.Accent -> null
    }
    if (fill == null) {
        BurkanIconBadge(icon, tone = Tone.Neutral, size = size)
        return
    }
    Box(
        modifier = Modifier
            .size(size)
            .background(fill, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(size * MARK_GLYPH_SHARE), tint = MarkGlyph)
    }
}

private const val MARK_GLYPH_SHARE = 0.6f
private val MarkGlyph = Color(0xFF10131A)

private val HomeState.applyLabel: Int
    @StringRes get() = if (allOnVulkan) R.string.home_apply_again else R.string.home_apply_now

/** A missing reading or an unfinished check is never an all-clear. */
internal val HomeState.allOnVulkan: Boolean
    get() {
        val reading = (status as? StatusState.Loaded)?.status ?: return false
        return !showsRun && !isRefreshing && waitingFor == null && !isCheckingBehind && !mayHaveAppsBehind &&
            reading.newApps == Renderer.Vulkan && reading.systemUi == Renderer.Vulkan &&
            reading.launcher == Renderer.Vulkan && reading.keyboard == Renderer.Vulkan
    }

/** Material's renderer grid and Open apps, replaced by a single explanation when the read fails. */
@Composable
private fun Surfaces(state: HomeState, onShowBehind: () -> Unit, quiet: Boolean) {
    if (state.status is StatusState.Failed || state.headline == Headline.Unknown) {
        BurkanSegmentItem(
            index = 0,
            count = 1,
            headline = stringResource(R.string.home_surfaces_unknown),
            headlineStyle = MaterialTheme.typography.bodyLarge,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            leading = { Icon(materialMark(SurfaceMark.Unknown).first, contentDescription = null) },
        )
        return
    }
    val running = state.run is ApplyRunState.Running
    val renderers = (state.status as? StatusState.Loaded)?.status.takeUnless { running }
    val pending = if (running) Pending.Changing else Pending.Checking
    SegmentedColumn(modifier = Modifier.alpha(if (running) STALE_ALPHA else 1f)) {
        SurfaceGrid(renderers, pending, quiet)
        OpenAppsRow(
            1, 2, renderers?.newApps, state.behind.takeUnless { running }, state.isCheckingBehind,
            pending, onShowBehind.takeUnless { running },
        )
    }
}

/**
 * One UI's surfaces: the open apps, then one row for the other four, which opens to show each of them. That row
 * stands in only while the phone is being read or for a real, unanimous reading; when they differ, the four have
 * rows of their own. The open apps are read a second or two later, and keep the first place, so that nothing changes
 * places when they arrive.
 */
@Composable
private fun OneUiSurfaces(state: HomeState, onShowBehind: () -> Unit) {
    val status = (state.status as? StatusState.Loaded)?.status
    val readings = surfaceReadings(status)
    val common = status?.newApps?.takeIf { renderer ->
        (renderer == Renderer.OpenGL || renderer == Renderer.Vulkan) && readings.all { it.renderer == renderer }
    }
    val summed = status == null || common != null
    var expanded by rememberSaveable(common) { mutableStateOf(false) }
    // Rows that differ from the renderer for new apps come first. Unknown is a separate reading too.
    val visible = if (summed && !expanded) emptyList() else readings.sortedBy { it.renderer == status?.newApps }
    val first = if (summed) 2 else 1
    val count = first + visible.size
    SegmentedColumn(modifier = Modifier.animateContentSize(burkanMotion.settle())) {
        OpenAppsRow(
            0, count, status?.newApps, state.behind, state.isCheckingBehind,
            Pending.Checking, onShowBehind.takeIf { status != null },
        )
        if (summed) SystemRow(count, common, expanded) { expanded = !expanded }
        visible.forEachIndexed { index, reading -> SurfaceRow(first + index, count, reading) }
    }
}

/**
 * The system and new apps in one row, under the open apps, all on [common]. Its mark says at a glance whether that is
 * good, as the four rows' own marks do. With [common] null they are still being read, and there is nothing to open.
 */
@Composable
private fun SystemRow(count: Int, common: Renderer?, expanded: Boolean, onToggle: () -> Unit) {
    val turn by animateFloatAsState(if (expanded) HALF_TURN else 0f, burkanMotion.move(), label = "readings")
    BurkanSegmentItem(
        index = 1,
        count = count,
        headline = stringResource(R.string.home_system_surfaces),
        supporting = if (common == null) {
            stringResource(Pending.Checking.value)
        } else {
            stringResource(R.string.home_open_apps_all, stringResource(common.nameRes))
        },
        leading = { Icon(MaterialSymbols.Outlined.Layers, contentDescription = null) },
        onClick = onToggle.takeIf { common != null },
        trailing = {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                if (common != null) {
                    Icon(
                        MaterialSymbols.Outlined.Expand_more,
                        contentDescription = stringResource(
                            if (expanded) R.string.home_hide_surfaces else R.string.home_show_surfaces,
                        ),
                        modifier = Modifier.rotate(turn),
                    )
                }
                // At the very end, in line with the marks of the rows above and below.
                OneUiMark(if (common == null) Pending.Checking.mark else surfaceMark(common))
            }
        },
    )
}

/**
 * What a row says while it has no renderer to show. During a run the last one read is not shown: the run is changing
 * it, and the old value would read as the current one.
 */
private enum class Pending(val value: Int, val mark: SurfaceMark) {
    Checking(R.string.home_value_checking, SurfaceMark.Checking),
    Changing(R.string.home_value_changing, SurfaceMark.Checking),
}

/** A single reading in One UI's expanded or mixed group. */
@Composable
private fun SurfaceRow(index: Int, count: Int, reading: SurfaceReading) {
    val renderer = requireNotNull(reading.renderer)
    SurfaceLine(
        index, count, reading.icon, stringResource(reading.name), stringResource(renderer.nameRes),
        surfaceMark(renderer),
    )
}

private fun surfaceMark(shown: Renderer): SurfaceMark = when (shown) {
    Renderer.Vulkan -> SurfaceMark.Good
    Renderer.OpenGL -> SurfaceMark.Behind
    Renderer.NotDrawn, Renderer.Unknown -> SurfaceMark.Unknown
}

private data class SurfaceReading(val icon: ImageVector, val name: Int, val hint: Int, val renderer: Renderer?)

internal fun surfaceColumns(width: Int, gap: Int, stripCell: Int, pairCell: Int): Int = when {
    STRIP_CELLS * stripCell + (STRIP_CELLS - 1) * gap <= width -> STRIP_CELLS
    2 * pairCell + gap <= width -> 2
    else -> 1
}

private fun surfaceReadings(renderers: RendererStatus?) = listOf(
    SurfaceReading(
        MaterialSymbols.Outlined.Apps, R.string.home_row_new_apps,
        R.string.home_row_new_apps_hint, renderers?.newApps,
    ),
    SurfaceReading(
        MaterialSymbols.Outlined.Layers, R.string.home_row_system_ui,
        R.string.home_row_system_ui_hint, renderers?.systemUi,
    ),
    SurfaceReading(
        MaterialSymbols.Outlined.Home, R.string.home_row_launcher,
        R.string.home_row_launcher_hint, renderers?.launcher,
    ),
    SurfaceReading(
        MaterialSymbols.Outlined.Keyboard, R.string.home_row_keyboard,
        R.string.home_row_keyboard_hint, renderers?.keyboard,
    ),
)

private data class SurfaceLayout(val columns: Int, val inset: Dp, val textHeight: Dp)

private val PairBadge = 32.dp
private val PairGap = 8.dp
private val RowBadge = 40.dp
private val RowGap = 16.dp

/** Reserve the same space while checking as for the longest result, even before the first reading arrives. */
@Composable
private fun SurfaceGrid(renderers: RendererStatus?, pending: Pending, quiet: Boolean) {
    val readings = surfaceReadings(renderers)
    // Hold the four names, the possible readings and the words of the multi-word reading.
    val measurer = rememberTextMeasurer(cacheSize = 20)
    val type = MaterialTheme.typography
    val gap = SegmentGap
    val names = readings.map { stringResource(it.name) }
    val values = readings.map { stringResource(it.renderer?.nameRes ?: pending.value) }
    val possible = Renderer.entries.map { stringResource(it.nameRes) } + stringResource(pending.value)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val layout = with(LocalDensity.current) {
            val name = names.maxOf { measurer.measure(it, type.labelLarge, softWrap = false).size.width }
            // Keep whole words. A longer phrase such as "Not drawn yet" can use a second line.
            val word = possible.flatMap { it.split(' ') }.maxOf {
                measurer.measure(it, type.labelMedium, softWrap = false).size.width
            }
            val textWidth = maxOf(name, word)
            val content = maxOf(textWidth, RowBadge.roundToPx())
            val width = constraints.maxWidth
            val spacing = gap.roundToPx()
            val strip = content + 2 * TightInset.roundToPx()
            // Below four columns the icon sits beside the text. Account for each rounded pixel as the row does.
            val pairIcon = PairBadge.roundToPx() + PairGap.roundToPx()
            val pair = textWidth + pairIcon + 2 * CellInset.roundToPx()
            val columns = surfaceColumns(width, spacing, strip, pair)
            val cell = (width - spacing * (columns - 1)) / columns
            val widest = possible.maxOf { measurer.measure(it, type.labelMedium, softWrap = false).size.width }
            val inset = when {
                columns == 1 -> 16.dp
                columns == 2 -> CellInset
                maxOf(content, widest) + 2 * CellInset.roundToPx() <= cell -> CellInset
                else -> TightInset
            }
            val iconSpace = when (columns) {
                1 -> RowBadge.roundToPx() + RowGap.roundToPx()
                2 -> pairIcon
                else -> 0
            }
            val room = (cell - 2 * inset.roundToPx() - iconSpace).coerceAtLeast(1)
            // Reserve space on the pair of labels, so short readings stay centred beside their icon.
            val textHeight = if (widest <= room) 0.dp else {
                val limits = Constraints(maxWidth = room)
                val label = names.maxOf { measurer.measure(it, type.labelLarge, softWrap = false).size.height }
                val value = possible.maxOf { measurer.measure(it, type.labelMedium, constraints = limits).size.height }
                (label + value).toDp()
            }
            SurfaceLayout(columns, inset, textHeight)
        }
        val columns = layout.columns
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            repeat(STRIP_CELLS / columns) { row ->
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    repeat(columns) { column ->
                        val index = row * columns + column
                        SurfaceCell(
                            readings[index], names[index], values[index], index, layout, quiet,
                            Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            }
        }
    }
}

private val CellInset = 8.dp
private val TightInset = 4.dp

/** A tap and a long press both explain the surface, even when it has a whole row. */
@Composable
private fun SurfaceCell(
    reading: SurfaceReading,
    name: String,
    value: String,
    position: Int,
    layout: SurfaceLayout,
    quiet: Boolean,
    modifier: Modifier,
) {
    val tone = when (reading.renderer) {
        Renderer.Vulkan -> Tone.Good
        // Not a fault: it is how every restart leaves things, and what wants attention.
        Renderer.OpenGL -> Tone.HeldUp
        else -> Tone.Neutral
    }
    // A tap on a cell does nothing else, so it shows the bubble as well as touch and hold does, and the bubble stays
    // until the next touch elsewhere: a sentence is read slower than the moment a tooltip usually lasts.
    val bubble = rememberTooltipState(isPersistent = true)
    val scope = rememberCoroutineScope()
    val shape = stripCellShape(position, layout.columns)
    // The cell's share of the strip is held by its segment: given to the tooltip, it did not reach the strip.
    Surface(
        modifier = modifier
            .clip(shape)
            .clickable(onClickLabel = stringResource(R.string.home_row_explain)) { scope.launch { bubble.show() } },
        shape = shape,
        color = segmentContainerColor,
    ) {
        BurkanTooltip(stringResource(reading.hint), Modifier.fillMaxSize(), above = true, state = bubble) {
            SurfaceCellContent(reading.icon, name, value, tone.takeUnless { quiet }, layout)
        }
    }
}

@Composable
private fun SurfaceCellContent(icon: ImageVector, name: String, value: String, tone: Tone?, layout: SurfaceLayout) {
    val strip = layout.columns == STRIP_CELLS
    val badge: @Composable (Dp) -> Unit = { size ->
        if (tone != null) {
            BurkanIconBadge(icon, tone = tone, size = size)
        } else {
            Box(Modifier.size(size), contentAlignment = Alignment.Center) {
                Icon(
                    icon,
                    contentDescription = null,
                    modifier = Modifier.size(size * MARK_GLYPH_SHARE),
                    tint = burkanStatusColors.good
                )
            }
        }
    }
    val text: @Composable () -> Unit = {
        Column(
            modifier = Modifier.heightIn(min = layout.textHeight),
            horizontalAlignment = if (strip) Alignment.CenterHorizontally else Alignment.Start,
            verticalArrangement = if (strip) Arrangement.Top else Arrangement.Center,
        ) {
            Text(name, style = MaterialTheme.typography.labelLarge)
            Text(
                value,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = if (strip && layout.textHeight > 0.dp) TextAlign.Center else TextAlign.Unspecified,
            )
        }
    }
    if (!strip) {
        val paired = layout.columns == 2
        Row(
            modifier = Modifier.fillMaxWidth()
                .padding(horizontal = layout.inset, vertical = if (paired) 8.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (paired) PairGap else RowGap),
        ) {
            badge(if (paired) PairBadge else RowBadge)
            text()
        }
    } else {
        val wrapped = layout.textHeight > 0.dp
        Column(
            modifier = Modifier.fillMaxWidth()
                .padding(start = layout.inset, end = layout.inset, top = 12.dp, bottom = if (wrapped) 4.dp else 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (wrapped) 4.dp else 8.dp),
        ) {
            badge(if (wrapped) 36.dp else 40.dp)
            text()
        }
    }
}

/** A mark's glyph and colour in the Material style, as the open apps row draws it. */
@Composable
private fun materialMark(mark: SurfaceMark): Pair<ImageVector, Color> {
    val scheme = MaterialTheme.colorScheme
    val status = burkanStatusColors
    return when (mark) {
        SurfaceMark.Good -> MaterialSymbols.Outlined.Check_circle to status.good
        // Not a fault: it is how every restart leaves things. It wants attention, so it is held up's amber, and the
        // error colour is kept for what has failed.
        SurfaceMark.Behind -> MaterialSymbols.Outlined.Error to status.heldUp
        SurfaceMark.Even -> MaterialSymbols.Outlined.Remove to scheme.onSurfaceVariant
        SurfaceMark.Unknown -> MaterialSymbols.Outlined.Help to scheme.onSurfaceVariant
        SurfaceMark.Checking -> MaterialSymbols.Outlined.Hourglass to scheme.onSurfaceVariant
    }
}

/**
 * The open apps, as one more row of the list: how many still draw with the renderer new apps no longer get, or
 * that all of them have caught up. With some behind, the row opens their names and the offer to restart them.
 * [behind] null while [checking] is a placeholder: they are read after the status, and take a second or two
 * longer. Null afterwards, they could not be read. With [newApps] null, the row says what [pending] says.
 */
@Composable
private fun OpenAppsRow(
    index: Int,
    count: Int,
    newApps: Renderer?,
    behind: List<BehindApp>?,
    checking: Boolean,
    pending: Pending,
    onShow: (() -> Unit)?,
) {
    val label = stringResource(R.string.home_row_open_apps)
    when {
        newApps == null -> SurfaceLine(
            index,
            count,
            MaterialSymbols.Outlined.Web_asset,
            label,
            stringResource(pending.value),
            pending.mark,
        )

        newApps == Renderer.Unknown || behind == null -> {
            // Still being read only while the apps themselves are asked about.
            val unknown = newApps == Renderer.Unknown || !checking
            SurfaceLine(
                index,
                count,
                MaterialSymbols.Outlined.Web_asset,
                label,
                stringResource(if (unknown) R.string.renderer_unknown else R.string.home_value_checking),
                if (unknown) SurfaceMark.Unknown else SurfaceMark.Checking,
            )
        }

        behind.isEmpty() -> SurfaceLine(
            index,
            count,
            MaterialSymbols.Outlined.Web_asset,
            label,
            stringResource(R.string.home_open_apps_all, stringResource(newApps.nameRes)),
            // Caught up with whatever new apps get, which after going back is OpenGL: neither good nor bad then.
            if (newApps == Renderer.Vulkan) SurfaceMark.Good else SurfaceMark.Even,
        )

        else -> SurfaceLine(
            index,
            count,
            MaterialSymbols.Outlined.Web_asset,
            label,
            pluralStringResource(
                R.plurals.home_open_apps_behind,
                behind.size,
                behind.size,
                stringResource(newApps.other().nameRes),
            ),
            SurfaceMark.Behind,
            onClick = onShow,
        )
    }
}

/** What a row of the surfaces list says at a glance, beside its words. */
private enum class SurfaceMark {
    Good,
    Behind,

    /** Known, and neither good nor bad: a question mark would say it was not known. */
    Even,
    Unknown,
    Checking,
}

@Composable
private fun SurfaceLine(
    index: Int,
    count: Int,
    icon: ImageVector,
    label: String,
    value: String,
    surfaceMark: SurfaceMark,
    onClick: (() -> Unit)? = null,
) {
    if (LocalAppStyle.current == AppStyle.OneUi) {
        BurkanSegmentItem(
            index = index,
            count = count,
            headline = label,
            supporting = value,
            // One UI's rows carry no chevron: a row that opens something has its value in the accent instead.
            supportingColor = if (onClick != null) accentTextColor else null,
            onClick = onClick,
            leading = { Icon(icon, contentDescription = null) },
            trailing = { OneUiMark(surfaceMark) },
        )
        return
    }
    val (mark, markColor) = materialMark(surfaceMark)
    val measurer = rememberTextMeasurer()
    val type = MaterialTheme.typography
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Row insets, leading icon, text gaps, status mark and optional chevron.
        val chrome = 32.dp + 24.dp + 32.dp + 30.dp + if (onClick != null) 34.dp else 0.dp
        val room = with(LocalDensity.current) { (maxWidth - chrome).roundToPx() }
        val below = measurer.measure(label, type.titleMedium, softWrap = false).size.width +
            measurer.measure(value, type.bodyMedium, softWrap = false).size.width > room
        BurkanSegmentItem(
            index = index,
            count = count,
            headline = label,
            supporting = value.takeIf { below },
            onClick = onClick,
            leading = { Icon(icon, contentDescription = null) },
            trailing = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!below) TrailingText(value)
                    Icon(mark, contentDescription = null, modifier = Modifier.size(20.dp), tint = markColor)
                    // The one row here that opens something says so, as the rows that do elsewhere on the screen.
                    if (onClick != null) Icon(BurkanIcons.Next, contentDescription = null)
                }
            },
        )
    }
}

/** A surface's mark in One UI: a solid disc at the end of its row. */
@Composable
private fun OneUiMark(mark: SurfaceMark) {
    val (icon, tone) = when (mark) {
        SurfaceMark.Good -> MaterialSymbols.Outlined.Check to Tone.Good
        // Not a fault: it is how every restart leaves things. It is what wants attention, so it is orange.
        SurfaceMark.Behind -> MaterialSymbols.Outlined.Priority_high to Tone.HeldUp
        SurfaceMark.Even -> MaterialSymbols.Outlined.Remove to Tone.Neutral
        SurfaceMark.Unknown -> MaterialSymbols.Outlined.Question_mark to Tone.Neutral
        SurfaceMark.Checking -> MaterialSymbols.Outlined.Hourglass to Tone.Neutral
    }
    StatusMark(icon, tone, 24.dp)
}

/** What a row says at its end, in Material: a value that only informs. */
@Composable
private fun TrailingText(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** The strip's cells, side by side at the top of their group. */
private const val STRIP_CELLS = 4

/**
 * The shape of the strip's cell at [position]: the group's large corners at its outer top corners, Material's extra
 * small ones wherever it meets another segment, beside it or under it.
 */
@Composable
@ReadOnlyComposable
private fun stripCellShape(position: Int, columns: Int): Shape {
    val outer = MaterialTheme.shapes.large
    val inner = MaterialTheme.shapes.extraSmall
    return outer.copy(
        topStart = if (position == 0) outer.topStart else inner.topStart,
        topEnd = if (position == columns - 1) outer.topEnd else inner.topEnd,
        bottomStart = inner.bottomStart,
        bottomEnd = inner.bottomEnd,
    )
}

/**
 * What the automatic apply is waiting for, if anything, and whether Android will end the pairing. Each notice opens
 * and closes its own room, with the gap above it, so the cards under it slide instead of jumping. In the Material
 * style they wait while Home is given over to a run: none of them is about it, and it is what the user is watching.
 */
@Composable
private fun ColumnScope.Notices(state: HomeState, onOpenDeveloperOptions: () -> Unit, onKeepPairing: () -> Unit) {
    val held = LocalAppStyle.current == AppStyle.Material && state.showsRun
    // Each is said once: not where the status card already says the same.
    val noWifiShown = (state.status as? StatusState.Failed)?.error?.type() == AppErrorType.NoWifi
    val waitingFor = state.waitingFor.takeUnless { it == WaitReason.Wifi && noWifiShown }
    // The last reason is kept while its notice closes, so it does not empty before it has gone.
    var lastWait by remember { mutableStateOf(waitingFor) }
    if (waitingFor != null) lastWait = waitingFor
    SlidingNotice(visible = waitingFor != null && !held) {
        lastWait?.let { WaitingNotice(it, onOpenDeveloperOptions) }
    }
    // When System UI is all that is left, the headline says it; with more left, the notice says why System UI waits.
    SlidingNotice(visible = state.showsNextLockNotice && !held && state.runLine != RunLine.Postponed) { NextLockNotice() }
    SlidingNotice(visible = state.pairingCanLapse && !held) { PairingLapseNotice(onKeepPairing) }
}

@Composable
private fun ColumnScope.SlidingNotice(visible: Boolean, content: @Composable () -> Unit) {
    val motion = burkanMotion
    AnimatedVisibility(
        visible = visible,
        enter = motion.expandInPlace(),
        exit = motion.shrinkInPlace(),
    ) {
        Box(modifier = Modifier.padding(top = GroupGap)) { content() }
    }
}

/** After a manual light apply, apps that were already open are still on OpenGL; the status must not hide that. */
private fun RunLogEntry?.isManualLightApply(): Boolean =
    this != null && kind == ApplyKind.Light && trigger == RunTrigger.Manual && result == RunResult.Succeeded

private val Headline.tone: Tone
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

/**
 * Something to know that is not the answer: an icon in a badge, then whatever it has to say. In the Material style it
 * is a segment like the others with only its badge in the held-up amber, so that the picture above stays the
 * strongest thing on the screen. One UI's is amber all over, apart from the status.
 */
@Composable
private fun NoticeCard(
    icon: ImageVector,
    centred: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = burkanStatusColors
    val oneUi = LocalAppStyle.current == AppStyle.OneUi
    BurkanSegment(
        index = 0,
        count = 1,
        containerColor = if (oneUi) colors.heldUpContainer else segmentContainerColor,
        contentColor = if (oneUi) colors.onHeldUpContainer else MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = if (centred) Alignment.CenterVertically else Alignment.Top,
        ) {
            if (oneUi) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(colors.onHeldUpContainer.copy(alpha = BADGE_TINT), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
                }
            } else {
                BurkanIconBadge(icon, tone = Tone.HeldUp)
            }
            Column(
                // A notice comes and goes by itself, so it is read out when it comes.
                modifier = Modifier
                    .weight(1f)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                verticalArrangement = Arrangement.spacedBy(4.dp),
                content = content,
            )
        }
    }
}

private const val BADGE_TINT = 0.14f

/** Something the automatic apply is waiting for. */
@Composable
private fun Notice(
    icon: ImageVector,
    title: Int,
    text: Int,
    action: (@Composable () -> Unit)? = null,
) {
    NoticeCard(icon) {
        Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
        Text(
            stringResource(text),
            style = MaterialTheme.typography.bodyMedium,
            color = LocalContentColor.current.copy(alpha = NOTICE_TEXT_ALPHA),
        )
        if (action != null) Box(Modifier.padding(top = 8.dp)) { action() }
    }
}

private const val NOTICE_TEXT_ALPHA = 0.8f

@Composable
private fun WaitingNotice(reason: WaitReason, onOpenDeveloperOptions: () -> Unit) {
    when (reason) {
        WaitReason.Wifi ->
            Notice(
                MaterialSymbols.Outlined.Hourglass,
                R.string.home_waiting_wifi_title,
                R.string.home_waiting_wifi_text,
            )

        WaitReason.TrustedNetwork -> Notice(
            MaterialSymbols.Outlined.Hourglass,
            R.string.home_waiting_network_title,
            R.string.home_waiting_network_text,
        ) { NoticeButton(R.string.home_waiting_open_developer_options, onOpenDeveloperOptions) }

        WaitReason.AnotherNetwork -> Notice(
            MaterialSymbols.Outlined.Hourglass,
            R.string.home_waiting_another_network_title,
            R.string.home_waiting_another_network_text,
        ) { NoticeButton(R.string.home_waiting_open_developer_options, onOpenDeveloperOptions) }
    }
}

/** One UI's is a pill in the notice's own tint: the scheme's button colours are not made to sit on amber. */
@Composable
private fun NoticeButton(@StringRes label: Int, onClick: () -> Unit) {
    val colors = burkanStatusColors
    BurkanTonalButton(
        onClick = onClick,
        colors = if (LocalAppStyle.current == AppStyle.OneUi) {
            ButtonDefaults.filledTonalButtonColors(
                containerColor = colors.onHeldUpContainer.copy(alpha = BADGE_TINT),
                contentColor = colors.onHeldUpContainer,
            )
        } else {
            burkanTonalButtonColors()
        },
    ) {
        Text(stringResource(label))
    }
}

@Composable
private fun NextLockNotice() {
    Notice(MaterialSymbols.Outlined.Lock, R.string.home_next_lock_title, R.string.home_next_lock_text)
}

/** Android ends a pairing some days after it was made, unless that limit is switched off. */
@Composable
private fun PairingLapseNotice(onKeepPairing: () -> Unit) {
    Notice(MaterialSymbols.Outlined.Link, R.string.home_pairing_lapse_title, R.string.pairing_limit_text) {
        NoticeButton(R.string.pairing_limit_action, onKeepPairing)
    }
}

/** Keep the run in focus until the user dismisses it, in either Material layout. */
@Composable
private fun MaterialDetails(state: HomeState, zone: ZoneId, actions: HomeActions, showError: Boolean) {
    val motion = burkanMotion
    AnimatedVisibility(visible = !state.showsRun, enter = motion.expandInPlace(), exit = motion.shrinkInPlace()) {
        Column {
            Spacer(Modifier.height(GroupGap))
            Details(state, zone, actions, showError)
        }
    }
}

/** A shortcut to Settings. Tapping the value never changes the preference behind the user's back. */
@Composable
private fun OneUiBootSetting(enabled: Boolean?, onOpenSettings: () -> Unit) {
    if (enabled == null) return
    Spacer(Modifier.height(GroupGap))
    BurkanSegmentItem(
        index = 0,
        count = 1,
        headline = stringResource(R.string.settings_apply_on_boot),
        supporting = stringResource(if (enabled) R.string.value_on else R.string.value_off),
        supportingColor = accentTextColor,
        onClick = onOpenSettings,
        leading = { BurkanIconBadge(MaterialSymbols.Outlined.Power_settings_new) },
    )
}

@Composable
private fun Details(state: HomeState, zone: ZoneId, actions: HomeActions, showError: Boolean) {
    val motion = burkanMotion
    val oneUi = LocalAppStyle.current == AppStyle.OneUi
    val applyOnBoot = state.applyOnBoot.takeUnless { oneUi }
    // Nothing to start while a run is under way, nor while the phone cannot be asked.
    val idle = state.run == ApplyRunState.Idle && state.status !is StatusState.Failed
    // The way back is offered once there is something to go back from: anything at all on Vulkan.
    val applied = state.headline
    val revertRow = oneUi && (
        applied == Headline.VulkanActive || applied == Headline.PartlyApplied ||
            applied == Headline.WaitingForLock
        )
    val count = 1 + (if (applyOnBoot == null) 0 else 1) + (if (revertRow) 1 else 0)
    // A failed run's reason adds a line to its row: the group grows to take it instead of jumping.
    SegmentedColumn(modifier = Modifier.animateContentSize(motion.settle())) {
        LastRun(state.lastRun, zone, count, actions.onOpenLog, showError)
        if (applyOnBoot != null) {
            ApplyOnBootSwitch(applyOnBoot, count, actions.onApplyOnBoot)
        }
        if (revertRow) {
            BurkanSegmentItem(
                index = count - 1,
                count = count,
                headline = stringResource(R.string.home_revert),
                modifier = Modifier.unavailableUnless(idle),
                onClick = actions.onRevert.takeIf { idle },
                leading = { BurkanIconBadge(BurkanIcons.Undo) },
                trailing = { Icon(BurkanIcons.Next, contentDescription = null) },
            )
        }
    }
}

/**
 * Whether Vulkan is applied by itself after a restart, as a switch, in the Material style: the row flips it, as
 * Settings' own switch does, and says under its name what being on or off means.
 */
@Composable
private fun ApplyOnBootSwitch(checked: Boolean, count: Int, onCheckedChange: (Boolean) -> Unit) {
    val haptics = LocalHapticFeedback.current
    BurkanSegmentItem(
        index = 1,
        count = count,
        headline = stringResource(R.string.settings_apply_on_boot),
        supporting = stringResource(
            if (checked) R.string.home_after_restart_on_text else R.string.home_after_restart_off_text,
        ),
        // A setting that is on is not a selected row: only the switch shows it. The row still reads as a switch.
        modifier = Modifier.semantics(mergeDescendants = true) {
            role = Role.Switch
            toggleableState = ToggleableState(checked)
        },
        onClick = {
            haptics.performHapticFeedback(if (checked) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
            onCheckedChange(!checked)
        },
        leading = { BurkanIconBadge(MaterialSymbols.Outlined.Power_settings_new) },
        trailing = {
            Switch(
                checked = checked,
                onCheckedChange = null,
                thumbContent = {
                    if (checked) {
                        Icon(MaterialSymbols.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                },
            )
        },
    )
}

/**
 * A row that does nothing while a run is under way: dimmed, and said to be unavailable to whoever cannot see that.
 */
private fun Modifier.unavailableUnless(available: Boolean): Modifier =
    if (available) this else alpha(STALE_ALPHA).semantics { disabled() }

/** The newest run, as the log shows it. It opens the log. */
@Composable
private fun LastRun(
    run: RunLogEntry?,
    zone: ZoneId,
    count: Int,
    onOpenLog: () -> Unit,
    showError: Boolean,
) {
    if (run == null) {
        BurkanSegmentItem(
            index = 0,
            count = count,
            headline = stringResource(R.string.home_last_run),
            supporting = stringResource(R.string.home_no_runs),
            leading = { BurkanIconBadge(MaterialSymbols.Outlined.History) },
        )
        return
    }
    BurkanSegment(index = 0, count = count, onClick = onOpenLog) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            // As far from its badge as the rows under it are from theirs.
            horizontalArrangement = Arrangement.spacedBy(RunBadgeGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RunResultBadge(run.result)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val reason = run.failureMessage?.takeIf { showError }
                RunSummary(run, zone, reasonShown = reason != null)
                // Only a run that failed has more to say.
                reason?.let { message ->
                    Text(
                        stringResource(message),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            Icon(
                BurkanIcons.Next,
                contentDescription = stringResource(R.string.home_open_log),
            )
        }
    }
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
    BurkanPreviewTheme(fontScale = LargeFontScale) { ClosingAppsPreview() }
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
    BurkanPreviewTheme(fontScale = LargeFontScale) {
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
    BurkanPreviewTheme(appStyle = AppStyle.OneUi, fontScale = LargeFontScale) {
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
    BurkanPreviewTheme(appStyle = AppStyle.OneUi, fontScale = LargeFontScale) {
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
                finishedRun = failed
            )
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
