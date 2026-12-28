package io.github.barqallayl.burkan.designsystem.illustration

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.ThemeMode
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreviewTheme

@Composable
private fun Pictures() {
    Column(Modifier.padding(8.dp)) {
        Illustration.entries.chunked(4).forEach { row ->
            Row { row.forEach { BurkanIllustration(it, size = 104.dp) } }
        }
    }
}

@Preview(showBackground = true, widthDp = 432, heightDp = 328)
@Composable
private fun PicturesMaterialPreview() {
    BurkanPreviewTheme(themeMode = ThemeMode.Light) { Pictures() }
}

@Preview(showBackground = true, widthDp = 432, heightDp = 328)
@Composable
private fun PicturesMaterialDarkPreview() {
    BurkanPreviewTheme(themeMode = ThemeMode.Dark) { Pictures() }
}

@Preview(showBackground = true, widthDp = 432, heightDp = 328)
@Composable
private fun PicturesOneUiPreview() {
    BurkanPreviewTheme(themeMode = ThemeMode.Light, appStyle = AppStyle.OneUi) { Pictures() }
}

@Preview(showBackground = true, widthDp = 432, heightDp = 328)
@Composable
private fun PicturesOneUiDarkPreview() {
    BurkanPreviewTheme(themeMode = ThemeMode.Dark, appStyle = AppStyle.OneUi) { Pictures() }
}
