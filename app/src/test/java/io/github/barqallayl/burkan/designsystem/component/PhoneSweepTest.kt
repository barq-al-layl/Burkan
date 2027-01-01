package io.github.barqallayl.burkan.designsystem.component

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PhoneSweepTest {
    private fun redraw(millis: Int) = PhoneSweep(millis.toFloat() / PHONE_REDRAW_MILLIS, scanning = false)

    @Test
    fun `the bar, icons and keys change in order with time to see each row`() {
        val firstRow = redraw(400)
        assertEquals(1f, firstRow.fillAt(34f))
        assertTrue(firstRow.fillAt(78f) in 0.1f..0.9f)
        assertEquals(0f, firstRow.fillAt(114f))

        val keys = redraw(920)
        assertEquals(1f, keys.fillAt(150f))
        assertTrue(keys.liftAt(191f) > 0.9f)
        assertEquals(0f, keys.fillAt(236f))
    }

    @Test
    fun `the reflection finishes after the last key settles`() {
        val glass = redraw(1300)
        assertEquals(1f, glass.fillAt(236f))
        assertEquals(0f, glass.liftAt(236f))
        assertTrue(glass.reflection in 0.1f..0.9f)
        assertEquals(1f, redraw(PHONE_REDRAW_MILLIS).reflection)
    }

    @Test
    fun `the repeating scan has no reflection and clears the screen between passes`() {
        val start = PhoneSweep(0f, scanning = true)
        val middle = PhoneSweep(0.5f, scanning = true)
        val end = PhoneSweep(1f, scanning = true)
        assertTrue(start.line < 0f)
        assertTrue(middle.line in 120f..140f)
        assertEquals(0f, end.reflection)
        assertTrue(end.line > 256f + 26f)
    }
}
