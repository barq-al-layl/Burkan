package io.github.barqallayl.burkan.designsystem.component

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.outlined.Check
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.LocalAppStyle
import io.github.barqallayl.burkan.designsystem.burkanMotion

/**
 * One filter at a time over a list, each option with its [label], counts included.
 *
 * In the Material style it is Material's connected toggle buttons, one bar of choices with the chosen one filled,
 * while they fit across the screen: they then share its width as Material's own groups do. When they do not fit,
 * at a large text size or with long labels, they become Material's filter chips, which are made to run on past the
 * edge and scroll, so no label is cut and no group is half off the screen. One UI keeps its row of chips. Either way
 * the row runs to the screen's edges, so it scrolls under them rather than stopping at the margin.
 *
 * A short choice of settings that reads as one control passes [FilterFit.Shrink], and stays a bar of buttons
 * whatever the width: see [FilterFit].
 *
 * An option's [icon], when there is one, goes ahead of its label. On a chip the tick of the chosen one takes its place.
 * A row inside a container sets [onContainer], so Material's unchosen buttons take a tone that stands out from it.
 */
@Composable
fun <T> BurkanFilterRow(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
    modifier: Modifier = Modifier,
    icon: ((T) -> ImageVector)? = null,
    onContainer: Boolean = false,
    fit: FilterFit = FilterFit.Wrap,
) {
    if (LocalAppStyle.current == AppStyle.OneUi) {
        ChipRow(options, selected, onSelect, label, icon, modifier)
        return
    }
    val margin = ScreenMargin
    val gap = ButtonGroupDefaults.ConnectedSpaceBetween
    if (fit == FilterFit.Shrink) {
        BoxWithConstraints(
            modifier
                .bleedsToScreenEdges()
                .padding(horizontal = margin),
        ) {
            // Material's padding above and below, and less at the sides, as its compact buttons have, so that a
            // label has room at a large text size before it has to get smaller.
            val material =
                ToggleButtonDefaults.contentPaddingFor(ToggleButtonDefaults.size, hasStartIcon = icon != null)
            val padding = PaddingValues(
                horizontal = SHRINK_SIDE_PADDING.dp,
                vertical = material.calculateTopPadding(),
            )
            // What of a button's equal share is not its label: the padding, and the icon with its gap.
            val direction = LocalLayoutDirection.current
            val sides = padding.calculateStartPadding(direction) + padding.calculateEndPadding(direction)
            val iconRoom = if (icon != null) ToggleButtonDefaults.IconSize + ToggleButtonDefaults.IconSpacing else 0.dp
            val share = (maxWidth - gap * (options.size - 1)) / options.size
            val labels = options.map { label(it) }
            // The icons go first, as the label says what the button is and the icon only echoes it; the labels get
            // smaller only when they do not fit even without them.
            val fullSize = MaterialTheme.typography.labelLarge.fontSize
            val keepsIcons = icon != null && sharedLabelSize(labels, share - sides - iconRoom) == fullSize
            val labelSize = if (keepsIcons) fullSize else sharedLabelSize(labels, share - sides)
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                ConnectedButtons(
                    options,
                    selected,
                    onSelect,
                    label,
                    icon.takeIf { keepsIcons },
                    onContainer,
                    modifier = Modifier.weight(1f),
                    labelSize = labelSize,
                    contentPadding = padding,
                )
            }
        }
        return
    }
    val buttons = @Composable { ConnectedButtons(options, selected, onSelect, label, icon, onContainer) }
    SubcomposeLayout(modifier.bleedsToScreenEdges()) { constraints ->
        val room = (constraints.maxWidth - margin.roundToPx() * 2).coerceAtLeast(0)
        // Measured for their own widths only, never placed: what decides between the two forms.
        val widths = subcompose(FilterForm.Probe, buttons).map { it.maxIntrinsicWidth(Constraints.Infinity) }
        val form = if (fitsAsConnectedGroup(widths, gap.roundToPx(), room)) FilterForm.Group else FilterForm.Chips
        val placeables = subcompose(form) {
            if (form == FilterForm.Group) {
                Box(Modifier.padding(horizontal = margin)) {
                    FillOrKeep(least = room.toDp(), spacing = gap, content = buttons)
                }
            } else {
                ChipRow(options, selected, onSelect, label, icon)
            }
        }.map { it.measure(constraints.copy(minHeight = 0)) }
        val height = placeables.maxOfOrNull { it.height } ?: 0
        layout(constraints.maxWidth, height) { placeables.forEach { it.placeRelative(0, 0) } }
    }
}

/** How a [BurkanFilterRow] in the Material style meets a width its buttons do not fit in. */
enum class FilterFit {
    /**
     * It becomes a row of chips that scrolls sideways, every label whole: for a filter over a list, whose labels
     * carry counts and can run long.
     */
    Wrap,

