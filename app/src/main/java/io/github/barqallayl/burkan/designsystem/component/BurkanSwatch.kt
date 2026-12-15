package io.github.barqallayl.burkan.designsystem.component


import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.graphics.shapes.Morph
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.outlined.Check
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.ktx.rememberDynamicScheme
import io.github.barqallayl.burkan.designsystem.burkanMotion
import io.github.barqallayl.burkan.designsystem.heldUntilRevealed

/** The three parts of a swatch: a scheme's primary, secondary and tertiary, at the tones a swatch shows them in. */
@Immutable
data class SwatchColors(val primary: Color, val secondary: Color, val tertiary: Color)

/**
 * What a colour makes in a palette style, as a swatch shows it: generated the way the theme generates its scheme, so
 * the hues are the ones choosing it would give.
 *
 * The three are taken at tones of their own, the same in a light theme and a dark one: the primary light, the
 * secondary lighter still, the tertiary deeper. As the scheme's roles they are near black in a light theme and pastel
 * in a dark one, and at one tone two close hues run together; stepped in lightness, the three stay apart whatever
 * their hues, which is how Android's own colour pickers draw them.
 */
@Composable
fun rememberSwatchColors(seed: Color, style: PaletteStyle, isDark: Boolean): SwatchColors {
    val scheme = rememberDynamicScheme(
        seedColor = seed,
        isDark = isDark,
        style = style,
        specVersion = ColorSpec.SpecVersion.SPEC_2026,
    )
    return remember(scheme) {
        SwatchColors(
            primary = Color(scheme.primaryPalette.tone(PRIMARY_TONE)),
            secondary = Color(scheme.secondaryPalette.tone(SECONDARY_TONE)),
            tertiary = Color(scheme.tertiaryPalette.tone(TERTIARY_TONE)),
        )
    }
}

/**
 * The phone's own colours, from the palettes Android makes of the wallpaper, at the tones [rememberSwatchColors] uses:
 * a palette's steps are tones, 200 being tone 80, 100 tone 90 and 400 tone 60.
 */
@Composable
fun wallpaperSwatchColors(): SwatchColors = SwatchColors(
    primary = colorResource(android.R.color.system_accent1_200),
    secondary = colorResource(android.R.color.system_accent2_100),
    tertiary = colorResource(android.R.color.system_accent3_400),
)

/** A disc of three colours: the primary across its top, then the secondary and the tertiary in the direction of reading. */
@Composable
fun SwatchDisc(colors: SwatchColors, modifier: Modifier = Modifier, size: Dp = 32.dp, shape: Shape = CircleShape) {
    Canvas(
        modifier
            .size(size)
            .clip(shape),
    ) {
        val half = Size(this.size.width / 2, this.size.height / 2)
        drawRect(colors.primary, size = Size(this.size.width, half.height))
        val secondaryFirst = layoutDirection == LayoutDirection.Ltr
        drawRect(if (secondaryFirst) colors.secondary else colors.tertiary, Offset(0f, half.height), half)
        drawRect(if (secondaryFirst) colors.tertiary else colors.secondary, Offset(half.width, half.height), half)
    }
}

/**
 * One choice out of [options] made by sight, as a grid of swatches with their names under them, for a sheet. [swatch]
 * gives an option's colours. The chosen one turns from a circle into a cookie on the motion's spatial spring, carries a
 * tick and has its name set heavier, so the choice is not told by colour alone. As many columns as fit, at the least
 * width a name needs at the user's text size.
 *
 * Every option changes how the whole app looks: the new look spreads in a circle from the tap, which is the tap's
 * answer, so a swatch draws no ripple and the mark moves only once that has begun ([heldUntilRevealed]); a screen
 * reader hears the choice at once. The grid stays open, to try another.
 */
@Composable
fun <T> BurkanSwatchGrid(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    swatch: @Composable (T) -> SwatchColors,
    modifier: Modifier = Modifier,
) {
    val shown = heldUntilRevealed(selected)
    val cellWidth = SwatchCellWidth * LocalDensity.current.fontScale.coerceAtLeast(1f)
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val columns = (maxWidth / cellWidth).toInt().coerceIn(1, MAX_COLUMNS)
        Column(
            modifier = Modifier.selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            options.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { option ->
                        SwatchCell(
                            colors = swatch(option),
                            label = label(option),
                            chosen = option == shown,
                            current = option == selected,
                            onClick = { if (option != selected) onSelect(option) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    // The last row's swatches keep the columns of those above them.
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun SwatchCell(
    colors: SwatchColors,
    label: String,
    chosen: Boolean,
    current: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val motion = burkanMotion
    val progress by animateFloatAsState(if (chosen) 1f else 0f, motion.move(), label = "swatch shape")
    val morph = remember { Morph(MaterialShapes.Circle, MaterialShapes.Cookie9Sided) }
    CompositionLocalProvider(LocalRippleConfiguration provides null) {
        Column(
            modifier = modifier
                .clip(MaterialTheme.shapes.large)
                .selectable(selected = current, role = Role.RadioButton, onClick = onClick)
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                SwatchDisc(colors, size = SwatchSize, shape = MorphShape(morph, progress))
                androidx.compose.animation.AnimatedVisibility(
                    visible = chosen,
                    enter = scaleIn(motion.move()) + fadeIn(motion.tint()),
                    exit = scaleOut(motion.move()) + fadeOut(motion.tint()),
                ) {
                    Box(
                        modifier = Modifier
                            .size(TickSize)
                            .background(MaterialTheme.colorScheme.primary, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            MaterialSymbols.Outlined.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
            }
            // A name is kept whole. It is measured in its heavier weight too, so choosing it does not move the row.
            Box(Modifier.padding(horizontal = 4.dp), contentAlignment = Alignment.Center) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    softWrap = false,
                    modifier = Modifier
                        .alpha(0f)
                        .clearAndSetSemantics { },
                )
                Text(
                    label,
                    style = if (chosen) {
                        MaterialTheme.typography.labelLargeEmphasized
                    } else {
                        MaterialTheme.typography.labelLarge
                    },
                    softWrap = false,
                )
            }
        }
    }
}

/** The least width of a swatch's column at the default text size: room for the swatch and its longest name. */
private val SwatchCellWidth = 88.dp
private const val MAX_COLUMNS = 4

private val SwatchSize = 56.dp
private val TickSize = 28.dp

/** Material's tones run from 0, black, to 100, white. */
private const val PRIMARY_TONE = 80
private const val SECONDARY_TONE = 90
private const val TERTIARY_TONE = 60
