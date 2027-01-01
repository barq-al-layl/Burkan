package io.github.barqallayl.burkan.feature.status.ui

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import co.touchlab.kermit.Logger
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import io.github.barqallayl.burkan.core.model.AppError
import io.github.barqallayl.burkan.core.model.Renderer
import io.github.barqallayl.burkan.core.model.RendererStatus
import io.github.barqallayl.burkan.core.model.UnexpectedError
import io.github.barqallayl.burkan.core.model.settingsPage
import io.github.barqallayl.burkan.core.shell.PackageName
import io.github.barqallayl.burkan.core.store.SettingsStore
import io.github.barqallayl.burkan.core.store.UserSettings
import io.github.barqallayl.burkan.feature.apply.ApplyLauncher
import io.github.barqallayl.burkan.feature.apply.data.ApplyController
import io.github.barqallayl.burkan.feature.apply.data.ApplyRunState
import io.github.barqallayl.burkan.feature.apply.data.AutoApply
import io.github.barqallayl.burkan.feature.apply.data.AutoApplyStorage
import io.github.barqallayl.burkan.feature.apply.data.RunPhase
import io.github.barqallayl.burkan.feature.apply.model.ApplyKind
import io.github.barqallayl.burkan.feature.apply.model.AutoApplyState
import io.github.barqallayl.burkan.feature.apply.model.RestartScope
import io.github.barqallayl.burkan.feature.apply.model.RestoredSetting
import io.github.barqallayl.burkan.feature.apply.model.StepKind
import io.github.barqallayl.burkan.feature.apply.model.WaitReason
import io.github.barqallayl.burkan.feature.log.data.RunLogStore
import io.github.barqallayl.burkan.feature.log.model.RunLogEntry
import io.github.barqallayl.burkan.feature.log.model.RunResult
import io.github.barqallayl.burkan.feature.settings.data.AppIcons
import io.github.barqallayl.burkan.feature.status.data.StatusRepository
import io.github.barqallayl.burkan.feature.status.model.BehindApp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** The status as last read. A refresh keeps showing the previous one until the new one arrives. */
sealed interface StatusState {
    data object Loading : StatusState
    data class Loaded(val status: RendererStatus) : StatusState
    data class Failed(val error: AppError) : StatusState
}

/** [statusReadAt] is when [status] was read, so a resume shortly after does not connect again. */
@Immutable
data class HomeState(
    val status: StatusState = StatusState.Loading,
    val statusReadAt: Instant? = null,
    val isRefreshing: Boolean = false,
    val lastRun: RunLogEntry? = null,
    val run: ApplyRunState = ApplyRunState.Idle,
    /**
     * What the run now under way has done so far, in order, ending with what it is doing. It is kept after the run
     * ends, with [finishedRun], until the user has looked at it and says so.
     */
    val runSteps: List<RunPhase> = emptyList(),
    /** How the run in [runSteps] ended. Null while it is under way. */
    val finishedRun: RunLogEntry? = null,
    val isConfirmingApply: Boolean = false,
    val isConfirmingFullApply: Boolean = false,
    /** How many apps the full apply being confirmed restarts. Every app, each time, until the user picks fewer. */
    val restartScope: RestartScope = RestartScope.All,
    /** What the automatic apply after a restart is waiting for, if anything. */
    val waitingFor: WaitReason? = null,
    /** The run after a restart left System UI for the next time the phone locks. */
    val systemUiAtNextLock: Boolean = false,
    /** Whether Vulkan is applied by itself after a restart. Null until the settings are read. */
    val applyOnBoot: Boolean? = null,
    /** How many apps the user has chosen never to restart. */
    val keptCount: Int = 0,
    /**
     * The open apps still on the renderer new apps no longer get. Null until they are read, which follows the
     * status, and when the phone could not be asked.
     */
    val behind: List<BehindApp>? = null,
    /** The open apps are being asked about. With [behind] null and this false, they could not be read. */
    val isCheckingBehind: Boolean = false,
    val isShowingBehind: Boolean = false,
    /** The app just kept from the list of apps behind, while keeping it can still be undone. */
    val justKept: BehindApp? = null,
    val isConfirmingRevert: Boolean = false,
    /**
     * Android ends a pairing 7 days after it was made, however often Burkan connects, and that limit is on. Read with
     * the status, since Developer options puts the limit back when they are turned off.
     */
    val pairingCanLapse: Boolean = false,
)

