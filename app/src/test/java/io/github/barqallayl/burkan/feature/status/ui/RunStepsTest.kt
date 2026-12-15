package io.github.barqallayl.burkan.feature.status.ui

import io.github.barqallayl.burkan.feature.apply.data.ApplyRunState
import io.github.barqallayl.burkan.feature.apply.data.RunPhase
import io.github.barqallayl.burkan.feature.apply.model.AppProgress
import io.github.barqallayl.burkan.feature.apply.model.ApplyKind
import io.github.barqallayl.burkan.feature.apply.model.RunTrigger
import io.github.barqallayl.burkan.feature.apply.model.StepKind
import org.junit.Test
import kotlin.test.assertEquals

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
}
