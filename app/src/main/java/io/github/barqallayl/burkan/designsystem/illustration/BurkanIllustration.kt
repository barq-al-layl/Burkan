package io.github.barqallayl.burkan.designsystem.illustration

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.LocalAppStyle
import io.github.barqallayl.burkan.designsystem.burkanStatusColors
import io.github.barqallayl.burkan.designsystem.component.animationsRemoved
import kotlinx.coroutines.delay

/**
 * A picture adds no instruction of its own. The heading and message carry the whole meaning. [margin] is the empty
 * part of the 160-unit square beside Material's drawing, for those that stand in line with text.
 */
internal enum class Illustration(val motion: PictureMotion = PictureMotion.Quiet, val margin: Int = 0) {
    History,
    Search,
    Apps,
    Libraries,
    Unreadable,
    Unavailable,
    Notifications(PictureMotion.Prompt, margin = 5),
    DeveloperOptions(PictureMotion.Prompt, margin = 22),
    Wireless(PictureMotion.Prompt, margin = 5),
    Pair(PictureMotion.Prompt, margin = 11),
    KeepPaired(PictureMotion.Prompt, margin = 20),
    Restart(PictureMotion.Prompt, margin = 16),
    Ready(PictureMotion.Event, margin = 5),
}

internal enum class PictureMotion(val millis: Int, val plays: Int) {
    Quiet(1450, 1),
    Prompt(1400, 3),
    Event(1650, 1),
}

/** Keep room for the instructions and the way through Settings on short screens and at large text sizes. */
@Composable
internal fun illustrationSize(regular: Dp, compact: Dp): Dp {
    val density = LocalDensity.current
    val height = with(density) { LocalWindowInfo.current.containerSize.height.toDp() }
    return when {
        height < 680.dp || density.fontScale >= 1.3f -> compact
        LocalAppStyle.current == AppStyle.OneUi -> regular * 0.91f
        else -> regular
    }
}

/**
 * Each style has its own drawing of the same subject. [inLine] moves it to the start of its square, for a page whose
 * heading starts under it.
 */
@Composable
internal fun BurkanIllustration(
    picture: Illustration,
    size: Dp,
    modifier: Modifier = Modifier,
    inLine: Boolean = false,
) {
    val oneUi = LocalAppStyle.current == AppStyle.OneUi
    val scheme = MaterialTheme.colorScheme
    val status = burkanStatusColors
    val draw: Paper.() -> Unit = remember(picture, oneUi, scheme, status) {
        if (oneUi) {
            val tile = OneUiTile(picture, dark = scheme.surface.luminance() < 0.5f)
            ({ oneUi(picture, tile) })
        } else {
            val tones = MaterialTones(scheme, status, good = picture == Illustration.Ready)
            ({ material(picture, tones) })
        }
    }
    val paths = remember(picture, oneUi) { mutableMapOf<String, Path>() }
    val clock = rememberPictureClock(picture)
    Canvas(modifier.size(size)) {
        val margin = if (!inLine) {
            0
        } else if (oneUi) {
            ONE_UI_MARGIN
        } else {
            picture.margin
        }
        scale(this.size.minDimension / 160f, pivot = Offset.Zero) {
            translate(left = (if (layoutDirection == LayoutDirection.Rtl) margin else -margin).toFloat()) {
                Paper(this, paths, clock.value).draw()
            }
        }
    }
}

/** Only the drawing reads the clock. A stopped or restored picture stays on its last frame. */
@Composable
internal fun rememberPictureClock(picture: Illustration): Animatable<Float, AnimationVector1D> {
    val still = animationsRemoved()
    val motion = picture.motion
    var played by rememberSaveable(picture) { mutableStateOf(still) }
    val clock = remember(picture) { Animatable(if (played) 1f else 0f) }
    LaunchedEffect(picture, still) {
        if (still) {
            played = true
            clock.snapTo(1f)
        } else if (!played) {
            played = true
            repeat(motion.plays) { play ->
                if (play > 0) {
                    delay(PROMPT_INTERVAL - motion.millis)
                    clock.snapTo(0f)
                }
                clock.animateTo(1f, tween(motion.millis, easing = LinearEasing))
            }
        }
    }
    return clock
}

private const val PROMPT_INTERVAL = 2500L
