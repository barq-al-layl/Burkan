package io.github.barqallayl.burkan.feature.apply.data

import io.github.barqallayl.burkan.core.model.AppErrorType
import io.github.barqallayl.burkan.core.model.Renderer
import io.github.barqallayl.burkan.core.model.RendererStatus
import io.github.barqallayl.burkan.core.model.ShellBackend
import io.github.barqallayl.burkan.core.model.UnexpectedError
import io.github.barqallayl.burkan.core.shell.FakeShellExecutor
import io.github.barqallayl.burkan.core.shell.PackageName
import io.github.barqallayl.burkan.core.shell.STOP_ALL_PREFIX
import io.github.barqallayl.burkan.core.shell.SettingKey
import io.github.barqallayl.burkan.core.shell.ShellCommands
import io.github.barqallayl.burkan.core.shell.ShellError
import io.github.barqallayl.burkan.core.shell.fixture
import io.github.barqallayl.burkan.core.shell.stopLine
import io.github.barqallayl.burkan.core.storage.FakeSettingsStorage
import io.github.barqallayl.burkan.feature.apply.FakeCapturedSettingsStorage
import io.github.barqallayl.burkan.feature.apply.FakeDeviceSettings
import io.github.barqallayl.burkan.feature.apply.FakeLockEvents
import io.github.barqallayl.burkan.feature.apply.FakeRecentApps
import io.github.barqallayl.burkan.feature.apply.FakeRunAnnouncer
import io.github.barqallayl.burkan.feature.apply.FakeSystemUiRestarts
import io.github.barqallayl.burkan.feature.apply.FakeUnfinishedRuns
import io.github.barqallayl.burkan.feature.apply.FakeVulkanProbe
import io.github.barqallayl.burkan.feature.apply.data.FixtureDevice.replyLikeFixtureDevice
import io.github.barqallayl.burkan.feature.apply.model.ApplyError
import io.github.barqallayl.burkan.feature.apply.model.ApplyKind
import io.github.barqallayl.burkan.feature.apply.model.RestartScope
import io.github.barqallayl.burkan.feature.apply.model.RestoredSetting
import io.github.barqallayl.burkan.feature.apply.model.RunTrigger
import io.github.barqallayl.burkan.feature.apply.model.StepKind
import io.github.barqallayl.burkan.feature.connection.data.FakeShellAccess
import io.github.barqallayl.burkan.feature.connection.data.FakeShizukuClient
import io.github.barqallayl.burkan.feature.connection.model.ConnectionError
import io.github.barqallayl.burkan.feature.connection.model.ConnectionRoute
import io.github.barqallayl.burkan.feature.log.data.FakeRunLogStorage
import io.github.barqallayl.burkan.feature.log.model.LoggedStep
import io.github.barqallayl.burkan.feature.log.model.RunResult
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test

class ApplyControllerTest {

    private val shell = FakeShellExecutor().apply {
        replyLikeFixtureDevice()
        reply(ShellCommands.getRenderer(), stdout = "\n")
        listOf(ShellCommands.SystemUi, FixtureDevice.Launcher, FixtureDevice.Keyboard).forEach {
            reply(ShellCommands.gfxInfo(it), stdout = fixture("gfxinfo-opengl.txt"))
        }
        // Once restarted, System UI answers on Vulkan.
        thenReply(ShellCommands.gfxInfo(ShellCommands.SystemUi), stdout = fixture("gfxinfo-vulkan.txt"))
    }
    private val access = FakeShellAccess(shell)
    private val log = FakeRunLogStorage()
    private val settings = FakeSettingsStorage()
    private val clock = SteppingClock()
    private val cooldown = SystemUiCooldown(FakeSystemUiRestarts(), FixedClock)
    private val lockEvents = FakeLockEvents()
    private val recentApps = FakeRecentApps()
    private val deviceSettings = FakeDeviceSettings()
    private val kept = FakeCapturedSettingsStorage()
    private val announcer = FakeRunAnnouncer()
    private val shizuku = FakeShizukuClient()
    private val unfinishedRuns = FakeUnfinishedRuns()
    private val probe = FakeVulkanProbe()
    private val controller = ApplyController(
        access,
        log,
        settings,
        cooldown,
        CapturedSettings(kept, deviceSettings, FixedClock),
        lockEvents,
        recentApps,
        clock,
        FixtureDevice.Self,
        announcer,
        shizuku,
        unfinishedRuns,
        probe,
    )

    @Test
    fun `a light run is logged with its steps`() = runTest {
        assertEquals(RunResult.Succeeded, controller.run(ApplyKind.Light, RunTrigger.Manual)?.result)

        val entry = log.runs.value.single()
        assertEquals(ApplyKind.Light, entry.kind)
        assertEquals(RunTrigger.Manual, entry.trigger)
        assertEquals(RunResult.Succeeded, entry.result)
        assertEquals(Instant.parse("2026-10-01T09:00:00Z"), entry.startedAt)
        assertEquals(5.seconds, entry.duration)
        assertEquals(
            listOf(StepKind.SetRenderer, StepKind.RestartLauncher, StepKind.RestartKeyboard, StepKind.RestartSystemUi),
            entry.steps.map { it.kind },
        )
        assertEquals(ApplyRunState.Idle, controller.state.value)
    }

    @Test
    fun `a fault of the app's own fails the run instead of taking the app down`() = runTest {
        shell.beforeEach = { command ->
            if (command.line.startsWith("setprop")) throw IllegalStateException("a bug")
        }

        val outcome = controller.run(ApplyKind.Light, RunTrigger.Manual)

        assertEquals(RunResult.Failed, outcome?.result)
        assertEquals(UnexpectedError, outcome?.error)
        val entry = log.runs.value.single()
        assertEquals(RunResult.Failed, entry.result)
        assertEquals(AppErrorType.Unexpected, entry.error)
        // The next run is not locked out.
        shell.beforeEach = {}
        assertEquals(RunResult.Succeeded, controller.run(ApplyKind.Light, RunTrigger.Manual)?.result)
    }

    @Test
    fun `the status read at the end of a run is kept, and the connection is let go`() = runTest {
        val outcome = controller.run(ApplyKind.Light, RunTrigger.Manual)

        val finalStatus = RendererStatus(Renderer.OpenGL, Renderer.Vulkan, Renderer.OpenGL, Renderer.OpenGL)
        assertEquals(finalStatus, outcome?.status)
        assertEquals(
            VerifiedStatus(finalStatus, Instant.parse("2026-10-01T09:00:05Z"), behind = emptySet()),
            controller.verified.value,
        )
        assertEquals(1, access.releases)
    }

