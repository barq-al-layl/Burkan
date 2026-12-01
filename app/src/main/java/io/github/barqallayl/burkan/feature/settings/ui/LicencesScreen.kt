package io.github.barqallayl.burkan.feature.settings.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.outlined.Description
import com.composables.icons.materialsymbols.outlined.Error
import com.composables.icons.materialsymbols.outlined.License
import com.composables.icons.materialsymbols.outlined.Open_in_new
import com.composables.icons.materialsymbols.outlined.Search
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.entity.Library
import com.mikepenz.aboutlibraries.entity.License
import dev.zacsweers.metrox.viewmodel.metroViewModel
import io.github.barqallayl.burkan.R
import io.github.barqallayl.burkan.core.model.messageRes
import io.github.barqallayl.burkan.core.navigation.LocalNavigator
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.BurkanIcons
import io.github.barqallayl.burkan.designsystem.LocalAppStyle
import io.github.barqallayl.burkan.designsystem.burkanMotion
import io.github.barqallayl.burkan.designsystem.component.BarSize
import io.github.barqallayl.burkan.designsystem.component.BurkanBottomSheet
import io.github.barqallayl.burkan.designsystem.component.BurkanFloatingSearch
import io.github.barqallayl.burkan.designsystem.component.BurkanMessage
import io.github.barqallayl.burkan.designsystem.component.BurkanPill
import io.github.barqallayl.burkan.designsystem.component.BurkanSearchField
import io.github.barqallayl.burkan.designsystem.component.BurkanSegment
import io.github.barqallayl.burkan.designsystem.component.BurkanSegmentItem
import io.github.barqallayl.burkan.designsystem.component.BurkanSheetActions
import io.github.barqallayl.burkan.designsystem.component.BurkanSheetHeader
import io.github.barqallayl.burkan.designsystem.component.BurkanSheetPreview
import io.github.barqallayl.burkan.designsystem.component.BurkanSkeletonItem
import io.github.barqallayl.burkan.designsystem.component.BurkanTopBar
import io.github.barqallayl.burkan.designsystem.component.FloatingSearchRoom
import io.github.barqallayl.burkan.designsystem.component.GroupGap
import io.github.barqallayl.burkan.designsystem.component.ScreenMargin
import io.github.barqallayl.burkan.designsystem.component.SegmentGap
import io.github.barqallayl.burkan.designsystem.component.Tone
import io.github.barqallayl.burkan.designsystem.component.glassSource
import io.github.barqallayl.burkan.designsystem.component.listInset
import io.github.barqallayl.burkan.designsystem.component.listTop
import io.github.barqallayl.burkan.designsystem.component.oneUiScrollFade
import io.github.barqallayl.burkan.designsystem.component.readableWidth
import io.github.barqallayl.burkan.designsystem.component.rememberBurkanAppBar
import io.github.barqallayl.burkan.designsystem.component.rememberSkeletonPulse
import io.github.barqallayl.burkan.designsystem.component.scrolledPx
import io.github.barqallayl.burkan.designsystem.component.topBarScroll
import io.github.barqallayl.burkan.designsystem.listRowMotion
import io.github.barqallayl.burkan.designsystem.rememberGlidesAfter
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreview
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreviewWrapper
import io.github.barqallayl.burkan.feature.settings.model.SettingsError
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@Composable
fun LicencesScreen() {
    val viewModel = metroViewModel<LicencesViewModel>()
    val state by viewModel.collectAsState()
    val navigator = LocalNavigator.current
    viewModel.collectSideEffect { effect ->
        when (effect) {
            LicencesSideEffect.Back -> navigator.pop()
        }
    }
    LicencesContent(state = state, onBack = viewModel::back)
}

