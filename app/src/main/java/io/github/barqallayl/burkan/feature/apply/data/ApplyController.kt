package io.github.barqallayl.burkan.feature.apply.data

import arrow.core.Either
import arrow.core.flatten
import arrow.core.raise.Raise
import arrow.core.raise.either
import arrow.core.raise.ensure
import co.touchlab.kermit.Logger
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.Named
import dev.zacsweers.metro.SingleIn
import io.github.barqallayl.burkan.core.di.AppBindings
import io.github.barqallayl.burkan.core.model.AppError
import io.github.barqallayl.burkan.core.model.Renderer
import io.github.barqallayl.burkan.core.model.ShellBackend
import io.github.barqallayl.burkan.core.model.UnexpectedError
import io.github.barqallayl.burkan.core.shell.PackageName
import io.github.barqallayl.burkan.core.shell.RendererReader
import io.github.barqallayl.burkan.core.shell.ShellCommands
import io.github.barqallayl.burkan.core.shell.ShellExecutor
import io.github.barqallayl.burkan.core.shell.Surfaces
import io.github.barqallayl.burkan.core.storage.SettingsStorage
import io.github.barqallayl.burkan.feature.apply.model.ApplyError
import io.github.barqallayl.burkan.feature.apply.model.ApplyKind
import io.github.barqallayl.burkan.feature.apply.model.RestartScope
import io.github.barqallayl.burkan.feature.apply.model.RunTrigger
import io.github.barqallayl.burkan.feature.apply.model.StepKind
import io.github.barqallayl.burkan.feature.apply.model.StepRecord
import io.github.barqallayl.burkan.feature.apply.model.isUnattended
import io.github.barqallayl.burkan.feature.connection.data.ShellAccess
import io.github.barqallayl.burkan.feature.connection.data.ShizukuClient
import io.github.barqallayl.burkan.feature.log.data.RunLogStorage
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Runs an apply from start to finish: connects, reads the phone, plans, runs, checks the result, and records the run
 * in the log, also when it fails or is cancelled. One run at a time, for the whole app.
 */
