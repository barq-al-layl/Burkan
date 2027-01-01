package io.github.barqallayl.burkan.feature.apply.data

import io.github.barqallayl.burkan.core.model.AppError
import io.github.barqallayl.burkan.core.model.Renderer
import io.github.barqallayl.burkan.core.model.RendererStatus
import io.github.barqallayl.burkan.core.model.UnexpectedError
import io.github.barqallayl.burkan.core.model.type
import io.github.barqallayl.burkan.core.shell.PackageName
import io.github.barqallayl.burkan.core.shell.Surfaces
import io.github.barqallayl.burkan.feature.apply.model.ApplyError
import io.github.barqallayl.burkan.feature.apply.model.ApplyKind
import io.github.barqallayl.burkan.feature.apply.model.RunTrigger
import io.github.barqallayl.burkan.feature.apply.model.StepKind
import io.github.barqallayl.burkan.feature.apply.model.StepRecord
import io.github.barqallayl.burkan.feature.connection.model.ConnectionRoute
import io.github.barqallayl.burkan.feature.log.model.LoggedStep
import io.github.barqallayl.burkan.feature.log.model.RunLogEntry
import io.github.barqallayl.burkan.feature.log.model.RunResult
import io.github.barqallayl.burkan.feature.log.model.commandDetail
import kotlin.time.Duration
import kotlin.time.Instant
import kotlin.time.TimeSource

/**
 * What one run has done so far, written down as it goes, so that a run cancelled or failed half way is logged with
 * what it got to. It ends as a [RunOutcome] for whoever started the run and a [logEntry] for the log. Until it has
 * ended it counts as cancelled, which is what it is when it is stopped.
 *
 * How long things took is measured against a clock that only runs forwards, not the phone's.
 */
internal class RunRecord(val kind: ApplyKind, val trigger: RunTrigger, val startedAt: Instant) {

    private val began = TimeSource.Monotonic.markNow()
    private var stepBegan = began
    private val steps = mutableListOf<Pair<StepRecord, Duration>>()

    /** From the start of the run to its first step: connecting, reading and planning. */
    private var preparing: Duration? = null

    /** Every step the run means to take; empty until the plan is made. */
    var planned: List<StepKind> = emptyList()
        private set

    var route: ConnectionRoute? = null

    /** What the phone ran on before anything was changed. */
    var before: RendererStatus? = null

    /** What it ran on at the end, when that was read, and the open apps found still on the other renderer. */
    var surfaces: Surfaces? = null
    var behind: Set<PackageName>? = null

    val after: RendererStatus? get() = surfaces?.status

    /** The phone was on the target already, and nothing was done. */
    var alreadyApplied = false

    /** System UI was never in the plan, as after a restart, or was due and left alone because the phone was in use. */
    var systemUiDeferred = false
    var systemUiLeft = false

    /**
     * The phone answered to the last, or the run was stopped or fell over by the app's own doing. One that stopped
     * answering may have done so because its System UI keeps crashing, and its owner then restarts it.
     */
    val cameThrough: Boolean
        get() = after != null || alreadyApplied || result == RunResult.Cancelled || error == UnexpectedError

    /** A step was stopped by crashes, of parts of the phone or of the trial before them. */
    val metCrashes: Boolean get() = steps.any { (step, _) -> step.failure is ApplyError.VulkanTrouble }

    /** [now], something this run restarted for Vulkan is not up on it. Of a run that failed, that says nothing. */
    fun isMissing(now: RendererStatus): Boolean = !hasFailedStep && (
        (StepKind.RestartLauncher in planned && now.launcher != Renderer.Vulkan) ||
            (StepKind.RestartSystemUi in planned && !systemUiLeft && now.systemUi != Renderer.Vulkan)
        )

    private val hasFailedStep: Boolean get() = stepError != null

    private val stepError: AppError?
        get() = steps.firstNotNullOfOrNull { (step, _) -> step.failure }

    private var result = RunResult.Cancelled
    private var error: AppError? = null

    /** System UI is left for the next lock. A failed run leaves nothing for later. */
    var leftForLock = false
        private set

    /** Connected, read and planned: everything before the first step. */
    fun prepared(plan: ApplyPlan) {
        planned = plan.kinds
        preparing = began.elapsedNow()
    }

    /** Parts of the phone keep crashing: one more step, which nobody planned. */
    fun goingBack() {
        planned = planned + StepKind.GoBack
        stepStarted()
    }

    fun stepStarted() {
        stepBegan = TimeSource.Monotonic.markNow()
    }

    fun stepEnded(step: StepRecord) {
        steps += step to stepBegan.elapsedNow()
    }

    /** The run went through to its end, which was [error] when it could not connect, read or plan. */
    fun ended(error: AppError?): RunOutcome {
        this.error = error
        result = when {
            alreadyApplied -> RunResult.AlreadyApplied
            error == null && stepError == null -> if (systemUiLeft) RunResult.Postponed else RunResult.Succeeded
            else -> RunResult.Failed
        }
        leftForLock = (systemUiDeferred || systemUiLeft) && result != RunResult.Failed
        return RunOutcome(
            result,
            // That the phone is still in trouble is the news then, not how it got there.
            steps.firstNotNullOfOrNull { (step, _) -> step.failure.takeIf { step.kind == StepKind.GoBack } }
                ?: error ?: stepError,
            after,
            leftForLock,
            behind,
            appsOnly = kind == ApplyKind.OpenApps,
        )
    }

    /** The run broke off with [error], a fault of the app's own. */
    fun brokeOff(error: AppError): RunOutcome {
        this.error = error
        result = RunResult.Failed
        return RunOutcome(result, error, after)
    }

    fun logEntry(finishedAt: Instant) = RunLogEntry(
        startedAt = startedAt,
        trigger = trigger,
        kind = kind,
        result = result,
        duration = finishedAt - startedAt,
        steps = steps.map { (step, duration) ->
            LoggedStep(
                kind = step.kind,
                error = step.failure?.type(),
                duration = duration,
                detail = commandDetail(step.failure),
            )
        },
        error = error?.type(),
        before = before,
        after = after,
        preparing = preparing,
        behind = behind?.size,
        detail = commandDetail(error),
        route = route,
    )
}
