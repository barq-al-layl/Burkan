package io.github.barqallayl.burkan.designsystem

import android.app.Activity
import android.content.ContextWrapper
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.View
import android.view.ViewParent
import android.view.Window
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.EaseOutQuad
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.graphics.createBitmap
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.math.hypot
import kotlin.math.max

/** How a new look takes the screen over from the old. */
enum class RevealShape {
    /** A circle that grows from where the user tapped until it covers the screen. */
    Circle,

    /** A level line that runs down the screen from the top edge to the bottom. */
    Wipe,
}

/** Where on the screen the user last put a finger down: the point a circle grows from. */
class RevealOrigin {
    var onScreen: Offset? = null
}

val LocalRevealOrigin = staticCompositionLocalOf { RevealOrigin() }

/**
 * Notes where each touch inside this element starts, without taking the touch. The screens and the sheets both
 * carry it: a sheet is a window of its own, so the app's own window never sees a tap on it.
 */
fun Modifier.recordsRevealOrigin(): Modifier = composed {
    val origin = LocalRevealOrigin.current
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    onGloballyPositioned { coordinates = it }.pointerInput(origin) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            coordinates?.takeIf { it.isAttached }?.let { origin.onScreen = it.localToScreen(down.position) }
        }
    }
}

/**
 * What a change of look shares with whatever floats over the screen in a window of its own, a sheet above all, so
 * that it changes in the same circle or on the same line as the screen behind it. [ThemeReveal] provides it; a
 * [RevealParticipant] joins.
 */
class RevealScene internal constructor() {
    internal val participants = mutableListOf<RevealParticipantState>()

    /**
     * The reveals running, the oldest first. Each runs to its end, however many start after it: a change made
     * during a reveal starts one of its own over it, from the look then in place.
     */
    internal val reveals = mutableStateListOf<Reveal>()
}

/**
 * One change of look as it is revealed: in which [shape], over the screen's [boundsOnScreen], from [centreOnScreen]
 * for a circle, and how far it has got. Every window places it in its own coordinates.
 */
internal class Reveal(val shape: RevealShape, val boundsOnScreen: Rect, val centreOnScreen: Offset) {
    /** From 0 at its start to 1 once the new look covers the screen. */
    val progress = Animatable(0f)

    val animation: AnimationSpec<Float>
        get() = when (shape) {
            RevealShape.Circle -> tween(CIRCLE_MILLIS, easing = FastOutSlowInEasing)
            RevealShape.Wipe -> tween(WIPE_MILLIS, easing = EaseOutQuad)
        }

    /** The screen's bounds and the circle's centre in the coordinates of an element at [coordinates] of [size]. */
    fun placedIn(coordinates: LayoutCoordinates?, size: Size): Pair<Rect, Offset> {
        val placed = coordinates?.takeIf { it.isAttached && boundsOnScreen != Rect.Zero }
        val bounds = placed?.let { Rect(it.screenToLocal(boundsOnScreen.topLeft), boundsOnScreen.size) }
            ?: Rect(Offset.Zero, size)
        val centre = placed?.takeIf { centreOnScreen != Offset.Unspecified }?.screenToLocal(centreOnScreen)
            ?: bounds.center
        return bounds to centre
    }
}

/**
 * The part of [bounds] that already shows the new look when the wipe is [progress] of the way through: everything
 * above a level line that runs from the top edge to the bottom.
 */
internal fun revealedRect(progress: Float, bounds: Rect): Rect =
    Rect(bounds.left, bounds.top, bounds.right, bounds.top + bounds.height * progress)

/** How far a circle from [centre] has to grow to cover [bounds]: as far as the corner furthest from it. */
internal fun revealRadius(centre: Offset, bounds: Rect): Float =
    hypot(max(centre.x - bounds.left, bounds.right - centre.x), max(centre.y - bounds.top, bounds.bottom - centre.y))

/** Draws [block] clipped to [rect], or to everything outside it when [outside]. */
private fun DrawScope.clippedTo(rect: Rect, outside: Boolean = false, block: DrawScope.() -> Unit) =
    clipRect(rect.left, rect.top, rect.right, rect.bottom, if (outside) ClipOp.Difference else ClipOp.Intersect, block)

