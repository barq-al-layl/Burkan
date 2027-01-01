package io.github.barqallayl.burkan.feature.status.ui

import io.github.barqallayl.burkan.core.model.type
import io.github.barqallayl.burkan.feature.apply.data.ApplyRunState
import io.github.barqallayl.burkan.feature.apply.data.BEFORE_THE_PLAN
import io.github.barqallayl.burkan.feature.apply.data.RunPhase
import io.github.barqallayl.burkan.feature.apply.data.count
import io.github.barqallayl.burkan.feature.log.model.RunLogEntry
import io.github.barqallayl.burkan.feature.log.model.RunResult
import io.github.barqallayl.burkan.feature.log.ui.failureMessage
import io.github.barqallayl.burkan.feature.log.ui.failureReason

sealed interface RunLine {
    data class At(val step: Int, val total: Int?) : RunLine

    /** Gives no number: a step too quick to be reported has no row, so the rows can be fewer than the steps counted. */
    data object Done : RunLine

    data object Postponed : RunLine

    data class FailedAt(val step: Int) : RunLine

    /** [step] is null when it was stopped between two of them. */
    data class CancelledAt(val step: Int?) : RunLine
}

/** Null with no run, and for the moment between a run's end and its result, when Home keeps the line it had. */
val HomeState.runLine: RunLine?
    get() {
        (run as? ApplyRunState.Running)?.count?.let { return RunLine.At(it.step, it.total) }
        if (runSteps.isEmpty() || finishedRun == null) return null
        return when (finishedRun.result) {
            RunResult.Failed -> RunLine.FailedAt(runSteps.stepAt(runSteps.failedRow(finishedRun)))
            RunResult.Cancelled -> RunLine.CancelledAt(
                runSteps.stoppedRow(finishedRun).takeIf { it >= 0 }
                    ?.let(runSteps::stepAt),
            )
            RunResult.Postponed -> RunLine.Postponed
            RunResult.Succeeded, RunResult.AlreadyApplied -> RunLine.Done
        }
    }

/** Not always the row's own place: a run that finds the phone still connected has no row for connecting. */
private fun List<RunPhase>.stepAt(row: Int): Int {
    val planned = take(row + 1).count { it is RunPhase.Step }
    return when (this[row]) {
        RunPhase.Connecting, RunPhase.ConnectingToShizuku -> 1
        RunPhase.Reading -> 2
        is RunPhase.Step -> BEFORE_THE_PLAN + planned
        RunPhase.Checking -> BEFORE_THE_PLAN + planned + 1
    }
}

/** The answer already explains a failed read. Only add a different failure beside the action. */
internal val HomeState.runFailureMessage: Int?
    get() = finishedRun?.failureMessage?.takeUnless {
        finishedRun.failureReason == (status as? StatusState.Failed)?.error?.type()
    }

/** After Done the reason moves back to Last run, unless it still explains the current status. */
internal val HomeState.showLastRunError: Boolean
    get() = lastRun != finishedRun && lastRun?.failureReason != (status as? StatusState.Failed)?.error?.type()

val HomeState.showsRun: Boolean
    get() = run is ApplyRunState.Running || runSteps.isNotEmpty()

/** -1 unless the run failed. The check at the end, or else the last row, when it failed before or after its steps. */
internal fun List<RunPhase>.failedRow(finished: RunLogEntry?): Int {
    if (finished?.result != RunResult.Failed) return -1
    // The log's steps are the rows that are steps, in the same order.
    val failedStep = finished.steps.indexOfFirst { it.error != null }
    indices.filter { this[it] is RunPhase.Step }.getOrNull(failedStep)?.let { return it }
    // What the check found can have a step after it, the one back to OpenGL.
    return lastIndexOf(RunPhase.Checking).takeIf { it >= 0 } ?: lastIndex
}
