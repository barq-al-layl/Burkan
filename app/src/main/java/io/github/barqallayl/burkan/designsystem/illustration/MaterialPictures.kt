package io.github.barqallayl.burkan.designsystem.illustration

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toPath
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import com.materialkolor.hct.Hct
import com.materialkolor.palettes.TonalPalette
import io.github.barqallayl.burkan.designsystem.StatusColors

/**
 * Three tones of the theme's own colour: a pale [back] for the shape, [main] for the object and [second] for what
 * goes with it. The end of setup has the colour of a good state instead.
 */
internal class MaterialTones(scheme: ColorScheme, status: StatusColors, good: Boolean) {
    private val dark = scheme.surface.luminance() < 0.5f
    private val seed = Hct.fromInt(scheme.primary.toArgb())
    private val pale = TonalPalette.fromHueAndChroma(seed.hue, minOf(seed.chroma, 24.0))
    private val line = TonalPalette.fromHueAndChroma(seed.hue, minOf(seed.chroma * 1.25, 60.0))

    val back = if (good) status.goodContainer else Color(pale.tone(if (dark) 27 else 90))
    val main = if (good) status.good else Color(line.tone(if (dark) 84 else 40))
    val second = if (good) {
        lerp(status.good, status.goodContainer, 0.45f)
    } else {
        Color(line.tone(if (dark) 60 else 68))
    }
}

/** An object in rounded lines on one of Material's shapes. */
internal fun Paper.material(picture: Illustration, tones: MaterialTones) = when (picture) {
    Illustration.History -> history(tones)
    Illustration.Search -> search(tones)
    Illustration.Apps -> apps(tones)
    Illustration.Libraries -> libraries(tones)
    Illustration.Unreadable -> unreadable(tones)
    Illustration.Unavailable -> unavailable(tones)
    Illustration.Notifications -> notifications(tones)
    Illustration.DeveloperOptions -> developerOptions(tones)
    Illustration.Wireless -> wireless(tones)
    Illustration.Pair -> pair(tones)
    Illustration.KeepPaired -> keepPaired(tones)
    Illustration.Restart -> restart(tones)
    Illustration.Ready -> ready(tones)
}

private const val LINE = 7f

/** Material's shapes come in a unit square, and only a morph turns into a path outside a composable. */
private fun Paper.backdrop(
    polygon: RoundedPolygon,
    color: Color,
    angle: Float = 0f,
    scale: Float = 1f,
) = piece(80, 80, angle = angle, scale = scale) {
    shape("backdrop", color) {
        Morph(polygon, polygon).toPath(progress = 0f).apply {
            transform(
                Matrix().apply {
                    translate(5f, 5f)
                    scale(150f, 150f)
                },
            )
        }
    }
}

private fun Paper.phone(x: Int, y: Int, height: Int, color: Color, screen: Color) {
    rect(x, y, 56, height, 12, screen)
    rect(x, y, 56, height, 12, color, LINE)
    path("M${x + 20} ${y + height - 16}H${x + 36}", color, LINE)
}

private fun Paper.exclamation(x: Int, y: Int, height: Int, color: Color) {
    path("M$x ${y}V${y + height}", color, LINE)
    dot(x, y + height + 12, 4.5f, color)
}

private fun Paper.history(tones: MaterialTones) = with(tones) {
    backdrop(MaterialShapes.Cookie9Sided, back)
    piece(82, 80, angle = 35f * left()) {
        path("M82 42A38 38 0 1 1 44.6 86.6", second, LINE)
        path("M48.4 62.2A38 38 0 0 1 82 42", main, LINE)
        path("M46 42V62H66", main, LINE)
    }
    piece(82, 80, angle = -120f * left()) { path("M82 60V82L97 92", main, LINE) }
}

private fun Paper.search(tones: MaterialTones) = with(tones) {
    backdrop(MaterialShapes.Pill, back, scale = 0.92f)
    path("M40 48H76M40 72H56M40 96H60", second, LINE)
    piece(88, 84, dx = -22f * left(end = 0.7f), dy = -10f * left(start = 0.3f)) {
        dot(88, 84, 25f, back)
        dot(88, 84, 25f, main, LINE)
        path("M107 103L126 122", main, LINE)
    }
}

/** The fourth app is only a dotted place. */
private fun Paper.apps(tones: MaterialTones) = with(tones) {
    backdrop(MaterialShapes.Clover4Leaf, back)
    listOf(42 to 42, 86 to 42, 42 to 86).forEachIndexed { index, (x, y) ->
        piece(x + 16, y + 16, scale = 1f - 0.35f * left(index * 0.15f, 0.5f + index * 0.15f)) {
            rect(x, y, 32, 32, 9, if (index == 0) main else second, LINE)
        }
    }
    for (x in listOf(-1, 0, 1)) {
        for (y in listOf(-1, 0, 1)) {
            val reach = if (x != 0 && y != 0) 13 else 16
            if (x != 0 || y != 0) dot(102 + x * reach, 102 + y * reach, 3.4f, second)
        }
    }
}

