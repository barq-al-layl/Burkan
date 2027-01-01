package io.github.barqallayl.burkan.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.outlined.Close
import com.composables.icons.materialsymbols.outlined.Search
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.LocalAppStyle
import io.github.barqallayl.burkan.designsystem.emphasis

/** A sheet's title, with an optional badge ahead of it and something [trailing] at the end: a value, a count. */
@Composable
fun BurkanSheetHeader(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) BurkanIconBadge(icon, tone = Tone.Accent)
        Text(
            title,
            style = emphasis(MaterialTheme.typography.titleLarge, MaterialTheme.typography.titleLargeEmphasized),
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        trailing?.invoke()
    }
}

/**
 * The two buttons that end a sheet, side by side and equally wide: the way out, quiet, then the action, filled.
 * Either is left out when its label is null. Their icons go when a label has no room beside one, from both, and a
 * pair that still needs more room stacks with the action first.
 */
@Composable
fun BurkanSheetActions(
    modifier: Modifier = Modifier,
    dismiss: String? = null,
    onDismiss: () -> Unit = {},
    dismissIcon: ImageVector? = MaterialSymbols.Outlined.Close,
    confirm: String? = null,
    onConfirm: () -> Unit = {},
    confirmIcon: ImageVector? = null,
    confirmEnabled: Boolean = true,
) {
    // One UI's dialogs end in flat text buttons, parted by a short line: no filled shapes on the card.
    if (LocalAppStyle.current == AppStyle.OneUi) {
        ActionPair(
            modifier = modifier,
            gap = 1.dp,
            divider = { Box(Modifier.height(16.dp).background(MaterialTheme.colorScheme.outlineVariant)) },
        ) {
            val size = Modifier.heightIn(min = SheetActionHeight)
            val colors = ButtonDefaults.textButtonColors(contentColor = accentTextColor)
            if (confirm != null) {
                TextButton(onClick = onConfirm, enabled = confirmEnabled, modifier = size, colors = colors) {
                    FlatLabel(confirm)
                }
            }
            if (dismiss != null) {
                TextButton(onClick = onDismiss, modifier = size, colors = colors) { FlatLabel(dismiss) }
            }
        }
        return
    }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val iconsFit = actionIconsFit(listOfNotNull(dismiss, confirm), maxWidth)
        ActionPair(gap = ActionGap) {
            if (confirm != null) {
                Button(
                    onClick = onConfirm,
                    shapes = burkanButtonShapes(ActionHeight),
                    enabled = confirmEnabled,
                    modifier = Modifier.heightIn(min = ActionHeight),
                ) {
                    ActionLabel(confirm, confirmIcon.takeIf { iconsFit })
                }
            }
            if (dismiss != null) {
                FilledTonalButton(
                    onClick = onDismiss,
                    shapes = burkanButtonShapes(ActionHeight),
                    modifier = Modifier.heightIn(min = ActionHeight),
                    colors = burkanTonalButtonColors(),
                ) {
                    ActionLabel(dismiss, dismissIcon.takeIf { iconsFit })
                }
            }
        }
    }
}

@Composable
private fun ActionLabel(text: String, icon: ImageVector?) {
    if (icon != null) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.iconSizeFor(ActionHeight)))
        Spacer(Modifier.width(ButtonDefaults.iconSpacingFor(ActionHeight)))
    }
    Text(text, style = ButtonDefaults.textStyleFor(ActionHeight), textAlign = TextAlign.Center)
}

/** Whether every one of [labels] fits on one line beside an icon, in equally wide buttons that share [width]. */
@Composable
private fun actionIconsFit(labels: List<String>, width: Dp): Boolean {
    val measurer = rememberTextMeasurer()
    val style = ButtonDefaults.textStyleFor(ActionHeight)
    val direction = LocalLayoutDirection.current
    val content = ButtonDefaults.contentPaddingFor(ButtonDefaults.MinHeight)
    val padding = content.calculateStartPadding(direction) + content.calculateEndPadding(direction)
    val icon = ButtonDefaults.iconSizeFor(ActionHeight) + ButtonDefaults.iconSpacingFor(ActionHeight)
    val room = (width - ActionGap * (labels.size - 1)) / labels.size.coerceAtLeast(1) - padding - icon
    val roomPx = with(LocalDensity.current) { room.roundToPx() }
    return remember(labels, roomPx, style, measurer) {
        labels.all { measurer.measure(it, style, maxLines = 1, softWrap = false).size.width <= roomPx }
    }
}

/** Between a sheet's two buttons. */
private val ActionGap = 12.dp

@Composable
private fun FlatLabel(text: String) {
    Text(text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
}

/** One UI's flat buttons, which have no container to be a size. */
private val SheetActionHeight = 52.dp

/**
 * A question that needs an answer before the app goes on: an [icon], a title, a sentence, and two ways out. Material
 * asks it in its dialog in the middle of the screen, the icon at its head and the title centred under it; its text
 * scrolls between them and the buttons, which stay put at any text size. A [destructive] confirm, one that removes
 * something, is in the error colour. One UI asks at the bottom, within reach, on the app's floating sheet.
 */
@Composable
fun BurkanConfirm(
    icon: ImageVector,
    title: String,
    text: String,
    confirm: String,
    dismiss: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = false,
) {
    if (LocalAppStyle.current == AppStyle.OneUi) {
        BurkanBottomSheet(onDismiss = onDismiss) { hide ->
            Column(
                modifier = Modifier.padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BurkanSheetHeader(title)
                Text(text, style = MaterialTheme.typography.bodyMedium)
                BurkanSheetActions(
                    dismiss = dismiss,
                    onDismiss = { hide(onDismiss) },
                    confirm = confirm,
                    onConfirm = { hide(onConfirm) },
                )
            }
        }
    } else {
        val error = MaterialTheme.colorScheme.error
        val answer = remember { OneAnswer() }
        AlertDialog(
            onDismissRequest = { answer.give(onDismiss) },
            icon = {
                GlassBehindWindow()
                Icon(icon, contentDescription = null, tint = if (destructive) error else LocalContentColor.current)
            },
            title = { Text(title) },
            text = { Text(text, modifier = Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = {
                BurkanTextButton(onClick = { answer.give(onConfirm) }) {
                    Text(confirm, color = if (destructive) error else Color.Unspecified)
                }
            },
            dismissButton = {
                BurkanTextButton(onClick = { answer.give(onDismiss) }) { Text(dismiss) }
            },
        )
    }
}

/**
 * The first answer to a question is the one that counts, as in a sheet ([SheetExit]): a second tap can land before the
 * screen has taken the dialog away.
 */
private class OneAnswer {
    private var given = false

    fun give(answer: () -> Unit) {
        if (given) return
        given = true
        answer()
    }
}

/** A pill-shaped search field in the segments' colour, with a button to empty it. */
@Composable
fun BurkanSearchField(
    query: String,
    onSearch: (String) -> Unit,
    placeholder: String,
    clearLabel: String,
    modifier: Modifier = Modifier,
) {
    TextField(
        value = query,
        onValueChange = onSearch,
        modifier = modifier.fillMaxWidth(),
        placeholder = { Text(placeholder) },
        leadingIcon = { Icon(MaterialSymbols.Outlined.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onSearch("") }, shapes = burkanIconButtonShapes()) {
                    Icon(
                        MaterialSymbols.Outlined.Close,
                        contentDescription = clearLabel,
                    )
                }
            }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        shape = CircleShape,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = segmentContainerColor,
            unfocusedContainerColor = segmentContainerColor,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
    )
}
