package io.github.barqallayl.burkan.designsystem.component

import androidx.compose.animation.core.animate
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SearchBarScrollBehavior
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSearchBarScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * How a screen's search bar moves with the list under it in the Material style: off the top as the list is scrolled
 * on, and back on the first scroll the other way, wherever the list is, as Material's own search does. It stays
 * where it is while it is being typed in, and while the list is too short to scroll with it in place.
 */
@Stable
class SearchHeaderScroll internal constructor(
    internal val behavior: SearchBarScrollBehavior,
    private val focus: MutableState<Boolean>,
) {
    internal var focused by focus
}

/** A [SearchHeaderScroll] for a search bar over [list]. Tie it to the screen with [searchHeaderScroll]. */
@Composable
fun rememberSearchHeaderScroll(list: LazyListState): SearchHeaderScroll {
    // Both styles search this list. A finger dragging results ends typing. A new result set,
    // a change of filter or a programmatic scroll must leave the field alone.
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(list, focusManager, keyboard) {
        list.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start) {
                focusManager.clearFocus()
                keyboard?.hide()
            }
        }
    }
    val focus = remember { mutableStateOf(false) }
    val ime = WindowInsets.ime
    val density = LocalDensity.current
    val barScroll = rememberSearchBarScrollState()
    // Being typed in is having the focus with the keyboard up: the field keeps its focus once the keyboard is put
    // away, and the search is then free to go again. The list is measured as it would be with the bar back: the
    // room the bar gives up as it goes is the list's, so a list only a little longer than the screen fits once the
    // bar is gone, and would otherwise call the bar back, which pushes the list down to scroll again, and so on.
    val canScroll = remember(list, ime, density, barScroll) {
        {
            !(focus.value && ime.getBottom(density) > 0) &&
                (
                    list.canScrollForward || list.canScrollBackward ||
                        list.layoutInfo.scrollsWithBarBack(hidden = -barScroll.scrollOffset.roundToInt())
                    )
        }
    }
    val behavior = SearchBarDefaults.enterAlwaysSearchBarScrollBehavior(scrollState = barScroll, canScroll = canScroll)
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

/**
 * Whether a list that cannot scroll as it is would have something to scroll once the bar, [hidden] pixels of it
 * now off the screen, is back: the bar's room is padding at the list's top, so the list loses that much of its
 * height again. Read while every item is in view, which is the case when the list cannot scroll.
 */
internal fun LazyListLayoutInfo.scrollsWithBarBack(hidden: Int): Boolean {
    if (hidden <= 0) return false
    val last = visibleItemsInfo.lastOrNull()
    if (last != null && last.index != totalItemsCount - 1) return true
    val end = last?.let { it.offset + it.size } ?: 0
    val roomUnderLast = viewportEndOffset - afterContentPadding - end
    return roomUnderLast < hidden
}

/** Ties a [SearchHeaderScroll] to the screen's scrolling. Put it on the screen's scaffold, after `topBarScroll`. */
fun Modifier.searchHeaderScroll(scroll: SearchHeaderScroll): Modifier =
    nestedScroll(scroll.behavior.nestedScrollConnection)

/**
 * A screen's top bar as its search, in the Material style: the way back, then the search field filling the rest of
 * the bar, frosted glass over the list that runs under it as every Material bar is. The bar goes and comes back as
 * [scroll] has it; the glass over the status bar stays.
 *
 * Material's own `AppBarWithSearch` keeps the keyboard away from its field, which only opens a search of its own
 * over the screen. Here the list under the bar is what is searched, filtered as the user types, so the bar is built
 * from the same parts and measures instead.
 */
@Composable
fun BurkanSearchAppBar(
    query: String,
    onSearch: (String) -> Unit,
    placeholder: String,
    clearLabel: String,
    onBack: () -> Unit,
    scroll: SearchHeaderScroll,
    appBar: BurkanAppBar,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .fillMaxWidth()
            .glass(appBar)
            .windowInsetsPadding(TopAppBarDefaults.windowInsets),
    ) {
        Row(
            modifier = Modifier
                .then(scroll.behavior.searchBarScrollBehaviorModifier)
                .fillMaxWidth()
                .padding(start = 4.dp, end = ScreenMargin),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BurkanBackButton(onBack)
            BurkanSearchField(
                query = query,
                onSearch = onSearch,
                placeholder = placeholder,
                clearLabel = clearLabel,
                modifier = Modifier
                    .weight(1f)
                    .onFocusChanged { scroll.focused = it.hasFocus }
                    .padding(start = 8.dp, top = 4.dp, bottom = 4.dp)
                    .widthIn(max = SearchFieldMaxWidth),
            )
        }
    }
}

/**
 * A screen's title at the head of its list, where a search has taken the top bar's place: as large as a medium bar's
 * title, and the screen's heading for TalkBack, with its [subtitle] under it as a bar would have it.
 */
@Composable
fun BurkanListTitle(title: String, modifier: Modifier = Modifier, subtitle: String? = null) {
    Column(modifier.padding(vertical = 8.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() },
        )
        if (subtitle != null) {
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Material's widest search bar. */
private val SearchFieldMaxWidth = 720.dp