sealed interface HomeSideEffect {
    data object OpenLog : HomeSideEffect
    data object OpenSettings : HomeSideEffect
    data object OpenExclusions : HomeSideEffect
    data object OpenDeveloperOptions : HomeSideEffect

    /** Android's keyboard picker, where the default keyboard is chosen. */
    data object ChooseKeyboard : HomeSideEffect

    /** The page of Android's Settings named by [page], an intent action. */
    data class OpenSetting(val page: String) : HomeSideEffect
}

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class HomeViewModel(
    private val statusRepository: StatusRepository,
    private val controller: ApplyController,
    private val launcher: ApplyLauncher,
    private val runLog: RunLogStore,
    private val autoApply: AutoApplyStorage,
    private val applyAfterRestart: AutoApply,
    private val settings: SettingsStore,
    private val clock: Clock,
    private val icons: AppIcons,
) : OrbitContainerHost<HomeState, HomeState, HomeSideEffect>, ViewModel() {

    override val container = orbitContainer<HomeState, HomeSideEffect>(
        HomeState(
            lastRun = runLog.log.value?.runs?.firstOrNull(),
            applyOnBoot = settings.settings.value?.applyOnBoot,
            keptCount = settings.settings.value?.exclusions?.size ?: 0,
        ),
    ) {
        // A full apply that died with the app's process left settings changed. They go back now the app is open.
        controller.putBackInterrupted()
        var logRead = false
        var lockWaitArmed = false
        combine(
            runLog.log.filterNotNull(),
            controller.state,
            autoApply.state,
            settings.settings,
        ) { log, run, auto, user ->
            Inputs(log.runs.firstOrNull(), run, auto, user)
        }.collect { (lastRun, run, auto, user) ->
            // Every run that ends adds to the log, so a new entry means a run has finished.
            val runFinished = logRead && lastRun != state.lastRun
            logRead = true
            reduce {
                state.copy(
                    lastRun = lastRun,
                    run = run,
                    runSteps = state.runSteps.followedBy(run, wasRunning = state.run is ApplyRunState.Running),
                    finishedRun = when {
                        run is ApplyRunState.Running -> null
                        runFinished && state.runSteps.isNotEmpty() -> lastRun
                        else -> state.finishedRun
                    },
                    waitingFor = auto.waitingFor,
                    systemUiAtNextLock = auto.systemUiAtNextLock,
                    applyOnBoot = user?.applyOnBoot,
                    keptCount = user?.exclusions?.size ?: 0,
                )
            }
            // The service waits for the lock while it lives. If the process has gone since, wait again from here.
            if (auto.systemUiAtNextLock && !lockWaitArmed) launcher.awaitLock()
            lockWaitArmed = auto.systemUiAtNextLock
            if (runFinished && lastRun != null) showRunResult(lastRun)
        }
    }

    /**
     * Whether the screen last went away for another of the app's screens. While the user stays among them nothing
     * else starts or restarts, so the status read before still holds, however long ago that was.
     */
    @Volatile
    private var backFromOwnScreen = false

    /**
     * Called when the screen resumes. Reads the status unless it was read moments ago, or the user is only back
     * from another of the app's screens: each read is a new connection, and each new connection drops the
     * system's notification over the top bar, just where the user reaches for Log and Settings.
     */
    fun onResume(): Job = intent {
        val readAt = state.statusReadAt
        val fresh = state.status is StatusState.Loaded && readAt != null &&
            (backFromOwnScreen || clock.now() - readAt < FRESH_FOR)
        backFromOwnScreen = false
        if (fresh) {
            // The limit is read without a connection, and the user may be back from changing it.
            val pairingCanLapse = statusRepository.pairingCanLapse()
            reduce { state.copy(pairingCanLapse = pairingCanLapse) }
        } else {
            refresh().join()
        }
    }

    /**
     * The screen is going away: nothing will need the connection soon, so close it now. [leavingApp] is false when
     * another of the app's screens takes its place.
     */
    fun onPause(leavingApp: Boolean = true): Job = intent {
        backFromOwnScreen = !leavingApp
        statusRepository.release()
    }

    /** Reads the status again. Skipped while a run holds the connection; the run's end refreshes it. */
    fun refresh(): Job = intent {
        if (state.run is ApplyRunState.Running || state.isRefreshing) return@intent
        reduce { state.copy(isRefreshing = true) }
        val status = try {
            statusRepository.read().fold({ StatusState.Failed(it) }, { StatusState.Loaded(it) })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Shown as a failed read, with its way to try again: left to fly, no later read would ever start.
            Logger.e(e) { "Reading the status failed unexpectedly" }
            StatusState.Failed(UnexpectedError)
        }
        // The open apps are asked about once the status is on the screen: it is the slower of the two questions.
        val loaded = status is StatusState.Loaded
        val pairingCanLapse = statusRepository.pairingCanLapse()
        reduce {
            state.copy(
                status = status,
                statusReadAt = clock.now(),
                isRefreshing = false,
                behind = null,
                // The sheet lists the apps behind: with the list gone it has nothing to show, and must not come
                // back by itself when a later read finds some.
                isShowingBehind = false,
                isCheckingBehind = loaded,
                pairingCanLapse = pairingCanLapse,
            )
        }
        if (loaded) {
            val behind = statusRepository.readBehind()
            // A run that started meanwhile will say for itself what it leaves behind.
            reduce {
                state.copy(behind = behind.takeIf { state.run == ApplyRunState.Idle }, isCheckingBehind = false)
            }
        }
    }

    /** Apply now. Restarting System UI locks the screen, so the user is told first when that will happen. */
    fun applyNow() = intent {
        val systemUi = (state.status as? StatusState.Loaded)?.status?.systemUi
        if (systemUi == Renderer.Vulkan) {
            launcher.start(ApplyKind.Light)
        } else {
            reduce { state.copy(isConfirmingApply = true) }
        }
    }

    fun confirmApply() = intent {
        reduce { state.copy(isConfirmingApply = false) }
        launcher.start(ApplyKind.Light)
    }

    fun dismissApply() = intent { reduce { state.copy(isConfirmingApply = false) } }

    fun requestRestartAll() = intent {
        reduce { state.copy(isConfirmingFullApply = true, restartScope = RestartScope.All) }
    }

    fun chooseRestartScope(scope: RestartScope) =
        intent { reduce { state.copy(restartScope = scope) } }

    fun confirmRestartAll() = intent {
        val scope = state.restartScope
        reduce { state.copy(isConfirmingFullApply = false) }
        launcher.start(ApplyKind.Full, scope)
    }

    fun dismissRestartAll() = intent { reduce { state.copy(isConfirmingFullApply = false) } }

    /** An app's icon if it was loaded lately, for a row's first frame. */
    fun cachedIcon(packageName: PackageName): ImageBitmap? = icons.cached(packageName)

    /** An app's icon, for the list of open apps. */
    suspend fun icon(packageName: PackageName): ImageBitmap? = icons.icon(packageName)

    /**
     * The count in a notification may be old. Use a current reading, joining any check Home already started. It takes a
     * few seconds, so Home says that it is checking rather than show the old answer until the list comes up.
     */
    fun reviewApps() = intent {
        if (state.run != ApplyRunState.Idle) return@intent
        reduce { if (state.isCheckingBehind) state else state.copy(status = StatusState.Loading, behind = null) }
        if (!state.isRefreshing && !state.isCheckingBehind) refresh().join()
        container.stateFlow.first { !it.isRefreshing && !it.isCheckingBehind }
        if (state.run == ApplyRunState.Idle && !state.behind.isNullOrEmpty()) {
            reduce {
                state.copy(
                    isShowingBehind = true,
                    isConfirmingApply = false,
                    isConfirmingRevert = false,
                    isConfirmingFullApply = false,
                )
            }
        }
    }

    /** Shows which open apps are behind, and offers to restart them. */
    fun showBehind() = intent {
        if (!state.behind.isNullOrEmpty()) reduce { state.copy(isShowingBehind = true) }
    }

    /** Even with every box ticked, exclude apps that only appeared after the user reviewed the list. */
    fun confirmRestartBehind(ticked: Set<PackageName>) = intent {
        if (ticked.isEmpty()) return@intent
        reduce { state.copy(isShowingBehind = false) }
        launcher.start(ApplyKind.OpenApps, only = ticked)
    }

    /**
     * Never restarts an app again, from its row: it joins the exclusions, and leaves the list. It is done at once, and
     * can be undone for a while after (see [undoKeep]).
     */
    fun keep(packageName: PackageName) = intent {
        statusRepository.keep(packageName)
        val kept = state.behind?.firstOrNull { it.packageName == packageName }
        val behind = state.behind?.filterNot { it.packageName == packageName }
        reduce {
            state.copy(
                behind = behind,
                isShowingBehind = state.isShowingBehind && !behind.isNullOrEmpty(),
                justKept = kept,
            )
        }
    }

    /** Restarts the app just kept again: it leaves the exclusions, and goes back to its place in the list. */
    fun undoKeep() = intent {
        val kept = state.justKept ?: return@intent
        statusRepository.unkeep(kept.packageName)
        val behind = state.behind?.let { apps ->
            (apps.filterNot { it.packageName == kept.packageName } + kept).sortedBy { it.label.lowercase() }
        }
        reduce { state.copy(behind = behind, justKept = null) }
    }

    /** Keeping [app] can no longer be undone: the offer went unanswered. A later keep's offer is left alone. */
    fun settleKeep(app: BehindApp) = intent {
        if (state.justKept == app) reduce { state.copy(justKept = null) }
    }

    fun dismissBehind() = intent { reduce { state.copy(isShowingBehind = false) } }

    /** Back to OpenGL. It restarts System UI, which locks the screen, so it is always asked about first. */
    fun requestRevert() = intent { reduce { state.copy(isConfirmingRevert = true) } }

    fun confirmRevert() = intent {
        reduce { state.copy(isConfirmingRevert = false) }
        launcher.start(ApplyKind.Revert)
    }

    fun dismissRevert() = intent { reduce { state.copy(isConfirmingRevert = false) } }

    fun cancelRun() = intent { launcher.cancel() }

    /** The user has seen how the run went: its steps make way for the status again. */
    fun dismissRun() = intent {
        if (state.run == ApplyRunState.Idle) reduce { state.copy(runSteps = emptyList(), finishedRun = null) }
    }

    fun openLog() = intent { postSideEffect(HomeSideEffect.OpenLog) }

    fun openSettings() = intent { postSideEffect(HomeSideEffect.OpenSettings) }

    /** Apply after restart, switched from Home as from Settings. */
    fun setApplyOnBoot(enabled: Boolean) = intent { applyAfterRestart.setEnabled(enabled) }

    /** Never restart these apps, from the note about them in the Restart all apps sheet. */
    fun openExclusions() = intent {
        reduce { state.copy(isConfirmingFullApply = false) }
        postSideEffect(HomeSideEffect.OpenExclusions)
    }

    /** Switches off Android's limit on pairings, or shows where to when Burkan may not. */
    fun keepPairing() = intent {
        if (statusRepository.keepPairings()) {
            reduce { state.copy(pairingCanLapse = false) }
        } else {
            postSideEffect(HomeSideEffect.OpenDeveloperOptions)
        }
    }

    fun openDeveloperOptions() = intent { postSideEffect(HomeSideEffect.OpenDeveloperOptions) }

    /**
     * The run left another keyboard as the default and could not put it back: the user chooses theirs again in
     * Android's picker. Choosing is the last thing the run asks of them, so its steps make way for the status too.
     */
    fun chooseKeyboard() = intent {
        if (state.run == ApplyRunState.Idle) reduce { state.copy(runSteps = emptyList(), finishedRun = null) }
        postSideEffect(HomeSideEffect.ChooseKeyboard)
    }

    /**
     * The run could not put [setting] back: the user looks at it in Settings, and the run's steps make way, as for
     * the keyboard above.
     */
    fun openSetting(setting: RestoredSetting) = intent {
        val page = setting.settingsPage ?: return@intent
        if (state.run == ApplyRunState.Idle) reduce { state.copy(runSteps = emptyList(), finishedRun = null) }
        postSideEffect(HomeSideEffect.OpenSetting(page))
    }

    /**
     * Shows what the finished run read at its end. Only when it read nothing (it failed before it could) does Home
     * connect to ask.
     */
    private fun showRunResult(run: RunLogEntry): Job = intent {
        val verified = controller.verified.value
        if (verified != null && verified.at >= run.startedAt) {
            val behind = verified.behind?.let { statusRepository.describe(it) }
            val pairingCanLapse = statusRepository.pairingCanLapse()
            reduce {
                state.copy(
                    status = StatusState.Loaded(verified.status),
                    pairingCanLapse = pairingCanLapse,
                    // A run at the lock leaves the open apps unread, and a read can fail: the status then counts
                    // as old, so the next return to the screen asks again.
                    statusReadAt = verified.at.takeIf { behind != null },
                    behind = behind,
                    isShowingBehind = state.isShowingBehind && !behind.isNullOrEmpty(),
                    isCheckingBehind = false,
                )
            }
        } else {
            refresh().join()
        }
    }

    private data class Inputs(
        val lastRun: RunLogEntry?,
        val run: ApplyRunState,
        val auto: AutoApplyState,
        val user: UserSettings?,
    )

    private companion object {
        /** A status read this recently is shown as it is when the screen resumes. */
        val FRESH_FOR = 30.seconds
    }
}

