package io.github.barqallayl.burkan.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import io.github.barqallayl.burkan.designsystem.burkanMotion

/**
 * A fill in one of Material's expressive [shape]s, in [color], with [content] centred on it. When the shape changes it
 * morphs from the old one to the new on the motion's spatial spring, and the colour changes on its effects spring,
 * so a change of state reads as the same thing changing rather than one picture replacing another. With Android's
 * animations removed, both change at once.
 */
@Composable
fun MorphingShape(
    shape: RoundedPolygon,
    color: Color,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val motion = burkanMotion
    var from by remember { mutableStateOf(shape) }
    var to by remember { mutableStateOf(shape) }
    val progress = remember { Animatable(1f) }
    LaunchedEffect(shape) {
        if (shape == to) return@LaunchedEffect
        from = to
        to = shape
        progress.snapTo(0f)
        progress.animateTo(1f, motion.move())
    }
    val morph = remember(from, to) { Morph(from, to) }
    val fill by animateColorAsState(color, motion.tint(), label = "shape colour")
    Box(
        modifier = modifier.background(fill, MorphShape(morph, progress.value)),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/** [morph] at [progress], scaled from Material's unit square to the size it is drawn at. */
internal class MorphShape(private val morph: Morph, private val progress: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = morph.toPath(progress)
        path.transform(Matrix().apply { scale(size.width, size.height) })
        return Outline.Generic(path)
    }
}
