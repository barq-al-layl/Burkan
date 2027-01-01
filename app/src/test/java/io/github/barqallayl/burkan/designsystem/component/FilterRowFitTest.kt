package io.github.barqallayl.burkan.designsystem.component

import org.junit.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Material's connected buttons are kept while they fit across the screen, and give way to chips when they do not. */
class FilterRowFitTest {

    @Test
    fun `buttons that fit with their gaps stay connected`() {
        assertTrue(fitsAsConnectedGroup(listOf(100, 120, 90), gap = 2, room = 314))
        assertTrue(fitsAsConnectedGroup(listOf(100, 120, 90), gap = 2, room = 400))
    }

    @Test
    fun `buttons that run past the room by their gaps alone become chips`() {
        assertFalse(fitsAsConnectedGroup(listOf(100, 120, 90), gap = 2, room = 313))
    }

    @Test
    fun `buttons wider than the room become chips`() {
        assertFalse(fitsAsConnectedGroup(listOf(160, 180, 150, 170), gap = 2, room = 360))
    }

    @Test
    fun `one option or none has no gaps to count`() {
        assertTrue(fitsAsConnectedGroup(listOf(200), gap = 2, room = 200))
        assertTrue(fitsAsConnectedGroup(emptyList(), gap = 2, room = 0))
    }
}
