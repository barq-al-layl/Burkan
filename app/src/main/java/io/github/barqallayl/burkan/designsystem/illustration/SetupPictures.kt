package io.github.barqallayl.burkan.designsystem.illustration

import androidx.compose.ui.graphics.Color

/** The phone in a setup instruction has no live readings. */
private fun Paper.phone(x: Int, y: Int, width: Int, height: Int) = with(colors) {
    rect(x, y + 3, width, height, 13, mid)
    rect(x, y, width, height, 13, frame)
    rect(x + 4, y + 4, width - 8, height - 8, 9, glass)
    dot(x + width / 2, y + 9, 2f, frame)
    rect(x + width / 2 - 9, y + height - 10, 18, 3, 2, edge)
    rect(x + width - 2, y + 28, 4, 16, 2, frame)
}

private fun Paper.tiles(x: Int, y: Int, size: Int, gap: Int) = with(colors) {
    listOf(highlight, mid, accent, accent, edge, highlight).forEachIndexed { index, tone ->
        rect(x + index % 3 * (size + gap), y + index / 3 * (size + gap), size, size, 4, tone)
    }
}

internal fun Paper.notifications() = with(colors) {
    // The clapper trails the shell through each swing.
    val swing = 18 * progress(0f, 0.18f) - 28 * progress(0.18f, 0.39f) +
        16 * progress(0.39f, 0.59f) - 8 * progress(0.59f, 0.78f) + 2 * progress(0.78f, 1f)
    val clapper = -24 * progress(0f, 0.25f) + 43 * progress(0.25f, 0.45f) -
        29 * progress(0.45f, 0.68f) + 10 * progress(0.68f, 1f)
    piece(80, 35, angle = swing) {
        tilt(-10, 80, 36) {
            path("M70 33A10 10 0 1 0 90 33A10 10 0 1 0 70 33", ink, 7f)
            piece(80, 42, clapper) { dot(81, 112, 15f, ink) }
            path("M31 103C54 87 30 38 76 34C127 30 104 85 129 103Z", accent)
            path("M31 103C54 87 30 38 76 34C55 46 70 79 55 103Z", highlight)
            path("M94 37C117 45 104 86 129 103H107C96 84 111 54 94 37Z", mid)
            volcano(80, 73, 32)
            rect(28, 99, 104, 14, 7, ink)
        }
    }
    val echo = 1f - progress(0f, 0.18f) + progress(0.18f, 0.35f) -
        progress(0.35f, 0.53f) + progress(0.53f, 0.8f)
    path("M112 30Q125 38 127 53M120 18Q140 30 141 50", accent.copy(alpha = echo), 5f)
    path("M31 45Q22 55 23 67", edge.copy(alpha = echo), 5f)
}

internal fun Paper.developerOptions() = with(colors) {
    tilt(-8, 65, 80) {
        phone(30, 14, 73, 128)
        rect(42, 34, 38, 5, 3, mid)
        repeat(2) {
            rect(42, 49 + it * 19, 11, 11, 4, if (it == 0) edge else highlight)
            rect(59, 51 + it * 19, 31, 6, 3, fold)
        }
        rect(42, 111, 33, 5, 3, fold)
        rect(37, 84, 59, 19, 5, fold)
    }
    rect(44, 79, 92, 26, 8, mid)
    rect(44, 76, 92, 26, 8, accent)
    path("M55 85L51 89L55 93M69 85L73 89L69 93M64 83L60 95", onAccent, 2.7f)
    rect(82, 87, 19, 4, 2, onAccent)
    val tap = progress(0f, 0.27f) - progress(0.27f, 0.45f)
    val ripple = progress(0.43f, 0.86f)
    piece(115, 89, scale = 1f - tap * 0.6f + ripple * (1f - ripple)) {
        path("M96 89A19 19 0 1 0 134 89A19 19 0 1 0 96 89", highlight, 3f)
    }
    piece(115, 89, dx = 9 * tap, dy = 12 * tap) {
        path(
            "M112 89Q111 86 115 88L146 107Q149 110 145 111L132 113L137 128L129 132L122 116L113 125Q110 127 110 123Z",
            ink
        )
        path("M115 94L115 116L122 109L135 108Z", face)
    }
}

internal fun Paper.wireless() = with(colors) {
    tilt(-9, 77, 110) {
        phone(44, 48, 70, 96)
        dot(79, 57, 3f, glass)
        tiles(55, 92, 12, 6)
    }
    fun wave(data: String, color: Color, delay: Float) {
        val strength = 1f - progress(delay, delay + 0.12f) + progress(delay + 0.12f, delay + 0.55f)
        piece(80, 79, scale = 0.88f + 0.12f * strength) {
            path(data, color.copy(alpha = 0.1f + 0.9f * strength), 12f)
        }
    }
    wave("M30 42Q80 0 130 42", mid, 0.24f)
    wave("M46 57Q80 28 114 57", accent, 0.12f)
    wave("M62 72Q80 56 98 72", highlight, 0f)
    dot(80, 84, 7f, accent)
    rect(90, 103, 53, 30, 15, accent)
    dot(128, 118, 11f, onAccent)
}

