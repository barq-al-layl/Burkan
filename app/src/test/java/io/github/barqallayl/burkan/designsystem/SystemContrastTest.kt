package io.github.barqallayl.burkan.designsystem

import org.junit.Test
import kotlin.test.assertEquals

/** The phone's contrast setting reaches the generated schemes as it is. */
class SystemContrastTest {

    @Test
    fun `the phone's contrast is the scheme's on the shared scale`() {
        assertEquals(-1.0, contrastLevel(-1f))
        assertEquals(0.0, contrastLevel(0f))
        assertEquals(0.5, contrastLevel(0.5f))
        assertEquals(1.0, contrastLevel(1f))
    }

    @Test
    fun `a contrast outside the scale is held to its ends`() {
        assertEquals(1.0, contrastLevel(1.5f))
        assertEquals(-1.0, contrastLevel(-2f))
    }
}
