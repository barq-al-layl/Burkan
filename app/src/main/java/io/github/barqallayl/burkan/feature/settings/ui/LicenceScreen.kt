package io.github.barqallayl.burkan.feature.settings.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.outlined.Description
import com.composables.icons.materialsymbols.outlined.Open_in_new
import com.mikepenz.aboutlibraries.entity.Library
import dev.zacsweers.metrox.viewmodel.metroViewModel
import io.github.barqallayl.burkan.R
import io.github.barqallayl.burkan.core.model.AppError
import io.github.barqallayl.burkan.core.model.messageRes
import io.github.barqallayl.burkan.core.navigation.LicenceRoute
import io.github.barqallayl.burkan.core.navigation.LocalNavigator
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.LocalAppStyle
import io.github.barqallayl.burkan.designsystem.ThemeMode
import io.github.barqallayl.burkan.designsystem.component.BarSize
import io.github.barqallayl.burkan.designsystem.component.BurkanAppBar
import io.github.barqallayl.burkan.designsystem.component.BurkanLoadingIndicator
import io.github.barqallayl.burkan.designsystem.component.BurkanMessage
import io.github.barqallayl.burkan.designsystem.component.BurkanPill
import io.github.barqallayl.burkan.designsystem.component.BurkanSegment
import io.github.barqallayl.burkan.designsystem.component.BurkanTonalButton
import io.github.barqallayl.burkan.designsystem.component.BurkanTopBar
import io.github.barqallayl.burkan.designsystem.component.GroupGap
import io.github.barqallayl.burkan.designsystem.component.NavigationButtonsGlass
import io.github.barqallayl.burkan.designsystem.component.ScreenMargin
import io.github.barqallayl.burkan.designsystem.component.Tone
import io.github.barqallayl.burkan.designsystem.component.glassSource
import io.github.barqallayl.burkan.designsystem.component.listInset
import io.github.barqallayl.burkan.designsystem.component.listTop
import io.github.barqallayl.burkan.designsystem.component.oneUiScrollFade
import io.github.barqallayl.burkan.designsystem.component.readableWidth
import io.github.barqallayl.burkan.designsystem.component.rememberBurkanAppBar
import io.github.barqallayl.burkan.designsystem.component.topBarScroll
import io.github.barqallayl.burkan.designsystem.component.waitedLongEnough
import io.github.barqallayl.burkan.designsystem.illustration.Illustration
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreview
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreviewTheme
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreviewWrapper
import io.github.barqallayl.burkan.feature.settings.model.SettingsError
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

/**
 * One library the app carries, opened from the licences: its name and version in the bar, its licences, what it is,
 * and the text of its licence, which the app carries, so it reads without a connection. A screen rather than a
 * sheet, as a licence is pages long and is read, not glanced at. Its website is the way out.
 *
 * It reads the same list the licences screen does, already in memory by the time a library is opened. A library
 * the list does not have, as after an update that dropped it, leaves for the list.
 */
@Composable
fun LicenceScreen(id: String) {
    val viewModel = metroViewModel<LicencesViewModel>()
    val state by viewModel.collectAsState()
    val navigator = LocalNavigator.current
    viewModel.collectSideEffect { effect ->
        when (effect) {
            LicencesSideEffect.Back -> navigator.pop()
            is LicencesSideEffect.Open -> navigator.push(LicenceRoute(effect.id))
        }
    }
    val libraries = state.libraries
    val library = libraries?.libraries?.firstOrNull { it.uniqueId == id }
    LaunchedEffect(libraries, library) { if (libraries != null && library == null) viewModel.back() }
    LicenceContent(library = library, error = state.error, onBack = viewModel::back)
}

@Composable
private fun LicenceContent(library: Library?, error: AppError?, onBack: () -> Unit) {
    val appBar = rememberBurkanAppBar(BarSize.Medium)
    val scrollState = rememberScrollState()
    Scaffold(
        modifier = Modifier.topBarScroll(appBar),
        topBar = {
            BurkanTopBar(
                title = library?.name.orEmpty(),
                subtitle = library?.artifactVersion,
                onBack = onBack,
                appBar = appBar,
                contentScroll = { scrollState.value },
            )
        },
        bottomBar = { NavigationButtonsGlass(appBar) },
    ) { innerPadding ->
        // The list is in memory when a library is opened from it; it is read again only after the app was gone.
        val slow = waitedLongEnough(library == null && error == null)
        when {
            library != null -> LibraryDetails(library, innerPadding, appBar, scrollState)
            error != null -> BurkanMessage(
                picture = Illustration.Unavailable,
                title = stringResource(R.string.licences_failed_title),
                text = stringResource(error.messageRes()),
                modifier = Modifier.padding(innerPadding),
                fullScreen = true,
            )
            else -> Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                if (slow) BurkanLoadingIndicator()
            }
        }
    }
}

