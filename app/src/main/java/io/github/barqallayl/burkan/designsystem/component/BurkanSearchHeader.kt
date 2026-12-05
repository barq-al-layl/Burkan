package io.github.barqallayl.burkan.designsystem.component

import androidx.compose.animation.core.animate
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SearchBarScrollBehavior
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * How a screen's search bar moves with the list under it in the Material style: off the top as the list is scrolled
 * on, and back on the first scroll the other way, wherever the list is, as Material's own search does. It stays
 * where it is while it is being typed in, and while the list is too short to scroll.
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
            .windowInsetsPadding(TopAppBarDefaults.windowInsets)
            .onFocusChanged { scroll.focused = it.hasFocus },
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
