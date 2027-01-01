package io.github.barqallayl.burkan.feature.status.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import io.github.barqallayl.burkan.designsystem.component.BurkanAppBar
import io.github.barqallayl.burkan.designsystem.component.FadeRise
import io.github.barqallayl.burkan.designsystem.component.GroupGap
import io.github.barqallayl.burkan.designsystem.component.ScreenMargin
import io.github.barqallayl.burkan.designsystem.component.footFade
import io.github.barqallayl.burkan.designsystem.component.glassSource
import java.time.ZoneId

/** Whether the window is wide, or too short for Home's answer and lists one above the other. */
@Composable
internal fun sideBySideWindow(): Boolean {
    val size = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.toSize().toDpSize() }
    val bars = WindowInsets.safeDrawing
    val direction = LocalLayoutDirection.current
    val inset = with(LocalDensity.current) { (bars.getLeft(this, direction) + bars.getRight(this, direction)).toDp() }
    val available = size.width - inset - (ScreenMargin + GroupGap) * 2
    return useHomePanes(size.width, size.height, available)
}

/**
 * Material's Home in a wide or short window: the answer at the start, with every action under it, and what it is
 * made of and what happened at the end, which scrolls on its own under the bar. Each pane is as wide as the other,
 * and the two together keep to twice the readable width.
 */
@Composable
internal fun SideBySideHome(
    state: HomeState,
    zone: ZoneId,
    actions: HomeActions,
    innerPadding: PaddingValues,
    appBar: BurkanAppBar,
    scrollState: ScrollState,
    answerScroll: ScrollState,
    showError: Boolean,
    follow: Boolean,
    expansion: MutableState<Boolean?>,
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .glassSource(appBar)
            // Clear of a navigation bar or a camera cutout at the side; at the foot, each pane keeps its own room for
            // the navigation bar.
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .padding(horizontal = ScreenMargin)
            .wrapContentWidth()
            .widthIn(max = SIDE_BY_SIDE_MAX_WIDTH),
        horizontalArrangement = Arrangement.spacedBy(GroupGap * 2),
    ) {
        // The answer, in the middle of what the bar and the actions leave of the pane. A phone held sideways leaves too
        // little for the words under the picture, which would put them behind the actions: there they stand beside it.
        // If the window is too short even so, the pane scrolls on its own, under the bar as the other pane does. The actions are docked at the foot,
        // above the navigation bar, as they are on Home in a tall window: they never move, so the main one is never
        // pushed off the screen, and what scrolls under them fades away at the edge.
        var dockHeight by remember { mutableIntStateOf(0) }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        ) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val top = innerPadding.calculateTopPadding()
                val bottom = with(LocalDensity.current) { dockHeight.toDp() }
                val room = maxHeight - top - bottom
                Column(
                    modifier = Modifier
                        .verticalScroll(answerScroll)
                        .heightIn(min = maxHeight)
                        .padding(top = top, bottom = bottom),
                    verticalArrangement = Arrangement.Center,
                ) {
                    if (room < HERO_SIZE_COMPACT + answerHeight()) {
                        StatusGroupBeside(state, room.coerceIn(HERO_SIZE_LEAST, HERO_SIZE_COMPACT))
                    } else {
                        StatusGroup(state, HERO_SIZE_COMPACT, inPane = true)
                    }
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .onSizeChanged { dockHeight = it.height }
                    .footFade(below = GroupGap)
                    .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                    .padding(top = FadeRise, bottom = GroupGap),
            ) {
                HomeActionButton(state, actions)
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(scrollState)
                .padding(top = innerPadding.calculateTopPadding(), bottom = GroupGap)
                // Inside the scroll, so the pane runs on under the navigation bar and ends above it.
                .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)),
        ) {
            Notices(state, actions.onOpenDeveloperOptions, actions.onKeepPairing)
            Spacer(Modifier.height(GroupGap))
            MaterialProgress(state, follow, covered = 0.dp, actions.onShowBehind, expansion)
            MaterialDetails(state, zone, actions, showError)
        }
    }
}

/** Keep enough room for the compact picture and the split action in each half of a short window. */
internal fun useHomePanes(width: Dp, height: Dp, available: Dp): Boolean =
    available >= 256.dp * 2 && (width >= SIDE_BY_SIDE_WIDTH || height < SIDE_BY_SIDE_HEIGHT)

/** The picture is not drawn smaller than this, however short the window. */
private val HERO_SIZE_LEAST = 96.dp

/** Material's medium width. */
private val SIDE_BY_SIDE_WIDTH = 600.dp

/** Below this height a window is compact, as a phone held sideways is. */
internal val SIDE_BY_SIDE_HEIGHT = 480.dp

/** Two readable widths, side by side. */
private val SIDE_BY_SIDE_MAX_WIDTH = 1280.dp
