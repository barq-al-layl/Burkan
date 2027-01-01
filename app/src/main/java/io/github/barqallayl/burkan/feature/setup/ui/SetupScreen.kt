package io.github.barqallayl.burkan.feature.setup.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.outlined.Battery_charging_full
import com.composables.icons.materialsymbols.outlined.Check
import com.composables.icons.materialsymbols.outlined.Developer_mode
import com.composables.icons.materialsymbols.outlined.Devices
import com.composables.icons.materialsymbols.outlined.Error
import com.composables.icons.materialsymbols.outlined.Key
import com.composables.icons.materialsymbols.outlined.Link
import com.composables.icons.materialsymbols.outlined.More_vert
import com.composables.icons.materialsymbols.outlined.Nearby
import com.composables.icons.materialsymbols.outlined.Notifications
import com.composables.icons.materialsymbols.outlined.Notifications_active
import com.composables.icons.materialsymbols.outlined.Timer_off
import com.composables.icons.materialsymbols.outlined.Wifi
import com.composables.icons.materialsymbols.outlined.Wifi_off
import dev.zacsweers.metrox.viewmodel.metroViewModel
import io.github.barqallayl.burkan.R
import io.github.barqallayl.burkan.core.model.AppError
import io.github.barqallayl.burkan.core.model.ShellBackend
import io.github.barqallayl.burkan.core.model.messageRes
import io.github.barqallayl.burkan.core.navigation.LocalNavigator
import io.github.barqallayl.burkan.core.navigation.PageHost
import io.github.barqallayl.burkan.core.ui.batteryExemptionIntent
import io.github.barqallayl.burkan.core.ui.buildNumberIntent
import io.github.barqallayl.burkan.core.ui.hasSoftwareInformation
import io.github.barqallayl.burkan.core.ui.notificationSettingsIntent
import io.github.barqallayl.burkan.core.ui.openSettings
import io.github.barqallayl.burkan.core.ui.rememberPermissionRequest
import io.github.barqallayl.burkan.core.ui.wirelessDebuggingIntent
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.ThemeMode
import io.github.barqallayl.burkan.designsystem.burkanMotion
import io.github.barqallayl.burkan.designsystem.component.BurkanIconBadge
import io.github.barqallayl.burkan.designsystem.component.BurkanIconButton
import io.github.barqallayl.burkan.designsystem.component.BurkanLoadingIndicator
import io.github.barqallayl.burkan.designsystem.component.BurkanStatusMark
import io.github.barqallayl.burkan.designsystem.component.BurkanTextButton
import io.github.barqallayl.burkan.designsystem.component.Tone
import io.github.barqallayl.burkan.designsystem.illustration.BurkanIllustration
import io.github.barqallayl.burkan.designsystem.illustration.Illustration
import io.github.barqallayl.burkan.designsystem.illustration.illustrationSize
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreview
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreviewTheme
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreviewWrapper
import io.github.barqallayl.burkan.designsystem.preview.LARGE_FONT_SCALE
import io.github.barqallayl.burkan.feature.connection.data.PairingStatus
import io.github.barqallayl.burkan.feature.connection.data.shizukuAppPackage
import io.github.barqallayl.burkan.feature.connection.model.ConnectionError
import io.github.barqallayl.burkan.feature.connection.model.PairingError
import io.github.barqallayl.burkan.feature.connection.rememberLocalNetworkRequest
import io.github.barqallayl.burkan.feature.settings.model.About
import io.github.barqallayl.burkan.feature.settings.ui.openIfPossible
import io.github.barqallayl.burkan.feature.setup.model.SetupError
import io.github.barqallayl.burkan.feature.setup.model.SetupStep
import io.github.barqallayl.burkan.feature.setup.model.page
import io.github.barqallayl.burkan.feature.setup.model.pagesFor
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@Composable
fun SetupScreen() {
    val viewModel = metroViewModel<SetupViewModel>()
    val state by viewModel.collectAsState()
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    // Refused twice, Android no longer asks: the app's notification settings open instead, and the step is checked
    // again on the way back.
    var needsSettings by rememberSaveable { mutableStateOf(false) }
    val requestNotifications = rememberPermissionRequest(
        permission = Manifest.permission.POST_NOTIFICATIONS,
        settingsIntent = { notificationSettingsIntent(it) },
        onResult = { viewModel.refresh() },
        onSettingsRequired = { needsSettings = true },
    )
    val requestLocalNetwork = rememberLocalNetworkRequest(viewModel::onLocalNetworkResult)
    // Most steps are done in Settings, so every return to the app re-checks them.
    LifecycleResumeEffect(viewModel) {
        viewModel.onResume()
        onPauseOrDispose { }
    }
    viewModel.collectSideEffect { effect ->
        when (effect) {
            SetupSideEffect.RequestNotificationPermission -> {
                if (needsSettings) context.openSettings(notificationSettingsIntent(context)) else requestNotifications()
            }

            SetupSideEffect.RequestLocalNetworkPermission -> requestLocalNetwork()

            SetupSideEffect.OpenAboutPhone -> context.openSettings(buildNumberIntent())
            SetupSideEffect.OpenDeveloperOptions -> context.openSettings(wirelessDebuggingIntent())
            SetupSideEffect.OpenShizuku -> openShizuku(context)
            // A dialog over this screen rather than a screen of Settings, so it stays in the app's own window.
            SetupSideEffect.RequestBatteryExemption -> try {
                context.startActivity(batteryExemptionIntent(context))
            } catch (_: ActivityNotFoundException) {
                context.openSettings(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            }
        }
    }
    SetupContent(
        state = state,
        // Back to the choice of connection or to Welcome while getting started; after "Redo setup" there is nothing
        // behind Setup, and no arrow.
        onBack = if (navigator.canPop) navigator::pop else null,
        notificationSettings = needsSettings,
        onAction = viewModel::onAction,
        onPass = viewModel::passStep,
        onSwitchBackend = viewModel::switchShellBackend,
        onApplyFirst = viewModel::applyFirst,
        onSkipFirstApply = viewModel::skipFirstApply,
    )
}

/** Shizuku's own app, or where to get it when the phone has none. */
private fun openShizuku(context: Context) {
    val intent = shizukuAppPackage(context.packageManager)
        ?.let { context.packageManager.getLaunchIntentForPackage(it.value) }
        ?: Intent(Intent.ACTION_VIEW, SHIZUKU_DOWNLOAD_URL.toUri())
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // A phone with nothing to open the page with: the step stays as it is.
    }
}