/**
 * The library's licences as pills and what it is, then the ways out to its website and, when the app has no text
 * for its licence, to the licence's address; then the text of each licence, each in a card of its own.
 */
@Composable
private fun LibraryDetails(
    library: Library,
    innerPadding: PaddingValues,
    appBar: BurkanAppBar,
    scrollState: ScrollState,
) {
    val uriHandler = LocalUriHandler.current
    val oneUi = LocalAppStyle.current == AppStyle.OneUi
    val texts = library.licenses.mapNotNull { it.licenseContent?.takeIf(String::isNotBlank) }.distinct()
    val website = library.website?.takeIf { it.isNotBlank() }
    val licence = library.licenses.firstNotNullOfOrNull { it.url?.takeIf(String::isNotBlank) }
        .takeIf { texts.isEmpty() }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .glassSource(appBar)
            .padding(top = innerPadding.listTop())
            .oneUiScrollFade(scrollState)
            .verticalScroll(scrollState)
            // Under Material's title and version, whose own room a name of two lines uses up.
            .padding(top = innerPadding.listInset() + if (oneUi) 0.dp else 12.dp)
            // Inside the scroll, so the text runs on under the navigation bar and ends above it.
            .padding(bottom = innerPadding.calculateBottomPadding())
            .padding(horizontal = ScreenMargin)
            .padding(bottom = GroupGap)
            .readableWidth(),
        verticalArrangement = Arrangement.spacedBy(GroupGap),
    ) {
        // In line with the title above and the licence under it.
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Each licence as a pill: what the screen is opened for.
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (library.licenses.isEmpty()) BurkanPill(stringResource(R.string.licences_no_licence))
                library.licenses.forEach { BurkanPill(it.shortName, tone = Tone.Accent) }
            }
            library.description?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.bodyLarge)
            }
            // Before the text, which runs for pages: the way out is in reach without scrolling to its end.
            if (website != null || licence != null) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    website?.let { url ->
                        LinkButton(MaterialSymbols.Outlined.Open_in_new, R.string.licences_open_website) {
                            uriHandler.openIfPossible(url)
                        }
                    }
                    licence?.let { url ->
                        LinkButton(MaterialSymbols.Outlined.Description, R.string.licences_open_licence) {
                            uriHandler.openIfPossible(url)
                        }
                    }
                }
            }
        }
        texts.forEach { text ->
            BurkanSegment(index = 0, count = 1) {
                Text(
                    readableLicence(text),
                    // Line by line: evened out, a paragraph with a web address in it breaks the address.
                    style = MaterialTheme.typography.bodySmall.copy(lineBreak = LineBreak.Simple),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
    }
}

/** A way out of the app, to a page about the library: tonal, as it is one of a few. */
@Composable
private fun LinkButton(
    icon: ImageVector,
    label: Int,
    onClick: () -> Unit,
) {
    BurkanTonalButton(onClick = onClick) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Text(stringResource(label), modifier = Modifier.padding(start = 8.dp))
    }
}

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun LicencePreview() = LicenceContent(sampleLibraries.libraries.first(), error = null, onBack = {})

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun LicenceFailedPreview() =
    LicenceContent(library = null, error = SettingsError.LicencesUnreadable, onBack = {})

/** A library whose licence the app has no text for: the licence's address is offered instead. */
@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun LicenceWithoutTextPreview() = LicenceContent(
    sampleLibraries.libraries.first().copy(licenses = setOf(sampleLicence.copy(licenseContent = null))),
    error = null,
    onBack = {},
)

@BurkanPreview
@Composable
private fun LicenceOneUiDarkPreview() {
    BurkanPreviewTheme(themeMode = ThemeMode.Dark, appStyle = AppStyle.OneUi) {
        LicenceContent(sampleLibraries.libraries.first(), error = null, onBack = {})
    }
}