/**
 * Draws [block] clipped to the part of the screen's [bounds] that a reveal of [shape] has shown at [progress], or to
 * the part it has not when [outside]. A circle grows from [centre]. Both are in this element's own coordinates.
 */
private fun DrawScope.clippedToRevealed(
    shape: RevealShape,
    progress: Float,
    bounds: Rect,
    centre: Offset,
    outside: Boolean = false,
    block: DrawScope.() -> Unit,
) = when (shape) {
    RevealShape.Wipe -> clippedTo(revealedRect(progress, bounds), outside, block)
    RevealShape.Circle -> {
        val hole = Path().apply { addOval(Rect(centre, revealRadius(centre, bounds) * progress)) }
        clipPath(hole, if (outside) ClipOp.Difference else ClipOp.Intersect, block)
    }
}

/**
 * Draws the looks not yet revealed: outside what the newest of [reveals] has shown, the look it is revealed from,
 * which [drawOld] draws; outside what the one before it has shown as well, the look that one is revealed from; and
 * so on down to the oldest. Each reveal is placed in this element's own coordinates by [placed].
 */
private fun DrawScope.drawUnrevealed(
    reveals: List<Reveal>,
    placed: (Reveal) -> Pair<Rect, Offset>,
    index: Int = reveals.lastIndex,
    drawOld: DrawScope.(Reveal) -> Unit,
) {
    if (index < 0) return
    val reveal = reveals[index]
    val (bounds, centre) = placed(reveal)
    clippedToRevealed(reveal.shape, reveal.progress.value, bounds, centre, outside = true) {
        drawOld(reveal)
        drawUnrevealed(reveals, placed, index - 1, drawOld)
    }
}

internal class RevealParticipantState(val layer: GraphicsLayer) {
    /** For each reveal running, a picture of the look it is revealed from. */
    val old = mutableStateMapOf<Reveal, ImageBitmap>()

    /**
     * Takes that picture; the participant, which knows its own window, says how. With [entire], of the look in
     * place as the element draws it, without the reveals running over it.
     */
    var picture: suspend (entire: Boolean) -> ImageBitmap? = { null }
}

val LocalRevealScene = staticCompositionLocalOf<RevealScene?> { null }

/**
 * Whether a new look has been asked for and is not yet shown: the short while in which the old one is pictured.
 * A control that asked for it keeps its own state as it was until this is over, so that the picture is of the old
 * look entire, and the control changes with everything else as the reveal reaches it. See [heldUntilRevealed].
 */
val LocalRevealPending = compositionLocalOf { false }

/**
 * [value] as a control that changes the app's look should show it: the old one until the reveal that shows the new
 * look has begun, then the new. Shown at once, the control would be part way through turning itself on when the
 * old look is pictured, and would be seen to stop there in the part not yet revealed.
 *
 * The control and [ThemeReveal] hear of a change separately, a frame or two apart and in either order. So a change
 * is first held for [NOTICE_MILLIS], which is long enough for a reveal to say it is coming, and shown then if none
 * does: a choice that changes nothing to look at, as the system's theme does when it is already the one in use.
 */
@Composable
fun <T> heldUntilRevealed(value: T): T {
    val pending = LocalRevealPending.current
    var shown by remember { mutableStateOf(value) }
    val waited = remember { booleanArrayOf(false) }
    LaunchedEffect(value, pending) {
        when {
            shown == value -> waited[0] = false
            pending -> waited[0] = true
            waited[0] -> {
                waited[0] = false
                shown = value
            }

            else -> {
                delay(NOTICE_MILLIS)
                shown = value
            }
        }
    }
    return shown
}

private const val NOTICE_MILLIS = 48L

/**
 * Shows [content] for [target], and when [target] changes, reveals the new look in the shape [shapeOf] gives for
 * that change: a circle that grows from where the user tapped until it covers the screen, or a level line that
 * runs down the screen from the top edge to the bottom.
 *
 * The content is drawn through a layer so that a picture of it can be taken. On a change the picture of the old
 * look is laid over the content, the content switches at once underneath, and the picture is cut away as the
 * reveal runs. Nothing is cross-faded: where the reveal has been is the new look, elsewhere the old. A change made
 * while a reveal is running starts its own over it, and the first runs on to its end underneath.
 */