    @Test
    fun `after a restart System UI is left for the next lock`() = runTest {
        val outcome = controller.run(ApplyKind.Light, RunTrigger.Boot)

        assertEquals(RunResult.Succeeded, outcome?.result)
        assertTrue(outcome?.systemUiDeferred == true)
        assertTrue("am crash \"\$(pidof -s com.android.systemui || echo com.android.systemui)\"" !in shell.lines)
        assertTrue(shell.lines.any { it.startsWith("am force-stop com.sec.android.app.launcher;") })
    }

    @Test
    fun `only the run after a restart waits for a shell that is not up yet`() = runTest {
        controller.run(ApplyKind.Light, RunTrigger.Boot)
        controller.run(ApplyKind.Light, RunTrigger.Manual)

        assertEquals(listOf(ApplyController.SHELL_PATIENCE_AFTER_BOOT, Duration.ZERO), access.patiences)
    }

    @Test
    fun `with Shizuku its own app is left running by a full run, so that it can start itself after a restart`() =
        runTest {
            settings.shellBackend.value = ShellBackend.Shizuku
            shell.reply(
                ShellCommands.listPackages(),
                stdout = fixture("pm-list-packages.txt") + "package:moe.shizuku.privileged.api\n",
                stderr = FixtureDevice.SECURE_FOLDER_ERROR,
            )

            controller.run(ApplyKind.Full, RunTrigger.Manual)

            val stopAll = shell.lines.single { it.startsWith("${STOP_ALL_PREFIX}stop_app com.android.systemui;") }
            assertFalse("moe.shizuku.privileged.api" in stopAll)
            assertTrue("com.example.notes;" in stopAll)
        }

    @Test
    fun `with wireless debugging a Shizuku app, if the phone has one, is restarted like any other`() = runTest {
        shell.reply(
            ShellCommands.listPackages(),
            stdout = fixture("pm-list-packages.txt") + "package:moe.shizuku.privileged.api\n",
            stderr = FixtureDevice.SECURE_FOLDER_ERROR,
        )

        controller.run(ApplyKind.Full, RunTrigger.Manual)

        val stopAll = shell.lines.single { it.startsWith("${STOP_ALL_PREFIX}stop_app com.android.systemui;") }
        assertTrue("moe.shizuku.privileged.api;" in stopAll)
    }

    @Test
    fun `a run keeps the way to a shell it began with, though Settings changes part way through`() = runTest {
        settings.shellBackend.value = ShellBackend.Shizuku
        shell.reply(
            ShellCommands.listPackages(),
            stdout = fixture("pm-list-packages.txt") + "package:moe.shizuku.privileged.api\n",
            stderr = FixtureDevice.SECURE_FOLDER_ERROR,
        )
        shell.beforeEach = { settings.shellBackend.value = ShellBackend.WirelessDebugging }

        controller.run(ApplyKind.Full, RunTrigger.Manual)

        assertEquals(listOf<ShellBackend?>(ShellBackend.Shizuku), access.backends)
        val stopAll = shell.lines.single { it.startsWith("${STOP_ALL_PREFIX}stop_app com.android.systemui;") }
        assertFalse("moe.shizuku.privileged.api" in stopAll)
    }

    @Test
    fun `with Shizuku a fork's app is left running under the name the fork gives it`() = runTest {
        settings.shellBackend.value = ShellBackend.Shizuku
        shizuku.app = PackageName.known("com.example.shizuku")
        shell.reply(
            ShellCommands.listPackages(),
            stdout = fixture("pm-list-packages.txt") + "package:com.example.shizuku\n",
            stderr = FixtureDevice.SECURE_FOLDER_ERROR,
        )

        controller.run(ApplyKind.Full, RunTrigger.Manual)

        val stopAll = shell.lines.single { it.startsWith("${STOP_ALL_PREFIX}stop_app com.android.systemui;") }
        assertFalse("com.example.shizuku" in stopAll)
    }

    @Test
    fun `with Shizuku that has no app, as Sui, only the user's own choices are left running`() = runTest {
        settings.shellBackend.value = ShellBackend.Shizuku
        shizuku.app = null
        shell.reply(
            ShellCommands.listPackages(),
            stdout = fixture("pm-list-packages.txt") + "package:moe.shizuku.privileged.api\n",
            stderr = FixtureDevice.SECURE_FOLDER_ERROR,
        )

        controller.run(ApplyKind.Full, RunTrigger.Manual)

        val stopAll = shell.lines.single { it.startsWith("${STOP_ALL_PREFIX}stop_app com.android.systemui;") }
        assertTrue("moe.shizuku.privileged.api;" in stopAll)
        assertTrue("com.example.notes;" in stopAll)
    }

    @Test
    fun `at the lock, adbd is given time to settle and only System UI is read before it restarts`() = runTest {
        lockEvents.lock()

        val outcome = controller.run(ApplyKind.Light, RunTrigger.AtLock)

        assertEquals(RunResult.Succeeded, outcome?.result)
        assertFalse(outcome?.systemUiDeferred == true)
        assertEquals(listOf(ApplyController.ADBD_SETTLE), access.settles)
        assertEquals(
            listOf(
                "getprop debug.hwui.renderer",
                "dumpsys gfxinfo com.android.systemui",
                // Which crashes there were before, to know the run's own.
                "dumpsys activity exit-info com.android.systemui; true",
                "setprop debug.hwui.renderer skiavk",
                "dumpsys activity exit-info com.android.systemui; true",
                "am crash \"\$(pidof -s com.android.systemui || echo com.android.systemui)\"",
            ),
            shell.lines.take(6),
        )
        val entry = log.runs.value.single()
        assertEquals(RunTrigger.AtLock, entry.trigger)
        assertEquals(StepKind.RestartSystemUi, entry.steps.last().kind)
    }

