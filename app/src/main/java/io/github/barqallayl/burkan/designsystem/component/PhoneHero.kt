package io.github.barqallayl.burkan.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.graphics.shapes.RoundedPolygon
import io.github.barqallayl.burkan.designsystem.burkanStatusColors

@Immutable
data class ShapeLook(val shape: RoundedPolygon, val color: Color)

object PhoneShapes {
    val good: ShapeLook
        @Composable @ReadOnlyComposable
        get() = ShapeLook(MaterialShapes.Cookie12Sided, burkanStatusColors.goodContainer)

    val notApplied: ShapeLook
        @Composable @ReadOnlyComposable
        get() = ShapeLook(MaterialShapes.Cookie6Sided, MaterialTheme.colorScheme.surfaceContainerHigh)

    val busy: ShapeLook
        @Composable @ReadOnlyComposable
        get() = ShapeLook(MaterialShapes.Circle, MaterialTheme.colorScheme.surfaceContainerHigh)
}

/**
 * The drawn [phone] on a shape that morphs as [look] changes. [around] is drawn in the room [shapeScale] leaves; the
 * phone keeps its size.
 */
@Composable
fun PhoneHero(
    look: ShapeLook,
    size: Dp,
    modifier: Modifier = Modifier,
    shapeScale: () -> Float = { 1f },
    around: @Composable () -> Unit = {},
    phone: @Composable (Modifier) -> Unit,
) {
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        around()
        MorphingShape(
            look.shape,
            look.color,
            Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = shapeScale()
                    scaleY = shapeScale()
                },
        )
        phone(
            Modifier
                .fillMaxWidth()
                .height(size * PHONE_SHARE),
        )
    }
}

private const val PHONE_SHARE = 112f / 184f
