package io.github.barqallayl.burkan.feature.status.ui

import io.github.barqallayl.burkan.feature.apply.data.ApplyRunState
import io.github.barqallayl.burkan.feature.apply.data.RunPhase
import io.github.barqallayl.burkan.feature.apply.model.AppProgress
import io.github.barqallayl.burkan.feature.apply.model.ApplyKind
import io.github.barqallayl.burkan.feature.apply.model.RestoredSetting
import io.github.barqallayl.burkan.feature.apply.model.RunTrigger
import io.github.barqallayl.burkan.feature.apply.model.StepKind
import io.github.barqallayl.burkan.feature.log.model.LoggedStep
import io.github.barqallayl.burkan.feature.log.model.RunLogEntry
import io.github.barqallayl.burkan.feature.log.model.RunResult
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import org.junit.Test

/** How Home's checklist grows as a run reports what it is doing. */
class RunStepsTest {

    private fun running(phase: RunPhase) = ApplyRunState.Running(ApplyKind.Full, RunTrigger.Manual, phase)

    private val closing = RunPhase.Step(StepKind.StopApps(612))

    @Test
    fun `how far a step has got replaces its row`() {
        val steps = listOf(RunPhase.Reading, closing)
            .followedBy(running(RunPhase.Step(StepKind.StopApps(612), AppProgress(0, 612))), wasRunning = true)
            .followedBy(running(RunPhase.Step(StepKind.StopApps(612), AppProgress(25, 612))), wasRunning = true)

        assertEquals(listOf(RunPhase.Reading, RunPhase.Step(StepKind.StopApps(612), AppProgress(25, 612))), steps)
    }

    @Test
    fun `the next step adds a row`() {
        val steps = listOf(RunPhase.Reading, RunPhase.Step(StepKind.StopApps(612), AppProgress(612, 612)))
            .followedBy(running(RunPhase.Step(StepKind.RestartLauncher)), wasRunning = true)

        assertEquals(3, steps.size)
        assertEquals(RunPhase.Step(StepKind.RestartLauncher), steps.last())
    }

    private val restoring = RunPhase.Step(StepKind.RestoreSetting(RestoredSetting.AutoRotation))

    private fun ended(result: RunResult, vararg done: StepKind) = RunLogEntry(
        startedAt = Instant.parse("2026-12-22T17:00:00Z"),
        trigger = RunTrigger.Manual,
        kind = ApplyKind.Full,
        result = result,
        duration = 2.seconds,
        steps = done.map { LoggedStep(it) },
    )

    @Test
    fun `a cancelled run was stopped at the step it did not finish, not at what it put back after`() {
        val steps = listOf(RunPhase.Reading, RunPhase.Step(StepKind.SetRenderer), closing, restoring)

        assertEquals(2, steps.stoppedRow(ended(RunResult.Cancelled, StepKind.SetRenderer, restoring.kind)))
    }

    @Test
    fun `a run cancelled before its first step was stopped at its last row`() {
        assertEquals(1, listOf(RunPhase.Connecting, RunPhase.Reading).stoppedRow(ended(RunResult.Cancelled)))
    }

    @Test
    fun `a cancelled run that finished every step it began was stopped at none`() {
        assertEquals(-1, listOf(RunPhase.Reading, closing).stoppedRow(ended(RunResult.Cancelled, closing.kind)))
    }

    @Test
    fun `a run that was not cancelled was stopped nowhere`() {
        assertEquals(-1, listOf(RunPhase.Reading, closing).stoppedRow(ended(RunResult.Succeeded, closing.kind)))
        assertEquals(-1, listOf(RunPhase.Reading, closing).stoppedRow(null))
    }
}
