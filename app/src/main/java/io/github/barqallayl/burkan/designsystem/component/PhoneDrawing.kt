package io.github.barqallayl.burkan.designsystem.component

import android.content.ContentResolver
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.LocalAppStyle
import io.github.barqallayl.burkan.designsystem.burkanStatusColors
import io.github.barqallayl.burkan.designsystem.illustration.Paper
import io.github.barqallayl.burkan.designsystem.illustration.PaperColors

/**
 * How one part of the drawn phone looks: drawn with Vulkan, in the accent; drawn with OpenGL, in the scheme's neutral
 * tone; or not known, or not drawn yet, as an outline with nothing in it.
 */
enum class PartLook { Vulkan, OpenGL, Outline }

/**
 * The phone's three parts as they look, from the top: the status bar, which is System UI, the home screen's icons,
 * which are the launcher, and the keyboard. [statusBarLocked] draws a padlock in the status bar, for System UI that
 * switches at the next lock.
 */
@Immutable
data class PhoneLooks(
    val statusBar: PartLook,
    val homeScreen: PartLook,
    val keyboard: PartLook,
    val statusBarLocked: Boolean = false,
) {
    companion object {
        fun all(look: PartLook) = PhoneLooks(look, look, look)
    }
}

/**
 * True where drawings must hold still: in previews and the screenshots taken of them, which are recorded one frame at
 * a time and would never see a drawing that keeps moving settle.
 */
val LocalStillDrawings = staticCompositionLocalOf { false }

internal val LocalAnimationsRemoved = compositionLocalOf<Boolean?> { null }

/** How long the phone takes to redraw itself in its new colours: on Welcome, and at the end of a run on Home. */
const val PHONE_REDRAW_MILLIS = 1500

/**
 * Whether the phone has Android's animations removed, or is drawn for a preview: a drawing then shows how it ends,
 * and nothing in it moves.
 */
@Composable
fun animationsRemoved(): Boolean = LocalAnimationsRemoved.current ?: rememberAnimationsRemoved()

/** Observe the system once at the root of the theme, even when several drawings are visible. */
@Composable
internal fun rememberAnimationsRemoved(): Boolean {
    if (LocalStillDrawings.current || LocalInspectionMode.current) return true
    val resolver = LocalContext.current.contentResolver
    var removed by remember(resolver) { mutableStateOf(removesAnimations(resolver)) }
    DisposableEffect(resolver) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                removed = removesAnimations(resolver)
            }
        }
        val setting = Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
        resolver.registerContentObserver(setting, false, observer)
        // It may have changed between the first read and the observer being in place.
        removed = removesAnimations(resolver)
        onDispose { resolver.unregisterContentObserver(observer) }
    }
    return removed
}

private fun removesAnimations(resolver: ContentResolver): Boolean =
    Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f

/**
 * Welcome demonstrates a redraw. Home draws the actual state and uses fewer details at its smaller size.
 * Reading the clock here keeps the surrounding screen out of the animation.
 */
@Composable
internal fun PhoneDrawing(
    from: PhoneLooks,
    to: PhoneLooks,
    modifier: Modifier,
    compact: Boolean,
    sweep: () -> Float,
) {
    val scheme = MaterialTheme.colorScheme
    val status = burkanStatusColors
    val oneUi = LocalAppStyle.current == AppStyle.OneUi
    val colors = remember(scheme, status, oneUi) {
        PhoneColors(PaperColors(scheme, status, oneUi), scheme, oneUi)
    }
    val paths = remember { mutableMapOf<String, Path>() }
    val screen = remember { Path().apply { addRoundRect(RoundRect(0f, 0f, 120f, 256f, CornerRadius(17f))) } }
    Canvas(modifier) {
        val progress = sweep()
        val paper = Paper(this, colors.paper, paths, progress)
        val clock = PhoneSweep(progress, scanning = from == to)
        // A 132 × 268 body around a 120 × 256 screen, plus room for the buttons.
        val factor = minOf(size.height / 268f, size.width / 138f)
        translate(center.x - 60f * factor, center.y - 128f * factor) {
            scale(factor, pivot = Offset.Zero) {
                paper.rect(122, 46, 7, 30, 3, colors.frame)
                paper.rect(122, 88, 7, 17, 3, colors.frame)
                paper.rect(-6, -6, 132, 268, 23, colors.frame)
                clipPath(screen) {
                    paper.rect(0, 0, 120, 256, 0, colors.screen)
                    val face = PhoneFace(this, paper, colors, clock, compact)
                    face.statusBar(from, to)
                    face.launcher(from.homeScreen, to.homeScreen)
                    face.keyboard(from.keyboard, to.keyboard)
                    face.light()
                }
            }
        }
    }
}

