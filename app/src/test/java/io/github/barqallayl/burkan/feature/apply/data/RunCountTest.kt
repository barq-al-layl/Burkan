package io.github.barqallayl.burkan.feature.apply.data

import io.github.barqallayl.burkan.feature.apply.model.AppProgress
import io.github.barqallayl.burkan.feature.apply.model.ApplyKind
import io.github.barqallayl.burkan.feature.apply.model.RunTrigger
import io.github.barqallayl.burkan.feature.apply.model.StepKind
import org.junit.Test
import kotlin.test.assertEquals

class RunCountTest {

    private val plan = listOf(StepKind.SetRenderer, StepKind.StopApps(612), StepKind.RestartLauncher)

    private fun at(phase: RunPhase, planned: List<StepKind> = plan) =
        ApplyRunState.Running(ApplyKind.Full, RunTrigger.Manual, phase, planned).count

    @Test
    fun `before the plan is made it is not known how many steps there are`() {
        assertEquals(RunCount(1, null, 0f), at(RunPhase.Connecting, planned = emptyList()))
        assertEquals(RunCount(1, null, 0f), at(RunPhase.ConnectingToShizuku, planned = emptyList()))
        assertEquals(RunCount(2, null, 0f), at(RunPhase.Reading, planned = emptyList()))
    }

    @Test
    fun `the plan's steps come after connecting and reading, and the check is the last`() {
        assertEquals(RunCount(3, 6, 2f / 6), at(RunPhase.Step(StepKind.SetRenderer)))
        assertEquals(RunCount(5, 6, 4f / 6), at(RunPhase.Step(StepKind.RestartLauncher)))
        assertEquals(RunCount(6, 6, 5f / 6), at(RunPhase.Checking))
    }

    @Test
    fun `a step over many apps counts by the share of them done`() {
        val halfWay = at(RunPhase.Step(StepKind.StopApps(612), AppProgress(306, 612)))

        assertEquals(4, halfWay.step)
        assertEquals(3.5f / 6, halfWay.share, absoluteTolerance = 0.001f)
    }
}
