package io.github.barqallayl.burkan.feature.status.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import io.github.barqallayl.burkan.RoborazziTestApplication
import io.github.barqallayl.burkan.core.model.Renderer
import io.github.barqallayl.burkan.core.model.RendererStatus
import io.github.barqallayl.burkan.core.shell.PackageName
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreviewTheme
import io.github.barqallayl.burkan.feature.apply.data.ApplyRunState
import io.github.barqallayl.burkan.feature.apply.data.RunPhase
import io.github.barqallayl.burkan.feature.apply.model.AppProgress
import io.github.barqallayl.burkan.feature.apply.model.ApplyKind
import io.github.barqallayl.burkan.feature.apply.model.RunTrigger
import io.github.barqallayl.burkan.feature.apply.model.StepKind
import io.github.barqallayl.burkan.feature.apply.model.WaitReason
import io.github.barqallayl.burkan.feature.connection.model.ConnectionError
import io.github.barqallayl.burkan.feature.log.model.RunLogEntry
import io.github.barqallayl.burkan.feature.log.model.RunResult
import io.github.barqallayl.burkan.feature.status.model.BehindApp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = RoborazziTestApplication::class, qualifiers = "w360dp-h780dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HomeContentTest {
    @get:Rule
    val rule = createComposeRule()

    private val all = RendererStatus(Renderer.Vulkan, Renderer.Vulkan, Renderer.Vulkan, Renderer.Vulkan)
    private val idle = HomeState(status = StatusState.Loaded(all), applyOnBoot = true, behind = emptyList())
    private val chat = BehindApp(PackageName.known("org.example.chat"), "Chat")
    private var state by mutableStateOf(idle)

    private fun show(style: AppStyle, actions: HomeActions = HomeActions()) {
        rule.setContent {
            BurkanPreviewTheme(appStyle = style) { HomeContent(state, ZoneOffset.UTC, actions) }
        }
    }

    @Test
    fun `Material gives the run the whole dock until Done returns to the split button`() {
        val phase = RunPhase.Step(StepKind.StopApps(612), AppProgress(125, 612))
        val running = idle.copy(
            run = ApplyRunState.Running(ApplyKind.Full, RunTrigger.Manual, phase),
            runSteps = listOf(RunPhase.Connecting, RunPhase.Reading, RunPhase.Step(StepKind.SetRenderer), phase),
        )
        val cancelled = RunLogEntry(
            startedAt = Instant.parse("2026-12-27T10:00:00Z"),
            trigger = RunTrigger.Manual,
            kind = ApplyKind.Full,
            result = RunResult.Cancelled,
            duration = 6.seconds,
            steps = emptyList(),
        )
        show(
            AppStyle.Material,
            HomeActions(
                onApplyNow = { state = running },
                onCancelRun = { state = running.copy(run = ApplyRunState.Idle, finishedRun = cancelled) },
                onDismissRun = { state = idle },
            ),
        )
        val apply = rule.onNodeWithText("Apply again")
        val menu = rule.onNodeWithContentDescription("More actions")
        val split = apply.fetchSemanticsNode().boundsInRoot
        menu.assertIsDisplayed()
        apply.performClick()
        rule.onNodeWithText("Closing apps · 125 of 612").assertIsDisplayed()
        rule.onNodeWithText("Apply after restart").assertDoesNotExist()
        rule.onNodeWithText("Last run").assertDoesNotExist()
        menu.assertDoesNotExist()
        val cancel = rule.onNodeWithText("Cancel")
        val single = cancel.fetchSemanticsNode().boundsInRoot
        assertTrue(single.width > split.width)
        assertEquals(split.top, single.top)
        assertEquals(split.bottom, single.bottom)
        rule.onNodeWithContentDescription("Show the steps").performClick()
        rule.onNodeWithText("Read the phone’s state").assertExists()
        val count = rule.onNodeWithText("125 of 612").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue(count.bottom <= single.top)
        cancel.performClick()
        menu.assertDoesNotExist()
        rule.onNodeWithText("Cancelled", substring = true).assertExists()
        rule.onNodeWithText("Done").performClick()
        menu.assertIsDisplayed()
        rule.onNodeWithText("Apply after restart").assertExists()
    }

    @Test
    fun `the menu beside a tapped action is not disabled as it goes, which would show the rows under it`() {
        val running = idle.copy(
            run = ApplyRunState.Running(ApplyKind.Light, RunTrigger.Manual, RunPhase.Connecting),
            runSteps = listOf(RunPhase.Connecting),
        )
        show(AppStyle.Material, HomeActions(onApplyNow = { state = running }))
        val menu = rule.onNodeWithContentDescription("More actions")
        rule.mainClock.autoAdvance = false
        rule.onNodeWithText("Apply again").performClick()
        repeat(2) { rule.mainClock.advanceTimeByFrame() }
        rule.onNodeWithText("Cancel").assertExists()
        menu.assertIsEnabled().performClick()
        rule.mainClock.autoAdvance = true
        rule.onNodeWithText("Restart all apps").assertDoesNotExist()
        menu.assertDoesNotExist()
    }

    private fun top(text: String) = rule.onNodeWithText(text).fetchSemanticsNode().boundsInRoot.top

    @Test
    fun `only confirmed readings and a completed open apps check quiet the Material badges`() {
        assertTrue(idle.allOnVulkan)
        assertFalse(idle.copy(behind = null).allOnVulkan)
        assertFalse(idle.copy(isCheckingBehind = true).allOnVulkan)
        assertFalse(idle.copy(isRefreshing = true).allOnVulkan)
        assertFalse(idle.copy(behind = listOf(chat)).allOnVulkan)
        assertFalse(idle.copy(runSteps = listOf(RunPhase.Connecting)).allOnVulkan)
        assertFalse(idle.copy(waitingFor = WaitReason.Wifi).allOnVulkan)
        for (reading in listOf(
            all.copy(newApps = Renderer.OpenGL),
            all.copy(systemUi = Renderer.OpenGL),
            all.copy(launcher = Renderer.Unknown),
            all.copy(keyboard = Renderer.NotDrawn),
        )) {
            assertFalse(idle.copy(status = StatusState.Loaded(reading)).allOnVulkan)
        }
    }

    @Test
    fun `Material leaves the open apps verdict to the separate check and keeps the exact count`() {
        state = idle.copy(behind = null, isCheckingBehind = true)
        show(AppStyle.Material)
        val claim = rule.onNodeWithText("Everything is drawing with Vulkan.")
        rule.onNodeWithText("Vulkan is active").assertIsDisplayed()
        claim.assertDoesNotExist()
        val position = top("Open apps")
        state = idle
        rule.onNodeWithText("All on Vulkan").assertIsDisplayed()
        claim.assertDoesNotExist()
        assertEquals(position, top("Open apps"))
        state = idle.copy(behind = listOf(chat))
        rule.onNodeWithText("1 open app is still on OpenGL.").assertIsDisplayed()
        assertEquals(position, top("Open apps"))
    }

    @Test
    fun `Material keeps all four readings in a strip as the results arrive`() {
        state = idle.copy(status = StatusState.Loading, behind = null, isCheckingBehind = true)
        show(AppStyle.Material)
        val openApps = top("Open apps")
        val mixed = all.copy(launcher = Renderer.OpenGL, keyboard = Renderer.NotDrawn)
        for (reading in listOf(all, mixed)) {
            state = idle.copy(status = StatusState.Loaded(reading))
            val first = top("New apps")
            listOf("System UI", "Launcher", "Keyboard").forEach { assertEquals(first, top(it)) }
            assertEquals(openApps, top("Open apps"))
            val lastRun = rule.onNodeWithText("Last run").fetchSemanticsNode().boundsInRoot
            assertTrue(lastRun.bottom <= top(if (reading == all) "Apply again" else "Apply now"))
        }
        rule.onNodeWithText("Not drawn yet").assertIsDisplayed()
        rule.onNodeWithText("Keyboard").performClick()
        rule.onNodeWithText("The keyboard you type with").assertIsDisplayed()
    }

    @Test
    fun `larger Material text leaves Open apps above the button in two columns`() {
        rule.setContent {
            BurkanPreviewTheme(fontScale = 1.3f) { HomeContent(state, ZoneOffset.UTC, HomeActions()) }
        }
        assertEquals(top("New apps"), top("System UI"))
        assertTrue(top("Launcher") > top("New apps"))
        assertEquals(top("Launcher"), top("Keyboard"))
        val apps = rule.onNodeWithText("Open apps").fetchSemanticsNode().boundsInRoot
        assertTrue(apps.bottom <= top("Apply again"))
    }

    @Test
    fun `at double text size each reading gets a row and the last setting scrolls above the dock`() {
        rule.setContent {
            BurkanPreviewTheme(fontScale = 2f) { HomeContent(state, ZoneOffset.UTC, HomeActions()) }
        }
        assertTrue(top("System UI") > top("New apps"))
        val dock = top("Apply again")
        repeat(3) { rule.onNode(hasScrollAction()).performTouchInput { swipeUp() } }
        val setting = rule.onNodeWithText("Apply after restart").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue(setting.bottom <= dock)
        assertEquals(dock, top("Apply again"))
    }

    @Test
    fun `nothing moves in One UI when the phone has been read, nor when the open apps have`() {
        state = idle.copy(status = StatusState.Loading, behind = null, isCheckingBehind = true)
        show(AppStyle.OneUi)
        val watched = listOf("Restart all apps", "Apply after restart", "Open apps", "System and new apps", "Runs")
        val places = watched.map(::top)
        state = state.copy(status = StatusState.Loaded(all))
        rule.onNodeWithText("Everything is drawing with Vulkan.").assertDoesNotExist()
        rule.onNodeWithText("Apply now").assertIsDisplayed()
        assertEquals(places, watched.map(::top))
        rule.onNodeWithText("Vulkan is active").assertIsDisplayed()
        state = state.copy(behind = listOf(chat), isCheckingBehind = false)
        rule.onNodeWithText("Review apps").assertIsDisplayed()
        assertEquals(places, watched.map(::top))
        state = state.copy(behind = emptyList())
        rule.onNodeWithText("Apply again").assertIsDisplayed()
        assertEquals(places, watched.map(::top))
    }

    @Test
    fun `One UI's card grows for a run a little at a time, over a setting that stays`() {
        show(AppStyle.OneUi)
        val setting = "Apply after restart"
        val rest = top(setting)
        rule.mainClock.autoAdvance = false
        state = idle.copy(
            run = ApplyRunState.Running(ApplyKind.Light, RunTrigger.Manual, RunPhase.Connecting),
            runSteps = listOf(RunPhase.Connecting),
        )
        val path = List(40) {
            rule.mainClock.advanceTimeByFrame()
            top(setting)
        }
        val steps = (listOf(rest) + path).zipWithNext { before, after -> after - before }
        assertTrue(path.last() > rest)
        assertTrue(steps.all { it >= 0f })
        // The whole way was one frame's before. No frame now takes a third of it.
        assertTrue(steps.max() < (path.last() - rest) / 3)
        assertTrue(top(setting) < top("Steps"))
    }

    @Test
    fun `One UI comes back to the answer when the screen was rebuilt as the run ended`() {
        // Android rebuilds it when System UI restarts, behind the lock, and the run ends before it is seen again.
        val steps = listOf(RunPhase.Connecting, RunPhase.Reading) + listOf(
            StepKind.SetRenderer,
            StepKind.RestartLauncher,
            StepKind.RestartKeyboard,
            StepKind.RestartSystemUi,
        ).map { RunPhase.Step(it) } + RunPhase.Checking
        var shown = idle.copy(
            run = ApplyRunState.Running(ApplyKind.Light, RunTrigger.Manual, steps.last()),
            runSteps = steps,
        )
        val restoration = StateRestorationTester(rule)
        restoration.setContent {
            BurkanPreviewTheme(appStyle = AppStyle.OneUi) { HomeContent(shown, ZoneOffset.UTC, HomeActions()) }
        }
        fun scrolled() = rule.onNode(hasScrollAction()).fetchSemanticsNode()
            .config[SemanticsProperties.VerticalScrollAxisRange].value()
        assertTrue(scrolled() > 0f, "the last step is in view without scrolling, so this tests nothing")
        val succeeded = RunLogEntry(
            startedAt = Instant.parse("2026-12-27T10:00:00Z"),
            trigger = RunTrigger.Manual,
            kind = ApplyKind.Light,
            result = RunResult.Succeeded,
            duration = 6.seconds,
            steps = emptyList(),
        )
        shown = shown.copy(run = ApplyRunState.Idle, finishedRun = succeeded)
        restoration.emulateSavedInstanceStateRestore()
        rule.onNodeWithText("Vulkan is active").assertIsDisplayed()
        assertEquals(0f, scrolled())
    }

    @Test
    fun `One UI places the setting first and expands matching readings on request`() {
        var opened = false
        show(AppStyle.OneUi, HomeActions(onOpenSettings = { opened = true }))
        val setting = rule.onNodeWithText("Apply after restart")
        setting.assertIsDisplayed().performClick()
        assertTrue(opened)
        val summary = rule.onNodeWithContentDescription("Show renderer details")
        assertTrue(setting.fetchSemanticsNode().boundsInRoot.bottom <= summary.fetchSemanticsNode().boundsInRoot.top)
        rule.onNodeWithText("Keyboard").assertDoesNotExist()
        summary.performClick()
        for (name in listOf("New apps", "System UI", "Launcher", "Keyboard", "Open apps")) {
            rule.onNodeWithText(name).assertExists()
        }
        rule.onNodeWithContentDescription("Hide renderer details").performClick()
        rule.onNodeWithText("Keyboard").assertDoesNotExist()
    }

    @Test
    fun `One UI keeps apps behind actionable and puts exceptions first`() {
        var opened = false
        state = idle.copy(behind = listOf(chat))
        show(AppStyle.OneUi, HomeActions(onShowBehind = { opened = true }))
        rule.onNodeWithText("1 open app is still on OpenGL.").assertIsDisplayed()
        rule.onNodeWithText("Open apps").performClick()
        assertTrue(opened)
        rule.runOnIdle {
            state = state.copy(
                status = StatusState.Loaded(
                    all.copy(
                        launcher = Renderer.OpenGL,
                        keyboard = Renderer.NotDrawn,
                    ),
                ),
            )
        }
        rule.onNodeWithContentDescription("Show renderer details").assertDoesNotExist()
        assertTrue(top("Open apps") < top("Launcher"))
        assertTrue(top("Launcher") < top("New apps"))
        assertTrue(top("Keyboard") < top("New apps"))
    }

    @Test
    fun `One UI offers one retry instead of empty readings`() {
        state = idle.copy(status = StatusState.Failed(ConnectionError.NoWifi))
        var retries = 0
        show(AppStyle.OneUi, HomeActions(onRetry = { retries++ }))
        rule.onNodeWithText("Try again").performClick()
        assertEquals(1, retries)
        rule.onNodeWithText("Surfaces").assertDoesNotExist()
        rule.onNodeWithText("New apps").assertDoesNotExist()
    }

    @Test
    fun `after a restart without Wi-Fi Home says that Burkan goes on by itself`() {
        state = idle.copy(status = StatusState.Failed(ConnectionError.NoWifi), waitingFor = WaitReason.Wifi)
        show(AppStyle.Material)
        rule.onNodeWithText("Not connected to Wi-Fi").assertExists()
        rule.onNodeWithText("Burkan applies Vulkan by itself once the phone is on Wi-Fi.", useUnmergedTree = true)
            .assertExists()
        rule.onNodeWithText("Waiting for Wi-Fi").assertDoesNotExist()
    }

    @Test
    // A Galaxy S23's 360 dp, less its status bar and gesture handle, which a test's window does not have.
    @Config(qualifiers = "w780dp-h312dp-land-xhdpi")
    fun `on a phone held sideways the answer is clear of the action docked under it`() {
        show(AppStyle.Material)
        val answer = rule.onNodeWithText("Vulkan is active", useUnmergedTree = true)
            .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val action = rule.onNodeWithText("Apply again").fetchSemanticsNode().boundsInRoot
        assertTrue(answer.bottom <= action.top, "$answer is behind $action")
    }

    @Test
    fun `changing One UI to Material on a scrolled Home does not lay an open title bar over it`() {
        var style by mutableStateOf(AppStyle.OneUi)
        rule.setContent {
            BurkanPreviewTheme(appStyle = style) { HomeContent(state, ZoneOffset.UTC, HomeActions()) }
        }
        rule.onNode(hasScrollAction()).performTouchInput { swipeUp() }

        style = AppStyle.Material

        // Shrunk, the title is in the row of the bar's buttons; open, it is under them.
        val title = rule.onNodeWithText("Burkan").fetchSemanticsNode().boundsInRoot
        val button = rule.onNodeWithContentDescription("Settings").fetchSemanticsNode().boundsInRoot
        assertTrue(title.top < button.bottom, "$title is under $button")
    }

    @Test
    fun `the network instruction appears once beside Developer options`() {
        state = idle.copy(
            status = StatusState.Failed(ConnectionError.WirelessDebuggingRefused),
            waitingFor = WaitReason.TrustedNetwork,
        )
        show(AppStyle.Material)
        rule.onNodeWithText("Always allow", substring = true, useUnmergedTree = true).assertExists()
        rule.onNodeWithText("Open Developer options").assertExists()
        rule.onNodeWithText("Try again").assertIsDisplayed()
    }

    @Test
    fun `where wireless debugging only did not start, the network is not said to be refused`() {
        state = idle.copy(
            status = StatusState.Failed(ConnectionError.WirelessDebuggingNotStarted),
            waitingFor = WaitReason.AnotherNetwork,
        )
        show(AppStyle.Material)
        rule.onNodeWithText("Waiting for another network").assertExists()
        rule.onNodeWithText("Wi-Fi network not allowed").assertDoesNotExist()
        rule.onNodeWithText("Always allow", substring = true, useUnmergedTree = true).assertExists()
    }
}
