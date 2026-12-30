package io.github.barqallayl.burkan.feature.apply

import android.app.NotificationManager
import android.content.Intent
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationCompat.EXTRA_TEXT
import io.github.barqallayl.burkan.MainActivity
import io.github.barqallayl.burkan.R
import io.github.barqallayl.burkan.RoborazziTestApplication
import io.github.barqallayl.burkan.core.shell.FakeShellExecutor
import io.github.barqallayl.burkan.core.shell.ShellCommands
import io.github.barqallayl.burkan.core.shell.fixture
import io.github.barqallayl.burkan.core.storage.FakeDeviceStateStorage
import io.github.barqallayl.burkan.core.storage.FakeSettingsStorage
import io.github.barqallayl.burkan.feature.apply.data.ApplyController
import io.github.barqallayl.burkan.feature.apply.data.AutoApply
import io.github.barqallayl.burkan.feature.apply.data.CapturedSettings
import io.github.barqallayl.burkan.feature.apply.data.FixedClock
import io.github.barqallayl.burkan.feature.apply.data.FixtureDevice
import io.github.barqallayl.burkan.feature.apply.data.SystemUiCooldown
import io.github.barqallayl.burkan.feature.apply.model.ApplyError
import io.github.barqallayl.burkan.feature.apply.model.ApplyKind
import io.github.barqallayl.burkan.feature.apply.model.AutoApplyState
import io.github.barqallayl.burkan.feature.apply.model.RestoredSetting
import io.github.barqallayl.burkan.feature.apply.model.RunTrigger
import io.github.barqallayl.burkan.feature.connection.data.FakeShellAccess
import io.github.barqallayl.burkan.feature.connection.data.FakeShizukuClient
import io.github.barqallayl.burkan.feature.connection.data.FakeWirelessDebugging
import io.github.barqallayl.burkan.feature.connection.model.ConnectionError
import io.github.barqallayl.burkan.feature.log.data.FakeRunLogStorage
import io.github.barqallayl.burkan.feature.log.model.RunResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController
import org.robolectric.annotation.Config
import java.util.concurrent.TimeUnit
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = RoborazziTestApplication::class)
class ApplyServiceTest {

    private val application = RuntimeEnvironment.getApplication()
    private val notifications = ApplyNotifications(application)

    /** New apps are on Vulkan already and System UI is not: what a run at the lock finds. */
    private val shell = FakeShellExecutor().apply {
        reply(ShellCommands.getRenderer(), stdout = "skiavk\n")
        reply(ShellCommands.gfxInfo(ShellCommands.SystemUi), stdout = fixture("gfxinfo-opengl.txt"))
    }
    private val log = FakeRunLogStorage()
    private val settings = FakeSettingsStorage()
    private val storage = FakeAutoApplyStorage(AutoApplyState(systemUiAtNextLock = true))
    private val lockEvents = FakeLockEvents()
    private val controller = ApplyController(
        FakeShellAccess(shell),
        log,
        settings,
        SystemUiCooldown(FakeSystemUiRestarts(), FixedClock),
        CapturedSettings(FakeCapturedSettingsStorage(), FakeDeviceSettings(), FixedClock),
        lockEvents,
        FakeRecentApps(),
        FixedClock,
        FixtureDevice.Self,
        FakeRunAnnouncer(),
        FakeShizukuClient(),
        FakeUnfinishedRuns(),
        FakeVulkanProbe(),
    )
    private val autoApply = AutoApply(
        settings,
        FakeDeviceStateStorage(paired = true, setupComplete = true),
        storage,
        FakeWirelessDebugging(),
        FakeWifiWatch(),
        FakeApplyLauncher(),
        FakeRunAlerts(),
        lockEvents,
        FakeBootCount(),
        FakeUnfinishedRuns(),
        log,
        FixedClock,
    )

    private fun intent() = Intent(application, ApplyService::class.java)

    /** Lets everything waiting on the main thread run, timers included, up to [seconds] from now. */
    private fun pass(seconds: Long) = shadowOf(Looper.getMainLooper()).idleFor(seconds, TimeUnit.SECONDS)

    @Test
    fun `the applied notification opens a review while retry still starts the requested run`() {
        notifications.showApplied(behind = 2)
        notifications.showNotStarted(ApplyKind.Full)

        val shown = shadowOf(application.getSystemService(NotificationManager::class.java))
        val restart = shown.getNotification(ApplyNotifications.APPLIED_ID).actions.single().actionIntent
        val start = shown.getNotification(ApplyNotifications.FAILURE_ID).actions.first().actionIntent

        assertNotEquals(restart, start)
        val review = shadowOf(restart).savedIntent
        assertEquals(MainActivity::class.java.name, review.component?.className)
        assertEquals(MainActivity.ACTION_REVIEW_APPS, review.action)
        assertEquals(null, review.getStringExtra(ApplyService.EXTRA_KIND))
        assertEquals(ApplyKind.Full.name, shadowOf(start).savedIntent.getStringExtra(ApplyService.EXTRA_KIND))
    }

