package io.github.barqallayl.burkan.feature.status.ui

import androidx.compose.ui.unit.dp
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HomeLayoutTest {
    @Test
    fun `the grid leaves room for the longest reading and every gap`() {
        assertEquals(4, surfaceColumns(width = 326, gap = 2, cell = 80))
        assertEquals(2, surfaceColumns(width = 325, gap = 2, cell = 80))
        assertEquals(2, surfaceColumns(width = 162, gap = 2, cell = 80))
        assertEquals(1, surfaceColumns(width = 161, gap = 2, cell = 80))
    }

    @Test
    fun `a short or wide window must have space for both panes after insets`() {
        assertFalse(useHomePanes(360.dp, 400.dp, 296.dp))
        assertFalse(useHomePanes(600.dp, 800.dp, 511.dp))
        assertTrue(useHomePanes(600.dp, 800.dp, 536.dp))
        assertTrue(useHomePanes(900.dp, 420.dp, 836.dp))
    }
}