private const val SHIZUKU_DOWNLOAD_URL = "https://shizuku.rikka.app/download/"

/**
 * Setup, one step to a page, as Material's own setup flows go: the page says what to do and where, its action is
 * docked at its foot, and once the step is done it shows its tick for a moment and the next page slides in. Back
 * goes to the page before, to look at it again, drawing it in with the gesture; from the first, to the screen before
 * setup. Finishing has no page:
 * it is the end of pairing's, or Shizuku's. Once every step is done, the last page offers the First apply.
 */
@Composable
internal fun SetupContent(
    state: SetupState,
    onAction: (SetupStep) -> Unit,
    onPass: (SetupStep) -> Unit,
    onSwitchBackend: (ShellBackend) -> Unit,
    onApplyFirst: () -> Unit,
    onSkipFirstApply: () -> Unit,
    onBack: (() -> Unit)? = null,
    reviewing: Int? = null,
    notificationSettings: Boolean = false,
    softwareInformation: Boolean = hasSoftwareInformation,
) {
    val done = state.done
    if (done == null) {
        GettingStartedFrame(onBack = onBack) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { BurkanLoadingIndicator() }
        }
        return
    }
    val pages = pagesFor(state.backend)
    val currentIndex = state.current?.page(state.backend)?.let(pages::indexOf) ?: pages.size
    // A page gone back to. It is forgotten once the steps change under it, as when the other connection is chosen.
    var viewing by rememberSaveable(state.backend) { mutableStateOf(reviewing) }
    val shown = viewing?.takeIf { it < currentIndex } ?: currentIndex
    val complete = shown == pages.size
    val canGoBackAPage = shown > 0 && !complete
    val backAPage = { viewing = shown - 1 }
    GettingStartedFrame(
        onBack = if (canGoBackAPage) backAPage else onBack,
        progress = if (complete) null else StepProgress(step = shown + 1, count = pages.size, done = currentIndex),
        // The connection is a choice, and setup does not reach Settings, so it can be made again here for as long
        // as there are steps to go.
        actions = { if (!complete) SetupMenu(state.backend, onSwitchBackend) },
    ) {
        PageHost(shown = shown, canGoBack = canGoBackAPage, onBack = { viewing = it }) { index, isShown ->
            // Each page paints the frame's background, so a page sliding over another hides the one beneath.
            Box(
                Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
            ) {
                when {
                    index >= pages.size -> CompletePage(onApplyFirst, onSkipFirstApply)
                    index < currentIndex -> DonePage(
                        step = pages[index],
                        isUntestedModel = state.isUntestedModel,
                        // Only a page being gone back to offers the way on, already while the back gesture draws it in: one
                        // just finished slides away by itself.
                        onNext = if (isShown) {
                            { viewing = (index + 1).takeIf { it < currentIndex } }
                        } else {
                            null
                        },
                    )

                    else -> StepPage(pages[index], state, onAction, onPass, notificationSettings, softwareInformation)
                }
            }
        }
    }
}

