package io.github.barqallayl.burkan.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.IntState
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.LocalAppStyle

/**
 * The shape of item [index] of [count] in a segmented group: the group's outer corners are large, every corner
 * between two segments is extra small, and a lone item is simply large. An [index] outside the group is refused: groups
 * are counted by hand, and one counted wrong would only draw a middle segment where the last belongs.
 */
@Composable
@ReadOnlyComposable
fun segmentedShape(index: Int, count: Int): Shape {
    requireInGroup(index, count)
    val oneUi = LocalAppStyle.current == AppStyle.OneUi
    // In One UI a group is one card: its rows meet square, with a hairline between them.
    val outer = if (oneUi) OneUiCardShape else MaterialTheme.shapes.large
    val inner = if (oneUi) SquareCorners else MaterialTheme.shapes.extraSmall
    val isTop = index == 0
    val isBottom = index == count - 1
    return outer.copy(
        topStart = if (isTop) outer.topStart else inner.topStart,
        topEnd = if (isTop) outer.topEnd else inner.topEnd,
        bottomStart = if (isBottom) outer.bottomStart else inner.bottomStart,
        bottomEnd = if (isBottom) outer.bottomEnd else inner.bottomEnd,
    )
}

internal fun requireInGroup(index: Int, count: Int) =
    require(index in 0 until count) { "A group of $count has no segment $index" }

private val OneUiCardShape = RoundedCornerShape(27.dp)

/** One UI's blue text on plain, raised and tinted surfaces. */
val accentTextColor: Color
    @Composable
    @ReadOnlyComposable
    get() = if (LocalAppStyle.current == AppStyle.OneUi) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.primary
    }

private val SquareCorners = RoundedCornerShape(0.dp)

/** Whether what is drawn sits on a floating sheet. The sheet says so. */
val LocalOnSheet = staticCompositionLocalOf { false }

/** The space between segments of one group. One UI's rows touch, parted by a line instead. */
val SegmentGap: Dp
    @Composable
    @ReadOnlyComposable
    get() = if (LocalAppStyle.current == AppStyle.OneUi) 0.dp else 2.dp

/**
 * In One UI, the hairline that parts a row from the one above it, drawn inside the row's own top edge and inset
 * from the card's sides. Nothing in the Material style, and nothing on a group's first row.
 */
@Composable
fun Modifier.segmentDivider(index: Int): Modifier = segmentDivider(index, null)

@Composable
private fun Modifier.segmentDivider(index: Int, leadingWidth: IntState?): Modifier {
    if (LocalAppStyle.current != AppStyle.OneUi || index == 0) return this
    val color = MaterialTheme.colorScheme.outlineVariant
    return drawWithContent {
        drawContent()
        val inset = DividerInset.toPx()
        val start = inset + (leadingWidth?.let { it.intValue + LeadingGap.toPx() } ?: 0f)
        val rtl = layoutDirection == LayoutDirection.Rtl
        drawLine(
            color,
            Offset(if (rtl) inset else start, 0f),
            Offset(size.width - if (rtl) start else inset, 0f),
            strokeWidth = 1.dp.toPx(),
        )
    }
}

private val DividerInset = 16.dp

/** The gap between a segmented list item's leading content and its text. */
private val LeadingGap = 12.dp

/** The space between one group and the next. */
val GroupGap: Dp
    @Composable
    @ReadOnlyComposable
    get() = if (LocalAppStyle.current == AppStyle.OneUi) 20.dp else 16.dp

/**
 * The space between the screen's edge and its groups. One UI's cards come close to the edge. Material's margin
 * grows with the window: see [MaterialMargin].
 */
val ScreenMargin: Dp
    @Composable
    @ReadOnlyComposable
    get() = if (LocalAppStyle.current == AppStyle.OneUi) 10.dp else MaterialMargin

/**
 * Material's margin at the sides of a window: 16 dp while the window is compact, which a phone held upright is,
 * and 24 dp from 600 dp of width up.
 */
private val MaterialMargin: Dp
    @Composable
    @ReadOnlyComposable
    get() {
        val width = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }
        return if (width >= CompactWidthEnds) 24.dp else 16.dp
    }

private val CompactWidthEnds = 600.dp

/**
 * Lets a row that scrolls sideways run to the screen's edges, from inside a list that keeps [ScreenMargin] at its
 * sides: it is laid out a margin wider each way. Give the row's content the margin back as padding, so it starts
 * in line with everything else and is only cut off at the edge of the screen.
 */
@Composable
fun Modifier.bleedsToScreenEdges(): Modifier {
    val screenMargin = ScreenMargin
    return bleeds(screenMargin)
}

private fun Modifier.bleeds(screenMargin: Dp): Modifier = layout { measurable, constraints ->
    val margin = screenMargin.roundToPx()
    val width = constraints.maxWidth + margin * 2
    val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
    layout(constraints.maxWidth, placeable.height) { placeable.place(-margin, 0) }
}

/**
 * The space between the screen's edge and anything that is read or touched outside a card. One UI's cards come
 * near the edge, but what stands alone keeps the distance their content does.
 */
