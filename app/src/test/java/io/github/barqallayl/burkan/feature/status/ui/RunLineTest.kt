package io.github.barqallayl.burkan.feature.status.ui

import io.github.barqallayl.burkan.core.model.AppErrorType
import io.github.barqallayl.burkan.feature.apply.data.ApplyRunState
import io.github.barqallayl.burkan.feature.apply.data.RunPhase
import io.github.barqallayl.burkan.feature.apply.model.ApplyKind
import io.github.barqallayl.burkan.feature.apply.model.RunTrigger
import io.github.barqallayl.burkan.feature.apply.model.StepKind
import io.github.barqallayl.burkan.feature.connection.model.ConnectionError
import io.github.barqallayl.burkan.feature.log.model.LoggedStep
import io.github.barqallayl.burkan.feature.log.model.RunLogEntry
import io.github.barqallayl.burkan.feature.log.model.RunResult
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class RunLineTest {

    private val steps = listOf(
        RunPhase.Connecting,
        RunPhase.Reading,
        RunPhase.Step(StepKind.SetRenderer),
        RunPhase.Step(StepKind.RestartLauncher),
    )

    private fun running(phase: RunPhase, planned: List<StepKind> = emptyList()) =
        ApplyRunState.Running(ApplyKind.Light, RunTrigger.Manual, phase, planned)

    private fun ended(result: RunResult, vararg logged: LoggedStep) = HomeState(
        runSteps = steps,
        finishedRun = RunLogEntry(
            startedAt = Instant.parse("2026-12-27T10:00:00Z"),
            trigger = RunTrigger.Manual,
            kind = ApplyKind.Light,
            result = result,
            duration = 6.seconds,
            steps = logged.toList(),
        ),
    )

    @Test
    fun `with no run there is no line`() {
        assertNull(HomeState().runLine)
        assertFalse(HomeState().showsRun)
    }

    @Test
    fun `under way, it says the step, and of how many once the plan is made`() {
        assertEquals(RunLine.At(2, null), HomeState(run = running(RunPhase.Reading), runSteps = steps.take(2)).runLine)

        val planned = listOf(StepKind.SetRenderer, StepKind.RestartLauncher, StepKind.RestartKeyboard)
        assertEquals(RunLine.At(4, 6), HomeState(run = running(steps.last(), planned), runSteps = steps).runLine)
    }

    @Test
    fun `between a run's end and its result it says nothing yet, and Home is still given over to the run`() {
        val waiting = HomeState(runSteps = steps)

        assertNull(waiting.runLine)
        assertTrue(waiting.showsRun)
    }

    @Test
    fun `a run that went as it should says so`() {
        assertEquals(RunLine.Done, ended(RunResult.Succeeded).runLine)
        assertEquals(RunLine.Done, ended(RunResult.AlreadyApplied).runLine)
    }

    @Test
    fun `only a postponed result says there is work left at the lock`() {
        assertEquals(RunLine.Postponed, ended(RunResult.Postponed).runLine)
        assertEquals(RunLine.Done, ended(RunResult.Succeeded).copy(systemUiAtNextLock = true).runLine)
    }

    @Test
    fun `the failure is shown once and goes back to history after Done`() {
        val failed = ended(RunResult.Failed, LoggedStep(StepKind.SetRenderer, AppErrorType.NoWifi))
        val home = failed.copy(lastRun = failed.finishedRun)
        assertNotNull(home.runFailureMessage)
        assertFalse(home.showLastRunError)
        val sameRead = home.copy(status = StatusState.Failed(ConnectionError.NoWifi))
        assertNull(sameRead.runFailureMessage)
        assertFalse(sameRead.showLastRunError)
        assertFalse(sameRead.copy(finishedRun = null).showLastRunError)
        assertTrue(home.copy(finishedRun = null).showLastRunError)
        assertNotNull(
            home.copy(status = StatusState.Failed(ConnectionError.WirelessDebuggingRefused)).runFailureMessage,
        )
    }

    @Test
    fun `a failed run says the step it failed at, counted as the list is`() {
        val atTheFirstStep = ended(
            RunResult.Failed,
            LoggedStep(StepKind.SetRenderer, AppErrorType.CommandTimedOut),
            LoggedStep(StepKind.RestartLauncher),
        )
        assertEquals(RunLine.FailedAt(3), atTheFirstStep.runLine)
        assertEquals(RunLine.FailedAt(4), ended(RunResult.Failed).runLine)
    }

    @Test
    fun `a run that found the phone connected counts its steps as one that had to connect`() {
        val connected = ended(RunResult.Failed).copy(runSteps = steps.drop(1))

        assertEquals(RunLine.FailedAt(4), connected.runLine)
    }

    @Test
    fun `a cancelled run says where it was stopped, or only that it was`() {
        val done = LoggedStep(StepKind.SetRenderer)

        assertEquals(RunLine.CancelledAt(4), ended(RunResult.Cancelled, done).runLine)
        assertEquals(
            RunLine.CancelledAt(null),
            ended(RunResult.Cancelled, done, LoggedStep(StepKind.RestartLauncher)).runLine,
        )
    }

    @Test
    fun `a run that the check at the end failed says so, also with the step back after it`() {
        val wentBack = ended(RunResult.Failed, LoggedStep(StepKind.SetRenderer), LoggedStep(StepKind.GoBack))
            .copy(
                runSteps = listOf(
                    RunPhase.Connecting,
                    RunPhase.Reading,
                    RunPhase.Step(StepKind.SetRenderer),
                    RunPhase.Checking,
                    RunPhase.Step(StepKind.GoBack),
                ),
            )

        assertEquals(RunLine.FailedAt(4), wentBack.runLine)
    }
}
