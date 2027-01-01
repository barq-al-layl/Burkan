package io.github.barqallayl.burkan.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.rememberHazeState
import io.github.barqallayl.burkan.R
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.BurkanIcons
import io.github.barqallayl.burkan.designsystem.LocalAppStyle
import kotlinx.coroutines.flow.first

/** How much room a screen's title takes at the top in the Material style, before its content is scrolled. */
enum class BarSize {
    /** One line, pinned: the title never moves. For a screen that is a step of a task, or a report. */
    Small,

    /** A title larger than the bar's, under its buttons, with room for a line under it; it shrinks into the bar. */
    Medium,

    /** The largest title, for a screen with little else at its top; it shrinks into the bar. */
    Large,
}

/**
 * What ties a screen's content to its bars. In the Material style a medium or large title shrinks into the bar as
 * the content scrolls, and the bars are frosted from the content that passes under them ([glassSource], [glass]).
 * One UI's title is not the bar's to collapse, it leaves with the content.
 */
@Stable
class BurkanAppBar internal constructor(
    internal val material: TopAppBarScrollBehavior?,
    internal val size: BarSize,
    internal val haze: HazeState,
)

/**
 * [size] is for Material: how large the title starts. One UI's bars are all the same. A window less than 480 dp tall,
 * a phone held sideways, takes the small bar whatever the screen asks for: a medium or large title there leaves the
 * content too little of the window, as Material keeps its flexible bars to windows with room for them.
 */
@Composable
fun rememberBurkanAppBar(size: BarSize = BarSize.Small): BurkanAppBar {
    val height = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    val size = if (height < CompactHeight) BarSize.Small else size
    val behavior = when {
        LocalAppStyle.current != AppStyle.Material -> null
        size == BarSize.Small -> TopAppBarDefaults.pinnedScrollBehavior()
        else -> TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    }
    val haze = rememberHazeState()
    return remember(behavior, size, haze) { BurkanAppBar(behavior, size, haze) }
}

/** Below this height a window is compact, Material's breakpoint for it. */
private val CompactHeight = 480.dp

/** Ties the screen's scrolling to its top bar. Put it on the screen's scaffold. */
fun Modifier.topBarScroll(bar: BurkanAppBar): Modifier =
    if (bar.material != null) nestedScroll(bar.material.nestedScrollConnection) else this

/**
 * Where a screen's list begins, given the scaffold's padding: at the very top of the screen, in both styles. The
 * list runs under the bar and the status bar. Material's bar is glass and shows it blurred; One UI's is only a
 * title and buttons, and the list fades as it goes under them.
 */
@Composable
fun PaddingValues.listTop(): Dp = 0.dp

/**
 * The room a list keeps clear at its own top, so that it starts below the bar it otherwise runs under.
 */
@Composable
fun PaddingValues.listInset(): Dp = calculateTopPadding()

/**
 * The room a list keeps clear at its own bottom, given the scaffold's padding: above the navigation bar, or, while
 * the keyboard is up, above the keyboard, so the last of a search's results can be scrolled into view. Edge to edge,
 * the window does not shrink for the keyboard; the list has to.
 */
@Composable
fun PaddingValues.listBottom(): Dp =
    maxOf(calculateBottomPadding(), WindowInsets.ime.asPaddingValues().calculateBottomPadding())

/**
 * How far a lazy list has been scrolled, for [BurkanTopBar]. Exact while its first item is in view, which is as
 * long as the bar needs it: give the list a first item as tall as [listInset].
 */
fun LazyListState.scrolledPx(): Int =
    if (firstVisibleItemIndex == 0) firstVisibleItemScrollOffset else Int.MAX_VALUE

/**
 * A screen's top bar, with its [title] and, under it, a [subtitle]: a count or a state of what the screen holds.
 *
 * In the Material style it is Material's: pinned, frosted glass over the content that scrolls under it, with a title
 * as large as [appBar] asks for. A medium or large title wraps to a second line rather than be cut, and the bar
 * grows to hold it; shrunk into the bar's row it keeps to one, as a small bar's does.
 *
 * In One UI, as of 8.5, nothing is pinned. The title sits beside the way back, bold, and is carried off the top of
 * the screen with the content, by [contentScroll], the distance the content has been scrolled. Only the buttons
 * stay: the way back and the screen's actions, each on a round card that comes in once there is content under it.
 */