    /**
     * It stays one bar of buttons sharing the width equally. When the labels do not fit, the buttons drop their
     * icons first, then the labels get smaller together until the longest fits its button, down to
     * [MIN_LABEL_SIZE], then end in an ellipsis: for a short choice of settings, which reads as one control.
     */
    Shrink,
}

/** What [BurkanFilterRow] composes in the Material style: a probe to measure, then one of two forms. */
private enum class FilterForm { Probe, Group, Chips }

/**
 * Whether options of these [widths], [gap] apart, fit side by side in [room]: Material's connected buttons are for a
 * few choices that fit, and are not made to scroll.
 */
fun fitsAsConnectedGroup(widths: List<Int>, gap: Int, room: Int): Boolean =
    widths.sum() + gap * (widths.size - 1).coerceAtLeast(0) <= room

/**
 * The options as Material's connected toggle buttons, the chosen one checked. Each button takes [modifier], and
 * its label is set at [labelSize] and its content inside [contentPadding] when they are given, in place of
 * Material's own.
 */
@Composable
private fun <T> ConnectedButtons(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
    icon: ((T) -> ImageVector)?,
    onContainer: Boolean,
    modifier: Modifier = Modifier,
    labelSize: TextUnit = TextUnit.Unspecified,
    contentPadding: PaddingValues? = null,
) {
    // Material's unchosen button is the surface container's tone, which is the tone of a container it sits in.
    val colors = if (onContainer) {
        ToggleButtonDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest)
    } else {
        ToggleButtonDefaults.colors()
    }
    options.forEachIndexed { index, option ->
        ToggleButton(
            checked = option == selected,
            onCheckedChange = { if (it) onSelect(option) },
            shapes = when (index) {
                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
            },
            modifier = modifier.semantics { role = Role.RadioButton },
            icon = icon?.let { symbol -> { Icon(symbol(option), contentDescription = null) } },
            colors = colors,
            contentPadding = contentPadding
                ?: ToggleButtonDefaults.contentPaddingFor(ToggleButtonDefaults.size, hasStartIcon = icon != null),
        ) {
            Text(label(option), fontSize = labelSize, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/**
 * The size, in steps of [LABEL_SIZE_STEP], at which the longest of [labels] fits in [room]: the buttons' own label
 * size when it fits, and never below [MIN_LABEL_SIZE]. One size for all, so that the bar reads as one control
 * rather than one button set smaller than the rest.
 */
@Composable
private fun sharedLabelSize(labels: List<String>, room: Dp): TextUnit {
    val style = MaterialTheme.typography.labelLarge
    val measurer = rememberTextMeasurer()
    val roomPx = with(LocalDensity.current) { room.roundToPx() }
    return remember(labels, roomPx, style, measurer) {
        fun fits(size: Float) = labels.all { text ->
            measurer.measure(text, style.copy(fontSize = size.sp), maxLines = 1, softWrap = false).size.width <= roomPx
        }

        var size = style.fontSize.value
        while (size > MIN_LABEL_SIZE && !fits(size)) size -= LABEL_SIZE_STEP
        size.coerceAtLeast(MIN_LABEL_SIZE).sp
    }
}

/** The smallest a shrinking label gets, in sp, before it ends in an ellipsis: Material's smallest label. */
private const val MIN_LABEL_SIZE = 11f

/** A shrinking bar's padding either side of a button's content, in dp: Material's for a compact button. */
private const val SHRINK_SIDE_PADDING = 12

/** How much smaller a shrinking label gets at a time, in sp. */
private const val LABEL_SIZE_STEP = 0.5f

/**
 * The options as a row of filter chips that scrolls sideways, from the screen's margin. One UI's are round and filled
 * with its accent; Material's are its own, marked with a tick when chosen.
 */
@Composable
private fun <T> ChipRow(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
    icon: ((T) -> ImageVector)?,
    modifier: Modifier = Modifier,
) {
    val oneUi = LocalAppStyle.current == AppStyle.OneUi
    val scroll = rememberScrollState()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val margin = with(LocalDensity.current) { ScreenMargin.roundToPx() }
    val motion = burkanMotion
    var selectedBounds by remember(selected) { mutableStateOf<IntRange?>(null) }
    // A count on an earlier chip can move the selected one. Keep it in view horizontally
    // without pulling the list back to the filters or following every scroll by hand.
    LaunchedEffect(selectedBounds, scroll.viewportSize, margin) {
        val bounds = selectedBounds ?: return@LaunchedEffect
        val width = scroll.viewportSize - 2 * margin
        if (width <= 0) return@LaunchedEffect
        val target = when {
            bounds.first < scroll.value -> bounds.first
            bounds.last > scroll.value + width -> minOf(bounds.first, bounds.last - width)
            else -> return@LaunchedEffect
        }
        scroll.animateScrollTo(target, motion.move())
    }
    Box(
        modifier
            .then(if (oneUi) Modifier.bleedsToScreenEdges() else Modifier)
            .horizontalScroll(scroll)
            .padding(horizontal = ScreenMargin),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { option ->
                val chosen = option == selected
                FilterChip(
                    selected = chosen,
                    modifier = if (!chosen) {
                        Modifier
                    } else {
                        Modifier.onPlaced { chip ->
                            val left = chip.positionInParent().x.toInt()
                            val start = if (rtl) {
                                val parent = chip.parentLayoutCoordinates ?: return@onPlaced
                                parent.size.width - left - chip.size.width
                            } else {
                                left
                            }
                            selectedBounds = start..(start + chip.size.width)
                        }
                    },
                    onClick = { onSelect(option) },
                    label = { Text(label(option)) },
                    leadingIcon = when {
                        chosen && !oneUi -> MaterialSymbols.Outlined.Check
                        else -> icon?.invoke(option)
                    }?.let { symbol ->
                        {
                            Icon(
                                symbol,
                                contentDescription = null,
                                modifier = Modifier.size(FilterChipDefaults.IconSize),
                            )
                        }
                    },
                    shape = if (oneUi) CircleShape else FilterChipDefaults.shape,
                    colors = if (oneUi) {
                        FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    } else {
                        FilterChipDefaults.filterChipColors()
                    },
                )
            }
        }
    }
}

/**
 * Where a [BurkanFilterRow] of [count] options will be while what it filters is read, in its own shapes: a row of
 * chips in One UI, and in Material too when the row is known to fall back to [chips]; otherwise Material's bar of
 * connected buttons, its options in equal shares. It is as tall as the row is at the phone's text size, and breathes
 * with the screen's [pulse].
 */
@Composable
fun BurkanFilterRowSkeleton(count: Int, pulse: State<Float>?, modifier: Modifier = Modifier, chips: Boolean = false) {
    WithSkeletonPulse(pulse) { FilterRowSkeleton(count, chips, modifier) }
}

@Composable
private fun FilterRowSkeleton(count: Int, chips: Boolean, modifier: Modifier) {
    val label = MaterialTheme.typography.labelLarge.lineHeightMeasured()
    val oneUi = LocalAppStyle.current == AppStyle.OneUi
    if (oneUi || chips) {
        Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(count) { index ->
                SkeletonBlock(
                    if (oneUi) CircleShape else FilterChipDefaults.shape,
                    Modifier
                        .width(ChipSkeletonWidths[index % ChipSkeletonWidths.size])
                        .height(maxOf(CHIP_HEIGHT, label + 12.dp)),
                )
            }
        }
        return
    }
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        repeat(count) { index ->
            val shapes = when (index) {
                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                count - 1 -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
            }
            SkeletonBlock(
                shapes.shape,
                Modifier
                    .weight(1f)
                    .height(maxOf(BUTTON_HEIGHT, label + 20.dp)),
            )
        }
    }
}

