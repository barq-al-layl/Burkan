package io.github.barqallayl.burkan.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.unit.dp
import io.github.barqallayl.burkan.RoborazziTestApplication
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreviewTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog
import kotlin.test.assertEquals
import kotlin.test.assertFalse

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = RoborazziTestApplication::class, qualifiers = "w360dp-h640dp-xxhdpi")
class BurkanBottomSheetTest {

    @get:Rule
    val rule = createComposeRule()

    private var open by mutableStateOf(true)
    private var extraRow by mutableStateOf(false)
    private lateinit var inputMode: InputModeManager
    private val done = mutableListOf<String>()

    private fun end(how: String) {
        done += how
        open = false
    }

    private fun showSheet() {
        rule.setContent {
            BurkanPreviewTheme {
                inputMode = LocalInputModeManager.current
                TextButton(onClick = { open = true }) { Text("Open") }
                if (open) {
                    BurkanBottomSheet(onDismiss = { end("dismissed") }) { hide ->
                        Column {
                            Text("What to do")
                            if (extraRow) TextButton(onClick = {}) { Text("Extra row") }
                            TextButton(onClick = { hide { end("restarted") } }) { Text("Restart") }
                            TextButton(onClick = { hide { end("cancelled") } }) { Text("Cancel") }
                        }
                    }
                }
            }
        }
        rule.waitForIdle()
        if (open) rule.onNodeWithText("Restart").assertIsDisplayed()
    }

    private fun tapAndHoldTheClock(button: String) {
        rule.mainClock.autoAdvance = false
        rule.onNodeWithText(button).performClick()
        nothingIsDoneYet()
    }

    private fun nothingIsDoneYet() {
        repeat(3) {
            rule.mainClock.advanceTimeByFrame()
            rule.waitForIdle()
        }
        assertEquals(emptyList(), done, "nothing is done before the sheet has gone")
    }

    private fun letItFinish() {
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
    }

    @Test
    fun `tapping the handle dismisses without choosing an action`() {
        showSheet()
        val handle = rule.onNodeWithContentDescription("Dismiss sheet")
        handle.assertHeightIsEqualTo(48.dp).assertWidthIsEqualTo(48.dp)
        rule.mainClock.autoAdvance = false
        handle.performTouchInput { click() }
        nothingIsDoneYet()
        handle.assertIsNotEnabled()
        letItFinish()
        assertEquals(listOf("dismissed"), done)
    }

    @Test
    fun `the handle cannot replace a choice already made`() {
        showSheet()
        tapAndHoldTheClock("Restart")
        rule.onNodeWithContentDescription("Dismiss sheet").assertIsNotEnabled().performTouchInput { click() }
        letItFinish()
        assertEquals(listOf("restarted"), done)
    }

    @Test
    fun `the opener keeps keyboard focus when a sheet is dismissed while opening`() {
        open = false
        showSheet()
        val opener = rule.onNodeWithText("Open")
        rule.runOnIdle { inputMode.requestInputMode(InputMode.Keyboard) }
        opener.performSemanticsAction(SemanticsActions.RequestFocus)
        opener.assertIsFocused()
        rule.mainClock.autoAdvance = false
        opener.performSemanticsAction(SemanticsActions.OnClick)
        repeat(6) {
            rule.mainClock.advanceTimeByFrame()
            rule.waitForIdle()
        }
        rule.onNodeWithContentDescription("Dismiss sheet").performSemanticsAction(SemanticsActions.OnClick)
        letItFinish()
        assertEquals(listOf("dismissed"), done)
        opener.assertIsFocused()
    }

    @Test
    fun `a sheet resized during a drag still takes the next choice`() {
        resizeDuringDrag()
        rule.onNodeWithContentDescription("Dismiss sheet").performTouchInput {
            moveBy(Offset(0f, -55f), delayMillis = 150)
            up()
        }
        rule.waitForIdle()
        rule.onNodeWithText("Cancel").performTouchInput { click() }
        letItFinish()
        assertEquals(listOf("cancelled"), done)
    }

    @Test
    fun `a sheet resized during a drag can still be swiped away`() {
        resizeDuringDrag()
        rule.onNodeWithContentDescription("Dismiss sheet").performTouchInput {
            moveBy(Offset(0f, 450f))
            up()
        }
        letItFinish()
        assertEquals(listOf("dismissed"), done)
    }

    private fun resizeDuringDrag() {
        showSheet()
        val handle = rule.onNodeWithContentDescription("Dismiss sheet")
        handle.performTouchInput {
            down(center)
            moveBy(Offset(0f, 60f))
        }
        rule.runOnIdle { extraRow = true }
        rule.onNodeWithText("Extra row").assertIsDisplayed()
    }

    @Test
    fun `a button's work is done once the sheet has gone`() {
        showSheet()

        tapAndHoldTheClock("Restart")
        letItFinish()

        assertEquals(listOf("restarted"), done)
    }

    @Test
    fun `a second tap on the button does nothing more`() {
        showSheet()

        tapAndHoldTheClock("Restart")
        rule.onNodeWithText("Restart").performClick()
        nothingIsDoneYet()
        letItFinish()

        assertEquals(listOf("restarted"), done)
    }

    @Test
    fun `of two buttons tapped together, the first counts`() {
        showSheet()

        rule.mainClock.autoAdvance = false
        rule.onNodeWithText("Restart").performClick()
        rule.onNodeWithText("Cancel").performClick()
        nothingIsDoneYet()
        letItFinish()

        assertEquals(listOf("restarted"), done)
    }

    @Test
    fun `a touch on the closing sheet does not hold it open`() {
        showSheet()

        tapAndHoldTheClock("Restart")
        rule.onNodeWithText("What to do").performTouchInput { click() }
        nothingIsDoneYet()
        letItFinish()

        assertEquals(listOf("restarted"), done)
    }

    @Test
    fun `a tap outside on the way still does what the button was for`() {
        showSheet()

        tapAndHoldTheClock("Restart")
        rule.onNodeWithContentDescription("Close sheet").performClick()
        letItFinish()

        assertEquals(listOf("restarted"), done)
    }

    @Test
    fun `Android lays no strip of its own behind the navigation buttons over the sheet`() {
        showSheet()

        val window = checkNotNull(ShadowDialog.getLatestDialog().window)

        assertFalse(window.isNavigationBarContrastEnforced)
    }

    @Test
    fun `a tap outside dismisses the sheet`() {
        showSheet()

        rule.onNodeWithContentDescription("Close sheet").performClick()
        letItFinish()

        assertEquals(listOf("dismissed"), done)
    }

    @Test
    fun `a sheet pulled down is dismissed`() {
        showSheet()

        rule.onNodeWithText("What to do").performTouchInput { swipeDown(endY = 1_800f) }
        letItFinish()

        assertEquals(listOf("dismissed"), done)
    }
}
