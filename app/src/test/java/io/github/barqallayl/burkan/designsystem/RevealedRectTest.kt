package io.github.barqallayl.burkan.designsystem

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import org.junit.Test
import kotlin.test.assertEquals

/** The part of the screen a reveal has shown: a wipe as its line comes down, a circle as it grows. */
class RevealedRectTest {

    // Placed away from the origin, as a sheet is in the screen's coordinates.
    private val bounds = Rect(left = 10f, top = 100f, right = 310f, bottom = 700f)

    @Test
    fun `nothing is shown before the wipe starts`() {
        assertEquals(Rect(10f, 100f, 310f, 100f), revealedRect(0f, bounds))
    }

    @Test
    fun `half way, the top half is shown across the full width`() {
        assertEquals(Rect(10f, 100f, 310f, 400f), revealedRect(0.5f, bounds))
    }

    @Test
    fun `at the end, all of it is shown`() {
        assertEquals(bounds, revealedRect(1f, bounds))
    }

    @Test
    fun `a circle from the middle grows as far as the corners`() {
        assertEquals(hypotOf(150f, 300f), revealRadius(bounds.center, bounds))
    }

    @Test
    fun `a circle from near a corner grows as far as the corner across from it`() {
        assertEquals(hypotOf(290f, 590f), revealRadius(Offset(20f, 110f), bounds))
    }

    private fun hypotOf(x: Float, y: Float) = kotlin.math.hypot(x, y)
}