@Composable
fun <T> ThemeReveal(
    target: T,
    shapeOf: (from: T, to: T) -> RevealShape = { _, _ -> RevealShape.Wipe },
    content: @Composable (applied: T) -> Unit,
) {
    var applied by remember { mutableStateOf(target) }
    // For each reveal running, a picture of the look it is revealed from.
    val old = remember { mutableStateMapOf<Reveal, ImageBitmap>() }
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val layer = rememberGraphicsLayer()
    val origin = LocalRevealOrigin.current
    val scene = remember { RevealScene() }
    val view = LocalView.current
    // A reveal runs in this scope and not in the effect below, so that the next change does not stop it: it runs on
    // to its end under the next one.
    val scope = rememberCoroutineScope()

    LaunchedEffect(target) {
        // A change taken back before its own reveal began: the look is already this one, or on its way to it.
        if (target == applied) return@LaunchedEffect
        // The old look is pictured straight away, so the change answers the tap. That only works because nothing
        // is moving yet: the control that was tapped draws no ripple and holds its own change back until the
        // reveal begins ([heldUntilRevealed]). Anything caught half way would be seen to stop there in the picture.
        // While a reveal is running, the screen is part one look and part another, and that reveal goes on under
        // the new one. So the new one is revealed from the look in place, entire, as the content draws it: at
        // once, where a copy of the window comes a few frames late and would set the running reveal back.
        val entire = scene.reveals.isNotEmpty()
        val picture = if (entire) layer.picture() else pictureOf(view, coordinates, layer)
        // Whatever floats over the screen is pictured as it is now too, before anything changes under it.
        val pictures = scene.participants.toList().map { participant -> participant to participant.picture(entire) }
        val box = coordinates?.takeIf { it.isAttached }
        val bounds = box?.let {
            Rect(it.localToScreen(Offset.Zero), Size(it.size.width.toFloat(), it.size.height.toFloat()))
        }
        // From the tap, or from the middle of the screen when there was none to go by.
        val centre = origin.onScreen ?: bounds?.center ?: Offset.Unspecified
        val reveal = Reveal(shapeOf(applied, target), bounds ?: Rect.Zero, centre)
        picture?.let { old[reveal] = it }
        pictures.forEach { (participant, itsPicture) -> itsPicture?.let { participant.old[reveal] = it } }
        scene.reveals += reveal
        applied = target
        scope.launch {
            reveal.progress.animateTo(1f, reveal.animation)
            // Already over with a newer one that covered the screen before it, as a wipe can: it is the shorter.
            if (reveal !in scene.reveals) return@launch
            // Covering the screen, it hides every reveal older than itself as well: they are over with it.
            val over = scene.reveals.takeWhile { it != reveal } + reveal
            scene.reveals -= over.toSet()
            over.forEach { done ->
                old -= done
                scene.participants.forEach { it.old -= done }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coordinates = it },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    layer.record { this@drawWithContent.drawContent() }
                    drawLayer(layer)
                },
        ) {
            CompositionLocalProvider(
                LocalRevealScene provides scene,
                LocalRevealPending provides (target != applied),
            ) { content(applied) }
        }
        if (scene.reveals.isNotEmpty()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawUnrevealed(scene.reveals, placed = { it.placedIn(coordinates, size) }) { reveal ->
                    old[reveal]?.let { drawImage(it) }
                }
            }
        }
    }
}

/**
 * Something in a window of its own that changes with the look in the same circle or on the same line as the
 * screen: where the reveal has been its new look, elsewhere a picture of the old one. The circle and the line are
 * the screen's, placed in this element's own coordinates, so a sheet at the bottom changes as the reveal reaches it.
 * The picture is held to the bottom edge, where a sheet stands, in case the new look is a different height.
 */
