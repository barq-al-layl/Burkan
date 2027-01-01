package io.github.barqallayl.burkan.feature.apply

import android.app.Notification
import android.app.NotificationManager
import androidx.core.app.NotificationCompat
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
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The run's notification: a segment for each step, filled as far as the run has got, and a Live Update only for a run
 * the user started from the app's screens.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = RoborazziTestApplication::class)
class RunProgressTest {

    private val planned = listOf(
        StepKind.SetRenderer,
        StepKind.StopApps(612),
        StepKind.RestartLauncher,
        StepKind.RelaunchApps(110),
    )

    private fun running(
        phase: RunPhase,
        planned: List<StepKind> = this.planned,
        trigger: RunTrigger = RunTrigger.Manual,
    ) = ApplyRunState.Running(ApplyKind.Full, trigger, phase, planned)

    private fun notification(state: ApplyRunState): Notification {
        val notifications = ApplyNotifications(RuntimeEnvironment.getApplication())
        notifications.createChannel()
        return notifications.progress(ApplyKind.Full, state)
    }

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
        val notification = notification(running(RunPhase.Step(StepKind.StopApps(612), AppProgress(125, 612))))

        assertEquals("Closing 612 apps · 125 of 612", notification.extras.getCharSequence(Notification.EXTRA_TEXT))
        assertEquals(
            Notification.ProgressStyle::class.java.name,
            notification.extras.getString(Notification.EXTRA_TEMPLATE),
        )
    }

    /**
     * Android's rules for a Live Update, checked one by one. `Notification.hasPromotableCharacteristics()` is not used:
     * Robolectric's Android 16 is a preview build in which it still requires a colourised notification, which the
     * released rule forbids.
     */
    @Test
    fun `a run started from the app's screens asks to be a Live Update, and can be one`() {
        val notification = notification(running(RunPhase.Step(StepKind.StopApps(612), AppProgress(125, 612))))
        val channel = RuntimeEnvironment.getApplication().getSystemService(NotificationManager::class.java)
            .getNotificationChannel(notification.channelId)

        assertTrue(NotificationCompat.isRequestPromotedOngoing(notification))
        assertTrue(notification.flags and Notification.FLAG_ONGOING_EVENT != 0)
        assertFalse(notification.extras.getCharSequence(Notification.EXTRA_TITLE).isNullOrEmpty())
        assertEquals(
            Notification.ProgressStyle::class.java.name,
            notification.extras.getString(Notification.EXTRA_TEMPLATE),
        )
        assertTrue(notification.contentView == null && notification.bigContentView == null)
        assertTrue(notification.headsUpContentView == null)
        assertFalse(notification.extras.getBoolean(Notification.EXTRA_COLORIZED))
        assertTrue(notification.flags and Notification.FLAG_GROUP_SUMMARY == 0)
        assertTrue(channel.importance > NotificationManager.IMPORTANCE_MIN)
    }

    @Test
    fun `a run nobody started from the app's screens does not ask to be a Live Update`() {
        for (trigger in listOf(RunTrigger.Boot, RunTrigger.AtLock, RunTrigger.External)) {
            val notification = notification(running(RunPhase.Checking, trigger = trigger))

            assertFalse(NotificationCompat.isRequestPromotedOngoing(notification), "$trigger")
        }
    }

    @Test
    fun `before the run is under way the notification does not ask to be a Live Update`() {
        assertFalse(NotificationCompat.isRequestPromotedOngoing(notification(ApplyRunState.Idle)))
    }
}
