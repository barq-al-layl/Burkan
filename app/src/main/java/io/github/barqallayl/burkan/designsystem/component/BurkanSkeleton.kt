package io.github.barqallayl.burkan.designsystem.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/*
 * Skeletons: the shape of a list that is being read, where it will be, so that when it arrives it takes the place
 * already made for it and nothing on the screen moves. They are built from the list's own parts: the same row, with
 * soft blocks where its icon, its lines and its control will be, each line exactly one line of its text style tall.
 */

/** The breath the blocks under it take. Null holds them still. */
private val LocalSkeletonPulse = compositionLocalOf<State<Float>?> { null }

/**
 * A screen's one breath for its skeletons, from half their colour to all of it and back, for as long as [loading]:
 * the screen passes it to each of its skeleton parts, so they pulse together. Null once [loading] is over, and still
 * at full strength with Android's animations removed and in previews.
 */
@Composable
fun rememberSkeletonPulse(loading: Boolean): State<Float>? =
    when {
        !loading -> null
        animationsRemoved() -> remember { mutableFloatStateOf(1f) }
        else -> rememberInfiniteTransition(label = "skeleton").animateFloat(
            initialValue = PULSE_LOW,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(PULSE_MILLIS, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "skeleton strength",
        )
    }

/** [content], its skeleton blocks breathing with [pulse]. */
@Composable
internal fun WithSkeletonPulse(pulse: State<Float>?, content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalSkeletonPulse provides pulse, content = content)

/**
 * A block in [shape] where a part of what is loading will be: an icon, a control. Its size is on [modifier]. It is
 * a tint of the content colour, so it shows on any surface, and reads the pulse only while drawing. It says nothing
 * to a screen reader: say that the list is loading once, on the first row.
 */
@Composable
fun SkeletonBlock(shape: Shape, modifier: Modifier = Modifier) {
    val color = LocalContentColor.current.copy(alpha = SKELETON_ALPHA)
    val pulse = LocalSkeletonPulse.current
    Box(
        modifier
            .clearAndSetSemantics { }
            .drawWithCache {
                val outline = shape.createOutline(size, layoutDirection, this)
                onDrawBehind { drawOutline(outline, color.copy(alpha = color.alpha * (pulse?.value ?: 1f))) }
            },
    )
}

/**
 * A line where one line of [style] text will be: as tall as that line is in the app's font at the phone's text
 * size, with a round block about the letters' height in it, from where the text would start. Its width, a share of
 * the row for text whose length varies, is on [modifier].
 */
@Composable
fun SkeletonLine(style: TextStyle, modifier: Modifier = Modifier) {
    val height = style.lineHeightMeasured()
    Box(modifier.height(height), contentAlignment = Alignment.CenterStart) {
        SkeletonBlock(CircleShape, Modifier.fillMaxWidth().height(height * LINE_FILL))
    }
}

/**
 * A row of a group, as [BurkanSegmentItem] draws one, while what it will show is read: [leading] where its icon
 * will be, a line of headline over [lines] − 1 lines of supporting text at the given shares of its width, and
 * [trailing] where its control will be. It is the row itself, its container, padding and shape, so a list of these
 * is the height of the list it stands for. Its blocks breathe with the screen's [pulse].
 */
@Composable
fun BurkanSkeletonItem(
    index: Int,
    count: Int,
    pulse: State<Float>?,
    modifier: Modifier = Modifier,
    widths: List<Float> = listOf(0.5f, 0.75f),
    headlineStyle: TextStyle = MaterialTheme.typography.titleMedium,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val containerColor = segmentContainerColor
    val contentColor = contentColorFor(containerColor)
    WithSkeletonPulse(pulse) {
        SkeletonRow(index, count, modifier, widths, headlineStyle, leading, trailing, containerColor, contentColor)
    }
}

@Composable
private fun SkeletonRow(
    index: Int,
    count: Int,
    modifier: Modifier,
    widths: List<Float>,
    headlineStyle: TextStyle,
    leading: (@Composable () -> Unit)?,
    trailing: (@Composable () -> Unit)?,
    containerColor: Color,
    contentColor: Color,
) {
    SegmentedListItem(
        shapes = segmentItemShapes(index, count),
        modifier = modifier.fillMaxWidth().segmentDivider(index),
        colors = ListItemDefaults.segmentedColors(
            containerColor = containerColor,
            contentColor = contentColor,
            leadingContentColor = contentColor,
            trailingContentColor = contentColor,
            supportingContentColor = contentColor,
        ),
        leadingContent = leading,
        trailingContent = trailing,
        supportingContent = if (widths.size > 1) {
            {
                Column(verticalArrangement = Arrangement.Top) {
                    widths.drop(1).forEach { share ->
                        SkeletonLine(MaterialTheme.typography.bodyMedium, Modifier.fillMaxWidth(share))
                    }
                }
            }
        } else {
            null
        },
        content = { SkeletonLine(headlineStyle, Modifier.fillMaxWidth(widths.first())) },
    )
}

/** Where an app's 40 dp icon will be, in its round mask. */
@Composable
fun SkeletonAppIcon() = SkeletonBlock(CircleShape, Modifier.size(40.dp))

/** Where a row's checkbox will be: its 18 dp box, at its own 3 dp padding. */
@Composable
fun SkeletonCheckbox() = Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
    SkeletonBlock(RoundedCornerShape(2.dp), Modifier.size(18.dp))
}

/**
 * Whether a wait that is [waiting] has lasted [after] without a break, so that an indicator may show it. A read
 * that is over in a frame or two then shows no indicator, rather than one that flashes, which reads as a glitch. It
 * is false again as soon as the wait ends, and the next wait counts from the start. A preview, and a screenshot
 * test, answers at once, as its clock never runs.
 *
 * Only whether an indicator is drawn waits on this, never the state the screen keeps.
 */
@Composable
fun waitedLongEnough(waiting: Boolean, after: Duration = INDICATOR_DELAY): Boolean {
    if (LocalInspectionMode.current || LocalStillDrawings.current) return waiting
    val shown = remember(waiting) { mutableStateOf(false) }
    if (waiting) {
        LaunchedEffect(shown) {
            delay(after)
            shown.value = true
        }
    }
    return waiting && shown.value
}

/** One line of this style's height, in the app's font at the current text size: a style's line height may be unset. */
@Composable
internal fun TextStyle.lineHeightMeasured(): Dp {
    val measurer = rememberTextMeasurer(cacheSize = 8)
    val density = LocalDensity.current
    val pixels = remember(this, measurer, density) {
        measurer.measure("Ag", this, maxLines = 1, density = density).size.height
    }
    return with(density) { pixels.toDp() }
}

/** Material's wait before an indicator shows. */
private val INDICATOR_DELAY = 200.milliseconds

/** A block at its strongest, as a share of the content colour. */
private const val SKELETON_ALPHA = 0.12f

/** A line's block, as a share of the line: about the height of its letters. */
private const val LINE_FILL = 0.6f

private const val PULSE_LOW = 0.5f
private const val PULSE_MILLIS = 900
