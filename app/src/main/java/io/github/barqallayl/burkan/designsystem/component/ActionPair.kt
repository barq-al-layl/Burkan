package io.github.barqallayl.burkan.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The action is first in [content], followed by an optional alternative. Measure the buttons themselves,
 * including label, padding and any icon. When either would wrap, put the action above the alternative.
 * A lone action keeps the full width and may grow taller.
 */
@Composable
internal fun ActionPair(
    modifier: Modifier = Modifier,
    gap: Dp = 12.dp,
    primaryAtStart: Boolean = false,
    quietAlternative: Boolean = false,
    divider: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Layout(
        modifier = modifier,
        content = {
            content()
            divider?.invoke()
        },
    ) { children, constraints ->
        val width = constraints.maxWidth
        val buttons = if (divider == null) children else children.dropLast(1)
        val spacing = gap.roundToPx()
        val room = width - spacing
        val alternative = buttons.getOrNull(1)
        val needed = alternative?.maxIntrinsicWidth(Constraints.Infinity)
        val secondWidth = if (quietAlternative && needed != null) needed else room / 2
        val paired = needed != null && needed <= secondWidth && secondWidth <= room &&
            buttons.first().maxIntrinsicWidth(Constraints.Infinity) <= room - secondWidth
        val firstWidth = if (paired) room - secondWidth else width
        val first = buttons.firstOrNull()?.measure(Constraints.fixedWidth(firstWidth))
        val second = alternative?.measure(Constraints.fixedWidth(if (paired) secondWidth else width))
        val line = if (paired && divider != null) children.last().measure(Constraints.fixedWidth(spacing)) else null
        val height = when {
            first == null -> 0
            second == null -> first.height
            paired -> maxOf(first.height, second.height)
            else -> first.height + spacing + second.height
        }.coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(width, height) {
            if (paired) {
                val start = if (primaryAtStart) firstWidth else secondWidth
                first?.placeRelative(if (primaryAtStart) 0 else start + spacing, (height - first.height) / 2)
                second?.placeRelative(if (primaryAtStart) start + spacing else 0, (height - second.height) / 2)
                line?.placeRelative(start, (height - line.height) / 2)
            } else {
                first?.placeRelative(0, 0)
                second?.placeRelative(0, (first?.height ?: 0) + spacing)
            }
        }
    }
}