/**
 * The steps with what [run] is doing now added: a new list when a run has just started, the same one when nothing
 * has changed or no run is under way, and with its last entry replaced when the same step only reports a new count or
 * how far it has got.
 */
internal fun List<RunPhase>.followedBy(run: ApplyRunState, wasRunning: Boolean): List<RunPhase> {
    val phase = (run as? ApplyRunState.Running)?.phase ?: return this
    if (!wasRunning) return listOf(phase)
    val last = lastOrNull() ?: return listOf(phase)
    val sameStep = last is RunPhase.Step && phase is RunPhase.Step && last.kind.countsApps &&
        last.kind::class == phase.kind::class
    return when {
        last == phase -> this
        sameStep -> dropLast(1) + phase
        else -> this + phase
    }
}

/**
 * The row a cancelled run was stopped at, or -1: the step the run began and [finished] has no record of. The settings
 * put back after it are steps that were finished. A run stopped before its steps, or after them, was at its last row.
 */
internal fun List<RunPhase>.stoppedRow(finished: RunLogEntry?): Int {
    if (finished?.result != RunResult.Cancelled) return -1
    val unfinished = indexOfFirst { phase -> phase is RunPhase.Step && finished.steps.none { it.kind == phase.kind } }
    return if (unfinished < 0 && lastOrNull() !is RunPhase.Step) lastIndex else unfinished
}

private val StepKind.countsApps: Boolean get() = this is StepKind.StopApps || this is StepKind.RelaunchApps