val ContentMargin: Dp
    @Composable
    @ReadOnlyComposable
    get() = if (LocalAppStyle.current == AppStyle.OneUi) 24.dp else MaterialMargin

/**
 * The segments' fill: a container on the screen's surface, set apart by its tone. It is one of Material's surface
 * container roles, which mark out an area whatever its elevation.
 */
val segmentContainerColor: Color
    @Composable
    @ReadOnlyComposable
    get() = if (LocalAppStyle.current == AppStyle.OneUi) {
        // On a floating sheet, which is itself raised, a group is a shade lighter still.
        if (LocalOnSheet.current) {
            MaterialTheme.colorScheme.onSurface.copy(alpha = SHEET_GROUP_ALPHA)
                .compositeOver(MaterialTheme.colorScheme.surfaceContainerHigh)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        }
    } else {
        // A sheet is itself a container, a tone off the screen: a group on it is the next tone up.
        val scheme = MaterialTheme.colorScheme
        if (LocalOnSheet.current) scheme.surfaceContainerHigh else scheme.surfaceContainer
    }

/**
 * One segment of a group. Place segments in a [SegmentedColumn] (or any column spaced by [SegmentGap]) and pass
 * each its [index] and the group's [count]. A segment always spans its slot: a group only reads as one card when
 * its edges line up.
 */
@Composable
fun BurkanSegment(
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    containerColor: Color = segmentContainerColor,
    contentColor: Color = contentColorFor(containerColor),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = segmentedShape(index, count)
    val fill = modifier
        .fillMaxWidth()
        .segmentDivider(index)
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = fill,
            shape = shape,
            color = containerColor,
            contentColor = contentColor,
        ) {
            Column(content = content)
        }
    } else {
        Surface(
            modifier = fill,
            shape = shape,
            color = containerColor,
            contentColor = contentColor,
        ) {
            Column(content = content)
        }
    }
}

/** A group of segments: a column with the segmented gap between its items. */
@Composable
fun SegmentedColumn(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(SegmentGap),
        content = content,
    )
}

/**
 * A segment laid out as a row of a list: [leading], then [headline] over [supporting], then [trailing]. [content]
 * goes under the text, for a row that carries more than two lines. It is Material's own segmented list item, so a
 * row that is pressed, and one that is selected, changes shape as well as colour.
 *
 * A row is one of four things. With nothing more it only shows. With [onClick] it is tapped. With [selected] it is
 * one option out of several, and [onClick] chooses it. With [checked] it is ticked or not, on its own, and
 * [onCheckedChange] flips it. The selected and the ticked row are filled and rounded.
 *
 * [supportingColor] is for a second line that is the row's value and not a description of it: One UI writes a
 * setting's value under its name in the accent colour.
 *
 * [supportingOneLine] is for a second line that is an identifier, a package name above all: it is kept to one
 * line and shortened in its middle, where a sentence would wrap.
 *
 * [supportingSpoken] false keeps the second line on screen but out of what TalkBack reads: for a line that is there
 * to tell rows apart at a glance, such as an app's package name under its name, and would only be noise read aloud.
 *
 * [pressMorph] is whether the row changes shape while it is pressed, as Material's does. A row whose tap is
 * answered by the whole screen changing does not: see `BurkanChoiceList`.
 *
 * [headlineBadge] goes on the headline's own line, after it, such as a "Recommended" label; it moves under the
 * headline when the two do not fit side by side. Unlike [content], it leaves the row's icon and control level with
 * the middle of its text.
 */