@Composable
private fun LicencesContent(state: LicencesState, onBack: () -> Unit) {
    val appBar = rememberBurkanAppBar(BarSize.Medium)
    val listState = rememberLazyListState()
    Scaffold(
        modifier = Modifier.topBarScroll(appBar),
        topBar = {
            BurkanTopBar(
                onBack = onBack,
                appBar = appBar,
                contentScroll = { listState.scrolledPx() },
                title = stringResource(R.string.settings_licences),
                subtitle = (state.libraries?.libraries?.size ?: 0).takeIf { it > 0 }?.let { count ->
                    pluralStringResource(R.plurals.licences_count, count, count)
                },
            )
        },
    ) { innerPadding ->
        val libraries = state.libraries
        val error = state.error
        if (error != null) {
            BurkanMessage(
                icon = MaterialSymbols.Outlined.Error,
                title = stringResource(R.string.licences_failed_title),
                text = stringResource(error.messageRes()),
                modifier = Modifier.padding(innerPadding),
            )
        } else if (libraries?.libraries?.isEmpty() == true) {
            BurkanMessage(
                icon = MaterialSymbols.Outlined.License,
                title = stringResource(R.string.licences_empty_title),
                text = stringResource(R.string.licences_empty_text),
                modifier = Modifier.padding(innerPadding),
            )
        } else {
            var opened by remember { mutableStateOf<Library?>(null) }
            var query by rememberSaveable { mutableStateOf("") }
            // Null while the list is read: the screen is already laid out as it will be, in skeleton rows.
            val all = libraries?.libraries
            val found = remember(all, query) { all?.matching(query).orEmpty() }
            val glides = rememberGlidesAfter(found)
            val oneUi = LocalAppStyle.current == AppStyle.OneUi
            val loadingLabel = stringResource(R.string.licences_loading)
            val pulse = rememberSkeletonPulse(loading = all == null)
            Box(modifier = Modifier.fillMaxSize()) {
                val barInset = innerPadding.listInset()
                LazyColumn(
                    // The bar's height is kept clear here, not in the content padding, so the fade starts under it.
                    modifier = Modifier
                        .fillMaxSize()
                        .glassSource(appBar)
                        .padding(top = innerPadding.listTop())
                        .oneUiScrollFade(listState)
                        .padding(horizontal = ScreenMargin)
                        .readableWidth(),
                    state = listState,
                    contentPadding = PaddingValues(
                        bottom = innerPadding.calculateBottomPadding() + GroupGap + FloatingSearchRoom,
                    ),
                    verticalArrangement = Arrangement.spacedBy(SegmentGap),
                ) {
                    // In One UI the list runs under the bar: this keeps its start below it, and measures the scroll for it.
                    if (barInset > 0.dp) item(key = "bar") { Spacer(Modifier.height(barInset)) }
                    // Part of the list, so it scrolls away with it. One UI's floats over the foot of the list instead.
                    if (!oneUi) item(key = "search") {
                        BurkanSearchField(
                            query = query,
                            onSearch = { query = it },
                            placeholder = stringResource(R.string.licences_search),
                            clearLabel = stringResource(R.string.search_clear),
                            modifier = Modifier.padding(bottom = 12.dp),
                        )
                    }
                    if (all == null) {
                        librarySkeletonItems(loadingLabel, pulse)
                    } else if (found.isEmpty()) {
                        item {
                            BurkanMessage(
                                icon = MaterialSymbols.Outlined.Search,
                                title = stringResource(R.string.exclusions_none_found_title),
                                text = stringResource(
                                    R.string.exclusions_none_found_text,
                                    query.trim(),
                                ),
                            )
                        }
                    }
                    itemsIndexed(
                        found,
                        key = { _, library -> library.uniqueId },
                    ) { index, library ->
                        // Only just after the rows shown change: see rememberGlidesAfter.
                        Box(Modifier.listRowMotion(this, burkanMotion, glides = glides)) {
                            BurkanSegmentItem(
                                index = index,
                                count = found.size,
                                headline = library.name,
                                supporting = library.detail(),
                                onClick = { opened = library },
                                trailing = {
                                    Icon(
                                        BurkanIcons.Next,
                                        contentDescription = null,
                                    )
                                },
                            )
                        }
                    }
                }
                if (oneUi && all != null) {
                    BurkanFloatingSearch(
                        query = query,
                        onSearch = { query = it },
                        placeholder = stringResource(R.string.licences_search),
                        clearLabel = stringResource(R.string.search_clear),
                        glass = appBar,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .imePadding()
                            .padding(bottom = innerPadding.calculateBottomPadding() + 12.dp),
                    )
                }
            }
            opened?.let { library ->
                BurkanBottomSheet(onDismiss = { opened = null }) { LibrarySheet(library) }
            }
        }
    }
}

/**
 * Rows in the shape of the libraries' rows, as many as fill a phone's screen, while the list is read: a name over
 * its version and licence. The first says, to a screen reader, what is [loading].
 */
private fun LazyListScope.librarySkeletonItems(loading: String, pulse: State<Float>?) {
    items(SKELETON_ROWS, key = { "skeleton:$it" }) { index ->
        BurkanSkeletonItem(
            index = index,
            count = SKELETON_ROWS,
            pulse = pulse,
            modifier = Modifier
                .listRowMotion(this, burkanMotion, glides = false)
                .then(
                    if (index == 0) {
                        Modifier.clearAndSetSemantics {
                            contentDescription = loading
                            progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
                        }
                    } else {
                        Modifier
                    },
                ),
            widths = SkeletonWidths[index % SkeletonWidths.size],
        )
    }
}

/** Names and details of a few lengths, so the rows read as a list and not as one block repeated. */
private val SkeletonWidths = listOf(
    listOf(0.45f, 0.6f),
    listOf(0.3f, 0.5f),
    listOf(0.55f, 0.65f),
    listOf(0.4f, 0.45f),
)

private const val SKELETON_ROWS = 10

/** The libraries whose name, or whose licence's name or short name, has [query] in it. */
private fun List<Library>.matching(query: String): List<Library> {
    val wanted = query.trim()
    if (wanted.isEmpty()) return this
    return filter { library ->
        library.name.contains(wanted, ignoreCase = true) ||
            library.licenses.any {
                it.name.contains(wanted, ignoreCase = true) || it.shortName.contains(wanted, ignoreCase = true)
            }
    }
}

/**
 * A licence by its short name where it has one, "Apache 2.0" rather than "The Apache Software License, Version 2.0",
 * and by its full name otherwise. The short name is the SPDX identifier, read as words.
 */
