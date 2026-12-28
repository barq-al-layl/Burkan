package io.github.barqallayl.burkan.designsystem.illustration

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.PathParser
import com.materialkolor.hct.Hct
import com.materialkolor.palettes.TonalPalette
import io.github.barqallayl.burkan.designsystem.BurkanBlue
import io.github.barqallayl.burkan.designsystem.StatusColors

/** Solid layers of paper. The accent tints the shadows too, including with wallpaper colours. */
internal class PaperColors(scheme: ColorScheme, status: StatusColors, val oneUi: Boolean) {
    private val dark = scheme.surface.luminance() < 0.5f
    private val seed = Hct.fromInt((if (oneUi) BurkanBlue else scheme.primary).toArgb())

    // Let the paper keep its light and dark planes even on a pure black surface. Greyscale
    // themes stay grey, while the smaller details take more of the chosen colour.
    private val paper = TonalPalette.fromHueAndChroma(seed.hue, minOf(seed.chroma, 29.0))
    private val detail = TonalPalette.fromHueAndChroma(seed.hue, minOf(65.0, seed.chroma * 2.0))

    private fun TonalPalette.shade(lightTone: Int, darkTone: Int) = Color(tone(if (dark) darkTone else lightTone))

    val accent = if (oneUi) BurkanBlue else detail.shade(50, 80)
    val onAccent = if (oneUi) Color.White else scheme.onPrimary
    val backdrop = paper.shade(93, 20)
    val ink = paper.shade(26, 87)
    val mid = paper.shade(41, 71)
    val edge = paper.shade(65, 47)
    val fold = paper.shade(86, 29)
    val face = paper.shade(100, 35)
    val page = paper.shade(96, 24)
    val highlight = detail.shade(73, 66)
    val glass = paper.shade(99, 15)
    val frame = paper.shade(26, 62)
    val good = status.good
    val onGood = scheme.surface
    val warning = if (dark) status.heldUp else Color(0xFFED8D42)
    val onWarning = if (dark) status.heldUpContainer else status.onHeldUpContainer
}

/** Coordinates and pivots are local to each piece. Only paths used by this picture are parsed, once. */
internal class Paper(
    private val canvas: DrawScope,
    val colors: PaperColors,
    private val paths: MutableMap<String, Path>,
    private val time: Float,
) {
    fun draw(picture: Illustration) = when (picture) {
        Illustration.History -> history()
        Illustration.Search -> search()
        Illustration.Apps -> apps()
        Illustration.Libraries -> libraries()
        Illustration.Unreadable -> unreadable()
        Illustration.Unavailable -> unavailable()
        Illustration.Notifications -> notifications()
        Illustration.DeveloperOptions -> developerOptions()
        Illustration.Wireless -> wireless()
        Illustration.Pair -> pairing()
        Illustration.Restart -> restart()
        Illustration.Ready -> ready()
    }

    /** A smooth start and stop between two fractions of the picture's running time. */
    fun progress(start: Float = 0f, end: Float = 1f): Float {
        val t = ((time - start) / (end - start)).coerceIn(0f, 1f)
        return t * t * (3 - 2 * t)
    }

    fun rect(x: Int, y: Int, width: Int, height: Int, radius: Int, color: Color) {
        canvas.drawRoundRect(
            color, Offset(x.toFloat(), y.toFloat()), Size(width.toFloat(), height.toFloat()),
            CornerRadius(radius.toFloat()),
        )
    }

    fun dot(x: Int, y: Int, radius: Float, color: Color) {
        canvas.drawCircle(color, radius, Offset(x.toFloat(), y.toFloat()))
    }

    fun path(data: String, color: Color, stroke: Float = 0f) {
        val path = paths.getOrPut(data) { PathParser().parsePathString(data).toPath() }
        val style = if (stroke == 0f) Fill else Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        canvas.drawPath(path, color, style = style)
    }

    fun piece(
        x: Int, y: Int, angle: Float = 0f, scale: Float = 1f, dx: Float = 0f, dy: Float = 0f,
        draw: () -> Unit,
    ) {
        if (scale <= 0f) return
        val pivot = Offset(x.toFloat(), y.toFloat())
        canvas.withTransform(
            {
                translate(dx, dy)
                rotate(angle, pivot)
                scale(scale, scale, pivot)
            }
        ) { draw() }
    }

    /** One UI holds the same objects a little more upright. */
    fun tilt(degrees: Int, x: Int, y: Int, draw: () -> Unit) {
        piece(x, y, angle = degrees * if (colors.oneUi) 0.58f else 1f, draw = draw)
    }

    fun volcano(x: Int, y: Int, width: Int, color: Color = colors.onAccent) {
        piece(0, 0, scale = width / 46f, dx = x.toFloat(), dy = y.toFloat()) {
            path("M-22 19Q-11 7 -9 -5Q-8 -7 -5 -6Q0 0 5 -6Q8 -7 9 -5Q11 7 22 19Q24 22 20 22H-20Q-24 22 -22 19Z", color)
            path("M0 -22Q8 -11 0 -10Q-8 -11 0 -22Z", color)
        }
    }

    fun star(x: Int, y: Int, radius: Int, color: Color) {
        piece(0, 0, scale = radius / 10f, dx = x.toFloat(), dy = y.toFloat()) {
            path("M0 -11Q2 -2 10 0Q2 2 0 11Q-2 2 -10 0Q-2 -2 0 -11Z", color)
        }
    }
}
