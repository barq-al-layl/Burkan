package io.github.barqallayl.burkan.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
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
    private val done = mutableListOf<String>()

    private fun end(how: String) {
        done += how
        open = false
    }

    private fun showSheet() {
        rule.setContent {
            BurkanPreviewTheme {
                if (open) {
                    BurkanBottomSheet(onDismiss = { end("dismissed") }) { hide ->
                        Column {
                            Text("What to do")
                            TextButton(onClick = { hide { end("restarted") } }) { Text("Restart") }
                            TextButton(onClick = { hide { end("cancelled") } }) { Text("Cancel") }
                        }
                    }
                }
            }
        }
        rule.waitForIdle()
        rule.onNodeWithText("Restart").assertIsDisplayed()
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