/** The other way to connect, offered from the bar's menu: a choice most people never need, out of the way. */
@Composable
private fun SetupMenu(backend: ShellBackend, onSwitch: (ShellBackend) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        BurkanIconButton(MaterialSymbols.Outlined.More_vert, stringResource(R.string.setup_more), { open = true })
        DropdownMenuPopup(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuGroup(shapes = MenuDefaults.groupShape(0, 1)) {
                val shizuku = backend == ShellBackend.Shizuku
                DropdownMenuItem(
                    onClick = {
                        open = false
                        onSwitch(backend.other)
                    },
                    text = {
                        Text(
                            stringResource(
                                if (shizuku) {
                                    R.string.setup_use_wireless_debugging_instead
                                } else {
                                    R.string.setup_use_shizuku_instead
                                },
                            ),
                        )
                    },
                    shape = MenuDefaults.itemShape(0, 1).shape,
                    leadingIcon = {
                        Icon(
                            if (shizuku) MaterialSymbols.Outlined.Wifi else MaterialSymbols.Outlined.Key,
                            contentDescription = null,
                        )
                    },
                )
            }
        }
    }
}

/**
 * The page of the step to do now. Its mark turns into a tick once the step is done, with a line saying what was
 * found, and the next page follows by itself. Pairing's and Shizuku's page then goes on to Finishing, the app's own
 * work: it says it is connecting, and offers to try again if that fails.
 */
@Composable
private fun StepPage(
    step: SetupStep,
    state: SetupState,
    onAction: (SetupStep) -> Unit,
    onPass: (SetupStep) -> Unit,
    notificationSettings: Boolean,
    softwareInformation: Boolean,
) {
    val finishing = state.current == SetupStep.Finishing
    val note = state.note(step, finishing)
    // Settings is behind the user once the step is met, once Finishing has it, and once the code is in.
    val showsGuide = !finishing && !state.isCurrentMet &&
        !(step == SetupStep.Pair && (state.pairing == PairingStatus.Pairing || state.pairing == PairingStatus.Paired))
    val mark = when {
        state.isCurrentMet -> MarkState.Done
        note is Note.Failed -> MarkState.Failed
        showsGuide && step.picture != null -> MarkState.Prompt
        else -> MarkState.Doing
    }
    val (primary, secondary) = state.dock(step, finishing)
    val active = if (finishing) SetupStep.Finishing else step
    val title = if (state.isCurrentMet) active.met else active.title
    val act = { onAction(active) }
    GettingStartedPage(
        dock = {
            PageDock(
                primary = primary?.let {
                    if (notificationSettings && step == SetupStep.Notifications) {
                        stringResource(R.string.setup_notification_settings)
                    } else {
                        stringResource(it)
                    }
                },
                onPrimary = act,
                secondary = secondary?.let { stringResource(it) },
                // The way past the step, not a choice as good as doing it: it stays the quiet one.
                onSecondary = { onPass(step) },
                secondaryQuiet = true,
            )
        },
    ) {
        PageHeader(
            icon = { StepMark(step, mark) },
            title = stringResource(title),
            text = if (showsGuide) step.text(state.backend)?.let { stringResource(it) } else null,
        )
        val motion = burkanMotion
        // Said before the user goes to Settings and finds the switch greyed out.
        AnimatedVisibility(
            visible = state.isWifiMissing,
            enter = motion.expandInPlace(),
            exit = motion.shrinkInPlace(),
        ) {
            PageNote(
                icon = { NoteIcon(MaterialSymbols.Outlined.Wifi_off, MaterialTheme.colorScheme.error) },
                text = stringResource(R.string.setup_no_wifi),
            )
        }
        // Said before Android asks: its question speaks of the position of other devices, and Burkan wants none of
        // that.
        AnimatedVisibility(
            visible = state.asksForNearbyDevices && !state.isWifiMissing,
            enter = motion.expandInPlace(),
            exit = motion.shrinkInPlace(),
        ) {
            GuideHint(MaterialSymbols.Outlined.Nearby, stringResource(R.string.setup_pair_nearby))
        }
        // What the step found, or the work under way: each gives way to the next, and is read out as it comes.
        AnimatedContent(
            targetState = note,
            transitionSpec = {
                fadeIn(motion.appear()) togetherWith fadeOut(motion.vanish()) using
                    SizeTransform(clip = false) { _, _ -> motion.move() }
            },
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            label = "step note",
        ) { shownNote -> StepNote(shownNote) }
        // Where to go in Settings, while there is still something to do there.
        AnimatedVisibility(visible = showsGuide, enter = motion.expandInPlace(), exit = motion.shrinkInPlace()) {
            Column(verticalArrangement = Arrangement.spacedBy(GroupGapSmall)) {
                StepGuide(step, softwareInformation, onOpen = act)
            }
        }
        // Said once, on the first page, before anything is asked for; the report link stays in Settings › About.
        if (step == SetupStep.Notifications && state.isUntestedModel) OtherModelNotice()
    }
}