@Inject
@SingleIn(AppScope::class)
class ApplyController(
    private val shellAccess: ShellAccess,
    private val runLog: RunLogStorage,
    private val settings: SettingsStorage,
    private val cooldown: SystemUiCooldown,
    private val captured: CapturedSettings,
    private val lockEvents: LockEvents,
    private val recentApps: RecentApps,
    private val clock: Clock,
    @Named(AppBindings.OWN_PACKAGE) private val ownPackage: PackageName,
    private val announcer: RunAnnouncer,
    private val shizukuClient: ShizukuClient,
    private val unfinishedRuns: UnfinishedRuns,
    private val vulkanProbe: VulkanProbe,
) {

    private val running = AtomicBoolean(false)
    private val mutableState = MutableStateFlow<ApplyRunState>(ApplyRunState.Idle)
    val state: StateFlow<ApplyRunState> = mutableState.asStateFlow()

    private val mutableVerified = MutableStateFlow<VerifiedStatus?>(null)

    /** The status the last run read at its end. Home shows it rather than connecting again. */
    val verified: StateFlow<VerifiedStatus?> = mutableVerified.asStateFlow()

    /** Held while settings an earlier run left changed are put back, so that no run starts in the middle of it. */
    private val puttingBack = Mutex()

    /**
     * Returns how the run ended, or null without running when another run is in progress. A light apply restarts only
     * the surfaces not on Vulkan yet, and changes nothing when all of them are. Going back ([ApplyKind.Revert]) is
     * the same towards OpenGL, and [ApplyKind.OpenApps] restarts only the open apps that are behind.
     *
     * [scope] says how many apps a full apply restarts; a light apply restarts none, whatever it is. [only] narrows
     * [ApplyKind.OpenApps] to those of the apps behind that it names: one app, restarted from its row.
     *
     * A run cancelled while Vulkan crashes the phone goes back to OpenGL all the same, and returns that as how it
     * ended.
     *
     * The [trigger] decides System UI. After a restart ([RunTrigger.Boot]) it is left alone, and the outcome says so:
     * the user has just unlocked. At the lock ([RunTrigger.AtLock]) the run connects only once adbd has had
     * [ADBD_SETTLE] to restart, reads no more than System UI needs, and crashes System UI only if the phone is still
     * locked just before; otherwise it is left for the next lock again.
     */
    suspend fun run(
        kind: ApplyKind,
        trigger: RunTrigger,
        scope: RestartScope = RestartScope.All,
        only: Set<PackageName>? = null,
    ): RunOutcome? {
        if (!running.compareAndSet(false, true)) return null
        val run = RunRecord(kind, trigger, startedAt = clock.now())
        try {
            // What a full apply left changed when the app's process died under it goes back first, before this run
            // reads the phone and takes that for how it was.
            puttingBack.withLock { captured.putBackKept() }
            // Read once: a choice changed in Settings part way through must not give this run one way's label and
            // exclusions and the other way's shell.
            val backend = settings.shellBackend.first()
            run.show(if (backend == ShellBackend.Shizuku) RunPhase.ConnectingToShizuku else RunPhase.Connecting)
            val outcome = shellAccess.withShell(
                // Locking restarted adbd, which takes about a second to accept connections again.
                settle = if (trigger == RunTrigger.AtLock) ADBD_SETTLE else Duration.ZERO,
                // Shizuku starts itself after a restart, which takes a while longer than this app does.
                patience = if (trigger == RunTrigger.Boot) SHELL_PATIENCE_AFTER_BOOT else Duration.ZERO,
                backend = backend,
            ) { shell ->
                try {
                    either { carryOut(run, shell, backend, scope, only) }
                } finally {
                    // Asked at the end: a connection lost part way may have come back by the other address.
                    run.route = shellAccess.route(backend)
                }
            }.flatten()
            return run.ended(outcome.leftOrNull())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // A fault of the app's own. The run is logged as failed, which it did, and the service lives to put
            // back what the run had changed; thrown on, it would be logged as cancelled and take the app down.
            Logger.e(e) { "The run failed unexpectedly" }
            return run.brokeOff(UnexpectedError)
        } finally {
            withContext(NonCancellable) { close(run) }
        }
    }

    private fun RunRecord.show(phase: RunPhase) {
        mutableState.value = ApplyRunState.Running(kind, trigger, phase, planned)
    }

    /** The run itself, once connected: reads the phone, plans, takes the steps and reads the phone again. */
    private suspend fun Raise<AppError>.carryOut(
        run: RunRecord,
        shell: ShellExecutor,
        backend: ShellBackend,
        scope: RestartScope,
        only: Set<PackageName>?,
    ) {
        val atLock = run.trigger == RunTrigger.AtLock
        run.show(RunPhase.Reading)
        val reader = RendererReader(shell)
        val before = (if (atLock) reader.readSystemUi() else reader.read()).bind()
        run.before = before.status
        val exclusions = exclusions(backend)
        val plan = plan(run, shell, before, exclusions, scope, only)
        run.prepared(plan)
        run.systemUiDeferred = run.trigger == RunTrigger.Boot && before.status.systemUi != Renderer.Vulkan
        if (run.kind != ApplyKind.Full && plan.changesNothing && !run.systemUiDeferred) {
            run.alreadyApplied = true
            // At the lock only System UI was read; Home reads the rest itself.
            if (atLock) return
            run.surfaces = before
            // Nothing was restarted, so the open apps are as they were: Home still has to be told.
            run.behind = OpenAppsReader(shell).behind(before, exclusions, ownPackage).getOrNull()
            return
        }
        // A run nobody confirmed on the screen restarts System UI only under a locked phone. Left alone, it is done at
        // the next lock, like the run after a restart.
        val mayRestartSystemUi: () -> Boolean =
            if (atLock || run.trigger.isUnattended) lockEvents::isLocked else ({ true })
        // Going back to OpenGL is safe, and restarting open apps touches no part of the phone itself.
        val crashWatch = CrashWatch(shell, listOfNotNull(ShellCommands.SystemUi, before.launcher, before.keyboard))
            .takeIf { plan.target == Renderer.Vulkan && run.kind != ApplyKind.OpenApps }
        if (crashWatch != null) {
            crashWatch.begin()
            unfinishedRuns.begins(run.startedAt)
        }
        val probe = vulkanProbe.takeIf { crashWatch != null }
        run.systemUiLeft = ApplyRunner(shell, cooldown, captured, probe, crashWatch, mayRestartSystemUi).run(
            plan,
            onStepStarted = {
                run.stepStarted()
                run.show(RunPhase.Step(it))
            },
            onProgress = { step, progress -> run.show(RunPhase.Step(step, progress)) },
            onStep = run::stepEnded,
        )
        // A step that met crashes says so itself. Those found by the check, once the steps are over, are said here,
        // also when a step had failed for another reason: that the phone crashes is what matters then.
        val metByStep = run.metCrashes
        if (metByStep || crashesAtTheEnd(run, reader, crashWatch)) {
            // Not to be stopped half way, nor kept from starting by a run already cancelled: the phone cannot be used
            // until it is done.
            withContext(NonCancellable) { goBack(run, shell, crashWatch, exclusions) }
            ensure(metByStep) { ApplyError.CrashesOnVulkan }
            return
        }
        val after = run.surfaces ?: return
        // Home, and the notice that the apply after a restart is done, say which open apps the run left behind, without
        // connecting again to ask.
        run.behind = OpenAppsReader(shell).behind(after, exclusions, ownPackage).getOrNull()
    }

    /**
     * Reads what the phone ended on, and looks for crashes again now that what was restarted has had time to draw, for
     * longer when it is not there on Vulkan. A run cancelled meanwhile is still told of any.
     */
    private suspend fun crashesAtTheEnd(
        run: RunRecord,
        reader: RendererReader,
        crashWatch: CrashWatch?,
    ): Boolean = try {
        run.show(RunPhase.Checking)
        val after = reader.read().getOrNull()
        run.surfaces = after
        after != null && crashWatch?.crashing(run.isMissing(after.status)).orEmpty().isNotEmpty()
    } catch (e: CancellationException) {
        if (crashWatch?.crashingThoughCancelled().isNullOrEmpty()) throw e
        true
    }

    /**
     * Parts of the phone keep crashing on Vulkan, or the trial of it did: new processes get OpenGL again, and what was
     * moved to Vulkan is restarted on it. System UI starts again by itself when it is what crashes, and is only waited
     * for. One that came up well on Vulkan is left there, which is said (see [ApplyError.SystemUiLeftOnVulkan]).
     */
    private suspend fun goBack(
        run: RunRecord,
        shell: ShellExecutor,
        crashWatch: CrashWatch?,
        exclusions: Set<PackageName>,
    ) {
        run.goingBack()
        run.show(RunPhase.Step(StepKind.GoBack))
        val runner = ApplyRunner(shell, cooldown, captured, vulkanProbe = null, crashWatch = null)
        val reader = RendererReader(shell)
        val back = either<AppError, Unit> {
            // First, whatever the rest comes to: a part that crashes comes up again on what this says.
            val cleared = shell.run(ShellCommands.clearRenderer()).bind()
            ensure(cleared.exitCode == 0) { ApplyError.NotBackOnOpenGl }
            val now = reader.read().bind()
            val systemUiIsDown = now.status.systemUi == Renderer.Unknown ||
                ShellCommands.SystemUi in crashWatch?.crashing().orEmpty()
            var failed = false
            runner.run(
                LightApplyPlan.create(now, target = Renderer.OpenGL).copy(restartSystemUi = false),
                onStep = { if (it.failure != null) failed = true },
            )
            if (systemUiIsDown && runner.awaitSystemUi(Renderer.OpenGL) != null) failed = true
            ensure(!failed) { ApplyError.NotBackOnOpenGl }
            ensure(systemUiIsDown || now.status.systemUi != Renderer.Vulkan) { ApplyError.SystemUiLeftOnVulkan }
        }
        val failure = back.leftOrNull()?.let { it as? ApplyError.VulkanTrouble ?: ApplyError.NotBackOnOpenGl }
        run.stepEnded(StepRecord(StepKind.GoBack, failure))
        val after = reader.read().getOrNull()
        run.surfaces = after
        // Apps that were opened again on Vulkan before the crashes were found are still on it.
        run.behind = after?.let { OpenAppsReader(shell).behind(it, exclusions, ownPackage).getOrNull() }
    }

    private suspend fun Raise<AppError>.plan(
        run: RunRecord,
        shell: ShellExecutor,
        before: Surfaces,
        exclusions: Set<PackageName>,
        scope: RestartScope,
        only: Set<PackageName>?,
    ): ApplyPlan = when (run.kind) {
        ApplyKind.Light -> LightApplyPlan.create(before, deferSystemUi = run.trigger == RunTrigger.Boot)
        ApplyKind.Revert -> LightApplyPlan.create(before, target = Renderer.OpenGL)
        ApplyKind.OpenApps -> {
            // Whatever new apps get now is what the open ones are brought to: Vulkan after an apply, OpenGL after going
            // back.
            val target = before.status.newApps
            FullApplyPlan.create(
                inputs = ApplyInputsReader(shell, captured).readFull().bind(),
                userExclusions = exclusions,
                self = ownPackage,
                before = before,
                only = OpenAppsReader(shell).notOn(target).bind()
                    .let { open -> if (only == null) open else open intersect only },
                target = target,
            )
        }

        ApplyKind.Full -> FullApplyPlan.create(
            inputs = ApplyInputsReader(shell, captured).readFull().bind(),
            userExclusions = exclusions,
            self = ownPackage,
            before = before,
            recent = if (scope.limit == null) null else readRecentApps(shell).bind(),
            limit = scope.limit,
        )
    }

    /**
     * The apps the user chose never to restart, and Shizuku's own while it is the way to a shell. Shizuku starts itself
     * after the next restart only if it was not force-stopped: an app that was is left alone by the system until it is
     * opened. A fork may name its app differently; Sui has none.
     */
    private suspend fun exclusions(backend: ShellBackend): Set<PackageName> {
        val shizukuApp = if (backend == ShellBackend.Shizuku) shizukuClient.appPackage() else null
        return settings.userExclusions.first() + setOfNotNull(shizukuApp)
    }

    /** The end of every run, however it ended: the connection is closed, Home is told, and the log has it. */
    private suspend fun close(run: RunRecord) {
        // Home shows what the run read, so nothing needs the connection now: close it and put the switch back.
        shellAccess.release()
        val finishedAt = clock.now()
        if (run.cameThrough) unfinishedRuns.ended()
        run.after?.let { mutableVerified.value = VerifiedStatus(it, finishedAt, run.behind) }
        // Idle before the log entry lands, so whoever reacts to the entry finds the connection free and the verified
        // status in place.
        mutableState.value = ApplyRunState.Idle
        running.set(false)
        val entry = run.logEntry(finishedAt)
        runLog.add(entry)
        // Last, once the log has it: whoever hears of the run can read all of it.
        announcer.finished(entry, run.leftForLock)
    }

    /**
     * Puts back the settings a full apply left changed when the app's process died under it. Home asks when it
     * opens. Nothing is done while a run is in progress: what is kept then is the run's own, which it has still to
     * put back itself.
     */
    suspend fun putBackInterrupted() = puttingBack.withLock {
        if (!running.get()) captured.putBackKept()
    }

    /**
     * The apps used lately, most recent first. Android answers that only to an app allowed to ask, which Burkan allows
     * itself over the connection the first time it needs to.
     */
    private suspend fun readRecentApps(shell: ShellExecutor): Either<AppError, List<PackageName>> = either {
        if (!recentApps.isAllowed()) {
            val allowed = shell.run(ShellCommands.allowUsageAccess(ownPackage)).bind()
            ensure(allowed.exitCode == 0) { ApplyError.CommandFailed(allowed.exitCode, allowed.stderr) }
        }
        val recent = recentApps.byRecency()
        ensure(recent.isNotEmpty()) { ApplyError.RecentAppsUnknown }
        recent
    }

    companion object {
        /** How long adbd is given after the phone locks. It was measured accepting connections again after a second. */
        val ADBD_SETTLE = 3.seconds

        /** How long the run after a restart waits for a shell that is not up yet: Shizuku, starting itself. */
        val SHELL_PATIENCE_AFTER_BOOT = 2.minutes
    }
}
