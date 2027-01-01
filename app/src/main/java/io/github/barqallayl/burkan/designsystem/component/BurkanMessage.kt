package io.github.barqallayl.burkan.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.barqallayl.burkan.designsystem.illustration.BurkanIllustration
import io.github.barqallayl.burkan.designsystem.illustration.Illustration
import io.github.barqallayl.burkan.designsystem.illustration.illustrationSize

/**
 * A message where content would be: nothing yet, or it could not be read. A picture, a title, a sentence
 * saying what will appear or what went wrong, and an optional way on. The screens with a list share it, so an empty
 * or failed list looks the same everywhere.
 */
@Composable
internal fun BurkanMessage(
    picture: Illustration,
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    fullScreen: Boolean = false,
    action: (@Composable () -> Unit)? = null,
) {
    Column(
        // List items already have a scrolling parent. Only standalone messages own a viewport.
        modifier = modifier.fillMaxSize()
            .then(if (fullScreen) Modifier.verticalScroll(rememberScrollState()) else Modifier)
            .padding(horizontal = 32.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Leave the words in view above a keyboard, even on a small phone.
        val room = with(LocalDensity.current) {
            (LocalWindowInfo.current.containerSize.height - WindowInsets.ime.getBottom(this)).toDp()
        }
        if (picture != Illustration.Search || room >= 540.dp) {
            val size = if (fullScreen) illustrationSize(152.dp, 96.dp) else illustrationSize(102.dp, 68.dp)
            BurkanIllustration(picture, size)
        }
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(text, textAlign = TextAlign.Center)
        action?.invoke()
    }
}
