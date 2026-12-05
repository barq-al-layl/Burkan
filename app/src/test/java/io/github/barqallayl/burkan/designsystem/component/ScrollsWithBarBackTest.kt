package io.github.barqallayl.burkan.designsystem.component

import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import org.junit.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Whether a list that cannot scroll as it is would scroll again with the search bar back, which decides whether the
 * bar may stay hidden. A list only a little longer than the screen fits once the bar has gone; it must not count
 * as too short to scroll for that, or the bar comes back and pulls the list down with it, over and over.
 */
class ScrollsWithBarBackTest {

    @Test
    fun `with the bar in place, nothing changes`() {
        assertFalse(list(itemsEnd = 900, viewportEnd = 1000).scrollsWithBarBack(hidden = 0))
    }

    @Test
    fun `a list that fits only because the bar has gone would scroll with it back`() {
        // 100 px left under the last item, and the bar's 190 px to give back.
        assertTrue(list(itemsEnd = 900, viewportEnd = 1000).scrollsWithBarBack(hidden = 190))
    }

    @Test
    fun `a list that fits with room for the bar too is short however the bar is`() {
        assertFalse(list(itemsEnd = 600, viewportEnd = 1000).scrollsWithBarBack(hidden = 190))
    }

    @Test
    fun `a list that fits the bar's room exactly has nothing to scroll`() {
        assertFalse(list(itemsEnd = 810, viewportEnd = 1000).scrollsWithBarBack(hidden = 190))
    }

    @Test
    fun `the room below the list is counted as part of it`() {
        assertTrue(list(itemsEnd = 700, viewportEnd = 1000, after = 150).scrollsWithBarBack(hidden = 190))
    }

    @Test
    fun `an empty list is short`() {
        assertFalse(list(itemsEnd = null, viewportEnd = 1000).scrollsWithBarBack(hidden = 190))
    }

    @Test
    fun `a list whose last item is out of view is long`() {
        assertTrue(list(itemsEnd = 900, viewportEnd = 1000, total = 9).scrollsWithBarBack(hidden = 190))
    }

    /** Three items of 300 px ending at [itemsEnd], or none when it is null, out of [total]. */
    private fun list(itemsEnd: Int?, viewportEnd: Int, after: Int = 0, total: Int? = null) =
        object : LazyListLayoutInfo {
            override val visibleItemsInfo: List<LazyListItemInfo> =
                if (itemsEnd == null) emptyList() else (0..2).map { item(it, offset = itemsEnd - (3 - it) * 300) }
            override val viewportStartOffset = 0
            override val viewportEndOffset = viewportEnd
            override val totalItemsCount = total ?: visibleItemsInfo.size
            override val afterContentPadding = after
        }

    private fun item(index: Int, offset: Int) = object : LazyListItemInfo {
        override val index = index
        override val key: Any = index
        override val offset = offset
        override val size = 300
    }
}