internal fun Paper.pairing() = with(colors) {
    tilt(-10, 67, 77) {
        phone(29, 19, 76, 121)
        rect(40, 38, 54, 34, 8, fold)
        dot(53, 55, 9f, accent)
        volcano(53, 55, 12)
        rect(66, 49, 21, 4, 2, mid)
        rect(66, 57, 14, 4, 2, edge)
        tiles(42, 83, 14, 5)
    }
    tilt(5, 101, 98) {
        path(
            "M65 79H132Q148 79 148 95V103Q148 118 134 118H89L72 130Q68 133 69 127L70 118H64Q51 118 51 103V94Q51 79 65 79Z",
            mid
        )
        path(
            "M65 75H132Q148 75 148 91V99Q148 114 134 114H89L72 126Q68 129 69 123L70 114H64Q51 114 51 99V90Q51 75 65 75Z",
            accent
        )
        repeat(6) {
            val start = it * 0.085f
            val fill = progress(start, start + 0.22f)
            val bounce = if (oneUi) 0f else fill - progress(start + 0.22f, start + 0.36f)
            dot(66 + it * 13, 95, 2f + 2.4f * fill + bounce, onAccent.copy(alpha = 0.2f + 0.8f * fill))
        }
    }
    val flash = 1f - progress(0f, 0.2f) + progress(0.2f, 0.65f)
    path("M114 54L122 41M126 63L138 58", highlight.copy(alpha = flash), 5f)
}

internal fun Paper.restart() = with(colors) {
    tilt(12, 80, 79) {
        rect(68, 26, 24, 13, 4, ink)
        rect(49, 35, 62, 96, 12, ink)
        rect(54, 40, 52, 86, 8, face)
        rect(58, 67, 44, 55, 5, accent)
        path("M84 48L64 83Q62 87 66 87H77L73 107Q72 112 76 108L97 75Q99 72 95 72H83L88 49Q88 44 84 48Z", warning)
    }
    piece(80, 80, angle = -180f * (1f - progress())) {
        path("M43 33A59 59 0 0 0 42 125M117 127A59 59 0 0 0 118 35", mid, 9f)
        path("M22 122L52 134L46 104Q45 101 42 104L22 118Q19 120 22 122Z", mid)
        path("M138 38L108 26L114 56Q115 59 118 56L138 42Q141 40 138 38Z", mid)
    }
}

/** The tick is for finishing setup. Nothing here claims the renderer has changed. */
internal fun Paper.ready() = with(colors) {
    val rise = progress(0f, 0.36f)
    val bounce = if (oneUi) 0f else rise - progress(0.36f, 0.55f)
    piece(80, 131, scale = 0.7f + rise * 0.3f + bounce * 0.05f) {
        path(
            "M17 125Q45 96 56 57Q57 53 63 53H69Q79 68 91 53H99Q104 53 105 58Q116 97 143 125Q147 131 139 131H21Q13 131 17 125Z",
            mid
        )
        path("M17 125Q45 96 56 57Q57 53 63 53H69L58 91L66 84L55 111L62 104L52 131H21Q13 131 17 125Z", highlight)
        path("M91 53H99Q104 53 105 58Q116 97 143 125H103L86 93L100 103Z", ink)
        path(
            "M56 57Q57 53 63 53H69Q79 68 91 53H99Q104 53 105 58L112 79Q104 79 98 72Q93 67 91 73L86 90Q84 94 81 90L73 69Q71 65 67 69L49 77Z",
            if (oneUi) fold else Color.White
        )
    }
    val launch = progress(0.16f, 0.42f)
    piece(80, 58, scale = launch, dy = -8 * (launch - progress(0.42f, 0.65f))) {
        path("M80 15C76 24 70 30 70 36A10 10 0 1 0 90 36C90 30 84 24 80 15Z", accent)
    }
    piece(80, 57, scale = progress(0.26f, 0.58f)) {
        star(39, 42, 12, good)
        star(124, 50, 10, accent)
        dot(108, 28, 4f, highlight)
        dot(31, 65, 4f, accent)
    }
    val tick = progress(0.4f, 0.68f)
    val overshoot = if (oneUi) 0f else tick - progress(0.68f, 0.88f)
    piece(114, 115, scale = tick + overshoot * 0.14f) {
        dot(114, 117, 29f, face)
        dot(114, 115, 28f, good)
        path("M101 115L109 123L127 105", onGood, 6f)
    }
}
