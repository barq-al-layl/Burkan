package io.github.barqallayl.burkan.designsystem.component

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.outlined.Check
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.LocalAppStyle

/**
 * One filter at a time over a list, each option with its [label], counts included.
 *
 * In the Material style it is Material's connected toggle buttons, one bar of choices with the chosen one filled,
 * while they fit across the screen: they then share its width as Material's own groups do. When they do not fit,
 * at a large text size or with long labels, they become Material's filter chips, which are made to run on past the
 * edge and scroll, so no label is cut and no group is half off the screen. One UI keeps its row of chips. Either way
 * the row runs to the screen's edges, so it scrolls under them rather than stopping at the margin.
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
) {
    if (LocalAppStyle.current == AppStyle.OneUi) {
        ChipRow(options, selected, onSelect, label, icon, modifier)
        return
    }
    val margin = ScreenMargin
    val gap = ButtonGroupDefaults.ConnectedSpaceBetween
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

/** What [BurkanFilterRow] composes in the Material style: a probe to measure, then one of two forms. */
private enum class FilterForm { Probe, Group, Chips }

/**
 * Whether options of these [widths], [gap] apart, fit side by side in [room]: Material's connected buttons are for a
 * few choices that fit, and are not made to scroll.
 */
fun fitsAsConnectedGroup(widths: List<Int>, gap: Int, room: Int): Boolean =
    widths.sum() + gap * (widths.size - 1).coerceAtLeast(0) <= room

/** The options as Material's connected toggle buttons, the chosen one checked. */
@Composable
private fun <T> ConnectedButtons(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
    icon: ((T) -> ImageVector)?,
    onContainer: Boolean,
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
            modifier = Modifier.semantics { role = Role.RadioButton },
            icon = icon?.let { symbol -> { Icon(symbol(option), contentDescription = null) } },
            colors = colors,
        ) {
            Text(label(option), maxLines = 1)
        }
    }
}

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
    Row(
        modifier = modifier
            .then(if (oneUi) Modifier.bleedsToScreenEdges() else Modifier)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = ScreenMargin),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { option ->
            val chosen = option == selected
            FilterChip(
                selected = chosen,
                onClick = { onSelect(option) },
                label = { Text(label(option)) },
                leadingIcon = when {
                    chosen && !oneUi -> MaterialSymbols.Outlined.Check
                    else -> icon?.invoke(option)
                }?.let { symbol ->
                    { Icon(symbol, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) }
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
