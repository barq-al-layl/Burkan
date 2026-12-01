package io.github.barqallayl.burkan.designsystem.component

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.LocalAppStyle

/**
 * One filter at a time over a list, each option with its [label], counts included.
 *
 * In the Material style it is Material's connected toggle buttons: one bar of choices, the chosen one filled. They
 * share the screen's width while they fit in it, and keep their own widths and scroll sideways once they do not, so a
 * label is never cut. One UI keeps its row of chips. Either way the row runs to the screen's edges, so it scrolls
 * under them rather than stopping at the margin.
 */
@Composable
fun <T> BurkanFilterRow(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
    modifier: Modifier = Modifier,
) {
    if (LocalAppStyle.current == AppStyle.OneUi) {
        Row(
            modifier = modifier
                .bleedsToScreenEdges()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = ScreenMargin),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            options.forEach { option ->
                FilterChip(
                    selected = option == selected,
                    onClick = { onSelect(option) },
                    label = { Text(label(option)) },
                    shape = CircleShape,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                )
            }
        }
        return
    }
    val margin = ScreenMargin
    BoxWithConstraints(modifier.bleedsToScreenEdges()) {
        val room = maxWidth - margin * 2
        Row(
            Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = margin),
        ) {
            FillOrKeep(least = room, spacing = ButtonGroupDefaults.ConnectedSpaceBetween) {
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
                    ) {
                        Text(label(option), maxLines = 1)
                    }
                }
            }
        }
    }
}

/**
 * Where a [BurkanFilterRow] of [count] options will be while what it filters is read, in its own shapes: in Material
 * the bar of connected buttons, its options in equal shares; in One UI a row of chips. It is as tall as the row is
 * at the phone's text size, and breathes with the screen's [pulse].
 */
@Composable
fun BurkanFilterRowSkeleton(count: Int, pulse: State<Float>?, modifier: Modifier = Modifier) {
    WithSkeletonPulse(pulse) { FilterRowSkeleton(count, modifier) }
}

@Composable
private fun FilterRowSkeleton(count: Int, modifier: Modifier) {
    val label = MaterialTheme.typography.labelLarge.lineHeightMeasured()
    if (LocalAppStyle.current == AppStyle.OneUi) {
        Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(count) { index ->
                SkeletonBlock(
                    CircleShape,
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

/** One UI's filter chip. */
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
