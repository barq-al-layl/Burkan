package io.github.barqallayl.burkan.designsystem.component

import androidx.compose.material3.SheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

/**
 * How one opening of a sheet ends: once. The first [close] counts, so a second tap while the sheet is on its way does
 * nothing. What was chosen is done even when a tap outside or Back finishes the slide in the button's place.
 */
@Stable
internal class SheetExit(
    private val state: SheetState,
    private val scope: CoroutineScope,
    private val onDismiss: () -> Unit,
) {
    private var chosen: (() -> Unit)? = null
    private var gone = false

    /**
     * The sheet's gestures are off meanwhile: Material takes any touch on a moving sheet for a drag, so a second tap
     * would catch the sheet and hold it open.
     */
    var isClosing by mutableStateOf(false)
        private set

    fun close(then: () -> Unit) {
        if (isClosing || gone) return
        isClosing = true
        chosen = then
        scope.launch {
            while (!hidden()) withFrameNanos { }
            finish()
        }
    }

    /** False when something else took hold of the sheet on its way, and it has to be sent off again. */
    private suspend fun hidden(): Boolean = try {
        state.hide()
        true
    } catch (_: CancellationException) {
        // Thrown for the slide that was cut short, or because this coroutine is: only the first is to be put right.
        currentCoroutineContext().ensureActive()
        false
    }

    fun onDismissRequest() = finish()

    private fun finish() {
        if (gone) return
        gone = true
        (chosen ?: onDismiss)()
    }
}

@Composable
internal fun rememberSheetExit(state: SheetState, onDismiss: () -> Unit): SheetExit {
    val scope = rememberCoroutineScope()
    val dismiss by rememberUpdatedState(onDismiss)
    return remember(state, scope) { SheetExit(state, scope) { dismiss() } }
}
