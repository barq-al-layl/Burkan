package io.github.barqallayl.burkan.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.test.assertTrue

class StatusColorsTest {

    @Test
    fun `the text on each state's container reads at 4_5 to 1, in either theme`() {
        for (isDark in listOf(false, true)) {
            val colors = statusColors(isDark)
            assertReads(colors.onGoodContainer, colors.goodContainer, "good, dark=$isDark")
            assertReads(colors.onHeldUpContainer, colors.heldUpContainer, "held up, dark=$isDark")
        }
    }

    @Test
    fun `each state's colour reads at 4_5 to 1 on the screen`() {
        // Material's surface sits at tone 98 in the light theme and 6 in the dark one.
        assertReads(statusColors(isDark = false).good, LightSurface, "good, light")
        assertReads(statusColors(isDark = false).heldUp, LightSurface, "held up, light")
        assertReads(statusColors(isDark = true).good, DarkSurface, "good, dark")
        assertReads(statusColors(isDark = true).heldUp, DarkSurface, "held up, dark")
    }

    private fun assertReads(text: Color, background: Color, what: String) {
        val ratio = contrast(text, background)
        assertTrue(ratio >= 4.5f, "$what: $ratio")
    }

    private fun contrast(a: Color, b: Color): Float {
        val la = a.luminance()
        val lb = b.luminance()
        return (max(la, lb) + 0.05f) / (min(la, lb) + 0.05f)
    }

    private companion object {
        val LightSurface = Color(0xFFF9F9FF)
        val DarkSurface = Color(0xFF0F1114)
    }
}