@Composable
fun BurkanTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    appBar: BurkanAppBar? = null,
    contentScroll: (() -> Int)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val material = appBar?.material
    val flexible = material != null && appBar.size != BarSize.Small
    if (flexible) StartShrunk(material, contentScroll)
    // Material hands a flexible bar's title to both of its rows, each with its own style: the small row's is
    // titleLarge, and there the title keeps to one line.
    val smallRowSize = MaterialTheme.typography.titleLarge.fontSize
    // Neither style's bar says so by itself: the title is what a screen reader should find as the screen's heading.
    // A bar with no title leaves the heading to the screen.
    val heading: @Composable () -> Unit = {
        Box(Modifier.semantics { if (title.isNotEmpty()) heading() }) {
            when {
                LocalAppStyle.current == AppStyle.OneUi -> Text(title)
                flexible && LocalTextStyle.current.fontSize != smallRowSize ->
                    Text(title, maxLines = 2, overflow = TextOverflow.Ellipsis)

                else -> Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
    val subtitleText: (@Composable () -> Unit)? = subtitle?.let { { Text(it, maxLines = 1) } }
    // A bar with no slot of its own for the subtitle sets it under the title, small and quiet.
    val titleBlock: @Composable () -> Unit = if (subtitle == null) {
        heading
    } else {
        {
            Column {
                heading()
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
    val navigationIcon: @Composable () -> Unit = { if (onBack != null) BurkanBackButton(onBack) }
    when {
        LocalAppStyle.current == AppStyle.OneUi -> OneUiTopBar(
            titleBlock,
            modifier,
            onBack,
            contentScroll ?: { 0 },
            appBar,
            actions,
        )

        material != null && appBar.size == BarSize.Large -> GlassBehind(appBar, contentScroll, modifier) {
            LargeFlexibleTopAppBar(
                title = heading,
                subtitle = subtitleText,
                navigationIcon = navigationIcon,
                actions = actions,
                colors = glassBarColors,
                scrollBehavior = material,
            )
        }

        material != null && appBar.size == BarSize.Medium -> GlassBehind(appBar, contentScroll, modifier) {
            MediumFlexibleTopAppBar(
                title = heading,
                subtitle = subtitleText,
                navigationIcon = navigationIcon,
                actions = actions,
                colors = glassBarColors,
                scrollBehavior = material,
            )
        }

        appBar != null -> GlassBehind(appBar, contentScroll, modifier) {
            TopAppBar(
                title = titleBlock,
                navigationIcon = navigationIcon,
                actions = actions,
                colors = glassBarColors,
                scrollBehavior = material,
            )
        }

        else -> TopAppBar(
            title = titleBlock,
            modifier = modifier,
            navigationIcon = navigationIcon,
            actions = actions,
        )
    }
}

/**
 * A flexible bar that comes to a screen already scrolled starts shrunk, as scrolling there would have left it. It does so
 * when the style is changed to Material: a new bar starts at its full height, and would lie over the content.
 */
@Composable
private fun StartShrunk(bar: TopAppBarScrollBehavior, contentScroll: (() -> Int)?) {
    LaunchedEffect(bar) {
        val state = bar.state
        if (contentScroll == null || contentScroll() == 0 || state.heightOffset != 0f) return@LaunchedEffect
        // How far it can shrink is known once it has been laid out.
        state.heightOffset = snapshotFlow { state.heightOffsetLimit }.first { it > -Float.MAX_VALUE }
    }
}

/**
 * A Material [bar] on its glass, a layer of its own so that it can come in with the content without the title fading with
 * it. [contentScroll] is how far that has been scrolled; without it the glass is always there.
 */
@Composable
private fun GlassBehind(
    appBar: BurkanAppBar,
    contentScroll: (() -> Int)?,
    modifier: Modifier,
    bar: @Composable () -> Unit,
) {
    Box(modifier) {
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer {
                    alpha = if (contentScroll == null) 1f else (contentScroll() / GlassComesIn.toPx()).coerceIn(0f, 1f)
                }
                .glass(appBar),
        )
        bar()
    }
}

/** How far the content is scrolled when the glass over it is all there: less than any screen's own top margin. */
private val GlassComesIn = 8.dp

/** A glass bar has no fill of its own, scrolled or not: the glass behind it is all of its background. */
private val glassBarColors
    @Composable
    get() = TopAppBarDefaults.topAppBarColors(
        containerColor = Color.Transparent,
        scrolledContainerColor = Color.Transparent,
    )

@Composable
private fun OneUiTopBar(
    title: @Composable () -> Unit,
    modifier: Modifier,
    onBack: (() -> Unit)?,
    contentScroll: () -> Int,
    appBar: BurkanAppBar?,
    actions: @Composable RowScope.() -> Unit,
) {
    val barPx = with(LocalDensity.current) { OneUiBarHeight.toPx() }
    // 0 with the content at its top, 1 once it has moved the bar's own height.
    val scrolled = { (contentScroll() / barPx).coerceIn(0f, 1f) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(TopAppBarDefaults.windowInsets)
            .height(OneUiBarHeight)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            val description = stringResource(R.string.navigate_back)
            BurkanTooltip(description) {
                FloatingCard(scrolled, appBar, onClick = onBack, modifier = Modifier.size(OneUiButtonSize)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(BurkanIcons.Previous, description, modifier = Modifier.size(28.dp))
                    }
                }
            }
        }
        // The title goes up with the content, and thins out so that it does not run through the status bar.
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(start = if (onBack != null) 2.dp else 12.dp, end = 8.dp)
                .graphicsLayer {
                    val moved = contentScroll().toFloat()
                    translationY = -moved.coerceAtMost(barPx * 2)
                    // Gone as its middle reaches the status bar, so that it is never read through the clock.
                    alpha = 1f - (moved / (barPx / 2)).coerceIn(0f, 1f)
                },
        ) {
            // A first screen's title is the size of any other's, as in most of Samsung's own apps.
            ProvideTextStyle(MaterialTheme.typography.titleLarge, title)
        }
        FloatingCard(scrolled, appBar) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                content = actions,
            )
        }
    }
}

