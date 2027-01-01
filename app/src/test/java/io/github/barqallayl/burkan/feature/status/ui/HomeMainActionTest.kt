package io.github.barqallayl.burkan.feature.status.ui

import io.github.barqallayl.burkan.core.model.AppErrorType
import io.github.barqallayl.burkan.core.model.Renderer
import io.github.barqallayl.burkan.core.model.Renderer.OpenGL
import io.github.barqallayl.burkan.core.model.Renderer.Vulkan
import io.github.barqallayl.burkan.core.model.RendererStatus
import io.github.barqallayl.burkan.core.shell.PackageName
import io.github.barqallayl.burkan.feature.apply.data.ApplyRunState
import io.github.barqallayl.burkan.feature.apply.data.RunPhase
import io.github.barqallayl.burkan.feature.apply.model.ApplyKind
import io.github.barqallayl.burkan.feature.apply.model.RestoredSetting
import io.github.barqallayl.burkan.feature.apply.model.RunTrigger
import io.github.barqallayl.burkan.feature.apply.model.StepKind
import io.github.barqallayl.burkan.feature.connection.model.ConnectionError
import io.github.barqallayl.burkan.feature.log.model.LoggedStep
import io.github.barqallayl.burkan.feature.log.model.RunLogEntry
import io.github.barqallayl.burkan.feature.log.model.RunResult
import io.github.barqallayl.burkan.feature.status.model.BehindApp
import io.github.barqallayl.burkan.feature.status.model.Headline
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** Home's main action follows what there is to do. */
class HomeMainActionTest {

    @Test
    fun `a second tap cannot turn Apply into Cancel or Done into another apply`() {
        var now = 0L
        val taps = HomeActionGuard(300) { now }
        val events = mutableListOf<String>()
        val apply = taps.guard { events += "apply" }
        val cancel = taps.guard { events += "cancel" }
        apply()
        now = 100
        cancel()
        now = 350
        taps.perform { events += "done" }
        now = 500
        apply()
        now = 800
        apply()
        assertEquals(listOf("apply", "done", "apply"), events)
    }

    @Test
    fun `a confirmation protects the action that appears underneath it`() {
        var now = 0L
        val taps = HomeActionGuard(300) { now }
        val events = mutableListOf<String>()
        taps.perform { events += "ask" }
        now = 250
        taps.confirmed { events += "confirm" }
        now = 400
        taps.perform { events += "cancel" }
        assertEquals(listOf("ask", "confirm"), events)
    }

    @Test
    fun `a read with no known renderer offers another read`() {
        val unknown = Renderer.Unknown
        val state = HomeState(status = StatusState.Loaded(RendererStatus(unknown, unknown, unknown, unknown)))
        assertEquals(Headline.Unknown, state.headline)
        assertEquals(MainAction.Retry, state.mainAction)
    }

    private val active = StatusState.Loaded(RendererStatus(Vulkan, Vulkan, Vulkan, Vulkan))
    private val notApplied = StatusState.Loaded(RendererStatus(OpenGL, OpenGL, OpenGL, OpenGL))
    private val systemUiLeft = StatusState.Loaded(RendererStatus(Vulkan, OpenGL, Vulkan, Vulkan))
    private val chat = BehindApp(PackageName.known("com.example.chat"), "Chat")

    @Test
    fun `nothing applied asks for Apply now`() {
        assertEquals(MainAction.Apply, HomeState(status = notApplied).mainAction)
    }

    @Test
    fun `Vulkan active with apps left behind offers to restart them`() {
        assertEquals(MainAction.RestartBehind(1), HomeState(status = active, behind = listOf(chat)).mainAction)
    }

    @Test
    fun `Vulkan active with nothing left behind keeps Apply now quiet`() {
        assertEquals(MainAction.ApplyQuietly, HomeState(status = active, behind = emptyList()).mainAction)
        // The open apps not read yet: nothing to offer about them.
        assertEquals(MainAction.ApplyQuietly, HomeState(status = active).mainAction)
    }

    @Test
    fun `waiting for the lock has nothing to do`() {
        val state = HomeState(status = systemUiLeft, systemUiAtNextLock = true)
        assertEquals(Headline.WaitingForLock, state.headline)
        assertEquals(MainAction.ApplyQuietly, state.mainAction)
    }

    @Test
    fun `System UI on OpenGL without a wait for the lock is partly applied, and asks for Apply now`() {
        val state = HomeState(status = systemUiLeft)
        assertEquals(Headline.PartlyApplied, state.headline)
        assertEquals(MainAction.Apply, state.mainAction)
    }

    @Test
    fun `a phone that cannot be asked is asked again, not applied`() {
        assertEquals(MainAction.Retry, HomeState(status = StatusState.Failed(ConnectionError.NoWifi)).mainAction)
    }

    @Test
    fun `a run under way is cancelled from the main action`() {
        val run = ApplyRunState.Running(ApplyKind.Light, RunTrigger.Manual, RunPhase.Reading)
        assertEquals(MainAction.Cancel, HomeState(status = active, run = run).mainAction)
    }

