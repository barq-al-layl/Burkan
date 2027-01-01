package io.github.barqallayl.burkan.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.materialkolor.hct.Hct
import com.materialkolor.palettes.TonalPalette

/**
 * The colours of the states the scheme has no role for: what is as it should be, and what is held up or wants care.
 * What has failed takes the scheme's own error role.
 *
 * A state is never the accent: it does not change with the user's colour or palette style, so each is generated
 * from a seed of its own and used as Material uses a role. [good] and [heldUp] are for text and icons on a surface;
 * a `…Container` is a fill, and what sits on it is its `on…Container`. Every use pairs them with an icon or a word,
 * so colour is never the only cue. The seeds are One UI's own green and orange, so a state is the same hue in
 * either style.
 */
@Immutable
class StatusColors(
    val good: Color,
    val goodContainer: Color,
    val onGoodContainer: Color,
    val heldUp: Color,
    val heldUpContainer: Color,
    val onHeldUpContainer: Color,
)

/**
 * The state colours for a theme, built as Material builds its error role: from a tonal palette of the state's seed,
 * which keeps the seed's hue and strength whatever palette style the scheme is in, taken at the error role's tones.
 * So the colour is strong enough to read on a surface, and its container is a soft tint with text dark (or, in the
 * dark theme, light) enough to read on it.
 */
fun statusColors(isDark: Boolean): StatusColors {
    val good = StateRoles(GoodSeed, isDark)
    val heldUp = StateRoles(HeldUpSeed, isDark)
    return StatusColors(
        good = good.color,
        goodContainer = good.container,
        onGoodContainer = good.onContainer,
        heldUp = heldUp.color,
        heldUpContainer = heldUp.container,
        onHeldUpContainer = heldUp.onContainer,
    )
}

/**
 * One state's colour, container and the colour on its container, at the tones of Material's error role. The colour
 * keeps the seed's full strength; the container's is held down, since a green at full strength near white glows
 * where an orange there is only a tint.
 */
private class StateRoles(seed: Color, isDark: Boolean) {
    private val hct = Hct.fromInt(seed.toArgb())
    private val strong = TonalPalette.fromHueAndChroma(hct.hue, hct.chroma)
    private val soft = TonalPalette.fromHueAndChroma(hct.hue, minOf(hct.chroma, CONTAINER_CHROMA))
    val color = Color(strong.tone(if (isDark) 80 else 40))
    val container = Color(soft.tone(if (isDark) 30 else 90))
    val onContainer = Color(soft.tone(if (isDark) 90 else 10))
}

/** How strong a state's container may be: about as strong as Material's own containers are. */
private const val CONTAINER_CHROMA = 36.0

private val GoodSeed = Color(0xFF2DB84D)
private val HeldUpSeed = Color(0xFFFF9A0A)

internal val LocalStatusColors = staticCompositionLocalOf { statusColors(isDark = false) }

/** The theme's state colours. */
val burkanStatusColors: StatusColors
    @Composable
    @ReadOnlyComposable
    get() = LocalStatusColors.current
