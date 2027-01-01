package io.github.barqallayl.burkan.designsystem.component

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp

/**
 * Where a screen's snackbars show: a short word on what was just done, with the one action that takes it back.
 * Material's own in either style, in its inverse colours, so it stands apart from the screen it sits over.
 *
 * A screen has one [state], and shows its host in one place at a time: over its foot, or, while a sheet is open
 * over the screen, inside the sheet, which would otherwise hide it. Either way its edges line up with the content's,
 * at [ScreenMargin].
 */
@Composable
fun BurkanSnackbarHost(state: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(state, modifier.snackbarMargin()) { BurkanSnackbar(it) }
}

/** Material's snackbar keeps a margin of its own all round; the rest of [ScreenMargin] is added at its sides. */
@Composable
private fun Modifier.snackbarMargin(): Modifier =
    padding(horizontal = (ScreenMargin - SnackbarOwnMargin).coerceAtLeast(0.dp))

private val SnackbarOwnMargin = 12.dp

/** [data] where [BurkanSnackbarHost] would show it, for a preview: see [previewSnackbar]. */
@Composable
fun BurkanSnackbarHost(data: SnackbarData, modifier: Modifier = Modifier) {
    BurkanSnackbar(data, modifier.snackbarMargin())
}

/** One snackbar, as [BurkanSnackbarHost] shows it. */
@Composable
private fun BurkanSnackbar(data: SnackbarData, modifier: Modifier = Modifier) {
    Snackbar(data, modifier)
}

/**
 * A snackbar saying [message], with [action], that nothing answers: for a preview, which a snackbar shown through a
 * host would leave waiting for its answer after the picture is taken.
 */
fun previewSnackbar(message: String, action: String? = null): SnackbarData = object : SnackbarData {
    override val visuals = object : SnackbarVisuals {
        override val message = message
        override val actionLabel = action
        override val withDismissAction = false
        override val duration = SnackbarDuration.Indefinite
    }

    override fun performAction() = Unit

    override fun dismiss() = Unit
}