    @Test
    fun `a run that has ended waits for Done, whatever is left to do`() {
        val state = HomeState(
            status = active,
            behind = listOf(chat),
            runSteps = listOf(RunPhase.Reading),
            finishedRun = run(RunResult.Succeeded),
        )
        assertEquals(MainAction.Done, state.mainAction)
        // Put away, it offers what is left.
        assertEquals(MainAction.RestartBehind(1), state.copy(runSteps = emptyList(), finishedRun = null).mainAction)
    }

    @Test
    fun `a run that could not put the keyboard back offers to choose it in place of Done`() {
        val state = HomeState(
            status = active,
            runSteps = listOf(RunPhase.Reading),
            finishedRun = run(RunResult.Failed, AppErrorType.KeyboardNotRestored),
        )
        assertEquals(MainAction.ChooseKeyboard, state.mainAction)
    }

    @Test
    fun `a run that could not put a setting back offers to open its page in place of Done`() {
        val state = HomeState(
            status = active,
            runSteps = listOf(RunPhase.Reading),
            finishedRun = run(RunResult.Failed, steps = listOf(unrestored(RestoredSetting.AccessibilityServices))),
        )
        assertEquals(MainAction.OpenSetting(RestoredSetting.AccessibilityServices), state.mainAction)
    }

    @Test
    fun `a setting with no page of its own leaves Done`() {
        val state = HomeState(
            status = active,
            runSteps = listOf(RunPhase.Reading),
            finishedRun = run(RunResult.Failed, steps = listOf(unrestored(RestoredSetting.AutoRotation))),
        )
        assertEquals(MainAction.Done, state.mainAction)
    }

    @Test
    fun `a failed run waits for Done even when the phone can no longer be asked`() {
        val state = HomeState(
            status = StatusState.Failed(ConnectionError.NoWifi),
            runSteps = listOf(RunPhase.Reading),
            finishedRun = run(RunResult.Failed, AppErrorType.NoWifi),
        )
        assertEquals(MainAction.Done, state.mainAction)
    }

    @Test
    fun `the next lock notice waits for the phone to be read`() {
        assertFalse(HomeState(status = StatusState.Loading, systemUiAtNextLock = true).showsNextLockNotice)
    }

    @Test
    fun `the next lock notice is not shown when the phone cannot be asked`() {
        val state = HomeState(status = StatusState.Failed(ConnectionError.NoWifi), systemUiAtNextLock = true)
        assertFalse(state.showsNextLockNotice)
    }

    @Test
    fun `the headline says it when System UI is all that is left`() {
        assertFalse(HomeState(status = systemUiLeft, systemUiAtNextLock = true).showsNextLockNotice)
    }

    @Test
    fun `the next lock notice is not shown once System UI is on Vulkan`() {
        assertFalse(HomeState(status = active, systemUiAtNextLock = true).showsNextLockNotice)
    }

    @Test
    fun `the next lock notice says why System UI waits when more is left`() {
        val launcherLeft = StatusState.Loaded(RendererStatus(Vulkan, OpenGL, OpenGL, Vulkan))
        assertTrue(HomeState(status = launcherLeft, systemUiAtNextLock = true).showsNextLockNotice)
        assertFalse(HomeState(status = launcherLeft).showsNextLockNotice)
    }

    @Test
    fun `the menu opens when the phone cannot be read, with both actions held back`() {
        val state = HomeState(status = StatusState.Failed(ConnectionError.NoWifi))
        assertTrue(state.menuOpens)
        assertEquals(MenuBlock.Unreachable, state.restartAllBlock)
        assertEquals(MenuBlock.Unreachable, state.revertBlock)
    }

    @Test
    fun `the menu stays shut while a run is under way or waits for Done`() {
        val running = ApplyRunState.Running(ApplyKind.Light, RunTrigger.Manual, RunPhase.Reading)
        assertFalse(HomeState(status = active, run = running).menuOpens)
        assertFalse(HomeState(status = active, runSteps = listOf(RunPhase.Reading)).menuOpens)
    }

    @Test
    fun `Back to OpenGL is held back while nothing is on Vulkan`() {
        val state = HomeState(status = notApplied)
        assertEquals(null, state.restartAllBlock)
        assertEquals(MenuBlock.NothingOnVulkan, state.revertBlock)
    }

    @Test
    fun `Back to OpenGL can be taken once something is on Vulkan`() {
        assertEquals(null, HomeState(status = active).revertBlock)
        assertEquals(null, HomeState(status = systemUiLeft).revertBlock)
    }

    @Test
    fun `Back to OpenGL waits for the phone to be read`() {
        val state = HomeState(status = StatusState.Loading)
        assertEquals(null, state.restartAllBlock)
        assertEquals(MenuBlock.Reading, state.revertBlock)
    }

    private fun run(result: RunResult, error: AppErrorType? = null, steps: List<LoggedStep> = emptyList()) =
        RunLogEntry(
            startedAt = Instant.parse("2026-10-01T09:30:00Z"),
            trigger = RunTrigger.Manual,
            kind = ApplyKind.Light,
            result = result,
            duration = 6.seconds,
            steps = steps,
            error = error,
        )

    private fun unrestored(setting: RestoredSetting) =
        LoggedStep(StepKind.RestoreSetting(setting), AppErrorType.SettingNotRestored)
}
