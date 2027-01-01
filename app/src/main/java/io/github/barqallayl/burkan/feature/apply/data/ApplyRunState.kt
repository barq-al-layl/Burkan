package io.github.barqallayl.burkan.feature.apply.data

import io.github.barqallayl.burkan.core.model.AppError
import io.github.barqallayl.burkan.core.model.RendererStatus
import io.github.barqallayl.burkan.core.shell.PackageName
import io.github.barqallayl.burkan.feature.apply.model.AppProgress
import io.github.barqallayl.burkan.feature.apply.model.ApplyKind
import io.github.barqallayl.burkan.feature.apply.model.RunTrigger
import io.github.barqallayl.burkan.feature.apply.model.StepKind
import io.github.barqallayl.burkan.feature.log.model.RunResult
import kotlin.time.Instant

/** What a run is doing now, in terms a person can be shown. */
sealed interface RunPhase {
    data object Connecting : RunPhase

    /** [Connecting] when Shizuku is the way to a shell: there is no wireless debugging to name. */
    data object ConnectingToShizuku : RunPhase
    data object Reading : RunPhase

    /** A step of the plan; [progress] is how far one sent in batches has got, null for any other. */
    data class Step(val kind: StepKind, val progress: AppProgress? = null) : RunPhase
    data object Checking : RunPhase
}

/**
 * How a run ended, and why when it failed. [status] is what the phone ran with at the end, when it could be read, so
 * that nobody has to connect again to show it. [systemUiDeferred] says System UI was left for the next lock: by the
 * run after a restart, or by the run at the lock when the phone was unlocked again before it.
 */
data class RunOutcome(
    val result: RunResult,
    val error: AppError? = null,
    val status: RendererStatus? = null,
    val systemUiDeferred: Boolean = false,
    /** The open apps the run found still on the other renderer at its end; null when it did not read them. */
    val behind: Set<PackageName>? = null,
    /**
     * The run restarted open apps alone ([ApplyKind.OpenApps]): it set nothing and left System UI as it was, so
     * whatever the apply after a restart was waiting for, it is still waiting for.
     */
    val appsOnly: Boolean = false,
)

/**
 * A status read by a run, and when. [behind] is the open apps the run found still on the other renderer at its
 * end; null when it did not look, or could not.
 */
data class VerifiedStatus(val status: RendererStatus, val at: Instant, val behind: Set<PackageName>? = null)

sealed interface ApplyRunState {
    data object Idle : ApplyRunState

    /**
     * A run under way. [planned] is every step it means to take, in order, its restores and System UI's restart
     * included: empty until the phone has been read and the plan made.
     */
    data class Running(
        val kind: ApplyKind,
        val trigger: RunTrigger,
        val phase: RunPhase,
        val planned: List<StepKind> = emptyList(),
    ) : ApplyRunState
}
