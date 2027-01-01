package io.github.barqallayl.burkan.feature.status.ui

import androidx.compose.ui.unit.dp
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HomeLayoutTest {
    @Test
    fun `the phone illustration leaves room for the latest run on shorter screens`() {
        assertEquals(128.dp, homeHeroSize(479.dp))
        assertEquals(160.dp, homeHeroSize(480.dp))
        assertEquals(160.dp, homeHeroSize(780.dp))
        assertEquals(160.dp, homeHeroSize(839.dp))
        assertEquals(184.dp, homeHeroSize(840.dp))
        assertEquals(184.dp, homeHeroSize(914.dp))
    }

    @Test
    fun `the strip gives up padding before giving up a column`() {
        fun columns(width: Int) = surfaceColumns(width, gap = 2, stripCell = 80, pairCell = 128)
        assertEquals(4, columns(328))
        assertEquals(4, columns(326))
        assertEquals(2, columns(325))
        assertEquals(2, columns(258))
        assertEquals(1, columns(257))
    }

    @Test
    fun `a short or wide window must have space for both panes after insets`() {
        assertFalse(useHomePanes(360.dp, 400.dp, 296.dp))
        assertFalse(useHomePanes(600.dp, 800.dp, 511.dp))
        assertTrue(useHomePanes(600.dp, 800.dp, 536.dp))
        assertTrue(useHomePanes(900.dp, 420.dp, 836.dp))
    }
}
