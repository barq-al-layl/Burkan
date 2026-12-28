package io.github.barqallayl.burkan.designsystem.illustration

/** The clock lands on an unwritten log and its minute hand catches up. */
internal fun Paper.history() = with(colors) {
    tilt(-10, 69, 81) {
        rect(33, 32, 79, 105, 12, mid)
        rect(37, 32, 78, 101, 11, edge)
        rect(39, 30, 77, 100, 10, face)
        path("M39 55V40Q39 30 49 30H106Q116 30 116 40V55Z", accent)
        rect(39, 51, 77, 4, 0, highlight)
        repeat(3) {
            dot(54 + 23 * it, 39, 5f, onAccent)
            rect(51 + 23 * it, 22, 6, 19, 3, ink)
        }
        rect(50, 67, 39, 6, 3, edge)
        rect(50, 81, 50, 5, 3, fold)
        rect(50, 94, 27, 5, 3, fold)
        path("M46 130H63V142L55 137L46 142Z", accent)
    }
    val left = 1f - progress()
    piece(113, 108, scale = 1f - 0.23f * left, dy = -14f * left) {
        dot(113, 108, 30f, ink)
        dot(113, 108, 24f, page)
        repeat(4) { piece(113, 108, 90f * it) { rect(112, 87, 3, 4, 2, edge) } }
        piece(113, 108, -115f * left) { path("M113 108V95", mid, 4.8f) }
        path("M113 108L123 114", accent, 4.8f)
        dot(113, 108, 3.4f, ink)
    }
    star(133, 49, 8, highlight)
}

internal fun Paper.search() = with(colors) {
    tilt(-10, 67, 70) {
        rect(24, 33, 88, 89, 18, edge)
        rect(26, 29, 88, 89, 18, face)
        val tiles = listOf(accent, fold, edge, edge, fold, accent, fold, highlight, edge)
        tiles.forEachIndexed { n, tone -> rect(37 + n % 3 * 24, 40 + n / 3 * 24, 18, 18, 6, tone) }
    }
    val across = 1f - progress(end = 0.6f)
    val down = 1f - progress(start = 0.45f)
    piece(97, 89, angle = -14f * across, dx = -33f * across, dy = -22f * down) {
        path("M113 106L140 133", ink, 15f)
        path("M126 119L139 132", accent, 14f)
        dot(97, 89, 35f, ink)
        dot(97, 89, 28f, page)
        rect(83, 75, 28, 28, 9, highlight)
        volcano(97, 89, 18, glass)
        path("M77 84Q79 76 86 72", face, 3.3f)
    }
    star(127, 38, 10, accent)
    dot(136, 51, 3f, highlight)
}

internal fun Paper.apps() = with(colors) {
    path("M29 72L78 54L131 71L81 96Z", ink)
    path("M30 72L16 55L59 39L78 55Z", edge)
    path("M78 55L98 40L143 56L131 71Z", fold)
    val left = 1f - progress()
    piece(89, 35, -23f * left, dx = -8f * left, dy = 24f * left) {
        tilt(13, 89, 40) {
            rect(71, 20, 36, 37, 10, mid)
            rect(71, 17, 36, 36, 10, accent)
            volcano(89, 35, 23)
        }
    }
    tilt(-19, 47, 38) { rect(36, 28, 20, 20, 6, highlight) }
    star(62, 19, 6, mid)
    dot(121, 36, 4f, edge)
    path("M29 72L82 91V142L36 125Q29 122 29 116Z", mid)
    path("M82 91L131 71V115Q131 123 124 125L82 142Z", edge)
    path("M29 72L82 91L63 110Q60 113 56 111L15 95Q11 93 14 90Z", face)
    path("M82 91L131 71L146 89Q149 92 145 94L104 111Q100 113 97 109Z", page)
    path("M44 116L59 122", fold, 4f)
}

internal fun Paper.libraries() = with(colors) {
    tilt(-4, 80, 100) {
        rect(22, 97, 109, 33, 10, ink)
        rect(34, 103, 99, 20, 7, page)
        rect(43, 111, 90, 3, 2, fold)
        rect(40, 68, 101, 30, 9, edge)
        rect(29, 68, 98, 30, 8, accent)
        rect(38, 74, 91, 18, 6, face)
        rect(48, 81, 79, 3, 2, fold)
    }
    tilt(-13, 77, 55) {
        rect(24, 31, 103, 36, 12, mid)
        rect(33, 37, 95, 24, 9, face)
        rect(42, 47, 85, 4, 2, fold)
        piece(94, 46, scale = 0.4f + 0.6f * progress()) {
            path("M84 46H104V88L94 80L84 88Z", accent)
            volcano(94, 60, 13)
        }
    }
    star(135, 26, 9, highlight)
    dot(120, 20, 3f, edge)
}

internal fun Paper.unreadable() = with(colors) {
    val left = 1f - progress()
    piece(55, 80, 7f * left, dx = 6f * left) {
        tilt(-7, 54, 81) {
            path("M68 30H39Q29 30 29 40V125Q29 134 39 134H60L71 103L53 87L70 64L58 52Z", edge)
            path("M74 24H44Q34 24 34 34V119Q34 129 44 129H66L78 100L60 84L77 61L65 49Z", face)
            rect(46, 36, 17, 8, 3, accent)
            rect(44, 68, 17, 5, 3, edge)
            rect(44, 79, 11, 5, 3, fold)
            rect(44, 99, 20, 5, 3, fold)
        }
    }
    piece(108, 84, -7f * left, dx = -6f * left) {
        tilt(7, 108, 84) {
            path("M99 33H116L136 54V125Q136 135 126 135H90L103 106L86 90L104 65L91 53Z", mid)
            path("M92 28H112L132 48V120Q132 130 122 130H83L95 101L77 85L94 62L82 50Z", page)
            path("M112 28V42Q112 48 118 48H132Z", edge)
            rect(103, 59, 19, 5, 3, edge)
            rect(96, 72, 26, 5, 3, fold)
            rect(104, 85, 18, 5, 3, fold)
        }
    }
    dot(119, 115, 24f, warning)
    path("M119 103V116", onWarning, 6f)
    dot(119, 125, 3.4f, onWarning)
}

internal fun Paper.unavailable() = with(colors) {
    tilt(9, 81, 81) {
        rect(31, 25, 95, 104, 15, mid)
        rect(40, 31, 79, 94, 10, edge)
    }
    tilt(-8, 75, 80) {
        rect(24, 35, 98, 99, 14, edge)
        rect(24, 31, 98, 99, 14, face)
        listOf(accent, highlight, mid).forEachIndexed { n, tone ->
            rect(35, 43 + n * 27, 21, 21, 7, tone)
            rect(64, 46 + n * 27, if (n == 2) 25 else 42, 6, 3, edge)
            rect(64, 56 + n * 27, 22, 4, 2, fold)
        }
    }
    val left = 1f - progress()
    piece(114, 113, scale = 1f - 0.23f * left, dy = -14f * left) {
        path("M106 81Q113 69 121 81L148 124Q155 137 140 137H87Q73 137 80 124Z", warning)
        path("M114 96V112", onWarning, 7f)
        dot(114, 124, 4f, onWarning)
    }
}
