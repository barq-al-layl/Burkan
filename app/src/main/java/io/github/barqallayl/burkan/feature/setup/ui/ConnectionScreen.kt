package io.github.barqallayl.burkan.feature.setup.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.outlined.Settings_ethernet
import dev.zacsweers.metrox.viewmodel.metroViewModel
import io.github.barqallayl.burkan.R
import io.github.barqallayl.burkan.core.model.ShellBackend
import io.github.barqallayl.burkan.core.navigation.LocalNavigator
import io.github.barqallayl.burkan.core.navigation.SetupRoute
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.ThemeMode
import io.github.barqallayl.burkan.designsystem.component.BurkanIconBadge
import io.github.barqallayl.burkan.designsystem.component.BurkanSegmentChoice
import io.github.barqallayl.burkan.designsystem.component.SegmentedColumn
import io.github.barqallayl.burkan.designsystem.component.Tone
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreview
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreviewTheme
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreviewWrapper
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

/**
 * The choice of connection, offered only to a phone that has Shizuku's app. Wireless debugging is chosen to begin
 * with and marked as recommended; Shizuku's row says what it asks of the owner after every restart.
 */
@Composable
fun ConnectionScreen() {
    val viewModel = metroViewModel<ConnectionViewModel>()
    val state by viewModel.collectAsState()
    val navigator = LocalNavigator.current
    viewModel.collectSideEffect { effect ->
        when (effect) {
            ConnectionSideEffect.StartSetup -> navigator.push(SetupRoute)
        }
    }
    ConnectionContent(
        state = state,
        onBack = navigator::pop,
        onSelect = viewModel::select,
        onNext = viewModel::confirm,
    )
}

/**
 * The same frame as setup's pages, so the way from Welcome to the last step reads as one flow: the page's heading
 * and text, the two choices, and Next docked at the foot.
 */
@Composable
private fun ConnectionContent(
    state: ConnectionState,
    onBack: () -> Unit,
    onSelect: (ShellBackend) -> Unit,
    onNext: () -> Unit,
) {
    GettingStartedFrame(onBack = onBack) {
        GettingStartedPage(
            dock = { PageDock(primary = stringResource(R.string.connection_next), onPrimary = onNext) },
        ) {
            PageHeader(
                icon = {
                    BurkanIconBadge(
                        MaterialSymbols.Outlined.Settings_ethernet,
                        tone = Tone.Accent,
                        size = PageMarkSize,
                        shape = MaterialShapes.Cookie9Sided,
                    )
                },
                title = stringResource(R.string.connection_title),
                text = stringResource(R.string.connection_text),
            )
            SegmentedColumn {
                BurkanSegmentChoice(
                    index = 0,
                    count = 2,
                    text = stringResource(R.string.settings_connection_wireless_debugging),
                    supporting = stringResource(R.string.connection_wireless_debugging_text),
                    selected = state.selected == ShellBackend.WirelessDebugging,
                    onClick = { onSelect(ShellBackend.WirelessDebugging) },
                    headlineBadge = { RecommendedLabel() },
                )
                BurkanSegmentChoice(
                    index = 1,
                    count = 2,
                    text = stringResource(R.string.settings_connection_shizuku),
                    supporting = stringResource(R.string.connection_shizuku_text),
                    selected = state.selected == ShellBackend.Shizuku,
                    onClick = { onSelect(ShellBackend.Shizuku) },
                )
            }
        }
    }
}

/**
 * "Recommended", outlined in the row's own text colour. A filled pill would vanish into Material's tinted row when the
 * option is chosen, which is exactly when it is read.
 */
@Composable
private fun RecommendedLabel(modifier: Modifier = Modifier) {
    val color = LocalContentColor.current
    Text(
        stringResource(R.string.connection_recommended),
        style = MaterialTheme.typography.labelMedium,
        color = color,
        modifier = modifier
            .border(1.dp, color.copy(alpha = 0.6f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 3.dp),
    )
}

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun ConnectionPreview() = ConnectionContent(ConnectionState(), onBack = {}, onSelect = {}, onNext = {})

@BurkanPreview
@Composable
private fun ConnectionShizukuOneUiDarkPreview() {
    BurkanPreviewTheme(themeMode = ThemeMode.Dark, appStyle = AppStyle.OneUi) {
        ConnectionContent(ConnectionState(ShellBackend.Shizuku), onBack = {}, onSelect = {}, onNext = {})
    }
}
