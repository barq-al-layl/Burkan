package io.github.barqallayl.burkan.designsystem.illustration

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.LocalAppStyle
import io.github.barqallayl.burkan.designsystem.burkanStatusColors
import io.github.barqallayl.burkan.designsystem.component.animationsRemoved
import kotlinx.coroutines.delay

/** A picture adds no instruction of its own. The heading and message carry the whole meaning. */
internal enum class Illustration(val motion: PictureMotion = PictureMotion.Quiet) {
    History, Search, Apps, Libraries, Unreadable, Unavailable,
    Notifications(PictureMotion.Prompt),
    DeveloperOptions(PictureMotion.Prompt),
    Wireless(PictureMotion.Prompt),
    Pair(PictureMotion.Prompt),
    Restart(PictureMotion.Prompt),
    Ready(PictureMotion.Event),
}

internal enum class PictureMotion(val millis: Int, val plays: Int) {
    Quiet(1450, 1), Prompt(1400, 3), Event(1650, 1),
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

/** The same 160-unit drawing in both styles. Only Material sets it on a shape. */
@Composable
internal fun BurkanIllustration(picture: Illustration, size: Dp, modifier: Modifier = Modifier) {
    val oneUi = LocalAppStyle.current == AppStyle.OneUi
    val scheme = MaterialTheme.colorScheme
    val status = burkanStatusColors
    val colors = remember(scheme, status, oneUi) { PaperColors(scheme, status, oneUi) }
    val paths = remember(picture) { mutableMapOf<String, Path>() }
    val clock = rememberPictureClock(picture)
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        if (!oneUi) {
            val polygon = when (picture) {
                Illustration.History, Illustration.Wireless -> MaterialShapes.Cookie9Sided
                Illustration.Search, Illustration.Notifications, Illustration.Restart -> MaterialShapes.Square
                Illustration.Apps, Illustration.Pair -> MaterialShapes.Pentagon
                Illustration.Libraries, Illustration.Unreadable -> MaterialShapes.Cookie7Sided
                Illustration.Unavailable -> MaterialShapes.Cookie4Sided
                Illustration.DeveloperOptions -> MaterialShapes.Cookie6Sided
                Illustration.Ready -> MaterialShapes.Cookie12Sided
            }
            val backdrop = if (picture == Illustration.Ready) status.goodContainer else colors.backdrop
            val backing = if (polygon == MaterialShapes.Square) {
                Modifier.fillMaxSize(0.8f).rotate(-12f)
            } else {
                Modifier.fillMaxSize(0.86f)
            }
            Box(backing.background(backdrop, polygon.toShape()))
        }
        Canvas(Modifier.fillMaxSize()) {
            scale(this.size.minDimension / 160f, pivot = Offset.Zero) {
                Paper(this, colors, paths, clock.value).draw(picture)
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