    @Test
    fun `a phone unlocked during the wait at the lock is not locked again`() = runTest {
        lockEvents.lock()

        val run = async { controller.run(ApplyKind.Light, RunTrigger.AtLock) }
        // The user unlocks while adbd settles, before the run has connected.
        advanceTimeBy(1.seconds)
        lockEvents.locked = false
        val outcome = run.await()

        assertEquals(RunResult.Postponed, outcome?.result)
        assertTrue(outcome?.systemUiDeferred == true, "left for the next lock")
        assertTrue(shell.lines.none { it.startsWith("am crash") }, "System UI was not restarted")
        assertEquals(1, access.releases, "the connection is closed and wireless debugging switched back")
        val entry = log.runs.value.single()
        assertEquals(RunTrigger.AtLock to RunResult.Postponed, entry.trigger to entry.result)
        assertTrue(entry.steps.none { it.kind == StepKind.RestartSystemUi })
    }

    @Test
    fun `a phone unlocked just before the crash is not locked again`() = runTest {
        lockEvents.lock()
        // The last thing read before the crash is System UI's renderer: the user unlocks while it is read.
        val systemUiRead = ShellCommands.gfxInfo(ShellCommands.SystemUi).line
        shell.beforeEach = { if (it.line == systemUiRead) lockEvents.locked = false }

        val outcome = controller.run(ApplyKind.Light, RunTrigger.AtLock)

        assertEquals(RunResult.Postponed, outcome?.result)
        assertTrue(shell.lines.none { it.startsWith("am crash") })
    }

    @Test
    fun `a full run logs its restore steps too`() = runTest {
        assertEquals(RunResult.Succeeded, controller.run(ApplyKind.Full, RunTrigger.Manual)?.result)

        val steps = log.runs.value.single().steps.map { it.kind }
        assertEquals(StepKind.StopApps(12), steps[1])
        assertEquals(StepKind.RestoreSetting(RestoredSetting.AutoRotation), steps[steps.size - 4])
        assertEquals(StepKind.RestartSystemUi, steps.last())
    }

    @Test
    fun `the user's exclusions are left running`() = runTest {
        settings.userExclusions.value = setOf(PackageName.known("org.example.weather"))

        controller.run(ApplyKind.Full, RunTrigger.Manual)

        val stopAll = shell.lines.single { it.startsWith("${STOP_ALL_PREFIX}stop_app com.android.systemui;") }
        assertFalse("org.example.weather" in stopAll)
        assertTrue("com.example.notes;" in stopAll)
    }

    @Test
    fun `a run limited to recent apps gives itself usage access, then restarts only those`() = runTest {
        recentApps.recent = listOf("org.example.chat", "com.sec.imsservice", "com.example.notes", "com.gone.app")
            .map(PackageName::known)
        val allow = ShellCommands.allowUsageAccess(FixtureDevice.Self)
        shell.beforeEach = { if (it == allow) recentApps.allowed = true }

        assertEquals(
            RunResult.Succeeded,
            controller.run(ApplyKind.Full, RunTrigger.Manual, RestartScope.Recent30)?.result,
        )

        assertTrue(allow.line in shell.lines)
        // The most recent first; one that is never stopped and one no longer installed are left out.
        assertTrue(stopLine("org.example.chat", "com.example.notes") in shell.lines)
        assertEquals(StepKind.StopApps(2), log.runs.value.single().steps[1].kind)
    }

    @Test
    fun `usage access already held is not asked for again`() = runTest {
        recentApps.allowed = true
        recentApps.recent = listOf(PackageName.known("org.example.chat"))

        controller.run(ApplyKind.Full, RunTrigger.Manual, RestartScope.Recent30)

        assertFalse(ShellCommands.allowUsageAccess(FixtureDevice.Self).line in shell.lines)
    }

    @Test
    fun `a limited run stops nothing when Android will not say which apps are recent`() = runTest {

        assertEquals(
            RunOutcome(RunResult.Failed, ApplyError.RecentAppsUnknown),
            controller.run(ApplyKind.Full, RunTrigger.Manual, RestartScope.Recent30)?.copy(status = null),
        )
        assertTrue(shell.lines.none { it.startsWith(STOP_ALL_PREFIX) || it.startsWith("am force-stop") })
    }

    @Test
    fun `a run that cannot connect is logged as failed, with why`() = runTest {
        access.failure = ConnectionError.NoWifi

        assertEquals(
            RunOutcome(RunResult.Failed, ConnectionError.NoWifi),
            controller.run(ApplyKind.Light, RunTrigger.Manual),
        )

        val entry = log.runs.value.single()
        assertEquals(AppErrorType.NoWifi, entry.error)
        assertEquals(emptyList(), entry.steps)
    }

    @Test
    fun `a failed step fails the run, and System UI is left alone`() = runTest {
        shell.fail(ShellCommands.crash(FixtureDevice.Keyboard), ShellError.ConnectionLost)

        val outcome = controller.run(ApplyKind.Light, RunTrigger.Manual)

        assertEquals(RunResult.Failed, outcome?.result)
        assertEquals(ShellError.ConnectionLost, outcome?.error)
        assertEquals(
            LoggedStep(StepKind.RestartKeyboard, AppErrorType.ConnectionLost),
            // How long it took is the real clock's to say, and is not this test's business.
            log.runs.value.single().steps.last().copy(duration = null),
        )
        assertTrue("am crash \"\$(pidof -s com.android.systemui || echo com.android.systemui)\"" !in shell.lines)
    }

    @Test
    fun `a cancelled run restores the settings and is logged as cancelled`() = runTest {
        val stopAll = CompletableDeferred<Unit>()
        shell.beforeEach = { command ->
            // Hold the bulk stop open until the run is cancelled.
            if (command.line.startsWith("${STOP_ALL_PREFIX}stop_app com.android.systemui;")) {
                stopAll.complete(Unit)
                awaitCancellation()
            }
        }

        val run = launch { controller.run(ApplyKind.Full, RunTrigger.Manual) }
        stopAll.await()
        run.cancel()
        run.join()

        val entry = log.runs.value.single()
        assertEquals(RunResult.Cancelled, entry.result)
        assertTrue(entry.steps.any { it.kind == StepKind.RestoreSetting(RestoredSetting.AutoRotation) })
        assertTrue(shell.lines.any { it.startsWith("settings put system accelerometer_rotation") })
        assertEquals(ApplyRunState.Idle, controller.state.value)
    }

    @Test
    fun `settings a run left changed when the app died are put back before the next run reads the phone`() = runTest {
        kept.kept = mapOf(RestoredSetting.AutoRotation to "1")
        var writtenByFirstCommand: List<Pair<SettingKey, String>>? = null
        shell.beforeEach = { writtenByFirstCommand = writtenByFirstCommand ?: deviceSettings.written.toList() }

        controller.run(ApplyKind.Light, RunTrigger.Manual)

        assertEquals(listOf(SettingKey.AutoRotation to "1"), writtenByFirstCommand)
        assertEquals(emptyMap(), kept.kept)
    }

