package io.github.barqallayl.burkan.feature

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.barqallayl.burkan.RoborazziTestApplication
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreviewTheme
import io.github.barqallayl.burkan.feature.apply.model.ApplyKind
import io.github.barqallayl.burkan.feature.apply.model.RunTrigger
import io.github.barqallayl.burkan.feature.crash.ui.CrashScreen
import io.github.barqallayl.burkan.feature.log.model.RunLogEntry
import io.github.barqallayl.burkan.feature.log.model.RunResult
import io.github.barqallayl.burkan.feature.log.ui.LogContent
import io.github.barqallayl.burkan.feature.log.ui.LogFilter
import io.github.barqallayl.burkan.feature.log.ui.LogState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = RoborazziTestApplication::class, qualifiers = "w360dp-h780dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RecoveryScreensTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun `share follows the current log filter and hides when there are no matches`() {
        val success = RunLogEntry(
            startedAt = Instant.parse("2026-10-01T09:30:00Z"),
            trigger = RunTrigger.Manual,
            kind = ApplyKind.Light,
            result = RunResult.Succeeded,
            duration = 6.seconds,
            steps = emptyList(),
        )
        val failure = success.copy(startedAt = success.startedAt + 60.seconds, result = RunResult.Failed)
        val runs = listOf(failure, success)
        var filter by mutableStateOf(LogFilter.Failed)
        var shared = emptyList<RunLogEntry>()
        rule.setContent {
            BurkanPreviewTheme {
                LogContent(
                    state = LogState(runs = runs),
                    zone = ZoneOffset.UTC,
                    onToggle = {},
                    onShare = { shared = it },
                    onBack = {},
                    filter = filter,
                )
            }
        }
        val share = rule.onNodeWithContentDescription("Share")
        share.performClick()
        rule.runOnIdle {
            assertEquals(listOf(failure), shared)
            filter = LogFilter.All
        }
        share.performClick()
        rule.runOnIdle {
            assertEquals(runs, shared)
            filter = LogFilter.Other
        }
        share.assertDoesNotExist()
    }

    @Test
    fun `report details start closed and a missing report can still reopen the app`() {
        val trace = "ExampleException"
        var report by mutableStateOf<String?>(trace)
        var opened = false
        rule.setContent {
            BurkanPreviewTheme {
                CrashScreen(report, onShare = {}, onReport = {}, onClose = {}, onOpenApp = { opened = true })
            }
        }
        rule.onNodeWithText(trace).assertDoesNotExist()
        rule.onNodeWithText("Report details").performClick()
        rule.onNodeWithText(trace).assertIsDisplayed()
        rule.runOnIdle { report = null }
        rule.onNodeWithText("Report details").assertDoesNotExist()
        rule.onNodeWithText("Share the report").assertDoesNotExist()
        rule.onNodeWithText("Open Burkan again").performClick()
        rule.runOnIdle { assertEquals(true, opened) }
    }
}