@Composable
fun BurkanSegmentItem(
    index: Int,
    count: Int,
    headline: String,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    supportingColor: Color? = null,
    supportingOneLine: Boolean = false,
    supportingSpoken: Boolean = true,
    containerColor: Color = segmentContainerColor,
    contentColor: Color = contentColorFor(containerColor),
    headlineStyle: TextStyle = MaterialTheme.typography.titleMedium,
    selected: Boolean? = null,
    checked: Boolean? = null,
    onCheckedChange: ((Boolean) -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    pressMorph: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    headlineBadge: (@Composable () -> Unit)? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    // Selection is the primary colour's tint, like the app's other marks of "this one": under the expressive palette
    // the secondary colour is another hue altogether, and reads as a different meaning.
    val oneUi = LocalAppStyle.current == AppStyle.OneUi
    // One UI marks the chosen row with its control alone: the row keeps its colour and its shape.
    val selectedContentColor =
        if (oneUi) contentColor else MaterialTheme.colorScheme.onPrimaryContainer
    val colors = ListItemDefaults.segmentedColors(
        containerColor = containerColor,
        contentColor = contentColor,
        leadingContentColor = contentColor,
        trailingContentColor = contentColor,
        supportingContentColor = contentColor.copy(alpha = SUPPORTING_ALPHA),
        selectedContainerColor = if (oneUi) containerColor else MaterialTheme.colorScheme.primaryContainer,
        selectedContentColor = selectedContentColor,
        selectedLeadingContentColor = selectedContentColor,
        selectedTrailingContentColor = selectedContentColor,
        // Not quietened on the tinted row: on that tint the quieter tone falls under the contrast body text needs.
        // One UI's chosen row keeps the row's own colours, and so its quieter line.
        selectedSupportingContentColor =
        if (oneUi) contentColor.copy(alpha = SUPPORTING_ALPHA) else selectedContentColor,
    )
    // A row's icon and control sit level with the middle of its text. A row that carries more under its text keeps
    // them at the top, beside the text they belong to.
    val verticalAlignment = if (content == null) Alignment.CenterVertically else Alignment.Top
    val shapes = segmentItemShapes(index, count, pressMorph)
    // A plain icon, a badge and an app icon have different widths. Only the divider needs the measurement.
    val iconWidth = if (oneUi && index > 0 && leading != null) remember { mutableIntStateOf(0) } else null
    val leadingContent: (@Composable () -> Unit)? = if (iconWidth != null && leading != null) {
        { Box(Modifier.onSizeChanged { iconWidth.intValue = it.width }) { leading() } }
    } else {
        leading
    }
    val fill = modifier
        .fillMaxWidth()
        .segmentDivider(index, iconWidth)
    val supportingContent: (@Composable () -> Unit)? = if (supporting == null && content == null) {
        null
    } else {
        {
            Column {
                if (supporting != null) {
                    Text(
                        supporting,
                        style = MaterialTheme.typography.bodyMedium,
                        color = supportingColor ?: Color.Unspecified,
                        maxLines = if (supportingOneLine) 1 else Int.MAX_VALUE,
                        overflow = if (supportingOneLine) TextOverflow.MiddleEllipsis else TextOverflow.Clip,
                        modifier = if (supportingSpoken) Modifier else Modifier.clearAndSetSemantics { },
                    )
                }
                // What goes under the text is the row's own content, not a quieter line of it.
                if (content != null) CompositionLocalProvider(LocalContentColor provides contentColor) { content() }
            }
        }
    }
    val headlineContent = @Composable {
        if (headlineBadge == null) {
            Text(headline, style = headlineStyle)
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(headline, style = headlineStyle)
                headlineBadge()
            }
        }
    }
    when {
        checked != null && onCheckedChange != null -> SegmentedListItem(
            checked = checked,
            onCheckedChange = onCheckedChange,
            shapes = shapes,
            modifier = fill,
            leadingContent = leadingContent,
            trailingContent = trailing,
            supportingContent = supportingContent,
            verticalAlignment = verticalAlignment,
            colors = colors,
            content = headlineContent,
        )

        selected != null && onClick != null -> SegmentedListItem(
            selected = selected,
            onClick = onClick,
            shapes = shapes,
            modifier = fill,
            leadingContent = leadingContent,
            trailingContent = trailing,
            supportingContent = supportingContent,
            verticalAlignment = verticalAlignment,
            colors = colors,
            content = headlineContent,
        )

        onClick != null -> SegmentedListItem(
            onClick = onClick,
            shapes = shapes,
            modifier = fill,
            leadingContent = leadingContent,
            trailingContent = trailing,
            supportingContent = supportingContent,
            verticalAlignment = verticalAlignment,
            colors = colors,
            content = headlineContent,
        )

        else -> SegmentedListItem(
            shapes = shapes,
            modifier = fill,
            leadingContent = leadingContent,
            trailingContent = trailing,
            supportingContent = supportingContent,
            verticalAlignment = verticalAlignment,
            colors = colors,
            content = headlineContent,
        )
    }
}

/**
 * A row's shapes as [BurkanSegmentItem] draws them: One UI's group corners, which never change, or Material's
 * segmented ones, which round further while the row is pressed or chosen unless [pressMorph] is false.
 */
@Composable
internal fun segmentItemShapes(index: Int, count: Int, pressMorph: Boolean = true): ListItemShapes {
    requireInGroup(index, count)
    return if (LocalAppStyle.current == AppStyle.OneUi) {
        val shape = segmentedShape(index, count)
        ListItemDefaults.shapes(shape, shape, shape, shape, shape, shape)
    } else {
        ListItemDefaults.segmentedShapes(index, count).let { shapes ->
            if (pressMorph) shapes else shapes.copy(pressedShape = shapes.shape)
        }
    }
}

/** The title above a group. */
@Composable
fun BurkanSectionTitle(text: String, modifier: Modifier = Modifier) {
    // One UI's is quiet and sits further in, over the card's rounded corner.
    val oneUi = LocalAppStyle.current == AppStyle.OneUi
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = if (oneUi) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
        modifier = modifier
            .padding(
                start = if (oneUi) 18.dp else 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 8.dp,
            )
            // A screen reader can jump from one group to the next by its title.
            .semantics { heading() },
    )
}

/** Supporting text is the content colour, quieter: it follows whatever container the segment has. */
internal const val SUPPORTING_ALPHA = 0.74f
internal const val SHEET_GROUP_ALPHA = 0.07f

/**
 * Gives a row's click the [label] TalkBack reads with it, as in "Double-tap to open in your browser". It carries only
 * the label: on the row itself, the row's own click keeps its action, and TalkBack reads the two as one.
 */
fun Modifier.clickLabel(label: String): Modifier = semantics { onClick(label = label, action = null) }