    @Test
    fun `when the app opens, settings a run left changed when the app died are put back`() = runTest {
        kept.kept = mapOf(RestoredSetting.EdgeEnabled to "1")

        controller.putBackInterrupted()

        assertEquals(listOf(SettingKey.EdgeEnabled to "1"), deviceSettings.written)
        assertEquals(emptyMap(), kept.kept)
    }

    @Test
    fun `settings kept by a run in progress are left for that run to put back`() = runTest {
        val stopping = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        shell.beforeEach = { command ->
            if (command.line.startsWith("${STOP_ALL_PREFIX}stop_app com.android.systemui;")) {
                stopping.complete(Unit)
                release.await()
            }
        }
        val run = async { controller.run(ApplyKind.Full, RunTrigger.Manual) }
        stopping.await()

        controller.putBackInterrupted()

        assertEquals(emptyList(), deviceSettings.written)
        assertEquals(
            setOf(RestoredSetting.AutoRotation, RestoredSetting.AccessibilityServices, RestoredSetting.EdgeEnabled),
            kept.kept.keys,
        )
        release.complete(Unit)
        run.await()
        assertEquals(emptyMap(), kept.kept, "back through the shell, so nothing is kept any longer")
        assertEquals(emptyList(), deviceSettings.written)
    }

    @Test
    fun `a second run while one is going does not start`() = runTest {
        val crashing = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        shell.beforeEach = {
            if (it == ShellCommands.crash(ShellCommands.SystemUi)) {
                crashing.complete(Unit)
                release.await()
            }
        }

        val first = async { controller.run(ApplyKind.Light, RunTrigger.Manual) }
        crashing.await()
        assertNull(controller.run(ApplyKind.Full, RunTrigger.Manual))
        release.complete(Unit)

        assertEquals(RunResult.Succeeded, first.await()?.result)
        assertEquals(1, log.runs.value.size)
    }

    @Test
    fun `a run that finds Vulkan already in place changes nothing`() = runTest {
        shell.reply(ShellCommands.getRenderer(), stdout = "skiavk\n")
        listOf(ShellCommands.SystemUi, FixtureDevice.Launcher, FixtureDevice.Keyboard).forEach {
            shell.reply(ShellCommands.gfxInfo(it), stdout = fixture("gfxinfo-vulkan.txt"))
        }

        val outcome = controller.run(ApplyKind.Light, RunTrigger.Boot)

        val vulkan = RendererStatus(Renderer.Vulkan, Renderer.Vulkan, Renderer.Vulkan, Renderer.Vulkan)
        assertEquals(RunOutcome(RunResult.AlreadyApplied, status = vulkan, behind = emptySet()), outcome)
        assertEquals(
            listOf(
                "getprop debug.hwui.renderer",
                "cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME",
                "settings get secure default_input_method",
                "dumpsys gfxinfo com.android.systemui",
                "dumpsys gfxinfo com.sec.android.app.launcher",
                "dumpsys gfxinfo com.samsung.android.honeyboard",
                // Asked so that Home can say which open apps are behind, without connecting again.
                "dumpsys gfxinfo",
            ),
            shell.lines,
        )
        assertEquals(RunResult.AlreadyApplied, log.runs.value.single().result)
        assertEquals(emptySet(), controller.verified.value?.behind)
    }

    @Test
    fun `only what is not in place yet is done`() = runTest {
        shell.reply(ShellCommands.getRenderer(), stdout = "skiavk\n")
        shell.reply(ShellCommands.gfxInfo(FixtureDevice.Launcher), stdout = fixture("gfxinfo-vulkan.txt"))
        shell.reply(ShellCommands.gfxInfo(FixtureDevice.Keyboard), stdout = fixture("gfxinfo-vulkan.txt"))

        val outcome = controller.run(ApplyKind.Light, RunTrigger.Manual)

        assertEquals(RunResult.Succeeded, outcome?.result)
        assertEquals(listOf(StepKind.RestartSystemUi), log.runs.value.single().steps.map { it.kind })
        assertTrue(shell.lines.none { it.startsWith("setprop") }, "the property was set already")
    }

    @Test
    fun `the run at the lock, after the first part set the property, only restarts System UI`() = runTest {
        shell.reply(ShellCommands.getRenderer(), stdout = "skiavk\n")
        lockEvents.lock()

        controller.run(ApplyKind.Light, RunTrigger.AtLock)

        assertEquals(
            listOf(
                "getprop debug.hwui.renderer",
                "dumpsys gfxinfo com.android.systemui",
                // Which crashes there were before, to know the run's own.
                "dumpsys activity exit-info com.android.systemui; true",
                "am crash \"\$(pidof -s com.android.systemui || echo com.android.systemui)\"",
            ),
            shell.lines.take(4),
        )
        assertEquals(listOf(StepKind.RestartSystemUi), log.runs.value.single().steps.map { it.kind })
    }

    @Test
    fun `with Shizuku the run says it connects to Shizuku, not to wireless debugging`() = runTest {
        settings.shellBackend.value = ShellBackend.Shizuku
        val states = mutableListOf<ApplyRunState>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { controller.state.collect { states += it } }

        controller.run(ApplyKind.Light, RunTrigger.Manual)
        runCurrent()

        val phases = states.filterIsInstance<ApplyRunState.Running>().map { it.phase }
        assertEquals(RunPhase.ConnectingToShizuku, phases.first())
        assertFalse(RunPhase.Connecting in phases)
    }

    @Test
    fun `the state follows the run, step by step, with the plan once it is made`() = runTest {
        val states = mutableListOf<ApplyRunState>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { controller.state.collect { states += it } }

        controller.run(ApplyKind.Light, RunTrigger.Manual)
        runCurrent()

        val planned = listOf(
            StepKind.SetRenderer,
            StepKind.RestartLauncher,
            StepKind.RestartKeyboard,
            StepKind.RestartSystemUi,
        )
        val running = { phase: RunPhase, plan: List<StepKind> ->
            ApplyRunState.Running(ApplyKind.Light, RunTrigger.Manual, phase, plan)
        }
        assertEquals(
            listOf(
                ApplyRunState.Idle,
                running(RunPhase.Connecting, emptyList()),
                running(RunPhase.Reading, emptyList()),
                running(RunPhase.Step(StepKind.SetRenderer), planned),
                running(RunPhase.Step(StepKind.RestartLauncher), planned),
                running(RunPhase.Step(StepKind.RestartKeyboard), planned),
                running(RunPhase.Step(StepKind.RestartSystemUi), planned),
                running(RunPhase.Checking, planned),
                ApplyRunState.Idle,
            ),
            states,
        )
    }

