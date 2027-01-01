package io.github.barqallayl.burkan.designsystem.component

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import io.github.barqallayl.burkan.RoborazziTestApplication
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreviewTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = RoborazziTestApplication::class)
class WaitedLongEnoughTest {

    @get:Rule
    val rule = createComposeRule()

    private var waiting by mutableStateOf(false)
    private var shown = false

    private fun start() {
        rule.mainClock.autoAdvance = false
        rule.setContent { shown = waitedLongEnough(waiting) }
    }

    private fun pass(millis: Long) {
        rule.mainClock.advanceTimeBy(millis)
        rule.waitForIdle()
    }

    /** Sets [waiting] and lets the frame that sees it pass. */
    private fun nowWaiting(value: Boolean) {
        rule.runOnUiThread { waiting = value }
        rule.waitForIdle()
        rule.mainClock.advanceTimeByFrame()
        rule.waitForIdle()
    }

    @Test
    fun `a wait shows only once it has lasted`() {
        start()
        nowWaiting(true)
        assertFalse(shown, "in its first frame")
        pass(150)
        assertFalse(shown, "after 150 ms")

        pass(100)
        assertTrue(shown)
    }

    @Test
    fun `a wait that ends hides at once, and the next is held back as long`() {
        start()
        nowWaiting(true)
        pass(300)
        assertTrue(shown)

        nowWaiting(false)
        assertFalse(shown, "the wait is over")

        nowWaiting(true)
        assertFalse(shown, "the next began already shown")
        pass(150)
        assertFalse(shown, "the next showed before its own delay")
        pass(100)
        assertTrue(shown)
    }

    @Test
    fun `a read that is over in a moment never shows`() {
        start()
        nowWaiting(true)
        pass(100)
        nowWaiting(false)
        pass(500)

        assertFalse(shown)
    }

    @Test
    fun `a screenshot, whose clock never runs, shows a wait at once`() {
        rule.mainClock.autoAdvance = false
        rule.setContent { BurkanPreviewTheme { shown = waitedLongEnough(true) } }

        assertTrue(shown)
    }
}
