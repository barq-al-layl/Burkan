package io.github.barqallayl.burkan.feature.apply

import android.app.Notification
import io.github.barqallayl.burkan.RoborazziTestApplication
import io.github.barqallayl.burkan.feature.apply.data.ApplyRunState
import io.github.barqallayl.burkan.feature.apply.data.RunPhase
import io.github.barqallayl.burkan.feature.apply.model.AppProgress
import io.github.barqallayl.burkan.feature.apply.model.ApplyKind
import io.github.barqallayl.burkan.feature.apply.model.RunTrigger
import io.github.barqallayl.burkan.feature.apply.model.StepKind
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The run's notification: a segment for each step, filled as far as the run has got. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = RoborazziTestApplication::class)
class RunProgressTest {

    private val planned = listOf(
        StepKind.SetRenderer,
        StepKind.StopApps(612),
        StepKind.RestartLauncher,
        StepKind.RelaunchApps(110),
    )

    private fun running(phase: RunPhase, planned: List<StepKind> = this.planned) =
        ApplyRunState.Running(ApplyKind.Full, RunTrigger.Manual, phase, planned)

    @Test
    fun `there is a segment for each step and one for the check`() {
        val style = runProgress(running(RunPhase.Step(StepKind.SetRenderer)))

        assertEquals(5, style.progressSegments.size)
        assertEquals(0, style.progress)
    }

    @Test
    fun `a step over many apps fills its segment by the share done`() {
        val style = runProgress(running(RunPhase.Step(StepKind.StopApps(612), AppProgress(306, 612))))

        assertEquals(SEGMENT + SEGMENT / 2, style.progress)
    }

    @Test
    fun `the check comes after every step`() {
        assertEquals(4 * SEGMENT, runProgress(running(RunPhase.Checking)).progress)
    }

    @Test
    fun `before the plan is made the bar only says work is under way`() {
        val style = runProgress(running(RunPhase.Reading, planned = emptyList()))

        assertTrue(style.isProgressIndeterminate)
        assertTrue(style.progressSegments.isEmpty())
    }

    @Test
    fun `the notification says how far a step over many apps has got`() {
        val notifications = ApplyNotifications(RuntimeEnvironment.getApplication())
        notifications.createChannel()

        val notification = notifications.progress(
            ApplyKind.Full,
            running(RunPhase.Step(StepKind.StopApps(612), AppProgress(125, 612))),
        )

        assertEquals("Closing 612 apps · 125 of 612", notification.extras.getCharSequence(Notification.EXTRA_TEXT))
        assertEquals(Notification.ProgressStyle::class.java.name, notification.extras.getString(Notification.EXTRA_TEMPLATE))
    }
}