/** The space between the parts of a step's guide. */
private val GroupGapSmall = 12.dp

/**
 * The way through Settings to the row a step is done on, and the help for when it is not where it should be. Its rows
 * are a way in too: [onOpen] opens Settings where the docked action does.
 */
@Composable
private fun StepGuide(step: SetupStep, softwareInformation: Boolean, onOpen: () -> Unit) {
    when (step) {
        SetupStep.DeveloperOptions -> {
            SettingsPath(
                rows = listOfNotNull(
                    stringResource(R.string.setup_path_settings),
                    stringResource(R.string.setup_path_about_phone),
                    if (softwareInformation) stringResource(R.string.setup_path_software_information) else null,
                ),
                target = stringResource(R.string.setup_path_build_number),
                act = stringResource(R.string.setup_path_build_number_tap),
                onClick = onOpen,
            )
            FindHelp(stringResource(R.string.setup_developer_options_help))
            GuideHint(MaterialSymbols.Outlined.Notifications, stringResource(R.string.setup_guide_hint))
        }

        SetupStep.WirelessDebugging -> {
            SettingsPath(
                rows = listOf(
                    stringResource(R.string.setup_path_settings),
                    stringResource(R.string.setup_path_developer_options),
                ),
                target = stringResource(R.string.setup_path_wireless_debugging),
                act = stringResource(R.string.setup_path_wireless_debugging_tap),
                onClick = onOpen,
            )
            GuideHint(MaterialSymbols.Outlined.Notifications, stringResource(R.string.setup_guide_hint))
            FindHelp(stringResource(R.string.setup_wireless_debugging_help))
        }

        SetupStep.Pair -> {
            SettingsPath(
                rows = listOf(
                    stringResource(R.string.setup_path_developer_options),
                    stringResource(R.string.setup_path_wireless_debugging),
                ),
                target = stringResource(R.string.setup_path_pair),
                act = stringResource(R.string.setup_path_pair_tap),
                onClick = onOpen,
            )
            FindHelp(stringResource(R.string.setup_pair_help))
        }

        else -> Unit
    }
}

/**
 * What to expect on the way: that the instructions go along in a notification, or that Android asks something first.
 */
