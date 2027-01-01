package io.github.barqallayl.burkan.designsystem.component

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.LocalAppStyle
import io.github.barqallayl.burkan.designsystem.burkanMotion

/**
 * Frosted glass, for the Material style's bars: what scrolls under a bar shows through it, blurred and washed with
 * the screen's own colour. With nothing under it a bar is simply the colour of the screen, so it needs no line and
 * no fill of its own to appear when the content moves. The frost itself comes in with the content: a blur reaches past
 * the bar's edge, and at rest it would draw what is just below the bar as a pale band that ends at a line.
 *
 * A screen marks its scrolling content with [glassSource] and each bar over it with [glass], both with the screen's
 * [BurkanAppBar]. One UI's bars are not glass: there the content fades out under them and [glass] does nothing. What
 * is glass in One UI is what floats over the content, a [glassPane].
 */
fun Modifier.glassSource(bar: BurkanAppBar): Modifier = hazeSource(bar.haze)

/** Frosts a top bar from the content marked with [glassSource]. */
@Composable
fun Modifier.glass(bar: BurkanAppBar): Modifier {
    if (LocalAppStyle.current == AppStyle.OneUi) return this
    val surface = MaterialTheme.colorScheme.surface
    val blurs = LocalGlassBlurs.current
    return hazeBlur(
        input = HazeInput.Sources(bar.haze),
        style = HazeBlurStyle {
            blurEnabled(blurs)
            blurRadius(GlassBlur)
            backgroundColor(surface)
            colorEffects(listOf(HazeColorEffect.tint(surface.copy(alpha = GLASS_TINT))))
            // Where the phone cannot blur, the bar is all but solid, so what is under it does not show through sharp.
            fallbackColorEffect(HazeColorEffect.tint(surface.copy(alpha = GLASS_FALLBACK_TINT)))
        },
    )
}

/**
 * The foot of a screen whose actions are docked at the bottom, [below] above the system's navigation bar, in the
 * Material style: a fade of the screen's own colour, clear at the middle of the lowest button and solid where it ends.
 * What scrolls under the button is gone by then. It would otherwise come out below it, and a row at rest there would
 * show the lower half of its text and nothing of its name. Above that nothing is laid behind the buttons: they float
 * over the content on their own fill, as Material's floating actions do.
 *
 * It ends above Android's three navigation buttons, which have [NavigationButtonsGlass] behind them.
 *
 * Not glass: a blur reads across a whole bar, but in the sliver around a button it only smears the text passing
 * under it. Material blurs nothing behind its own floating and docked actions; a scrim, as this is, is its way of
 * keeping content from fighting what is drawn over it. In One UI, which docks nothing, it does nothing.
 */
@Composable
fun Modifier.footFade(below: Dp): Modifier {
    if (LocalAppStyle.current == AppStyle.OneUi) return this
    val surface = MaterialTheme.colorScheme.surface
    val navigationBar = WindowInsets.navigationBars
    val buttons = WindowInsets.navigationButtons
    return drawBehind {
        val solidFrom = size.height - navigationBar.getBottom(this) - below.toPx()
        val top = (solidFrom - FootFadeHeight.toPx()).coerceAtLeast(0f)
        // Past the end of the gradient its last colour goes on.
        drawRect(
            Brush.verticalGradient(listOf(surface.copy(alpha = 0f), surface), startY = top, endY = solidFrom),
            topLeft = Offset(0f, top),
            size = Size(size.width, size.height - buttons.getBottom(this) - top),
        )
    }
}

/**
 * Android's three navigation buttons. Nothing with gesture navigation, and nothing while the keyboard is up, which
 * draws behind the buttons itself.
 */
internal val WindowInsets.Companion.navigationButtons: WindowInsets
    @Composable get() = tappableElement.only(WindowInsetsSides.Bottom).exclude(ime)

/**
 * The strip behind Android's three navigation buttons in the Material style. It goes in the scaffold's bottom bar slot
 * of every screen whose content scrolls to the foot, under whatever else is docked there.
 */
@Composable
fun NavigationButtonsGlass(bar: BurkanAppBar, modifier: Modifier = Modifier) {
    if (LocalAppStyle.current == AppStyle.OneUi) return
    val buttons = WindowInsets.navigationButtons
    // Left out rather than laid out with no height, which the scaffold would take for a bar and keep no room under.
    if (buttons.getBottom(LocalDensity.current) == 0) return
    Spacer(
        modifier
            .fillMaxWidth()
            .glass(bar)
            .windowInsetsBottomHeight(buttons),
    )
}

/**
 * Stops Android laying its own strip behind the three navigation buttons. `MainActivity` does so for the app's window,
 * but a sheet is a window of its own, and the strip would show in it as a white band.
 */
@Composable
fun NoNavigationButtonsStrip() {
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window
    SideEffect { window?.isNavigationBarContrastEnforced = false }
}

/** The height the foot's fade takes to become solid: half a docked button's. */
private val FootFadeHeight = 28.dp