    @Test
    fun `a run that could not start offers to lift the battery restriction only while there is one`() {
        val power = shadowOf(application.getSystemService(PowerManager::class.java))
        val shown = shadowOf(application.getSystemService(NotificationManager::class.java))

        power.setIgnoringBatteryOptimizations(application.packageName, false)
        notifications.showNotStarted(ApplyKind.Light)
        val restricted = shown.getNotification(ApplyNotifications.FAILURE_ID)
        val labels: List<String> = restricted.actions.map { it.title.toString() }
        assertEquals(
            listOf(
                application.getString(R.string.apply_not_started_action),
                application.getString(R.string.apply_not_started_unrestrict_action),
            ),
            labels,
        )
        assertEquals(
            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
            shadowOf(restricted.actions[1].actionIntent).savedIntent.action,
        )

        power.setIgnoringBatteryOptimizations(application.packageName, true)
        notifications.showNotStarted(ApplyKind.Light)
        val exempt = shown.getNotification(ApplyNotifications.FAILURE_ID)
        val exemptLabels: List<String> = exempt.actions.map { it.title.toString() }
        assertEquals(listOf(application.getString(R.string.apply_not_started_action)), exemptLabels)
        assertEquals(application.getString(R.string.apply_not_started_text), exempt.extras.getString(EXTRA_TEXT))
    }

    @Test
    fun `a failed apply after a restart can be tried again from its notification`() {
        notifications.showFailure(ConnectionError.ConnectFailed)
        val failed = shadowOf(application.getSystemService(NotificationManager::class.java))
            .getNotification(ApplyNotifications.FAILURE_ID)
        val retry = failed.actions.single()
        assertEquals(application.getString(R.string.apply_retry_action), retry.title.toString())
        assertEquals(ApplyService.ACTION_AUTOMATIC, shadowOf(retry.actionIntent).savedIntent.action)
    }

    @Test
    fun `a run that Vulkan's crashes ended is not offered again from its notification`() {
        notifications.showFailure(ApplyError.CrashesOnVulkan)
        val shown = shadowOf(application.getSystemService(NotificationManager::class.java))
            .getNotification(ApplyNotifications.FAILURE_ID)

        assertEquals(application.getString(R.string.error_crashes_on_vulkan), shown.extras.getString(EXTRA_TEXT))
        assertTrue(shown.actions.isNullOrEmpty())
    }

    @Test
    fun `a setting a run could not put back is named, and opened where it has a page`() {
        val shown = shadowOf(application.getSystemService(NotificationManager::class.java))

        notifications.showFailure(ApplyError.SettingNotRestored(RestoredSetting.AccessibilityServices))
        val accessibility = shown.getNotification(ApplyNotifications.FAILURE_ID)
        assertEquals(
            application.getString(R.string.error_accessibility_not_restored),
            accessibility.extras.getString(EXTRA_TEXT),
        )
        assertEquals(
            Settings.ACTION_ACCESSIBILITY_SETTINGS,
            shadowOf(accessibility.actions[1].actionIntent).savedIntent.action,
        )

        // Auto-rotate is a switch in the quick panel, with no page to open.
        notifications.showFailure(ApplyError.SettingNotRestored(RestoredSetting.AutoRotation))
        assertEquals(1, shown.getNotification(ApplyNotifications.FAILURE_ID).actions.size)
    }

    @Test
    fun `a run asked for during the run at the lock waits its turn, and neither is lost`() {
        // The run at the lock is held where it restarts System UI, until the test lets it go on.
        val restarting = CompletableDeferred<Unit>()
        val crash = ShellCommands.crash(ShellCommands.SystemUi)
        shell.beforeEach = { command -> if (command.line == crash.line && log.runs.value.isEmpty()) restarting.await() }
        val service = ApplyService(controller, autoApply, notifications)
        ServiceController.of(service, intent().setAction(ApplyService.ACTION_AWAIT_LOCK)).create().startCommand(0, 1)
        pass(1)
        runBlocking { lockEvents.lock() }
        pass(10)
        assertTrue(crash.line in shell.lines, "the run at the lock is under way: ${shell.lines}")

        service.onStartCommand(intent().putExtra(ApplyService.EXTRA_KIND, ApplyKind.Light.name), 0, 2)
        pass(1)
        assertTrue(log.runs.value.isEmpty(), "nothing has ended, and nothing was cancelled")

        shell.reply(ShellCommands.gfxInfo(ShellCommands.SystemUi), stdout = fixture("gfxinfo-vulkan.txt"))
        restarting.complete(Unit)
        pass(60)

        // Newest first: the run asked for, after the run at the lock.
        assertEquals(
            listOf(RunTrigger.Manual to ApplyKind.Light, RunTrigger.AtLock to ApplyKind.Light),
            log.runs.value.map { it.trigger to it.kind },
        )
        assertTrue(log.runs.value.none { it.result == RunResult.Cancelled }, "${log.runs.value.map { it.result }}")
    }
}
