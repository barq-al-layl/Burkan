package io.github.barqallayl.burkan.designsystem

import android.os.Looper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import io.github.barqallayl.burkan.RoborazziTestApplication
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** When the look that [ThemeReveal] shows changes, as one change follows another. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = RoborazziTestApplication::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ThemeRevealTest {

    // The rule queues an effect's coroutines by default, to be run when the test says. These tests count frames:
    // a reveal that waited in that queue for its picture would be measured a few frames late. Unconfined, an effect
    // goes on as soon as what it waited for is there, as it does on a phone.
    @get:Rule
    val rule = createComposeRule(effectContext = UnconfinedTestDispatcher())

    private var target by mutableStateOf("first")
    private val shown = mutableListOf<String>()
    private var scene: RevealScene? = null

    private fun start(shapeOf: (from: String, to: String) -> RevealShape = { _, _ -> RevealShape.Wipe }) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            ThemeReveal(target, shapeOf) { applied ->
                if (shown.lastOrNull() != applied) shown += applied
                scene = LocalRevealScene.current
                Box(Modifier.fillMaxSize())
            }
        }
        pass(0)
    }

    /**
     * Lets [millis] go by a frame at a time, as they do on a phone. Between frames the main thread does what was
     * waiting on it: it hears that the target changed, and it is handed the picture of the old look.
     */
    private fun pass(millis: Long) {
        var left = millis
        do {
            settleMainThread()
            val step = minOf(left, FRAME_MILLIS)
            rule.mainClock.advanceTimeBy(step, ignoreFrameDuration = true)
            left -= step
        } while (left > 0)
        settleMainThread()
        rule.mainClock.advanceTimeByFrame()
    }

    /**
     * The changes are announced from here, and not left to Compose. It announces them through one message to the main
     * thread, and sends no other until that one has arrived. A message still on its way when an earlier test ended is
     * thrown away with that test's main thread, and Compose then announces nothing more to any test after it.
     */
    private fun settleMainThread() {
        Snapshot.sendApplyNotifications()
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun reveals(): List<Reveal> = checkNotNull(scene).reveals.toList()

    private companion object {
        const val FRAME_MILLIS = 16L
    }

    @Test
    fun `a change shows without a wait`() {
        start()

        target = "second"
        pass(48)

        assertEquals(listOf("first", "second"), shown)
    }

    @Test
    fun `of two changes made together only the last shows`() {
        start()

        target = "second"
        target = "third"
        pass(300)

        assertEquals(listOf("first", "third"), shown)
    }

    @Test
    fun `a change made during a reveal starts its own, and the first runs on to its end`() {
        start()
        target = "second"
        pass(200)
        assertEquals("second", shown.last())
        val first = reveals().single()
        val firstAtTheTap = first.progress.value
        assertTrue(firstAtTheTap > 0f, "the first reveal has not begun")

        target = "third"
        pass(48)
        val second = reveals().last()
        val secondAfterTheTap = second.progress.value
        pass(48)

        // The new look is shown already, in a reveal of its own over the first, which goes on as it was.
        assertEquals(listOf("first", "second", "third"), shown)
        assertEquals(listOf(first, second), reveals())
        assertTrue(first.progress.value > firstAtTheTap, "the first reveal stood still at ${first.progress.value}")
        assertTrue(second.progress.value > secondAfterTheTap, "the second reveal stood still")
        assertTrue(second.progress.value < first.progress.value, "the second reveal did not start from its beginning")
    }

    @Test
    fun `reveals are over once the last has covered the screen`() {
        start()
        target = "second"
        pass(200)
        target = "third"
        pass(1000)

        assertEquals(emptyList(), reveals())
    }

    @Test
    fun `a reveal that ends after a newer one leaves the next alone`() {
        // The circle takes 550 ms and the wipe 500, so the wipe, begun just after it, covers the screen first.
        start { _, to -> if (to == "second") RevealShape.Circle else RevealShape.Wipe }
        target = "second"
        frame()
        target = "third"
        var waited = 0
        do frame() while ((reveals().isNotEmpty() || shown.last() != "third") && ++waited < 100)

        target = "fourth"
        repeat(10) { frame() }

        // The circle has ended by now, and the fourth look is still on its way down the screen.
        assertEquals("fourth", shown.last())
        assertTrue(reveals().single().progress.value in 0.01f..0.9f, "the last reveal was cut off: ${reveals()}")
    }

    private fun frame() {
        settleMainThread()
        rule.mainClock.advanceTimeByFrame()
        settleMainThread()
    }

    @Test
    fun `a change taken back before it was heard changes nothing`() {
        start()

        target = "second"
        target = "first"
        pass(400)

        assertEquals(listOf("first"), shown)
    }

    @Test
    fun `a control holds its own change back until the reveal begins`() {
        val held = mutableListOf<Pair<String, String>>()
        rule.mainClock.autoAdvance = false
        rule.setContent {
            ThemeReveal(target) { applied ->
                val control = heldUntilRevealed(target)
                if (held.lastOrNull() != applied to control) held += applied to control
                Box(Modifier.fillMaxSize())
            }
        }
        pass(0)

        target = "second"
        pass(200)

        // The control never showed the new choice while the look was still the old one.
        assertTrue(("first" to "second") !in held, "the control changed first: $held")
        assertEquals("second" to "second", held.last())
    }

    @Test
    fun `a control shows a change that no reveal follows`() {
        var choice by mutableStateOf("a")
        var control = ""
        rule.mainClock.autoAdvance = false
        rule.setContent {
            ThemeReveal(target) {
                control = heldUntilRevealed(choice)
                Box(Modifier.fillMaxSize())
            }
        }
        pass(0)

        choice = "b"
        pass(120)

        assertEquals("b", control)
    }
}