/** Material's small button, as the connected toggle buttons are, and its label's padding above and below. */
private val BUTTON_HEIGHT = 40.dp

/** A filter chip, One UI's and Material's alike. */
private val CHIP_HEIGHT = 32.dp

/** Chips of a few lengths, as labels with counts are. */
private val ChipSkeletonWidths = listOf(72.dp, 96.dp, 88.dp, 104.dp)

/**
 * Lays its children out in a row, [spacing] apart. When their own widths fall short of [least], the row fills it:
 * in equal shares while the widest fits in one, otherwise each widened by the same amount. When they do not fit,
 * each keeps its own width, and the row is as wide as they are.
 */
@Composable
private fun FillOrKeep(least: Dp, spacing: Dp, content: @Composable () -> Unit) {
    Layout(content) { measurables, constraints ->
        val gap = spacing.roundToPx()
        val widths = measurables.map { it.maxIntrinsicWidth(Constraints.Infinity) }
        val natural = widths.sum() + gap * (measurables.size - 1).coerceAtLeast(0)
        val target = least.roundToPx().coerceAtMost(constraints.maxWidth)
        val count = measurables.size
        val share = if (count > 0) (target - gap * (count - 1)) / count else 0
        val placeables = measurables.mapIndexed { index, measurable ->
            val width = when {
                // Equal widths, as Material's own groups have, while the widest still fits in an equal share.
                count > 0 && (widths.maxOrNull() ?: 0) <= share -> share
                natural < target -> widths[index] + (target - natural) / count
                else -> widths[index]
            }
            measurable.measure(Constraints.fixedWidth(width))
        }
        val rowHeight = placeables.maxOfOrNull { it.height } ?: 0
        val rowWidth = placeables.sumOf { it.width } + gap * (placeables.size - 1).coerceAtLeast(0)
        layout(rowWidth, rowHeight) {
            var x = 0
            placeables.forEach {
                it.placeRelative(x, (rowHeight - it.height) / 2)
                x += it.width + gap
            }
        }
    }
}
