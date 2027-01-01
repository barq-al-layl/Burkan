package io.github.barqallayl.burkan.designsystem.illustration

import android.graphics.BlurMaskFilter
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.withSaveLayer
import com.materialkolor.hct.Hct
import com.materialkolor.palettes.TonalPalette
import io.github.barqallayl.burkan.designsystem.BurkanBlue
import io.github.barqallayl.burkan.designsystem.StatusColors

/** The tones of the phone on Welcome and Home, which follow the accent, wallpaper colours included. */
internal class PaperColors(scheme: ColorScheme, status: StatusColors, oneUi: Boolean) {
    private val dark = scheme.surface.luminance() < 0.5f
    private val seed = Hct.fromInt((if (oneUi) BurkanBlue else scheme.primary).toArgb())

    // Let the paper keep its light and dark planes even on a pure black surface. Greyscale
    // themes stay grey, while the smaller details take more of the chosen colour.
    private val paper = TonalPalette.fromHueAndChroma(seed.hue, minOf(seed.chroma, 29.0))
    private val detail = TonalPalette.fromHueAndChroma(seed.hue, minOf(65.0, seed.chroma * 2.0))

    private fun TonalPalette.shade(lightTone: Int, darkTone: Int) = Color(tone(if (dark) darkTone else lightTone))

    val accent = if (oneUi) BurkanBlue else detail.shade(50, 80)
    val backdrop = paper.shade(93, 20)
    val ink = paper.shade(26, 87)
    val mid = paper.shade(41, 71)
    val edge = paper.shade(65, 47)
    val face = paper.shade(100, 35)
    val page = paper.shade(96, 24)
    val highlight = detail.shade(73, 66)
    val glass = paper.shade(99, 15)
    val frame = paper.shade(26, 62)
    val warning = if (dark) status.heldUp else Color(0xFFED8D42)
    val onWarning = if (dark) status.heldUpContainer else status.onHeldUpContainer
}

/** A soft shadow in one [color], kept so that its blur is made once. */
internal class Shade(private val color: Color, radius: Float) {
    private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        maskFilter = BlurMaskFilter(radius, BlurMaskFilter.Blur.NORMAL)
        strokeCap = android.graphics.Paint.Cap.ROUND
        strokeJoin = android.graphics.Paint.Join.ROUND
    }

    /** A see-through piece casts a fainter shadow. */
    fun paint(piece: Color, stroke: Float) = paint.also {
        it.color = color.copy(alpha = color.alpha * piece.alpha).toArgb()
        it.style = if (stroke == 0f) android.graphics.Paint.Style.FILL else android.graphics.Paint.Style.STROKE
        it.strokeWidth = stroke
    }
}

