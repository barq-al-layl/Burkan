package io.github.barqallayl.burkan.designsystem.component

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * A button that is only an icon. [label] names it twice over: to a screen reader, and to anyone who touches and
 * holds it, in a small bubble under the button. An icon alone is a guess until it has been tried.
 */
@Composable
fun BurkanIconButton(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    BurkanTooltip(label) {
        IconButton(onClick = onClick, shapes = burkanIconButtonShapes(), modifier = modifier) {
            Icon(icon, contentDescription = label)
        }
    }
}

/**
 * Shows [label] in a bubble by [content] while it is touched and held: under it by default, as for a bar's buttons
 * at the top of the screen, or [above] it, for something further down that a finger on it would hide the bubble
 * under. TalkBack offers it as the touch-and-hold action, and reads the bubble when it shows. [modifier] is the
 * anchor's. A share of a row is held by a box of its own around this: given to the tooltip, it did not reach the
 * row.
 */
@Composable
fun BurkanTooltip(
    label: String,
    modifier: Modifier = Modifier,
    above: Boolean = false,
    content: @Composable () -> Unit,
) {
    TooltipBox(
        modifier = modifier,
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
            if (above) TooltipAnchorPosition.Above else TooltipAnchorPosition.Below,
        ),
        tooltip = { PlainTooltip { Text(label) } },
        state = rememberTooltipState(),
        content = content,
    )
}