/** The room kept above a docked action, between it and the content that ends above it. */
val FadeRise: Dp = 24.dp

private val GlassBlur = 24.dp
private val PaneBlur = 12.dp

/**
 * A floating piece of glass, in either style: a round button of One UI's bar, its floating search. What passes
 * under it shows through blurred and washed with [tint], the colour the piece would otherwise be filled with.
 */
@Composable
fun Modifier.glassPane(bar: BurkanAppBar, tint: Color, shape: Shape): Modifier {
    val blurs = LocalGlassBlurs.current
    // What is behind the content, where the content itself is clear: the screen.
    val screen = MaterialTheme.colorScheme.surface
    return clip(shape).hazeBlur(
        input = HazeInput.Sources(bar.haze),
        style = HazeBlurStyle {
            blurEnabled(blurs)
            blurRadius(PaneBlur)
            backgroundColor(screen)
            colorEffects(listOf(HazeColorEffect.tint(tint.copy(alpha = PANE_TINT))))
            fallbackColorEffect(HazeColorEffect.tint(tint.copy(alpha = GLASS_FALLBACK_TINT)))
        },
    )
}

/**
 * What the app's screens are frosted by while a sheet or a dialog is open over them. `App` provides one and blurs the
 * screens with [glassBackdrop]; a sheet joins in with [frostsBehind], and a dialog with [GlassBehindWindow].
 *
 * The blur is the app's own, of its own screens. Android can blur whatever is behind a window by itself, but only
 * on phones built to: the Galaxy S23 is not one of them, and asking for it there does nothing.
 */
@Stable
class GlassBackdrop {
    /** The dialogs open. A dialog comes and goes in its place, so its blur has a motion of its own. */
    internal var dialogs by mutableIntStateOf(0)

    /** For each sheet open, how much of it is up. */
    internal val sheets = mutableStateListOf<FloatState>()

    /** How far the sheet that is furthest up has risen, from 0 to 1. */
    internal val risen: Float get() = sheets.maxOfOrNull { it.floatValue } ?: 0f
}

val LocalGlassBackdrop = staticCompositionLocalOf<GlassBackdrop?> { null }

/** Called from inside a dialog: the screens behind it are frosted for as long as it is shown. */
@Composable
fun GlassBehindWindow() {
    val backdrop = LocalGlassBackdrop.current ?: return
    DisposableEffect(backdrop) {
        backdrop.dialogs++
        onDispose { backdrop.dialogs-- }
    }
}

/**
 * On all of a sheet, its margins too: the screens behind are frosted as far as it is up. The blur comes with the sheet
 * as it rises, clears under the finger that pulls it down, and is gone when the sheet is.
 */
@Composable
fun Modifier.frostsBehind(): Modifier {
    val backdrop = LocalGlassBackdrop.current ?: return this
    val risen = remember { mutableFloatStateOf(0f) }
    DisposableEffect(backdrop) {
        backdrop.sheets += risen
        onDispose { backdrop.sheets -= risen }
    }
    return onGloballyPositioned { sheet ->
        val height = sheet.size.height
        val showing = sheet.findRootCoordinates().size.height - sheet.positionInRoot().y
        risen.floatValue = if (height > 0) (showing / height).coerceIn(0f, 1f) else 0f
    }
}

/** Blurs the screens while [backdrop] says something is open over them. The dimming is the sheet's own. */
@Composable
fun Modifier.glassBackdrop(backdrop: GlassBackdrop): Modifier {
    if (!LocalGlassBlurs.current) return this
    val behindDialog by animateDpAsState(
        if (backdrop.dialogs > 0) BackdropBlur else 0.dp,
        burkanMotion.tint(),
        label = "backdrop blur",
    )
    if (backdrop.sheets.isEmpty() && behindDialog == 0.dp) return this
    // The sheet's place is read here, while drawing, so that the screens are not composed again on every frame of it.
    return graphicsLayer {
        val radius = maxOf(behindDialog, BackdropBlur * backdrop.risen).toPx()
        renderEffect = if (radius > 0f) BlurEffect(radius, radius, TileMode.Clamp) else null
        clip = true
    }
}

private val BackdropBlur = 16.dp

/**
 * Whether glass really blurs. A preview says no: the screenshot tests draw with a renderer that cannot compile the
 * blur's shader, so there a bar is the all but solid wash it also is on a phone that cannot blur. `App` says what the
 * phone would have, with `rememberGlassBlurs`: no blur in battery saver, nor with transparency reduced.
 */
val LocalGlassBlurs = staticCompositionLocalOf { true }

/** How much of the screen's colour is laid over the blur: enough for a title to be read over anything. */
private const val GLASS_TINT = 0.55f
private const val GLASS_FALLBACK_TINT = 0.97f

/**
 * A floating piece is small, and what passes under it is mostly a line of text or an icon: blurred as far as a bar
 * blurs, nothing of it would be left to see. So it blurs less, and keeps half of its own colour.
 */
private const val PANE_TINT = 0.5f
