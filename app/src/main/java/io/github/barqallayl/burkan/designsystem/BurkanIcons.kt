package io.github.barqallayl.burkan.designsystem

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.outlined.Arrow_back
import com.composables.icons.materialsymbols.outlined.Arrow_outward
import com.composables.icons.materialsymbols.outlined.Chevron_left
import com.composables.icons.materialsymbols.outlined.Chevron_right
import com.composables.icons.materialsymbols.outlined.Undo

/**
 * The app's icons that point, each turned round in a right-to-left layout by itself.
 *
 * Material Symbols has no mirrored copies of its own, so each is made once here and drawn from here wherever it is
 * used: the flip is the icon's, not something each place it is drawn has to remember. Every other icon is
 * `MaterialSymbols.Outlined.*`, used as it is.
 */
object BurkanIcons {

    /** Back, on a bar: points to the start. */
    val Back: ImageVector by lazy { MaterialSymbols.Outlined.Arrow_back.autoMirrored() }

    /** One UI's back, a chevron to the start. */
    val Previous: ImageVector by lazy { MaterialSymbols.Outlined.Chevron_left.autoMirrored() }

    /** A row's chevron to what it opens. */
    val Next: ImageVector by lazy { MaterialSymbols.Outlined.Chevron_right.autoMirrored() }

    /** A row's arrow out of the app, to a page in the browser: it points away, past the end. */
    val OpensOutside: ImageVector by lazy { MaterialSymbols.Outlined.Arrow_outward.autoMirrored() }

    /** Going back on something done: OpenGL again. */
    val Undo: ImageVector by lazy { MaterialSymbols.Outlined.Undo.autoMirrored() }
}

/**
 * This icon with [ImageVector.autoMirror] on, which is all an icon set's own `AutoMirrored` icons are: a copy with
 * every group and path, the same name, size, viewport and tint. Each call builds a new vector, so call it once, as
 * [BurkanIcons] does, never while composing.
 */
private fun ImageVector.autoMirrored(): ImageVector {
    if (autoMirror) return this
    val builder = ImageVector.Builder(
        name = name,
        defaultWidth = defaultWidth,
        defaultHeight = defaultHeight,
        viewportWidth = viewportWidth,
        viewportHeight = viewportHeight,
        tintColor = tintColor,
        tintBlendMode = tintBlendMode,
        autoMirror = true,
    )
    builder.addChildren(root)
    return builder.build()
}

/** Adds [group]'s children to the group being built: paths as they are, groups with their transforms and clips. */
private fun ImageVector.Builder.addChildren(group: VectorGroup) {
    for (node in group) {
        when (node) {
            is VectorPath -> addPath(
                pathData = node.pathData,
                pathFillType = node.pathFillType,
                name = node.name,
                fill = node.fill,
                fillAlpha = node.fillAlpha,
                stroke = node.stroke,
                strokeAlpha = node.strokeAlpha,
                strokeLineWidth = node.strokeLineWidth,
                strokeLineCap = node.strokeLineCap,
                strokeLineJoin = node.strokeLineJoin,
                strokeLineMiter = node.strokeLineMiter,
                trimPathStart = node.trimPathStart,
                trimPathEnd = node.trimPathEnd,
                trimPathOffset = node.trimPathOffset,
            )

            is VectorGroup -> {
                addGroup(
                    name = node.name,
                    rotate = node.rotation,
                    pivotX = node.pivotX,
                    pivotY = node.pivotY,
                    scaleX = node.scaleX,
                    scaleY = node.scaleY,
                    translationX = node.translationX,
                    translationY = node.translationY,
                    clipPathData = node.clipPathData,
                )
                addChildren(node)
                clearGroup()
            }
        }
    }
}
