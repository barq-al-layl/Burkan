package io.github.barqallayl.burkan.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.barqallayl.burkan.RoborazziTestApplication
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreviewTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = RoborazziTestApplication::class, qualifiers = "w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BurkanSkeletonTest {

    @get:Rule
    val rule = createComposeRule()

    private fun height(tag: String): Dp = rule.onNodeWithTag(tag).getBoundsInRoot().let { it.bottom - it.top }

    private fun aLineIsAsTallAsItsText(fontScale: Float) {
        rule.setContent {
            BurkanPreviewTheme(fontScale = fontScale) {
                val style = MaterialTheme.typography.titleMedium
                Column {
                    SkeletonLine(style, Modifier.width(100.dp).testTag("line"))
                    Text("Words in the style", Modifier.testTag("text"), style = style, maxLines = 1)
                }
            }
        }

        assertEquals(height("text"), height("line"))
    }

    @Test
    fun `a line is as tall as the text it stands for`() = aLineIsAsTallAsItsText(fontScale = 1f)

    @Test
    fun `a line grows with the phone's text size`() = aLineIsAsTallAsItsText(fontScale = 1.5f)

    @Test
    fun `skeletons breathe only while something loads`() {
        var loading by mutableStateOf(true)
        var pulse: State<Float>? = null
        rule.mainClock.autoAdvance = false
        rule.setContent { pulse = rememberSkeletonPulse(loading) }

        val seen = List(60) {
            rule.mainClock.advanceTimeBy(50)
            assertNotNull(pulse).value
        }
        assertTrue(seen.all { it in 0.5f..1f }, "the breath left its range: $seen")
        assertTrue(seen.max() - seen.min() > 0.3f, "nothing breathed: $seen")

        loading = false
        rule.mainClock.advanceTimeByFrame()
        rule.waitForIdle()
        assertNull(pulse)
    }

    @Test
    fun `a screenshot has them still, at full strength`() {
        var pulse: State<Float>? = null
        rule.mainClock.autoAdvance = false
        rule.setContent { BurkanPreviewTheme { pulse = rememberSkeletonPulse(loading = true) } }
        rule.mainClock.advanceTimeBy(500)

        assertEquals(1f, assertNotNull(pulse).value)
    }

    @Test
    fun `a block is fainter as the breath goes out`() {
        val pulse = mutableFloatStateOf(1f)
        rule.setContent {
            Box(Modifier.background(Color.White).testTag("screen")) {
                CompositionLocalProvider(LocalContentColor provides Color.Black) {
                    WithSkeletonPulse(pulse) { SkeletonBlock(RectangleShape, Modifier.size(20.dp)) }
                }
            }
        }
        // Black at 12% over white: how much of it there is, from 0 to 1.
        fun ink(): Float =
            1f - Color(rule.onNodeWithTag("screen").captureToImage().asAndroidBitmap().getPixel(30, 30)).red
        assertTrue(abs(ink() - 0.12f) < 0.01f, "at full strength: ${ink()}")

        pulse.floatValue = 0.5f
        rule.waitForIdle()
        assertTrue(abs(ink() - 0.06f) < 0.01f, "at half: ${ink()}")
    }
}
