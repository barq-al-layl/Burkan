package io.github.barqallayl.burkan.designsystem.illustration

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/** Each subject keeps a colour of its own, whatever the accent, as the pages of Samsung's Settings do. */
private enum class Hue(val top: Color, val bottom: Color, val deep: Color) {
    Blue(Color(0xFF5AA6FF), Color(0xFF2668EE), Color(0xFF1F55C9)),
    Navy(Color(0xFF6B7DA6), Color(0xFF3C4A73), Color(0xFF33406A)),
    Orange(Color(0xFFFF9A62), Color(0xFFEE5526), Color(0xFFD8481B)),
    Green(Color(0xFF62D67F), Color(0xFF1FA554), Color(0xFF17894A)),
    Violet(Color(0xFF9189FB), Color(0xFF5B4FE3), Color(0xFF4A3FCB)),
    Teal(Color(0xFF4FC9CF), Color(0xFF1B93AB), Color(0xFF157C92)),
    Grey(Color(0xFFAEB5C4), Color(0xFF7C8598), Color(0xFF6A7386)),
    Amber(Color(0xFFFFC14D), Color(0xFFFB8A16), Color(0xFFE07406)),
}

private val Illustration.hue: Hue
    get() = when (this) {
        Illustration.History, Illustration.DeveloperOptions -> Hue.Navy
        Illustration.Search, Illustration.KeepPaired -> Hue.Teal
        Illustration.Apps, Illustration.Wireless -> Hue.Blue
        Illustration.Libraries, Illustration.Pair -> Hue.Violet
        Illustration.Unreadable -> Hue.Grey
        Illustration.Unavailable -> Hue.Amber
        Illustration.Notifications -> Hue.Orange
        Illustration.Restart, Illustration.Ready -> Hue.Green
    }

/** The tile under a symbol. Its shadow would not show on the dark theme's black. */
internal class OneUiTile(picture: Illustration, dark: Boolean) {
    private val hue = picture.hue
    val deep = hue.deep
    val pale = lerp(hue.top, Color.White, 0.55f)
    val face = Brush.linearGradient(listOf(hue.top, hue.bottom), Offset(43f, 16f), Offset(92f, 140f))
    val sheen = Brush.verticalGradient(listOf(Color.White, lerp(Color.White, hue.top, 0.16f)), 40f, 116f)
    val shadow = if (dark) null else Shade(hue.bottom.copy(alpha = 0.32f), radius = 9.5f)
    val symbolShadow = Shade(hue.deep.copy(alpha = 0.45f), radius = 3.5f)
}

/** Where a tile starts in the 160-unit square. */
internal const val ONE_UI_MARGIN = 18

private const val TILE =
    "M80 16C139.5 16 142 18.5 142 78C142 137.5 139.5 140 80 140C20.5 140 18 137.5 18 78C18 18.5 20.5 16 80 16Z"

/** One solid white symbol, standing a little off a tile of close colours. */
internal fun Paper.oneUi(picture: Illustration, tile: OneUiTile) {
    if (tile.shadow != null) shaded(tile.shadow, drop = 6f) { path(TILE, Color.White) }
    path(TILE, tile.face)
    path(TILE, Color.White.copy(alpha = 0.22f), 1.5f)
    val symbol = { symbol(picture, tile) }
    shaded(tile.symbolShadow, drop = 2.5f, draw = symbol)
    tinted(tile.sheen, symbol)
}

private fun Paper.symbol(picture: Illustration, tile: OneUiTile) = when (picture) {
    Illustration.History -> clock(tile)
    Illustration.Search -> lens()
    Illustration.Apps -> tiles()
    Illustration.Libraries -> book(tile)
    Illustration.Unreadable -> page(tile)
    Illustration.Unavailable -> warning(tile)
    Illustration.Notifications -> bell(tile)
    Illustration.DeveloperOptions -> phone(tile)
    Illustration.Wireless -> waves()
    Illustration.Pair -> code(tile)
    Illustration.KeepPaired -> chain()
    Illustration.Restart -> arrow()
    Illustration.Ready -> tick()
}