/** A busy pass only scans. A redraw leaves time for the reflection after reaching the space bar. */
internal class PhoneSweep(progress: Float, scanning: Boolean) {
    private val millis = progress * PHONE_REDRAW_MILLIS
    val line = if (scanning) -10f + 294f * progress else -10f + 278f * millis / 1260f
    val reflection = if (scanning) 0f else ((millis - 1130f) / 370f).coerceIn(0f, 1f)

    fun fillAt(y: Float): Float {
        val t = ((line - y + 20f) / 43f).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    fun liftAt(y: Float): Float {
        val t = fillAt(y)
        return 4f * t * (1f - t)
    }
}

private class PhoneColors(val paper: PaperColors, scheme: ColorScheme, oneUi: Boolean) {
    private val dark = scheme.surface.luminance() < 0.5f
    val screen = if (dark) paper.page else paper.face
    val frame = if (dark) paper.highlight else paper.mid

    // Even a strongly tinted theme must leave OpenGL grey and the empty outlines visible.
    val neutral = lerp(Color.Gray, scheme.surface, if (dark) 0.05f else 0.25f)
    val outline = if (dark) lerp(Color.Gray, Color.White, 0.27f) else neutral
    val panel = lerp(screen, neutral, 0.17f)
    val keys = if (dark) paper.ink else paper.mid
    val tiles = listOf(
        paper.accent,
        lerp(paper.accent, paper.highlight, 0.65f),
        if (oneUi) lerp(paper.accent, paper.frame, 0.5f) else paper.mid,
        lerp(paper.mid, paper.highlight, 0.42f),
    )
    val symbol = if (dark && !oneUi) paper.glass else Color.White
}

private class PhoneFace(
    private val canvas: DrawScope,
    private val paper: Paper,
    private val colors: PhoneColors,
    private val clock: PhoneSweep,
    private val compact: Boolean,
) {
    private val palette = colors.paper

    /** An unknown part is hollow. Only the part the scan has reached takes its new colour. */
    private inner class Part(val from: PartLook, val to: PartLook, y: Float) {
        private val t = clock.fillAt(y)
        val pulse = if (from == to || to == PartLook.Outline) 0f else clock.liftAt(y)
        val solid = lerpAmount(from != PartLook.Outline, to != PartLook.Outline, t)
        val outline = colors.outline.copy(alpha = 1f - solid)

        fun color(accent: Color, neutral: Color = colors.neutral): Color {
            val active = lerpAmount(from == PartLook.Vulkan, to == PartLook.Vulkan, t)
            return lerp(neutral, accent, active).copy(alpha = solid)
        }

        fun block(x: Float, y: Float, w: Float, h: Float, radius: Float, accent: Color) {
            val corner = CornerRadius(radius)
            val origin = Offset(x, y)
            val size = Size(w, h)
            if (solid > 0f) canvas.drawRoundRect(color(accent), origin, size, corner)
            if (solid < 1f) {
                canvas.drawRoundRect(outline, origin, size, corner, style = Stroke(if (compact) 2.4f else 1.6f))
            }
        }
    }

    fun statusBar(from: PhoneLooks, to: PhoneLooks) {
        val time = Part(from.statusBar, to.statusBar, 14f)
        val wifi = Part(from.statusBar, to.statusBar, 24f)
        val battery = Part(from.statusBar, to.statusBar, 34f)
        time.block(11f, 10f, 20f, 5f, 2.5f, palette.ink)
        val fan = "M85 10Q91 5 97 10L91 16Z"
        paper.path(fan, wifi.color(palette.ink))
        if (wifi.solid < 1f) paper.path(fan, wifi.outline, 1.8f)
        battery.block(99f, 9f, 11f, 7f, 2f, palette.ink)
        paper.rect(110, 11, 2, 3, 1, if (battery.solid == 0f) battery.outline else battery.color(palette.ink))
        val lock = lerpAmount(from.statusBarLocked, to.statusBarLocked, clock.fillAt(24f))
        paper.dot(60, 12, 4f, palette.ink)
        paper.dot(61, 11, 1.25f, palette.edge)
        if (lock > 0f) {
            paper.piece(60, 16, scale = lock * if (compact) 1.18f else 1f) {
                paper.dot(60, 16, 13f, palette.warning)
                paper.rect(54, 15, 12, 9, 2, palette.onWarning)
                paper.path("M56 16V12A4 4 0 0 1 64 12V16", palette.onWarning, 2.5f)
            }
        }
    }

    fun launcher(from: PartLook, to: PartLook) {
        val search = Part(from, to, 42f)
        paper.rect(10, 30, 100, 25, 13, search.color(palette.backdrop, colors.panel))
        search.block(18f, 36f, 12f, 12f, 6f, palette.accent)
        search.block(36f, 39f, 33f, 6f, 3f, palette.mid)
        search.block(88f, 37f, 12f, 10f, 5f, palette.highlight)
        repeat(3) { row ->
            val y = 78 + row * 36
            val part = Part(from, to, y.toFloat())
            repeat(3) { column ->
                val i = row * 3 + column
                val x = 26 + column * 34
                paper.piece(x, y, scale = 1f + 0.04f * part.pulse) {
                    val tint = colors.tiles[(i + i / 4) % colors.tiles.size]
                    part.block(x - 13f, y - 13f, 26f, 26f, 8f, tint)
                    if (part.solid > 0f && (!compact || i == 0)) {
                        canvas.translate(x.toFloat(), y.toFloat()) {
                            appIcon(i, colors.symbol.copy(alpha = part.solid), part.color(tint))
                        }
                    }
                }
            }
        }
    }

    private fun appIcon(index: Int, ink: Color, tile: Color) = with(paper) {
        when (index) {
            0 -> volcano(0, 0, 16, ink)
            1 -> path("M-3 -6H3Q7 -6 7 -2V2Q7 6 3 6H0L-4 9V6Q-7 6 -7 2V-2Q-7 -6 -3 -6Z", ink)
            2 -> {
                path("M-5 3V-5L5 -7V1", ink, 2.4f)
                dot(-7, 4, 3f, ink)
                dot(3, 2, 3f, ink)
            }
            3 -> {
                rect(-8, -5, 16, 12, 3, ink)
                rect(-4, -7, 8, 4, 2, ink)
                dot(0, 1, 3.5f, tile)
            }
            4 -> path("M-6 -6L7 0L-6 7Z", ink)
            5 -> path("M0 8Q-10 -1 -5 -6A4 4 0 0 1 0 -5A4 4 0 0 1 5 -6Q10 -1 0 8Z", ink)
            6 -> {
                path("M-7 4L-2 -2L1 1L5 -3L8 4Z", ink)
                dot(-4, -5, 2f, ink)
            }
            7 -> path("M-5 6L0 -7L6 6L0 3Z", ink)
            8 -> {
                dot(0, 0, 7f, ink)
                path("M0 -4V0L3 2", tile, 2f)
            }
        }
    }

    fun keyboard(from: PartLook, to: PartLook) {
        val panel = Part(from, to, 182f)
        paper.rect(4, 180, 112, 71, 14, panel.color(palette.backdrop, colors.panel))
        val rows = if (compact) 3 else 4
        val gap = if (compact) 16.5f else 11.4f
        val height = if (compact) 12f else 10f
        repeat(rows) { row ->
            val space = row == rows - 1
            val count = if (space) 1 else (if (compact) 6 else 9) - row
            val width = if (space) 48f else gap - 2.5f
            val y = if (compact) 194f + row * 19 else 191f + row * 15
            val part = Part(from, to, y)
            repeat(count) { key ->
                val x = 60f + (key - (count - 1) / 2f) * gap
                part.block(
                    x - width / 2, y - height / 2 - 2f * part.pulse, width, height,
                    if (space) 6f else 3f, if (space) palette.accent else colors.keys,
                )
            }
        }
    }

    fun light() = with(canvas) {
        val y = clock.line
        if (y in 0f..282f) {
            val band = Brush.verticalGradient(
                listOf(palette.highlight.copy(alpha = 0f), palette.highlight.copy(alpha = 0.62f)),
                startY = y - 26f, endY = y,
            )
            drawRect(band, Offset(0f, y - 26f), Size(120f, 26f))
            drawLine(palette.accent, Offset(0f, y), Offset(120f, y), 3f)
            drawLine(Color.White, Offset(3f, y), Offset(117f, y), 1.5f)
        }
        val reflection = clock.reflection
        if (reflection > 0f && reflection < 1f) {
            val x = -95f + reflection * 340f
            val clear = Color.White.copy(alpha = 0f)
            val glass = Brush.linearGradient(
                listOf(clear, Color.White.copy(alpha = 0.24f), clear),
                start = Offset(x, 0f), end = Offset(x + 80f, 32f),
            )
            drawRect(glass, size = Size(120f, 256f))
        }
    }
}

private fun lerpAmount(from: Boolean, to: Boolean, progress: Float): Float = when {
    from && to -> 1f
    from -> 1f - progress
    to -> progress
    else -> 0f
}
