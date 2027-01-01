package io.github.barqallayl.burkan.designsystem

import android.content.ContentResolver
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect

/**
 * What [read] makes of [name], one of the phone's own settings (`Settings.Global`), kept current as it is changed.
 *
 * It is also read each time the app comes to the front. Android may hold back word of a change from an app that is not
 * there, and these are settings changed in another app: the user would come back to the app as it was before.
 */
@Composable
internal fun <T> rememberGlobalSetting(name: String, read: (ContentResolver) -> T): T {
    val resolver = LocalContext.current.contentResolver
    val currentRead by rememberUpdatedState(read)
    var value by remember(resolver, name) { mutableStateOf(read(resolver)) }
    DisposableEffect(resolver, name) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                value = currentRead(resolver)
            }
        }
        resolver.registerContentObserver(Settings.Global.getUriFor(name), false, observer)
        // It may have changed between the first read and the observer being in place.
        value = currentRead(resolver)
        onDispose { resolver.unregisterContentObserver(observer) }
    }
    LifecycleResumeEffect(resolver, name) {
        value = currentRead(resolver)
        onPauseOrDispose { }
    }
    return value
}