val License.shortName: String
    get() = spdxId?.takeIf { it.isNotBlank() }?.replace(VERSION_DASH, " ") ?: name

/** The dash before a version number in an SPDX identifier: "Apache-2.0", "BSD-3-Clause". */
private val VERSION_DASH = Regex("-(?=\\d)")

/**
 * A licence's text for a phone's width. Licences are written for a fixed-width page, with every line broken at about
 * eighty characters; on a phone those breaks fall mid-line. Each paragraph, which a blank line ends, is joined into
 * one line and wraps where the screen does.
 */
fun readableLicence(text: String): String =
    text.trim()
        .split(PARAGRAPH_BREAK)
        .joinToString("\n\n") { paragraph -> paragraph.lines().joinToString(" ") { it.trim() }.trim() }

private val PARAGRAPH_BREAK = Regex("\\n\\s*\\n")

/** A library's version and the licences it is under, as one line. */
@Composable
private fun Library.detail(): String {
    val names =
        licenses.joinToString(separator = stringResource(R.string.list_separator)) { it.shortName }
            .ifEmpty { stringResource(R.string.licences_no_licence) }
    val version = artifactVersion ?: return names
    return stringResource(R.string.licences_item_detail, version, names)
}

/**
 * What a library is and the text of its licence, which the app carries, so it reads without a connection. Its
 * website is the way out. A licence the app has no text for is opened at its address instead.
 */
@Composable
private fun LibrarySheet(library: Library) {
    val uriHandler = LocalUriHandler.current
    val texts = library.licenses.mapNotNull { it.licenseContent?.takeIf(String::isNotBlank) }.distinct()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ScreenMargin)
            .padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BurkanSheetHeader(library.name)
            // The version and each licence as pills: the two facts the sheet is opened for.
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                library.artifactVersion?.let { BurkanPill(it) }
                if (library.licenses.isEmpty()) BurkanPill(stringResource(R.string.licences_no_licence))
                library.licenses.forEach { BurkanPill(it.shortName, tone = Tone.Accent) }
            }
            library.description?.takeIf { it.isNotBlank() }?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
        texts.forEach { text ->
            BurkanSegment(index = 0, count = 1) {
                Text(
                    readableLicence(text),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
        val website = library.website?.takeIf { it.isNotBlank() }
        val licence = library.licenses.firstNotNullOfOrNull { it.url?.takeIf(String::isNotBlank) }
            .takeIf { texts.isEmpty() }
        if (website != null || licence != null) {
            BurkanSheetActions(
                modifier = Modifier.padding(top = 4.dp),
                dismiss = website?.let { stringResource(R.string.licences_open_website) },
                onDismiss = { website?.let(uriHandler::openIfPossible) },
                dismissIcon = MaterialSymbols.Outlined.Open_in_new,
                confirm = licence?.let { stringResource(R.string.licences_open_licence) },
                onConfirm = { licence?.let(uriHandler::openIfPossible) },
                confirmIcon = MaterialSymbols.Outlined.Description,
            )
        }
    }
}

private val apache = License(
    name = "The Apache Software License, Version 2.0",
    url = "https://www.apache.org/licenses/LICENSE-2.0.txt",
    spdxId = "Apache-2.0",
    // The licence's opening, as it is broken across lines in the text the app carries.
    licenseContent = """
                                 Apache License
                           Version 2.0, January 2004
                        http://www.apache.org/licenses/

   TERMS AND CONDITIONS FOR USE, REPRODUCTION, AND DISTRIBUTION

   1. Definitions.

      "License" shall mean the terms and conditions for use, reproduction,
      and distribution as defined by Sections 1 through 9 of this document.
    """.trimIndent(),
    hash = "Apache-2.0",
)

private val sampleLibraries = Libs(
    libraries = listOf(
        Library(
            uniqueId = "org.example:compose-widgets",
            artifactVersion = "2.1.0",
            name = "Compose Widgets",
            description = "Widgets for Jetpack Compose.",
            website = "https://example.org/compose-widgets",
            developers = emptyList(),
            organization = null,
            scm = null,
            licenses = setOf(apache),
        ),
        Library(
            uniqueId = "com.example:shell-client",
            artifactVersion = "3.0.4",
            name = "Shell Client",
            description = "A client for the shell protocol.",
            website = "https://example.com/shell-client",
            developers = emptyList(),
            organization = null,
            scm = null,
            licenses = setOf(apache),
        ),
    ),
    licenses = setOf(apache),
)

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun LicencesPreview() = LicencesContent(LicencesState(sampleLibraries), onBack = {})

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun LicencesLibrarySheetPreview() =
    BurkanSheetPreview { LibrarySheet(sampleLibraries.libraries.first()) }

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun LicencesLoadingPreview() = LicencesContent(LicencesState(), onBack = {})

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun LicencesEmptyPreview() =
    LicencesContent(LicencesState(Libs(emptyList(), emptySet())), onBack = {})

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun LicencesFailedPreview() =
    LicencesContent(LicencesState(error = SettingsError.LicencesUnreadable), onBack = {})