@Composable
fun RevealParticipant(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val scene = LocalRevealScene.current
    if (scene == null) {
        Box(modifier = modifier) { content() }
        return
    }
    val layer = rememberGraphicsLayer()
    val state = remember(layer) { RevealParticipantState(layer) }
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val view = LocalView.current
    state.picture = { entire -> if (entire) layer.picture() else pictureOf(view, coordinates, layer) }
    DisposableEffect(scene, state) {
        scene.participants += state
        onDispose { scene.participants -= state }
    }
    Box(
        modifier = modifier
            .onGloballyPositioned { coordinates = it }
            .drawWithContent {
                layer.record { this@drawWithContent.drawContent() }
                val reveals = scene.reveals
                if (reveals.isEmpty()) {
                    drawLayer(layer)
                    return@drawWithContent
                }
                val placed = { reveal: Reveal -> reveal.placedIn(coordinates, size) }
                val newest = reveals.last()
                val (bounds, centre) = placed(newest)
                clippedToRevealed(newest.shape, newest.progress.value, bounds, centre) { drawLayer(layer) }
                drawUnrevealed(reveals, placed) { reveal ->
                    val picture = state.old[reveal]
                    // Opened after this reveal began: it has only the look in place to show.
                    if (picture == null) {
                        drawLayer(layer)
                        return@drawUnrevealed
                    }
                    // A picture of the window also holds whatever of the window shows around this element: the
                    // dimming behind a sheet, at its corners and margins. Only the part of it where the element
                    // itself is drawn is kept, or that dimming would be laid on twice.
                    drawIntoCanvas { canvas ->
                        val whole = Rect(Offset.Zero, size)
                        canvas.saveLayer(whole, Paint())
                        drawImage(picture, topLeft = Offset(0f, size.height - picture.height))
                        canvas.saveLayer(whole, Paint().apply { blendMode = BlendMode.DstIn })
                        drawLayer(layer)
                        canvas.restore()
                        canvas.restore()
                    }
                }
            },
    ) {
        content()
    }
}

/** How long a circle takes to cover the screen, and a wipe to run down it. */
private const val CIRCLE_MILLIS = 550
private const val WIPE_MILLIS = 500

/**
 * A picture of what is on the screen now within [coordinates], for the old look to be shown from.
 *
 * It is copied from the window, so it is exactly the frame the user is looking at. Drawing the layer again into a
 * bitmap is not the same thing: a ripple is animated by the system's render thread, and drawn again anywhere else
 * it starts over, so the tap that changed the theme was pictured with its ripple back at the beginning. The layer
 * is still the fallback where there is no window to copy from, as in a preview.
 */
private suspend fun pictureOf(view: View, coordinates: LayoutCoordinates?, layer: GraphicsLayer): ImageBitmap? {
    val bounds = coordinates?.takeIf { it.isAttached }?.boundsInWindow()
    val window = view.hostWindow()
    if (bounds != null && window != null && bounds.width >= 1f && bounds.height >= 1f) {
        copyFromWindow(window, bounds)?.let { return it }
    }
    return layer.picture()
}

/** A picture of what this layer last drew, if it has drawn anything. */
private suspend fun GraphicsLayer.picture(): ImageBitmap? =
    if (size.width > 0 && size.height > 0) toImageBitmap() else null

private suspend fun copyFromWindow(window: Window, bounds: Rect): ImageBitmap? =
    suspendCancellableCoroutine { continuation ->
        val bitmap = createBitmap(bounds.width.toInt(), bounds.height.toInt())
        val source = android.graphics.Rect(
            bounds.left.toInt(),
            bounds.top.toInt(),
            bounds.left.toInt() + bitmap.width,
            bounds.top.toInt() + bitmap.height,
        )
        try {
            PixelCopy.request(
                window,
                source,
                bitmap,
                { result -> continuation.resume(bitmap.asImageBitmap().takeIf { result == PixelCopy.SUCCESS }) },
                Handler(Looper.getMainLooper()),
            )
        } catch (_: IllegalArgumentException) {
            // The window has no surface yet, or has lost it.
            continuation.resume(null)
        }
    }

/** The window this view is drawn in: a sheet's or a dialog's own when it is in one, the activity's otherwise. */
private fun View.hostWindow(): Window? {
    var ancestor: ViewParent? = parent
    if (this is DialogWindowProvider) return window
    while (ancestor != null) {
        if (ancestor is DialogWindowProvider) return ancestor.window
        ancestor = ancestor.parent
    }
    var holder = context
    while (holder is ContextWrapper) {
        if (holder is Activity) return holder.window
        holder = holder.baseContext
    }
    return null
}
