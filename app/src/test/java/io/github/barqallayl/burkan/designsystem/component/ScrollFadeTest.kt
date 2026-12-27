package io.github.barqallayl.burkan.designsystem.component

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import io.github.barqallayl.burkan.RoborazziTestApplication
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The list is black on white, at one pixel to a dp. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = RoborazziTestApplication::class, qualifiers = "w360dp-h640dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScrollFadeTest {

    @get:Rule
    val rule = createComposeRule()

    private fun picture(state: ScrollState, gone: WindowInsets): PixelMap {
        rule.setContent {
            Box(Modifier.fillMaxSize().background(Color.White)) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .scrollEdgeFade(state, topHeight = 72.dp, height = 32.dp, gone = gone)
                        .verticalScroll(state),
                ) {
                    Box(Modifier.fillMaxWidth().height(2_000.dp).background(Color.Black))
                }
            }
        }
        rule.waitForIdle()
        return rule.onRoot().captureToImage().toPixelMap()
    }

    private fun PixelMap.leftAt(y: Int): Float = 1f - this[width / 2, y].red

    @Test
    fun `under the clock and the navigation buttons nothing of the list is left`() {
        val picture = picture(ScrollState(initial = 500), gone = WindowInsets(top = 36, bottom = 48))
        val end = picture.height - 1

        assertEquals(0f, picture.leftAt(0), absoluteTolerance = 0.01f)
        assertEquals(0f, picture.leftAt(35), absoluteTolerance = 0.03f)
        assertEquals(0f, picture.leftAt(end), absoluteTolerance = 0.01f)
        assertEquals(0f, picture.leftAt(end - 47), absoluteTolerance = 0.03f)

        assertTrue(picture.leftAt(54) in 0.3f..0.7f, "half way through the fade: ${picture.leftAt(54)}")
        assertEquals(1f, picture.leftAt(80), absoluteTolerance = 0.01f)
        assertEquals(1f, picture.leftAt(end - 84), absoluteTolerance = 0.01f)
    }

    @Test
    fun `an end with nothing beyond it is left as it is, under the clock too`() {
        val picture = picture(ScrollState(initial = 0), gone = WindowInsets(top = 36, bottom = 48))

        assertEquals(1f, picture.leftAt(0), absoluteTolerance = 0.01f)
        assertEquals(1f, picture.leftAt(35), absoluteTolerance = 0.01f)
        assertEquals(0f, picture.leftAt(picture.height - 1), absoluteTolerance = 0.01f)
    }

    @Test
    fun `with neither, the fade begins at the edge`() {
        val picture = picture(ScrollState(initial = 500), gone = WindowInsets(0))

        assertTrue(picture.leftAt(36) in 0.4f..0.6f, "half way through the fade: ${picture.leftAt(36)}")
        assertTrue(picture.leftAt(picture.height - 16) in 0.4f..0.6f)
    }
}
