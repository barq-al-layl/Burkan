package io.github.barqallayl.burkan.designsystem

import android.app.UiModeManager
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode

/**
 * The contrast the user has set for the phone (Accessibility, Colour and motion, Contrast), from -1, the least, through
 * 0, the standard, to 1, the most, kept current while it is changed. Android 13 has no such setting, and a preview has
 * no phone: both read the standard.
 *
 * The phone's own colour schemes follow it already; a scheme the app generates follows it by being given
 * [contrastLevel] of it.
 */
@Composable
fun rememberSystemContrast(): Float {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE || LocalInspectionMode.current) return 0f
    val context = LocalContext.current
    val uiModes = remember(context) { context.getSystemService(UiModeManager::class.java) }
    var contrast by remember(uiModes) { mutableFloatStateOf(uiModes.contrast) }
    DisposableEffect(uiModes) {
        val listener = UiModeManager.ContrastChangeListener { contrast = it }
        uiModes.addContrastChangeListener(context.mainExecutor, listener)
        // A change made while the listener was not yet there is not called back.
        contrast = uiModes.contrast
        onDispose { uiModes.removeContrastChangeListener(listener) }
    }
    return contrast
}

/**
 * The contrast level a generated scheme takes for the phone's [systemContrast]. The two share a scale, -1 to 1 with 0
 * the standard; a value outside it is held to its ends.
 */
fun contrastLevel(systemContrast: Float): Double = systemContrast.coerceIn(-1f, 1f).toDouble()
