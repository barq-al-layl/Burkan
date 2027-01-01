package io.github.barqallayl.burkan.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.LocalAppStyle
import io.github.barqallayl.burkan.designsystem.burkanStatusColors
import io.github.barqallayl.burkan.designsystem.raisedQuietText

/**
 * What a badge or a pill says about the thing it marks. Each has a fill and a text colour of its own, and whatever
 * carries one also carries an icon or a word: never colour alone. [Accent] marks what belongs to the app or is
 * picked out, and says nothing of a state; the states have colours of their own (`burkanStatusColors`).
 */
enum class Tone { Neutral, Accent, Good, HeldUp, Bad }

@Immutable
data class ToneColors(val container: Color, val content: Color)

val Tone.colors: ToneColors
    @Composable
    @ReadOnlyComposable
    get() = when (this) {
        Tone.Neutral -> ToneColors(
            MaterialTheme.colorScheme.surfaceContainerHighest,
            raisedQuietText,
        )

        Tone.Accent -> ToneColors(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
        )

        Tone.Good -> burkanStatusColors.let { ToneColors(it.goodContainer, it.onGoodContainer) }
        Tone.HeldUp -> burkanStatusColors.let { ToneColors(it.heldUpContainer, it.onHeldUpContainer) }
        Tone.Bad -> ToneColors(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
        )
    }

/**
 * An icon in a tinted badge: the leading mark of a row, or, larger, of a card. It is round, as Material's containers
 * for a list's icons are. Material's expressive [shape]s are kept for the few marks that lead a screen, a setup page's
 * own mark, where they stand out because the rest are round; seen on every row they would stop meaning anything. In
 * One UI every badge is round. Choose the shape by what the badge stands for, never by its state: the [tone] says the
 * state, and the shape stays the same when the state changes.
 */
@Composable
fun BurkanIconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tone: Tone = Tone.Neutral,
    size: Dp = 40.dp,
    contentDescription: String? = null,
    shape: RoundedPolygon = MaterialShapes.Circle,
) {
    val colors = tone.colors
    val fill = if (LocalAppStyle.current == AppStyle.OneUi) CircleShape else shape.toShape()
    Box(
        modifier = modifier
            .size(size)
            .background(colors.container, fill),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(size * ICON_SHARE),
            tint = colors.content,
        )
    }
}

/**
 * An outcome: a run's result, a step done. Its glyph sits in a circle of the state's container; a page that leads with
 * one, setup's step done, passes Material's burst, its shape for something reached. The glyph differs with the state
 * too: never colour alone.
 */
@Composable
fun BurkanStatusMark(
    icon: ImageVector,
    tone: Tone,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    contentDescription: String? = null,
    shape: RoundedPolygon = MaterialShapes.Circle,
) {
    BurkanIconBadge(icon, modifier, tone, size, contentDescription, shape = shape)
}

/** A short label. Set [wrap] when losing the end would hide part of a result. */
@Composable
fun BurkanPill(
    text: String,
    modifier: Modifier = Modifier,
    tone: Tone = Tone.Neutral,
    icon: ImageVector? = null,
    wrap: Boolean = false,
) {
    val colors = tone.colors
    Row(
        modifier = modifier
            .background(colors.container, if (wrap) RoundedCornerShape(12.dp) else CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = colors.content,
            )
        }
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = colors.content,
            maxLines = if (wrap) Int.MAX_VALUE else 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** The icon fills a little over half of its badge. */
private const val ICON_SHARE = 0.55f
