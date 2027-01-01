package io.github.barqallayl.burkan.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/**
 * This value, or while it is null the last one that was not: what a part on its way out still shows. A notice shown
 * while there is something to say is composed for the whole of its exit, by then with nothing, and would go blank before
 * it had gone.
 */
@Composable
fun <T : Any> T?.orLastShown(): T? {
    val last = remember { LastShown<T>() }
    if (this != null) last.value = this
    return this ?: last.value
}

/** Not state: it changes only in a composition that is reading the value already, and is never a reason for another. */
private class LastShown<T : Any> {
    var value: T? = null
}