private fun Paper.libraries(tones: MaterialTones) = with(tones) {
    rect(14, 22, 88, 88, 30, back)
    rect(58, 50, 88, 88, 30, back)
    rect(38, 48, 20, 68, 5, back)
    rect(38, 48, 20, 68, 5, second, LINE)
    piece(94, 116, angle = -13f * progress(0.15f, 0.65f)) { rect(94, 50, 20, 66, 5, second, LINE) }
    rect(58, 38, 22, 78, 5, back)
    rect(58, 38, 22, 78, 5, main, LINE)
    path("M69 54V66M30 116H130", main, LINE)
}

private fun Paper.unreadable(tones: MaterialTones) = with(tones) {
    backdrop(MaterialShapes.Cookie4Sided, back)
    path("M52 34H90L112 56V118Q112 126 104 126H56Q48 126 48 118V42Q48 34 56 34Z", main, LINE)
    path("M88 36V52Q88 58 94 58H110", second, LINE)
    piece(80, 90, scale = 1f - 0.4f * left()) { exclamation(80, 74, 20, main) }
}

private fun Paper.unavailable(tones: MaterialTones) = with(tones) {
    backdrop(MaterialShapes.Cookie6Sided, back)
    rect(36, 38, 72, 72, 12, second, LINE)
    path("M52 58H54M68 58H92M52 76H54M68 76H80", second, LINE)
    piece(104, 102, scale = 1f - 0.25f * left(), dy = -10f * left()) {
        dot(104, 102, 27f, back)
        dot(104, 102, 27f, main, LINE)
        exclamation(104, 88, 14, main)
    }
}

private fun Paper.notifications(tones: MaterialTones) = with(tones) {
    backdrop(MaterialShapes.Cookie7Sided, back)
    piece(80, 34, angle = swing()) {
        path(
            "M80 36C60 36 54 52 54 66C54 86 48 92 42 102H118C112 92 106 86 106 66C106 52 100 36 80 36Z",
            main,
            LINE,
        )
        path("M70 118A11 11 0 0 0 90 118", main, LINE)
    }
    path("M36 50Q30 58 30 68M124 50Q130 58 130 68", second.copy(alpha = strength(0f)), LINE)
}

/** The brackets open on the phone's screen. */
private fun Paper.developerOptions(tones: MaterialTones) = with(tones) {
    rect(22, 14, 82, 104, 34, back)
    rect(56, 42, 82, 104, 34, back)
    phone(52, 26, 106, main, back)
    val closed = 5f * left(end = 0.6f)
    piece(80, 76, dx = closed) { path("M73 64L62.5 76L73 88", second, LINE) }
    piece(80, 76, dx = -closed) { path("M87 64L97.5 76L87 88", second, LINE) }
}

private fun Paper.wireless(tones: MaterialTones) = with(tones) {
    backdrop(MaterialShapes.Gem, back)
    path("M34 68A66 66 0 0 1 126 68", main.copy(alpha = strength(0.24f)), LINE)
    path("M50 85A42 42 0 0 1 110 85", second.copy(alpha = strength(0.12f)), LINE)
    path("M66 101A20 20 0 0 1 94 101", main.copy(alpha = strength(0f)), LINE)
    dot(80, 117, 6f, main)
}

private fun Paper.pair(tones: MaterialTones) = with(tones) {
    backdrop(MaterialShapes.Pill, back, angle = 90f, scale = 0.92f)
    phone(52, 20, 120, second, back)
    rect(26, 56, 108, 42, 14, back)
    rect(26, 56, 108, 42, 14, main, LINE)
    repeat(6) { dot(45 + 14 * it, 77, 2f + 2.3f * typed(it), lerp(second, main, typed(it))) }
}

private fun Paper.keepPaired(tones: MaterialTones) = with(tones) {
    rect(20, 20, 120, 120, 44, back)
    links(main, second, LINE)
}

private fun Paper.restart(tones: MaterialTones) = with(tones) {
    rect(16, 34, 92, 92, 32, back)
    rect(52, 34, 92, 92, 32, back)
    phone(40, 24, 106, second, back)
    dot(104, 95, 33f, back)
    piece(104, 95, angle = -360f * left()) {
        path("M124 101.5A21 21 0 1 1 122.7 85.5M123.5 72.5V85.5H110.5", main, LINE)
    }
}

private fun Paper.ready(tones: MaterialTones) = with(tones) {
    backdrop(MaterialShapes.Cookie12Sided, back, angle = 60f * left())
    dot(80, 80, 40f, second, LINE)
    piece(80, 80, scale = progress(0.15f, 0.5f)) { path("M62 81L75 94L99 68", main, 8.5f) }
}