/** Coordinates and pivots are local to each piece. Only paths used by this picture are parsed, once. */
internal class Paper(
    private val canvas: DrawScope,
    private val paths: MutableMap<String, Path>,
    private val time: Float,
) {
    private var shade: Shade? = null
    private val native get() = canvas.drawContext.canvas.nativeCanvas

    /** A smooth start and stop between two fractions of the picture's running time. */
    fun progress(start: Float = 0f, end: Float = 1f): Float {
        val t = ((time - start) / (end - start)).coerceIn(0f, 1f)
        return t * t * (3 - 2 * t)
    }

    /** What is left of a movement that ends with everything in its place. */
    fun left(start: Float = 0f, end: Float = 1f): Float = 1f - progress(start, end)

    /** Every piece is drawn filled, or as a rounded line when it is given a [stroke]. */
    fun rect(x: Int, y: Int, width: Int, height: Int, radius: Int, color: Color, stroke: Float = 0f) {
        val corner = radius.toFloat()
        shade?.paint(color, stroke)?.let {
            val right = (x + width).toFloat()
            native.drawRoundRect(x.toFloat(), y.toFloat(), right, (y + height).toFloat(), corner, corner, it)
            return
        }
        canvas.drawRoundRect(
            color,
            Offset(x.toFloat(), y.toFloat()),
            Size(width.toFloat(), height.toFloat()),
            CornerRadius(corner),
            style = style(stroke),
        )
    }

    fun dot(x: Int, y: Int, radius: Float, color: Color, stroke: Float = 0f) {
        shade?.paint(color, stroke)?.let {
            native.drawCircle(x.toFloat(), y.toFloat(), radius, it)
            return
        }
        canvas.drawCircle(color, radius, Offset(x.toFloat(), y.toFloat()), style = style(stroke))
    }

    fun path(data: String, color: Color, stroke: Float = 0f) {
        val path = parsed(data)
        shade?.paint(color, stroke)?.let {
            native.drawPath(path.asAndroidPath(), it)
            return
        }
        canvas.drawPath(path, color, style = style(stroke))
    }

    fun path(data: String, brush: Brush) = canvas.drawPath(parsed(data), brush)

    /** A shape made by [build], once, and kept under [key]. */
    fun shape(key: String, color: Color, build: () -> Path) = canvas.drawPath(paths.getOrPut(key, build), color)

    /** The shadow of what [draw] makes, [drop] units lower, and nothing else of it. */
    fun shaded(shade: Shade, drop: Float, draw: () -> Unit) {
        this.shade = shade
        piece(0, 0, dy = drop, draw = draw)
        this.shade = null
    }

    /** What [draw] makes, with its whites taking the colours of [brush]. */
    fun tinted(brush: Brush, draw: () -> Unit) {
        val square = Rect(0f, 0f, 160f, 160f)
        canvas.drawContext.canvas.withSaveLayer(square, Paint()) {
            draw()
            canvas.drawRect(brush, size = square.size, blendMode = BlendMode.Modulate)
        }
    }

    private fun parsed(data: String) = paths.getOrPut(data) { PathParser().parsePathString(data).toPath() }

    private fun style(stroke: Float) =
        if (stroke == 0f) Fill else Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)

    fun piece(
        x: Int,
        y: Int,
        angle: Float = 0f,
        scale: Float = 1f,
        dx: Float = 0f,
        dy: Float = 0f,
        draw: () -> Unit,
    ) {
        if (scale <= 0f) return
        val pivot = Offset(x.toFloat(), y.toFloat())
        canvas.withTransform(
            {
                translate(dx, dy)
                rotate(angle, pivot)
                scale(scale, scale, pivot)
            },
        ) { draw() }
    }

    fun volcano(x: Int, y: Int, width: Int, color: Color) {
        piece(0, 0, scale = width / 46f, dx = x.toFloat(), dy = y.toFloat()) {
            path("M-22 19Q-11 7 -9 -5Q-8 -7 -5 -6Q0 0 5 -6Q8 -7 9 -5Q11 7 22 19Q24 22 20 22H-20Q-24 22 -22 19Z", color)
            path("M0 -22Q8 -11 0 -10Q-8 -11 0 -22Z", color)
        }
    }
}

/**
 * Two links of a chain that come together, the [first] passing over the [second] on one side, so that they hold each
 * other.
 */
internal fun Paper.links(first: Color, second: Color, line: Float) {
    val apart = 10f * left(end = 0.6f)
    piece(80, 80, angle = -45f) {
        piece(80, 80, dx = -apart) { rect(34, 64, 54, 32, 16, first, line) }
        piece(80, 80, dx = apart) { rect(72, 64, 54, 32, 16, second, line) }
        piece(80, 80, dx = -apart) { path("M62 64H72A16 16 0 0 1 86.5 73.5", first, line) }
    }
}

/** The angle of a bell that is rung once and dies away. */
internal fun Paper.swing(): Float = 16 * progress(0f, 0.18f) - 26 * progress(0.18f, 0.39f) +
    15 * progress(0.39f, 0.59f) - 7 * progress(0.59f, 0.78f) + 2 * progress(0.78f, 1f)

/** How strongly a wave shows: it fades and comes back, each one [delay] after the one inside it. */
internal fun Paper.strength(delay: Float): Float =
    1f - 0.85f * (progress(delay, delay + 0.12f) - progress(delay + 0.12f, delay + 0.55f))

/** How far one [digit] of a code of six is typed in. */
internal fun Paper.typed(digit: Int): Float = progress(digit * 0.085f, digit * 0.085f + 0.22f)