    /** Starts at a fixed time and moves five seconds on each reading. */
    private class SteppingClock : Clock {
        private var next = Instant.parse("2026-10-01T09:00:00Z")

        override fun now(): Instant = next.also { next += 5.seconds }
    }

    private fun onVulkan() {
        shell.reply(ShellCommands.getRenderer(), stdout = "skiavk\n")
        listOf(ShellCommands.SystemUi, FixtureDevice.Launcher, FixtureDevice.Keyboard).forEach {
            shell.reply(ShellCommands.gfxInfo(it), stdout = fixture("gfxinfo-vulkan.txt"))
        }
    }

    @Test
    fun `going back clears the property and restarts the surfaces, System UI last and checked on OpenGL`() = runTest {
        onVulkan()
        shell.thenReply(ShellCommands.gfxInfo(ShellCommands.SystemUi), stdout = fixture("gfxinfo-opengl.txt"))

        assertEquals(RunResult.Succeeded, controller.run(ApplyKind.Revert, RunTrigger.Manual)?.result)

        val entry = log.runs.value.single()
        assertEquals(ApplyKind.Revert, entry.kind)
        assertEquals(
            listOf(
                StepKind.ClearRenderer,
                StepKind.RestartLauncher,
                StepKind.RestartKeyboard,
                StepKind.RestartSystemUi,
            ),
            entry.steps.map { it.kind },
        )
        assertTrue("setprop debug.hwui.renderer ''" in shell.lines)
        assertTrue("setprop debug.hwui.renderer skiavk" !in shell.lines)
    }

    @Test
    fun `going back on a phone that is not on Vulkan changes nothing`() = runTest {
        assertEquals(RunResult.AlreadyApplied, controller.run(ApplyKind.Revert, RunTrigger.Manual)?.result)

        assertTrue(shell.lines.none { it.startsWith("setprop") || it.startsWith("am ") })
    }

    @Test
    fun `catching up restarts only the open apps that are behind, and no surface`() = runTest {
        onVulkan()
        shell.reply(ShellCommands.gfxInfoAll(), stdout = fixture("gfxinfo-all.txt"))

        val outcome = controller.run(ApplyKind.OpenApps, RunTrigger.Manual)

        assertEquals(RunResult.Succeeded, outcome?.result)
        // It applies nothing, so it settles nothing the apply after a restart waits for.
        assertEquals(true, outcome?.appsOnly)

        // In the order the phone lists its packages. Not the keyboard, the launcher, the wallpaper or the service
        // that keeps calls working, though each is on OpenGL too.
        assertTrue(stopLine("com.example.notes", "org.example.weather", "org.example.chat") in shell.lines)
        assertTrue(shell.lines.none { it.startsWith("am crash") || it.startsWith("setprop") })
        val kinds = log.runs.value.single().steps.map { it.kind }
        assertEquals(StepKind.StopApps(3), kinds.first())
        assertTrue(StepKind.RestartSystemUi !in kinds)
    }

    @Test
    fun `one app can be caught up alone`() = runTest {
        onVulkan()
        shell.reply(ShellCommands.gfxInfoAll(), stdout = fixture("gfxinfo-all.txt"))

        controller.run(ApplyKind.OpenApps, RunTrigger.Manual, only = setOf(PackageName.known("org.example.chat")))

        assertTrue(stopLine("org.example.chat") in shell.lines)
        assertTrue(shell.lines.none { "com.example.notes" in it && it.startsWith("am ") })
    }

    @Test
    fun `the run at the lock says which open apps it left behind, for the notice that it is done`() = runTest {
        shell.reply(ShellCommands.gfxInfoAll(), stdout = fixture("gfxinfo-all.txt"))

        val outcome = controller.run(ApplyKind.Light, RunTrigger.AtLock)

        assertEquals(setOf(PackageName.known("net.example.reader")), outcome?.behind)
    }

    @Test
    fun `catching up with nothing behind changes nothing`() = runTest {
        onVulkan()

        assertEquals(RunResult.AlreadyApplied, controller.run(ApplyKind.OpenApps, RunTrigger.Manual)?.result)

        assertTrue(shell.lines.none { it.startsWith("am ") })
    }

    @Test
    fun `a run says which open apps it left behind`() = runTest {
        shell.reply(ShellCommands.gfxInfoAll(), stdout = fixture("gfxinfo-all.txt"))

        controller.run(ApplyKind.Light, RunTrigger.Manual)

        // The fake phone's property never changes, so new apps still get OpenGL, and it is the one app on Vulkan
        // that is behind.
        assertEquals(setOf(PackageName.known("net.example.reader")), controller.verified.value?.behind)
    }

    @Test
    fun `a run nobody confirmed leaves System UI alone on a phone in use, for the next lock`() = runTest {
        val outcome = controller.run(ApplyKind.Light, RunTrigger.External)

        assertEquals(RunResult.Postponed, outcome?.result)
        assertTrue(outcome?.systemUiDeferred == true)
        assertTrue(shell.lines.none { it.startsWith("am crash") && "com.android.systemui" in it })
        // The rest of it was done.
        assertTrue("setprop debug.hwui.renderer skiavk" in shell.lines)
    }

    @Test
    fun `a run nobody confirmed restarts System UI when the phone is locked`() = runTest {
        lockEvents.locked = true

        val outcome = controller.run(ApplyKind.Full, RunTrigger.External)

        assertEquals(RunResult.Succeeded, outcome?.result)
        assertTrue("am crash \"\$(pidof -s com.android.systemui || echo com.android.systemui)\"" in shell.lines)
        assertEquals(RunTrigger.External, log.runs.value.single().trigger)
    }

    @Test
    fun `a run that ends is announced once, after it is in the log`() = runTest {
        controller.run(ApplyKind.Light, RunTrigger.Manual)

        assertEquals(log.runs.value, announcer.finished)
        assertEquals(listOf(false), announcer.waitsForLock)
    }

