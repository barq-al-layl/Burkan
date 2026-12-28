package io.github.barqallayl.burkan.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.LocalAppStyle

/**
 * A phone, drawn in the style's own colours, whose surfaces switch one after another: the status bar, which is System
 * UI, then the home screen's icons, which are the launcher, then the keyboard. It is what Burkan does to a phone, and
 * claims nothing about what that does for it.
 *
 * Each part is drawn in the scheme's neutral tone until a line passing down the screen reaches it, and as [to] says
 * after. It plays once, about a second and a half from the screen opening, then rests on the redrawn phone; with
 * Android's animations removed, and in previews, it is drawn redrawn from the start. TalkBack hears [description],
 * where there is one, not the drawing.
 */
@Composable
fun PhoneRedraw(
    modifier: Modifier = Modifier,
    description: String? = null,
    to: PhoneLooks = PhoneLooks.all(PartLook.Vulkan),
) {
    val still = animationsRemoved()
    // Played once: coming back to the screen, or turning the phone, shows it as it ended.
    var played by rememberSaveable { mutableStateOf(still) }
    val progress = remember { Animatable(if (played) 1f else 0f) }
    LaunchedEffect(still) {
        if (still) {
            played = true
            progress.snapTo(1f)
        } else if (!played) {
            progress.animateTo(
                1f,
                tween(PHONE_REDRAW_MILLIS, delayMillis = START_DELAY_MILLIS, easing = LinearEasing),
            )
            played = true
        }
    }
    val phone: @Composable (Modifier) -> Unit = { phoneModifier ->
        PhoneDrawing(PhoneLooks.all(PartLook.OpenGL), to, phoneModifier, compact = false) { progress.value }
    }
    val spoken = if (description == null) modifier else modifier.semantics { contentDescription = description }
    if (LocalAppStyle.current == AppStyle.OneUi) {
        phone(spoken)
        return
    }
    val arrived by remember { derivedStateOf { progress.value >= SHAPE_TURNS_AT } }
    BoxWithConstraints(spoken, contentAlignment = Alignment.Center) {
        PhoneHero(
            look = if (arrived) PhoneShapes.good else PhoneShapes.notApplied,
            size = minOf(maxWidth, maxHeight),
            phone = phone,
        )
    }
}

/** Long enough for the screen's own transition to have settled first. */
private const val START_DELAY_MILLIS = 350

/** How far down the line is when the shape turns: at the last of the phone's parts. */
private const val SHAPE_TURNS_AT = 0.68f
