package io.github.barqallayl.burkan.feature.log.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.barqallayl.burkan.RoborazziTestApplication
import io.github.barqallayl.burkan.core.model.AppErrorType
import io.github.barqallayl.burkan.core.model.Renderer
import io.github.barqallayl.burkan.core.model.RendererStatus
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreviewTheme
import io.github.barqallayl.burkan.feature.apply.model.ApplyKind
import io.github.barqallayl.burkan.feature.apply.model.RunTrigger
import io.github.barqallayl.burkan.feature.apply.model.StepKind
import io.github.barqallayl.burkan.feature.log.model.LoggedStep
import io.github.barqallayl.burkan.feature.log.model.RunLogEntry
import io.github.barqallayl.burkan.feature.log.model.RunResult
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = RoborazziTestApplication::class, qualifiers = "w360dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LogChangesTest {
    @get:Rule
    val rule = createComposeRule()

    private val resources = RuntimeEnvironment.getApplication().resources
    private val before = RendererStatus(Renderer.Vulkan, Renderer.Vulkan, Renderer.OpenGL, Renderer.OpenGL)
    private val run = RunLogEntry(
        startedAt = Instant.parse("2026-12-27T09:00:00Z"),
        trigger = RunTrigger.Manual,
        kind = ApplyKind.Light,
        result = RunResult.Failed,
        duration = 4.seconds,
        steps = listOf(LoggedStep(StepKind.RestartKeyboard, AppErrorType.CommandTimedOut, 2.seconds)),
        before = before,
        after = before.copy(launcher = Renderer.Vulkan),
    )

    @Test
    fun `a failed step leads and the exact readings open independently`() {
        rule.setContent {
            BurkanPreviewTheme {
                val state = LogState(listOf(run), expanded = setOf(run.startedAt))
                LogContent(state, ZoneOffset.UTC, onToggle = {
                    error("The run must stay open")
                }, onShare = {}, onBack = {})
            }
        }
        val failure = rule.onNodeWithText("Failed · Restart the keyboard", useUnmergedTree = true)
        val changed = rule.onNodeWithText("Launcher switched to Vulkan.", useUnmergedTree = true)
        assertTrue(
            failure.assertIsDisplayed().fetchSemanticsNode().positionInRoot.y <
                changed.assertIsDisplayed().fetchSemanticsNode().positionInRoot.y,
        )
        rule.onNodeWithText("Keyboard stayed on OpenGL.").assertIsDisplayed()
        rule.onNodeWithText("The phone took too long to answer.").assertIsDisplayed()
        val old = rule.onNodeWithText("Before:", substring = true)
        old.assertDoesNotExist()
        val details = rule.onNodeWithText("Details")
        details.performClick()
        old.assertIsDisplayed()
        rule.onNodeWithText("After:", substring = true).assertIsDisplayed()
        details.performClick()
        old.assertDoesNotExist()
    }

    @Test
    fun `missing readings never imply a change even on success`() {
        for (result in RunResult.entries) {
            assertEquals(emptyList(), resources.rendererSummary(run.copy(result = result, before = null)))
            assertEquals(emptyList(), resources.rendererSummary(run.copy(result = result, after = null)))
        }
    }

    @Test
    fun `unknown and undrawn surfaces are never reported as changed or unchanged`() {
        val partial = run.copy(
            before = before.copy(systemUi = Renderer.Unknown),
            after = before.copy(launcher = Renderer.Vulkan, keyboard = Renderer.NotDrawn),
        )
        assertEquals(listOf("Launcher switched to Vulkan."), resources.rendererSummary(partial))
        assertEquals(listOf("No renderer changed."), resources.rendererSummary(run.copy(after = before)))
    }

    @Test
    fun `a run that restarted apps never says that nothing changed`() {
        val restarted = run.copy(
            kind = ApplyKind.OpenApps,
            steps = listOf(LoggedStep(StepKind.StopApps(4)), LoggedStep(StepKind.RelaunchApps(4))),
            after = before,
        )
        assertEquals(emptyList(), resources.rendererSummary(restarted))
        // Stopped before it closed any, it did change nothing.
        assertEquals(listOf("No renderer changed."), resources.rendererSummary(restarted.copy(steps = emptyList())))
    }

    @Test
    fun `cancelled and postponed runs report only what was observed`() {
        for (result in listOf(RunResult.Cancelled, RunResult.Postponed)) {
            val partial = run.copy(
                result = result,
                after = before.copy(launcher = Renderer.Vulkan, keyboard = Renderer.Vulkan),
            )
            assertEquals(listOf("Launcher and Keyboard switched to Vulkan."), resources.rendererSummary(partial))
        }
    }
}
