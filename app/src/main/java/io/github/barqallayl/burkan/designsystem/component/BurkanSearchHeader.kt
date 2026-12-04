package io.github.barqallayl.burkan.designsystem.component

import androidx.compose.animation.core.animate
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SearchBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity

/**
 * How a screen's search, and the filters with it, move with the list under it in the Material style: off under the
 * bar as the list is scrolled on, and back on the first scroll the other way, wherever the list is, as Material's
 * own search does. It stays where it is while it is being typed in, and while the list is too short to scroll.
 */
@Stable
class SearchHeaderScroll internal constructor(
    internal val behavior: SearchBarScrollBehavior,
    private val focus: MutableState<Boolean>,
) {
    internal var focused by focus
}

/** A [SearchHeaderScroll] for a header over [list]. Tie it to the screen with [searchHeaderScroll]. */
@Composable
fun rememberSearchHeaderScroll(list: LazyListState): SearchHeaderScroll {
    val focus = remember { mutableStateOf(false) }
    val ime = WindowInsets.ime
    val density = LocalDensity.current
    // Being typed in is having the focus with the keyboard up: the field keeps its focus once the keyboard is put
    // away, and the search is then free to go again.
    val canScroll = remember(list, ime, density) {
        { !(focus.value && ime.getBottom(density) > 0) && (list.canScrollForward || list.canScrollBackward) }
    }
    val behavior = SearchBarDefaults.enterAlwaysSearchBarScrollBehavior(canScroll = canScroll)
    val scroll = remember(behavior) { SearchHeaderScroll(behavior, focus) }
    val settle = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    // Brought back whenever it may not move: when it is being typed in, and when the list it hid for has become too
    // short to scroll it back, as a search or a filter can make it.
    LaunchedEffect(scroll, canScroll) {
        snapshotFlow { canScroll() }.collect { movable ->
            val state = scroll.behavior.scrollState
            if (!movable && state.scrollOffset != 0f) {
                animate(state.scrollOffset, 0f, animationSpec = settle) { value, _ -> state.scrollOffset = value }
            }
        }
    }
    return scroll
}

/** Ties a [SearchHeaderScroll] to the screen's scrolling. Put it on the screen's scaffold, after `topBarScroll`. */
fun Modifier.searchHeaderScroll(scroll: SearchHeaderScroll): Modifier =
    nestedScroll(scroll.behavior.nestedScrollConnection)

/**
 * A screen's search and filters, under its top bar and of a piece with it, in the Material style: frosted glass, as
 * the bar is, over the list that runs under both. It goes and comes back as [scroll] has it. The [content] keeps its
 * own margins.
 */
@Composable
fun BurkanSearchHeader(
    scroll: SearchHeaderScroll,
    appBar: BurkanAppBar,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier
            .fillMaxWidth()
            .then(scroll.behavior.searchBarScrollBehaviorModifier)
            .glass(appBar)
            .onFocusChanged { scroll.focused = it.hasFocus },
    ) {
        content()
    }
}