@Composable
private fun GuideHint(icon: ImageVector, text: String) {
    Row(
        modifier = Modifier.padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Where a step stands, as its mark shows it. */
private enum class MarkState { Prompt, Doing, Done, Failed }

private val SetupStep.picture: Illustration?
    get() = when (this) {
        SetupStep.Notifications -> Illustration.Notifications
        SetupStep.DeveloperOptions -> Illustration.DeveloperOptions
        SetupStep.WirelessDebugging -> Illustration.Wireless
        SetupStep.Pair -> Illustration.Pair
        SetupStep.KeepPairing -> Illustration.KeepPaired
        SetupStep.Battery -> Illustration.Restart
        SetupStep.Shizuku, SetupStep.Finishing -> null
    }

/** Keep the heading in place as the prompt gives way to a working mark, a failure or the tick. */
@Composable
private fun StepMark(step: SetupStep, state: MarkState) {
    val motion = burkanMotion
    val doneLabel = stringResource(R.string.setup_step_done)
    val picture = step.picture
    val room = when (picture) {
        null -> PageMarkSize
        Illustration.Notifications, Illustration.KeepPaired, Illustration.Restart -> illustrationSize(140.dp, 84.dp)
        else -> illustrationSize(96.dp, PageMarkSize)
    }
    AnimatedContent(
        targetState = state,
        transitionSpec = { motion.swapInPlace() },
        label = "step mark",
    ) { mark ->
        Box(Modifier.size(room), contentAlignment = Alignment.CenterStart) {
            when {
                mark == MarkState.Done -> BurkanStatusMark(
                    MaterialSymbols.Outlined.Check,
                    tone = Tone.Good,
                    size = PageMarkSize,
                    contentDescription = doneLabel,
                    shape = MaterialShapes.SoftBurst,
                )
                mark == MarkState.Prompt && picture != null -> BurkanIllustration(picture, room, inLine = true)
                else -> BurkanIconBadge(
                    step.icon,
                    tone = if (mark == MarkState.Failed) Tone.Bad else Tone.Accent,
                    size = PageMarkSize,
                    shape = MaterialShapes.Cookie9Sided,
                )
            }
        }
    }
}

/** What a step's page says under its text, as the step goes. */
private sealed interface Note {
    data object None : Note

    /** The app at work: connecting, pairing. */
    data class Working(@param:StringRes val text: Int) : Note

    /** The app waiting for the user to do something, which nothing spins for. */
    data class Waiting(@param:StringRes val text: Int) : Note
    data class Failed(val error: AppError) : Note
}

private fun SetupState.note(step: SetupStep, finishing: Boolean): Note = when {
    isCurrentMet -> Note.None
    finishing -> when {
        failure != null -> Note.Failed(failure)
        else -> Note.Working(R.string.setup_finishing_in_progress)
    }

    step == SetupStep.Pair -> when (val status = pairing) {
        is PairingStatus.Failed -> Note.Failed(status.error)
        PairingStatus.WaitingForCode -> Note.Waiting(R.string.setup_pair_waiting)
        PairingStatus.Pairing, PairingStatus.Paired -> Note.Working(R.string.setup_pair_in_progress)
        PairingStatus.Idle -> Note.None
    }

    else -> Note.None
}

/**
 * The page's docked actions, as labels: the primary, and the quiet one beside it. None while the step works or shows
 * its tick: there is nothing to press then.
 */
private fun SetupState.dock(step: SetupStep, finishing: Boolean): Pair<Int?, Int?> = when {
    finishing -> (if (failure != null) R.string.setup_try_again else null) to null
    isCurrentMet -> null to null
    step == SetupStep.Pair -> when (pairing) {
        is PairingStatus.Failed -> R.string.setup_try_again
        // Back in the app with the dialog closed, it is opened again from here.
        PairingStatus.Idle, PairingStatus.WaitingForCode -> R.string.setup_pair_open_action
        PairingStatus.Pairing, PairingStatus.Paired -> null
    } to null

    step == SetupStep.KeepPairing -> R.string.pairing_limit_action to R.string.setup_skip
    step == SetupStep.Battery -> R.string.setup_battery_action to R.string.setup_skip
    step == SetupStep.DeveloperOptions -> step.action(this) to R.string.setup_already_on
    // Without Wi-Fi it cannot be on.
    step == SetupStep.WirelessDebugging && !isWifiMissing -> step.action(this) to R.string.setup_already_on
    else -> step.action(this) to null
}

@Composable
private fun StepNote(note: Note) {
    when (note) {
        Note.None -> Unit

        is Note.Waiting -> PageNote(
            icon = { NoteIcon(MaterialSymbols.Outlined.Notifications_active) },
            text = stringResource(note.text),
        )

        is Note.Working -> PageNote(
            icon = { BurkanLoadingIndicator(modifier = Modifier.size(32.dp)) },
            text = stringResource(note.text),
        )

        is Note.Failed -> PageNote(
            icon = { NoteIcon(MaterialSymbols.Outlined.Error, MaterialTheme.colorScheme.error) },
            text = stringResource(note.error.messageRes()),
            color = MaterialTheme.colorScheme.error,
        )
    }
}

/**
 * A completed page shows its result. Only a page reached with Back offers [onNext]: it is null on a page that is only
 * passing by on its way out, which then leaves as it was when ticked.
 */
@Composable
private fun DonePage(step: SetupStep, isUntestedModel: Boolean, onNext: (() -> Unit)?) {
    GettingStartedPage(
        dock = {
            PageDock(
                primary = onNext?.let { stringResource(R.string.setup_next) },
                onPrimary = { onNext?.invoke() },
            )
        },
    ) {
        // Pairing's and Shizuku's page ended on Finishing, and keeps the words it ended on.
        val ended = if (step == SetupStep.Pair || step == SetupStep.Shizuku) SetupStep.Finishing else step
        PageHeader(
            icon = { StepMark(step, MarkState.Done) },
            title = stringResource(ended.met),
        )
        if (step == SetupStep.Notifications && isUntestedModel) OtherModelNotice()
    }
}

/**
 * The end of setup: Burkan applies by itself from the next restart, and can apply now. Said before the tap, since
 * applying restarts System UI and locks the screen once.
 */
@Composable
private fun CompletePage(onApply: () -> Unit, onLater: () -> Unit) {
    GettingStartedPage(
        dock = {
            PageDock(
                primary = stringResource(R.string.setup_first_apply_action),
                onPrimary = onApply,
                secondary = stringResource(R.string.setup_first_apply_later),
                onSecondary = onLater,
            )
        },
    ) {
        PageHeader(
            icon = { BurkanIllustration(Illustration.Ready, illustrationSize(140.dp, 96.dp), inLine = true) },
            title = stringResource(R.string.setup_complete_title),
            text = stringResource(R.string.setup_first_apply_text),
        )
    }
}

/**
 * For a phone outside the S23 family: an invitation to try it and say how it went, in the page's own quiet colours,
 * not a warning. Owners of other phones are who the report link is for.
 */
@Composable
private fun OtherModelNotice() {
    val uriHandler = LocalUriHandler.current
    Row(
        modifier = Modifier.padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            MaterialSymbols.Outlined.Devices,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                stringResource(R.string.setup_other_model),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            BurkanTextButton(
                onClick = { uriHandler.openIfPossible(About.REPORT_URL) },
                // Level with the text above it, not with the button's own padding.
                modifier = Modifier.offset(x = (-12).dp),
            ) {
                Text(stringResource(R.string.setup_report_problem))
            }
        }
    }
}

private val SetupStep.icon: ImageVector
    get() = when (this) {
        SetupStep.Notifications -> MaterialSymbols.Outlined.Notifications
        SetupStep.DeveloperOptions -> MaterialSymbols.Outlined.Developer_mode
        SetupStep.WirelessDebugging -> MaterialSymbols.Outlined.Wifi
        SetupStep.Pair, SetupStep.Finishing -> MaterialSymbols.Outlined.Link
        SetupStep.KeepPairing -> MaterialSymbols.Outlined.Timer_off
        SetupStep.Battery -> MaterialSymbols.Outlined.Battery_charging_full
        SetupStep.Shizuku -> MaterialSymbols.Outlined.Key
    }

private val SetupStep.title: Int
    get() = when (this) {
        SetupStep.Notifications -> R.string.setup_notifications_title
        SetupStep.DeveloperOptions -> R.string.setup_developer_options_title
        SetupStep.WirelessDebugging -> R.string.setup_wireless_debugging_title
        SetupStep.Pair -> R.string.setup_pair_title
        SetupStep.Finishing -> R.string.setup_finishing_title
        SetupStep.KeepPairing -> R.string.setup_keep_pairing_title
        SetupStep.Battery -> R.string.setup_battery_title
        SetupStep.Shizuku -> R.string.setup_shizuku_title
    }

/**
 * What a step asks, which for notifications is told differently when Shizuku is the connection. Steps done in Settings
 * say only what to do there: the rows under the text show the way.
 */
private fun SetupStep.text(backend: ShellBackend): Int? = when (this) {
    // Pairing, which Shizuku does without, is what the notification is first needed for.
    SetupStep.Notifications -> when (backend) {
        ShellBackend.Shizuku -> R.string.setup_notifications_shizuku_text
        ShellBackend.WirelessDebugging -> R.string.setup_notifications_text
    }
    SetupStep.DeveloperOptions -> null // The highlighted Build number row already says how many times to tap.
    SetupStep.WirelessDebugging -> R.string.setup_wireless_debugging_short
    SetupStep.Pair, SetupStep.Finishing -> R.string.setup_pair_text
    SetupStep.KeepPairing -> R.string.pairing_limit_text
    SetupStep.Battery -> R.string.setup_battery_text
    SetupStep.Shizuku -> R.string.setup_shizuku_text
}

/** What a step's check found when it passes. */
private val SetupStep.met: Int
    get() = when (this) {
        SetupStep.Notifications -> R.string.setup_notifications_met
        SetupStep.DeveloperOptions -> R.string.setup_developer_options_met
        SetupStep.WirelessDebugging -> R.string.setup_wireless_debugging_met
        SetupStep.Pair -> R.string.setup_pair_met
        SetupStep.Finishing -> R.string.setup_finishing_met
        SetupStep.KeepPairing -> R.string.setup_keep_pairing_met
        SetupStep.Battery -> R.string.setup_battery_met
        SetupStep.Shizuku -> R.string.setup_shizuku_met
    }

/** The single action of a step that has one button; Pair, KeepPairing and Battery build their own. */
private fun SetupStep.action(state: SetupState): Int = when (this) {
    SetupStep.Notifications -> R.string.setup_notifications_action
    SetupStep.DeveloperOptions -> R.string.setup_developer_options_action
    // Shizuku is started in its own app; once it runs, what is left is to allow Burkan. A phone without it is
    // sent to where it comes from, and the button says so.
    SetupStep.Shizuku -> when {
        state.isShizukuRunning -> R.string.setup_shizuku_allow_action
        state.isShizukuInstalled -> R.string.setup_shizuku_open_action
        else -> R.string.setup_shizuku_get_action
    }
    else -> R.string.setup_wireless_debugging_action
}

private fun sample(
    current: SetupStep,
    pairing: PairingStatus = PairingStatus.Idle,
    isConnecting: Boolean = false,
    failure: AppError? = null,
    isUntestedModel: Boolean = false,
    isMet: Boolean = false,
    isWifiMissing: Boolean = false,
) = SetupState(
    done = SetupStep.entries.takeWhile { it != current }.toSet(),
    isCurrentMet = isMet,
    isWifiMissing = isWifiMissing,
    pairing = pairing,
    isConnecting = isConnecting,
    failure = failure,
    isUntestedModel = isUntestedModel,
)

@Composable
private fun SetupPreviewContent(state: SetupState, reviewing: Int? = null) {
    SetupContent(
        state = state,
        onAction = {},
        onPass = {},
        onSwitchBackend = {},
        onApplyFirst = {},
        onSkipFirstApply = {},
        onBack = {},
        reviewing = reviewing,
        softwareInformation = true,
    )
}

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun SetupLoadingPreview() = SetupPreviewContent(SetupState())

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun SetupNotificationsPreview() = SetupPreviewContent(sample(SetupStep.Notifications))

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun SetupNotificationsMetPreview() = SetupPreviewContent(sample(SetupStep.Notifications, isMet = true))

/** With Shizuku, the first step says what notifications are for without a pairing. */
@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun SetupNotificationsShizukuPreview() =
    SetupPreviewContent(sample(SetupStep.Notifications).copy(backend = ShellBackend.Shizuku))

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun SetupUntestedModelPreview() =
    SetupPreviewContent(sample(SetupStep.Notifications, isUntestedModel = true))

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun SetupDeveloperOptionsPreview() = SetupPreviewContent(sample(SetupStep.DeveloperOptions))

/** A finished step gone back to: its tick, and the way on. */
@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun SetupDeveloperOptionsReviewPreview() =
    SetupPreviewContent(sample(SetupStep.Pair), reviewing = SetupStep.DeveloperOptions.ordinal)

@Preview(showBackground = true, widthDp = 320, heightDp = 640)
@Composable
private fun SetupReviewOneUiLargeTextPreview() {
    BurkanPreviewTheme(appStyle = AppStyle.OneUi, fontScale = 2f) {
        SetupPreviewContent(sample(SetupStep.Pair), reviewing = SetupStep.DeveloperOptions.ordinal)
    }
}

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun SetupWirelessDebuggingPreview() =
    SetupPreviewContent(sample(SetupStep.WirelessDebugging))

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun SetupWirelessDebuggingNoWifiPreview() =
    SetupPreviewContent(sample(SetupStep.WirelessDebugging, isWifiMissing = true))

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun SetupPairPreview() = SetupPreviewContent(sample(SetupStep.Pair))

/** From Android 17 on, before its question about nearby devices. */
@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun SetupPairNearbyPreview() =
    SetupPreviewContent(sample(SetupStep.Pair).copy(asksForNearbyDevices = true))

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun SetupPairWaitingPreview() =
    SetupPreviewContent(sample(SetupStep.Pair, pairing = PairingStatus.WaitingForCode))

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun SetupPairInProgressPreview() =
    SetupPreviewContent(sample(SetupStep.Pair, pairing = PairingStatus.Pairing))

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun SetupPairWrongCodePreview() =
    SetupPreviewContent(sample(SetupStep.Pair, pairing = PairingStatus.Failed(PairingError.WrongCode)))

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun SetupPairDialogClosedPreview() =
    SetupPreviewContent(sample(SetupStep.Pair, pairing = PairingStatus.Failed(PairingError.DialogClosed)))

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun SetupPairTimedOutPreview() =
    SetupPreviewContent(sample(SetupStep.Pair, pairing = PairingStatus.Failed(PairingError.TimedOut)))

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun SetupFinishingPreview() =
    SetupPreviewContent(sample(SetupStep.Finishing, isConnecting = true))

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun SetupFinishingMetPreview() = SetupPreviewContent(sample(SetupStep.Finishing, isMet = true))

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun SetupFinishingNoWifiPreview() =
    SetupPreviewContent(sample(SetupStep.Finishing, failure = ConnectionError.NoWifi))

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun SetupFinishingRefusedPreview() =
    SetupPreviewContent(sample(SetupStep.Finishing, failure = ConnectionError.WirelessDebuggingRefused))

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun SetupGrantFailedPreview() =
    SetupPreviewContent(sample(SetupStep.Finishing, failure = SetupError.GrantFailed))

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun SetupKeepPairingPreview() = SetupPreviewContent(sample(SetupStep.KeepPairing))

@Preview(showBackground = true, widthDp = 320, heightDp = 640)
@Composable
private fun SetupKeepPairingOneUiLargeTextPreview() {
    BurkanPreviewTheme(appStyle = AppStyle.OneUi, fontScale = 2f) {
        SetupPreviewContent(sample(SetupStep.KeepPairing))
    }
}

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun SetupBatteryPreview() = SetupPreviewContent(sample(SetupStep.Battery))

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun SetupFirstApplyPreview() =
    SetupPreviewContent(
        SetupState(
            done = SetupStep.entries.filter { it != SetupStep.Shizuku }.toSet(),
            isFirstApplyPending = true,
        ),
    )

@BurkanPreview
@Composable
private fun SetupFirstApplyOneUiDarkPreview() {
    BurkanPreviewTheme(themeMode = ThemeMode.Dark, appStyle = AppStyle.OneUi) {
        SetupPreviewContent(
            SetupState(
                done = SetupStep.entries.filter { it != SetupStep.Shizuku }.toSet(),
                isFirstApplyPending = true,
            ),
        )
    }
}

@BurkanPreview
@Composable
private fun SetupPairDarkPreview() {
    BurkanPreviewTheme(themeMode = ThemeMode.Dark) { SetupPreviewContent(sample(SetupStep.Pair)) }
}

@BurkanPreview
@Composable
private fun SetupPairOneUiDarkPreview() {
    BurkanPreviewTheme(themeMode = ThemeMode.Dark, appStyle = AppStyle.OneUi) {
        SetupPreviewContent(sample(SetupStep.Pair))
    }
}

@BurkanPreview
@Composable
private fun SetupPairWrongCodeDarkPreview() {
    BurkanPreviewTheme(themeMode = ThemeMode.Dark) {
        SetupPreviewContent(sample(SetupStep.Pair, pairing = PairingStatus.Failed(PairingError.WrongCode)))
    }
}

@BurkanPreview
@Composable
private fun SetupBatteryLargeTextPreview() {
    BurkanPreviewTheme(fontScale = LARGE_FONT_SCALE) {
        SetupPreviewContent(sample(SetupStep.Battery))
    }
}

@BurkanPreview
@Composable
private fun SetupDeveloperOptionsLargeTextPreview() {
    BurkanPreviewTheme(fontScale = LARGE_FONT_SCALE) {
        SetupPreviewContent(sample(SetupStep.DeveloperOptions, isUntestedModel = true))
    }
}
