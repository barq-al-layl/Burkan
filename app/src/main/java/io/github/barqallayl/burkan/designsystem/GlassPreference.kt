package io.github.barqallayl.burkan.designsystem

import android.content.BroadcastReceiver
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

/**
 * Whether the app's glass blurs, as the phone would have it: not in battery saver, where a blur redrawn on every
 * frame of a scroll is work the phone has been asked to save, and not when One UI's "Reduce transparency and blur"
 * (Accessibility › Vision enhancements) is on, which asks for what is behind a surface not to show through it.
 * Without its blur the glass is the all but solid wash it also is in previews and on a phone that cannot blur.
 *
 * Android's own word on blur, `WindowInfo.isCrossWindowBlurEnabled`, is not taken: it is about blur between windows,
 * which the Galaxy S23 is not built for, so there it is false all the time and would take the glass away for good.
 */
@Composable
fun rememberGlassBlurs(): Boolean {
    val context = LocalContext.current
    val power = remember(context) { context.getSystemService(PowerManager::class.java) }
    var batterySaver by remember { mutableStateOf(power.isPowerSaveMode) }
    val resolver = context.contentResolver
    var reducedTransparency by remember { mutableStateOf(reducesTransparency(resolver)) }
    DisposableEffect(resolver) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reducedTransparency = reducesTransparency(resolver)
            }
        }
        resolver.registerContentObserver(Settings.Global.getUriFor(REDUCE_TRANSPARENCY), false, observer)
        reducedTransparency = reducesTransparency(resolver)
        onDispose { resolver.unregisterContentObserver(observer) }
    }
    DisposableEffect(context, power) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                batterySaver = power.isPowerSaveMode
            }
        }
        // Android's own broadcast, which a receiver that takes none from other apps still hears.
        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        // It may have changed between the first read and the receiver being in place.
        batterySaver = power.isPowerSaveMode
        onDispose { context.unregisterReceiver(receiver) }
    }
    return glassBlurs(batterySaver = batterySaver, reducedTransparency = reducedTransparency)
}

/** The rule itself: glass blurs unless the phone is saving battery or has been asked for less transparency. */
internal fun glassBlurs(batterySaver: Boolean, reducedTransparency: Boolean): Boolean =
    !batterySaver && !reducedTransparency

/**
 * Whether One UI's "Reduce transparency and blur" is on. Samsung's own key, seen on a Galaxy S23 under One UI 9: 1
 * while the switch is on, and absent until it has first been turned on. A phone that will not let the app read it
 * is taken to want the glass as it is.
 */
private fun reducesTransparency(resolver: ContentResolver): Boolean = try {
    Settings.Global.getInt(resolver, REDUCE_TRANSPARENCY, 0) == 1
} catch (_: SecurityException) {
    false
}

private const val REDUCE_TRANSPARENCY = "accessibility_reduce_transparency"