private fun Paper.clock(tile: OneUiTile) {
    dot(80, 78, 33f, Color.White)
    piece(80, 78, angle = -120f * left()) { path("M80 58V79L93 88", tile.deep, 7f) }
}

private fun Paper.lens() = piece(80, 78, dx = -12f * left(end = 0.7f), dy = -7f * left(start = 0.3f)) {
    dot(74, 72, 22f, Color.White, 11f)
    path("M91 89L107 105", Color.White, 12f)
}

private fun Paper.tiles() = repeat(4) {
    val x = 50 + it % 2 * 33
    val y = 48 + it / 2 * 33
    piece(x + 13, y + 13, scale = 1f - 0.35f * left(it * 0.12f, 0.5f + it * 0.12f)) {
        rect(x, y, 27, 27, 8, Color.White.copy(alpha = if (it == 3) 0.42f else 1f))
    }
}

private fun Paper.book(tile: OneUiTile) = piece(80, 80, dy = 8f * left(), scale = 1f - 0.12f * left()) {
    path("M77 54Q62 45 46 49Q43 50 43 53V101Q43 105 47 104Q64 101 77 110Z", Color.White)
    path("M83 54Q98 45 114 49Q117 50 117 53V101Q117 105 113 104Q96 101 83 110Z", Color.White)
    path("M94 66Q100 63.5 107 64M94 78Q100 75.5 107 76", tile.pale, 4.5f)
}

private fun Paper.page(tile: OneUiTile) {
    path("M60 42H86L107 63V106Q107 114 99 114H61Q53 114 53 106V50Q53 42 61 42Z", Color.White)
    path("M86 42L107 63H92Q86 63 86 57Z", tile.pale)
    piece(80, 88, scale = 1f - 0.4f * left()) {
        path("M80 72V88", tile.deep, 7f)
        dot(80, 100, 4.4f, tile.deep)
    }
}

private fun Paper.warning(tile: OneUiTile) = piece(80, 80, scale = 1f - 0.25f * left()) {
    path("M72 49Q80 36 88 49L116 97Q123 111 108 111H52Q37 111 44 97Z", Color.White)
    path("M80 62V82", tile.deep, 7.5f)
    dot(80, 96, 4.8f, tile.deep)
}

private fun Paper.bell(tile: OneUiTile) = piece(80, 42, angle = swing()) {
    dot(80, 111, 10f, tile.pale)
    path(
        "M80 42C61 42 55 56 55 70C55 86 49 91 44 99Q41 106 49 106H111Q119 106 116 99C111 91 105 86 105 70" +
            "C105 56 99 42 80 42Z",
        Color.White,
    )
}

/** The brackets open on the phone's screen. */
private fun Paper.phone(tile: OneUiTile) {
    rect(53, 38, 54, 80, 12, Color.White)
    val closed = 4f * left(end = 0.6f)
    piece(80, 77, dx = closed) { path("M73 66L63.5 77L73 88", tile.deep, 6f) }
    piece(80, 77, dx = -closed) { path("M87 66L96.5 77L87 88", tile.deep, 6f) }
    rect(74, 106, 12, 4, 2, tile.pale)
}

private fun Paper.waves() {
    path("M44 69A55 55 0 0 1 116 69", Color.White.copy(alpha = strength(0.14f)), 10.5f)
    path("M58 86A34 34 0 0 1 102 86", Color.White.copy(alpha = strength(0f)), 10.5f)
    dot(80, 105, 8f, Color.White)
}

private fun Paper.code(tile: OneUiTile) {
    rect(38, 56, 84, 44, 16, Color.White)
    repeat(6) { dot(50 + 12 * it, 78, 2f + 2f * typed(it), lerp(tile.pale, tile.deep, typed(it))) }
}

private fun Paper.chain() = piece(80, 78, dy = -2f, scale = 0.86f) { links(Color.White, Color.White, 11.5f) }

private fun Paper.arrow() = piece(80, 80, angle = -360f * left()) {
    path("M106.6 88.7A28 28 0 1 1 105 67.3M106 50V67.4H88.7", Color.White, 10.5f)
}

private fun Paper.tick() = piece(80, 80, scale = progress(0.15f, 0.5f)) {
    path("M55 79L73 97L107 61", Color.White, 12.5f)
}