    @Test
    fun `a run that left System UI for the lock is announced as waiting for it, though it succeeded`() = runTest {
        controller.run(ApplyKind.Light, RunTrigger.Boot)

        assertEquals(RunResult.Succeeded, announcer.finished.single().result)
        assertEquals(listOf(true), announcer.waitsForLock)
    }

    @Test
    fun `the log keeps how the run reached the shell, when it did`() = runTest {
        access.route = ConnectionRoute.WifiAddress
        controller.run(ApplyKind.Light, RunTrigger.Manual)
        access.failure = ConnectionError.NoWifi
        controller.run(ApplyKind.Light, RunTrigger.Manual)

        assertEquals(listOf(null, ConnectionRoute.WifiAddress), log.runs.value.map { it.route })
    }

    @Test
    fun `a run that could not connect is announced too, with why`() = runTest {
        access.failure = ConnectionError.NoWifi

        controller.run(ApplyKind.Light, RunTrigger.External)

        val run = announcer.finished.single()
        assertEquals(RunResult.Failed, run.result)
        assertEquals(AppErrorType.NoWifi, run.error)
    }

    @Test
    fun `the log keeps what the phone ran on before and after, and how long each step took`() = runTest {
        controller.run(ApplyKind.Light, RunTrigger.Manual)

        val entry = log.runs.value.single()
        assertEquals(RendererStatus(Renderer.OpenGL, Renderer.OpenGL, Renderer.OpenGL, Renderer.OpenGL), entry.before)
        // The fake phone's property never changes; System UI answers on Vulkan once restarted.
        assertEquals(RendererStatus(Renderer.OpenGL, Renderer.Vulkan, Renderer.OpenGL, Renderer.OpenGL), entry.after)
        assertTrue(entry.preparing != null)
        assertEquals(0, entry.behind)
        assertTrue(entry.steps.isNotEmpty() && entry.steps.all { it.duration != null })
    }

    @Test
    fun `a command that fails leaves its own words in the log`() = runTest {
        shell.reply(
            ShellCommands.setVulkanRenderer(),
            stderr = "\nsetprop: failed to set property\nmore\n",
            exitCode = 1,
        )

        controller.run(ApplyKind.Light, RunTrigger.Manual)

        val step = log.runs.value.single().steps.single()
        assertEquals(AppErrorType.CommandFailed, step.error)
        assertEquals("exit 1: setprop: failed to set property", step.detail)
    }

    @Test
    fun `a run that changed nothing still says what it found`() = runTest {
        onVulkan()

        controller.run(ApplyKind.Light, RunTrigger.Manual)

        val entry = log.runs.value.single()
        assertEquals(RunResult.AlreadyApplied, entry.result)
        assertEquals(RendererStatus(Renderer.Vulkan, Renderer.Vulkan, Renderer.Vulkan, Renderer.Vulkan), entry.before)
        assertEquals(entry.before, entry.after)
    }

    private val parts = listOf(ShellCommands.SystemUi, FixtureDevice.Launcher, FixtureDevice.Keyboard)

    /** System UI answers on OpenGL each time, where [shell] has it on Vulkan from the second time on. */
    private fun systemUiIsNotRestarted() =
        shell.reply(ShellCommands.gfxInfo(ShellCommands.SystemUi), stdout = fixture("gfxinfo-opengl.txt"))

    /** The launcher's crashes each time the phone is asked, the first before the run's first step. */
    private fun launcherCrashes(vararg counts: Int) = counts.forEach {
        shell.thenReply(ShellCommands.exitInfo(parts), stdout = exitInfo(FixtureDevice.Launcher to it))
    }

    @Test
    fun `where a trial of Vulkan crashes, no part of the phone is restarted on it`() = runTest {
        systemUiIsNotRestarted()
        probe.breaks = true
        shell.beforeEach = { command ->
            // Tried with Vulkan set, or it would say nothing.
            if (command.line == ShellCommands.setVulkanRenderer().line) assertEquals(0, probe.trials)
        }

        val outcome = assertNotNull(controller.run(ApplyKind.Light, RunTrigger.Boot))

        assertEquals(RunResult.Failed to ApplyError.TrialCrashed, outcome.result to outcome.error)
        assertEquals(1, probe.trials)
        assertEquals(
            listOf(LoggedStep(StepKind.SetRenderer, AppErrorType.TrialCrashed), LoggedStep(StepKind.GoBack)),
            log.runs.value.single().steps.map { it.copy(duration = null) },
        )
        assertEquals(
            listOf(ShellCommands.setVulkanRenderer().line, ShellCommands.clearRenderer().line),
            shell.lines.filter { it.startsWith("setprop") },
        )
        assertFalse(shell.lines.any { it.startsWith("am crash") || it.startsWith("am force-stop") })
        assertFalse(unfinishedRuns.unfinished)
    }

    @Test
    fun `Vulkan is tried once by every run that moves a part of the phone to it, and by no other`() = runTest {
        controller.run(ApplyKind.Light, RunTrigger.Manual)
        assertEquals(1, probe.trials)

        // Set already, by a run that was cancelled for one: that is no word on whether it works.
        shell.reply(ShellCommands.getRenderer(), stdout = "skiavk\n")
        controller.run(ApplyKind.Light, RunTrigger.Manual)
        assertEquals(2, probe.trials)

        controller.run(ApplyKind.Revert, RunTrigger.Manual)
        controller.run(ApplyKind.OpenApps, RunTrigger.Manual)
        assertEquals(2, probe.trials)
    }

    @Test
    fun `with Vulkan set already, a trial that crashes still comes before anything is restarted`() = runTest {
        systemUiIsNotRestarted()
        probe.breaks = true
        shell.reply(ShellCommands.getRenderer(), stdout = "skiavk\n")

        val outcome = assertNotNull(controller.run(ApplyKind.Light, RunTrigger.Manual))

        assertEquals(ApplyError.TrialCrashed, outcome.error)
        assertEquals(
            listOf(LoggedStep(StepKind.RestartLauncher, AppErrorType.TrialCrashed), LoggedStep(StepKind.GoBack)),
            log.runs.value.single().steps.map { it.copy(duration = null) },
        )
        assertTrue(ShellCommands.clearRenderer().line in shell.lines)
        assertFalse(shell.lines.any { it.startsWith("am crash") || it.startsWith("am force-stop") })
    }

