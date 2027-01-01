package io.github.barqallayl.burkan.feature.status.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import io.github.barqallayl.burkan.designsystem.component.BurkanIconBadge
import io.github.barqallayl.burkan.designsystem.component.Tone

/**
 * One UI's own colours for a state: green for what is as it should be, orange for what needs attention. They are
 * fixed, whatever accent the user has chosen, so a state never reads as a mere highlight.
 */
internal val StatusGreen = Color(0xFF2DB84D)
internal val StatusOrange = Color(0xFFFF9A0A)

/** Green as a title's colour: deeper on a light card, so it is still read easily. */
internal val statusGreenText: Color
    @Composable
    @ReadOnlyComposable
    get() = if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) Color(0xFF4CD471) else Color(0xFF1B8A3A)

/**
 * A state as One UI marks it: a solid green or orange disc with a dark glyph. A state that is neither, unknown or
 * still being read, keeps the quiet grey badge. The glyph differs with the state too: never colour alone.
 */
@Composable
internal fun StatusMark(icon: ImageVector, tone: Tone, size: Dp) {
    val fill = when (tone) {
        Tone.Good -> StatusGreen
        Tone.HeldUp, Tone.Bad -> StatusOrange
        Tone.Neutral, Tone.Accent -> null
    }
    if (fill == null) {
        BurkanIconBadge(icon, tone = Tone.Neutral, size = size)
        return
    }
    Box(
        modifier = Modifier
            .size(size)
            .background(fill, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(size * MARK_GLYPH_SHARE), tint = MarkGlyph)
    }
}

internal const val MARK_GLYPH_SHARE = 0.6f
private val MarkGlyph = Color(0xFF10131A)
