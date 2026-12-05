package io.github.barqallayl.burkan.feature.settings.ui

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.outlined.Dark_mode
import com.composables.icons.materialsymbols.outlined.Light_mode
import com.composables.icons.materialsymbols.outlined.Palette
import io.github.barqallayl.burkan.R
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.ThemeMode

@get:StringRes
val AppStyle.label: Int
    get() = when (this) {
        AppStyle.Material -> R.string.style_material
        AppStyle.OneUi -> R.string.style_one_ui
    }

@get:StringRes
val ThemeMode.label: Int
    get() = when (this) {
        ThemeMode.FollowSystem -> R.string.theme_follow_system
        ThemeMode.Light -> R.string.theme_light
        ThemeMode.Dark -> R.string.theme_dark
    }

val ThemeMode.icon: ImageVector
    get() = when (this) {
        ThemeMode.FollowSystem -> MaterialSymbols.Outlined.Palette
        ThemeMode.Light -> MaterialSymbols.Outlined.Light_mode
        ThemeMode.Dark -> MaterialSymbols.Outlined.Dark_mode
    }

