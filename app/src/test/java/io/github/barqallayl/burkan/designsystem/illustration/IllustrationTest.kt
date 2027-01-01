package io.github.barqallayl.burkan.designsystem.illustration

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import io.github.barqallayl.burkan.RoborazziTestApplication
import io.github.barqallayl.burkan.designsystem.component.LocalAnimationsRemoved
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = RoborazziTestApplication::class)
class IllustrationTest {
    @get:Rule
    val rule = createComposeRule()

    private var still by mutableStateOf(false)
    private lateinit var clock: Animatable<Float, AnimationVector1D>

    private fun show(picture: Illustration) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            CompositionLocalProvider(LocalAnimationsRemoved provides still) {
                clock = rememberPictureClock(picture)
            }
        }
        rule.mainClock.advanceTimeByFrame()
    }

    private fun after(millis: Long): Float {
        rule.mainClock.advanceTimeBy(millis)
        rule.waitForIdle()
        return clock.value
    }

    @Test
    fun `waiting plays three times with a rest between and then stops`() {
        show(Illustration.Pair)
        repeat(3) { play ->
            assertTrue(after(if (play == 0) 500 else 850) in 0.1f..0.8f)
            assertEquals(1f, after(1650))
        }
        assertEquals(1f, after(850))
    }

    @Test
    fun `an empty log settles only once`() {
        show(Illustration.History)
        assertTrue(after(500) in 0.1f..0.8f)
        assertEquals(1f, after(1100))
        assertEquals(1f, after(1400))
    }

    @Test
    fun `removing motion cancels the remaining prompts`() {
        show(Illustration.Notifications)
        assertTrue(after(500) in 0.1f..0.8f)
        still = true
        assertEquals(1f, after(100))
        still = false
        assertEquals(1f, after(2500))
    }

    @Test
    fun `a still setup result never replays when motion returns`() {
        still = true
        show(Illustration.Ready)
        assertEquals(1f, clock.value)
        still = false
        assertEquals(1f, after(500))
    }
}