    @Test
    fun `at the lock too, System UI is not restarted on a Vulkan that a trial crashes on`() = runTest {
        systemUiIsNotRestarted()
        probe.breaks = true
        lockEvents.locked = true
        shell.reply(ShellCommands.getRenderer(), stdout = "skiavk\n")

        val outcome = assertNotNull(controller.run(ApplyKind.Light, RunTrigger.AtLock))

        assertEquals(ApplyError.TrialCrashed, outcome.error)
        assertFalse(ShellCommands.crash(ShellCommands.SystemUi).line in shell.lines)
        assertTrue(ShellCommands.clearRenderer().line in shell.lines)
    }

    @Test
    fun `cancelled during the trial, a run hears it out and goes back where it crashed`() = runTest {
        probe.breaks = true
        val run = launch { controller.run(ApplyKind.Light, RunTrigger.Manual) }
        probe.whileTrying = { run.cancel() }

        run.join()

        assertTrue(ShellCommands.clearRenderer().line in shell.lines)
        val entry = log.runs.value.single()
        assertEquals(RunResult.Failed, entry.result, "what the user has to know is that Vulkan crashes")
        assertEquals(listOf(StepKind.SetRenderer, StepKind.GoBack), entry.steps.map { it.kind })
    }

    @Test
    fun `cancelled during a trial that works, a run is cancelled and leaves the phone as any cancelled run does`() =
        runTest {
            val run = launch { controller.run(ApplyKind.Light, RunTrigger.Manual) }
            probe.whileTrying = { run.cancel() }

            run.join()

            assertEquals(RunResult.Cancelled, log.runs.value.single().result)
            assertFalse(ShellCommands.clearRenderer().line in shell.lines)
            assertFalse(ShellCommands.restartLauncher(FixtureDevice.Launcher).line in shell.lines)
            assertFalse(unfinishedRuns.unfinished)
        }

    @Test
    fun `a run cancelled because the phone is crashing goes back all the same`() = runTest {
        systemUiIsNotRestarted()
        // Before the run and after the property was set. The launcher crashes as it is restarted, and the user cancels.
        launcherCrashes(0, 0, 2)
        val run = launch { controller.run(ApplyKind.Light, RunTrigger.Manual) }
        val restart = ShellCommands.restartLauncher(FixtureDevice.Launcher).line
        shell.beforeEach = { command ->
            if (command.line == restart && ShellCommands.clearRenderer().line !in shell.lines) {
                run.cancel()
                currentCoroutineContext().ensureActive()
            }
        }

        run.join()

        val entry = log.runs.value.single()
        assertEquals(RunResult.Failed, entry.result)
        assertEquals(
            listOf(
                LoggedStep(StepKind.SetRenderer),
                LoggedStep(StepKind.RestartLauncher, AppErrorType.CrashesOnVulkan),
                LoggedStep(StepKind.GoBack),
            ),
            entry.steps.map { it.copy(duration = null) },
        )
    }

    @Test
    fun `cancelled during the check at the end, a run still goes back when the phone is crashing`() = runTest {
        // Before the run, after each of its two steps, and at the end.
        launcherCrashes(0, 0, 0, 2)
        shell.reply(ShellCommands.gfxInfo(FixtureDevice.Keyboard), stdout = "No process found")
        val run = launch { controller.run(ApplyKind.Light, RunTrigger.Boot) }
        shell.beforeEach = { command ->
            val restarted = ShellCommands.restartLauncher(FixtureDevice.Launcher).line in shell.lines
            if (restarted && command.line == ShellCommands.getRenderer().line) {
                run.cancel()
                currentCoroutineContext().ensureActive()
            }
        }

        run.join()

        assertTrue(ShellCommands.clearRenderer().line in shell.lines)
        assertEquals(AppErrorType.CrashesOnVulkan, log.runs.value.single().error)
    }

    @Test
    fun `crashes are what the run ends in, also when a step had failed for another reason`() = runTest {
        launcherCrashes(0, 0, 2)
        shell.reply(ShellCommands.restartLauncher(FixtureDevice.Launcher), stderr = "Error", exitCode = 1)

        val outcome = assertNotNull(controller.run(ApplyKind.Light, RunTrigger.Boot))

        assertIs<ApplyError.VulkanTrouble>(outcome.error)
        assertTrue(ShellCommands.clearRenderer().line in shell.lines)
        assertEquals(AppErrorType.CrashesOnVulkan, log.runs.value.single().error)
    }

    @Test
    fun `a launcher that keeps crashing on Vulkan stops the run and is taken back to OpenGL`() = runTest {
        systemUiIsNotRestarted()
        // Before the run, after the property was set, and after the launcher was restarted.
        launcherCrashes(0, 0, 2)
        shell.thenReply(ShellCommands.getRenderer(), stdout = "skiavk\n")
        shell.reply(ShellCommands.gfxInfo(FixtureDevice.Launcher), stdout = "No process found")

        val outcome = assertNotNull(controller.run(ApplyKind.Light, RunTrigger.Boot))

        assertEquals(RunResult.Failed, outcome.result)
        assertEquals(ApplyError.CrashesOnVulkan, outcome.error)
        assertFalse(outcome.systemUiDeferred, "nothing is left for the lock")
        assertEquals(
            listOf(
                LoggedStep(StepKind.SetRenderer),
                LoggedStep(StepKind.RestartLauncher, AppErrorType.CrashesOnVulkan),
                LoggedStep(StepKind.GoBack),
            ),
            log.runs.value.single().steps.map { it.copy(duration = null) },
        )
        assertFalse(shell.lines.any { it == ShellCommands.crash(ShellCommands.SystemUi).line })
    }

    @Test
    fun `the way back is these commands, in this order`() = runTest {
        systemUiIsNotRestarted()
        launcherCrashes(0, 0, 2)
        shell.reply(ShellCommands.gfxInfo(FixtureDevice.Launcher), stdout = "No process found")
        val status = listOf(
            ShellCommands.getRenderer(),
            ShellCommands.resolveHomeActivity(),
            ShellCommands.getSetting(SettingKey.DefaultInputMethod),
            ShellCommands.gfxInfo(ShellCommands.SystemUi),
            ShellCommands.gfxInfo(FixtureDevice.Launcher),
            ShellCommands.gfxInfo(FixtureDevice.Keyboard),
        )

        controller.run(ApplyKind.Light, RunTrigger.Boot)

        // OpenGL is set first of all, and only then is the launcher started on it. Then Home is told how things stand.
        val expected = listOf(ShellCommands.clearRenderer()) + status + ShellCommands.exitInfo(parts) +
            ShellCommands.restartLauncher(FixtureDevice.Launcher) + status + ShellCommands.gfxInfoAll()
        assertEquals(
            expected.map { it.line },
            shell.lines.dropWhile { it != ShellCommands.clearRenderer().line }.take(expected.size),
        )
    }