/**
 * A round card that a button of the bar floats on. With the content at its top there is nothing under the button
 * and the card is not seen; it comes in as content moves up beneath it, as a piece of glass that the content shows
 * through blurred, with a soft shadow that lifts it off that content. Without a [bar] to take the content from it
 * is simply filled.
 */
@Composable
private fun FloatingCard(
    scrolled: () -> Float,
    bar: BurkanAppBar?,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val color = MaterialTheme.colorScheme.surfaceContainerHighest
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Box(modifier = modifier, propagateMinConstraints = true) {
            // The shadow is drawn only outside the card. Glass is see-through, and a shadow cast the usual way
            // lies under the whole card: it shows through the glass as a grey smudge behind the icon, plain to
            // see in the light theme.
            Box(
                Modifier
                    .matchParentSize()
                    .drawWithContent {
                        val outline = CircleShape.createOutline(size, layoutDirection, this@drawWithContent)
                        val card = Path().apply { addOutline(outline) }
                        clipPath(card, clipOp = ClipOp.Difference) { this@drawWithContent.drawContent() }
                    }
                    .dropShadow(CircleShape) {
                        radius = FloatingShadow.toPx()
                        offset = Offset(0f, FloatingShadowDrop.toPx())
                        alpha = FLOATING_SHADOW_ALPHA * scrolled()
                    },
            )
            val card = Modifier.clip(CircleShape)
            Box(
                modifier = if (onClick != null) card.clickable(onClick = onClick) else card,
                propagateMinConstraints = true,
            ) {
                // The glass is its own layer under the button, so that it can come in without the button's icon
                // fading with it.
                val pane = Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = scrolled() }
                Box(
                    if (bar != null) pane.glassPane(bar, color, CircleShape) else pane.drawBehind { drawRect(color) },
                )
                content()
            }
        }
    }
}

/** The bar's height under the status bar. */
private val OneUiBarHeight = 76.dp
private val OneUiButtonSize = 46.dp

/** Soft, as One UI's are: enough to part the button from what passes under it, not to make it stand out. */
private val FloatingShadow = 10.dp
private val FloatingShadowDrop = 2.dp
private const val FLOATING_SHADOW_ALPHA = 0.22f

/** The way back, on a Material bar. */
@Composable
fun BurkanBackButton(onBack: () -> Unit) {
    val description = stringResource(R.string.navigate_back)
    BurkanIconButton(BurkanIcons.Back, description, onBack)
}
