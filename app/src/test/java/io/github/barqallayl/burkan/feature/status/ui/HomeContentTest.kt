package io.github.barqallayl.burkan.feature.status.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
        val apply = rule.onNodeWithText("Apply now")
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
                        keyboard = Renderer.NotDrawn
                    )
                )
            )
        }
        rule.onNodeWithContentDescription("Show renderer details").assertDoesNotExist()
        fun top(label: String) = rule.onNodeWithText(label).fetchSemanticsNode().positionInRoot.y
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
}