    @Test
    fun `System UI that came up well on Vulkan is left there by the way back, which says so`() = runTest {
        // Before the run, after each of its four steps, and at the end, when the launcher has begun to crash.
        launcherCrashes(0, 0, 0, 0, 0, 2)

        val outcome = assertNotNull(controller.run(ApplyKind.Light, RunTrigger.Manual))

        assertEquals(Renderer.Vulkan, outcome.status?.systemUi)
        assertEquals(ApplyError.SystemUiLeftOnVulkan, outcome.error)
        val last = log.runs.value.single().steps.last()
        assertEquals(StepKind.GoBack to AppErrorType.SystemUiLeftOnVulkan, last.kind to last.error)
        assertEquals(1, shell.lines.count { it == ShellCommands.crash(ShellCommands.SystemUi).line })
    }

    @Test
    fun `crashes that begin only after the last step are found by the check at the end`() = runTest {
        systemUiIsNotRestarted()
        // Before the run, after each of its three steps, and at the end.
        launcherCrashes(0, 0, 0, 0, 2)

        val outcome = assertNotNull(controller.run(ApplyKind.Light, RunTrigger.Boot))

        assertEquals(ApplyError.CrashesOnVulkan, outcome.error)
        val entry = log.runs.value.single()
        assertEquals(AppErrorType.CrashesOnVulkan, entry.error)
        assertEquals(StepKind.GoBack, entry.steps.last().kind)
        assertTrue(entry.steps.all { it.error == null })
    }

    @Test
    fun `System UI that keeps crashing is not waited for to the end, and comes back on OpenGL`() = runTest {
        val crashed = ShellCommands.exitInfo(parts)
        // Before the run, after each of its three steps, and while System UI should be coming up.
        repeat(4) { shell.thenReply(crashed, stdout = exitInfo(ShellCommands.SystemUi to 0)) }
        shell.thenReply(crashed, stdout = exitInfo(ShellCommands.SystemUi to 2))
        val systemUi = ShellCommands.gfxInfo(ShellCommands.SystemUi)
        shell.reply(systemUi, stdout = fixture("gfxinfo-opengl.txt"))
        shell.beforeEach = { command ->
            if (command.line == ShellCommands.crash(ShellCommands.SystemUi).line) shell.reply(systemUi, stdout = "")
            if (command.line == ShellCommands.clearRenderer().line) {
                shell.reply(systemUi, stdout = fixture("gfxinfo-opengl.txt"))
            }
        }

        val outcome = assertNotNull(controller.run(ApplyKind.Light, RunTrigger.Manual))

        assertEquals(ApplyError.CrashesOnVulkan, outcome.error)
        val steps = log.runs.value.single().steps
        assertEquals(StepKind.RestartSystemUi to AppErrorType.CrashesOnVulkan, steps[3].kind to steps[3].error)
        assertEquals(StepKind.GoBack to null, steps[4].kind to steps[4].error)
        assertEquals(1, shell.lines.count { it == ShellCommands.crash(ShellCommands.SystemUi).line })
    }

    @Test
    fun `a phone that cannot be taken back is said to be still in trouble`() = runTest {
        launcherCrashes(0, 0, 2)
        shell.fail(ShellCommands.clearRenderer(), ShellError.ConnectionLost)

        val outcome = assertNotNull(controller.run(ApplyKind.Light, RunTrigger.Boot))

        assertEquals(ApplyError.NotBackOnOpenGl, outcome.error)
        assertEquals(
            AppErrorType.NotBackOnOpenGl,
            log.runs.value.single().steps.single { it.kind == StepKind.GoBack }.error,
        )
    }

    @Test
    fun `cancelled while it goes back, a run finishes that first`() = runTest {
        launcherCrashes(0, 0, 2)
        shell.reply(ShellCommands.gfxInfo(FixtureDevice.Launcher), stdout = "No process found")
        val run = launch { controller.run(ApplyKind.Light, RunTrigger.Manual) }
        shell.beforeEach = { command -> if (command.line == ShellCommands.clearRenderer().line) run.cancel() }

        run.join()

        val restart = ShellCommands.restartLauncher(FixtureDevice.Launcher).line
        assertEquals(2, shell.lines.count { it == restart }, "once onto Vulkan, and once back")
        assertEquals(StepKind.GoBack, log.runs.value.single().steps.last().kind)
    }

    @Test
    fun `going back to OpenGL and restarting open apps do not ask about crashes`() = runTest {
        controller.run(ApplyKind.Revert, RunTrigger.Manual)
        controller.run(ApplyKind.OpenApps, RunTrigger.Manual)

        assertFalse(shell.lines.any { "exit-info" in it })
        assertEquals(0, unfinishedRuns.begun)
    }

    @Test
    fun `a run to Vulkan is unfinished until it has ended with the phone answering`() = runTest {
        shell.beforeEach = { command ->
            if (command.line == ShellCommands.setVulkanRenderer().line) assertTrue(unfinishedRuns.unfinished)
        }
        controller.run(ApplyKind.Light, RunTrigger.Manual)
        assertEquals(1, unfinishedRuns.begun)
        assertFalse(unfinishedRuns.unfinished)
    }

    @Test
    fun `a run that lost the phone part way stays unfinished, also after one that could not connect`() = runTest {
        shell.beforeEach = { command ->
            if (command.line == ShellCommands.restartLauncher(FixtureDevice.Launcher).line) {
                shell.fail(ShellCommands.restartLauncher(FixtureDevice.Launcher), ShellError.ConnectionLost)
                shell.fail(ShellCommands.getRenderer(), ShellError.ConnectionLost)
            }
        }
        controller.run(ApplyKind.Light, RunTrigger.Boot)
        assertTrue(unfinishedRuns.unfinished)

        access.failure = ConnectionError.DaemonNotFound
        controller.run(ApplyKind.Light, RunTrigger.Manual)
        assertTrue(unfinishedRuns.unfinished)
    }
}
