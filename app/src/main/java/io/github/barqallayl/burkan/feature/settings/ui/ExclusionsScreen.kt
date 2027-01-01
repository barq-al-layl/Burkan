package io.github.barqallayl.burkan.feature.settings.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.outlined.Lock
import com.composables.icons.materialsymbols.outlined.Verified_user
import dev.zacsweers.metrox.viewmodel.metroViewModel
import io.github.barqallayl.burkan.R
import io.github.barqallayl.burkan.core.model.messageRes
import io.github.barqallayl.burkan.core.navigation.LocalNavigator
import io.github.barqallayl.burkan.core.shell.PackageName
import io.github.barqallayl.burkan.core.ui.AppIcon
import io.github.barqallayl.burkan.core.ui.IconLoader
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.LocalAppStyle
import io.github.barqallayl.burkan.designsystem.ThemeMode
import io.github.barqallayl.burkan.designsystem.burkanMotion
import io.github.barqallayl.burkan.designsystem.component.BarSize
import io.github.barqallayl.burkan.designsystem.component.BurkanFilterRow
import io.github.barqallayl.burkan.designsystem.component.BurkanFilterRowSkeleton
import io.github.barqallayl.burkan.designsystem.component.BurkanFloatingSearch
import io.github.barqallayl.burkan.designsystem.component.BurkanIconBadge
import io.github.barqallayl.burkan.designsystem.component.BurkanListTitle
import io.github.barqallayl.burkan.designsystem.component.BurkanMessage
import io.github.barqallayl.burkan.designsystem.component.BurkanSearchAppBar
import io.github.barqallayl.burkan.designsystem.component.BurkanSegment
import io.github.barqallayl.burkan.designsystem.component.BurkanSegmentItem
import io.github.barqallayl.burkan.designsystem.component.BurkanSkeletonItem
import io.github.barqallayl.burkan.designsystem.component.BurkanTonalButton
import io.github.barqallayl.burkan.designsystem.component.BurkanTopBar
import io.github.barqallayl.burkan.designsystem.component.FloatingSearchRoom
import io.github.barqallayl.burkan.designsystem.component.GroupGap
import io.github.barqallayl.burkan.designsystem.component.NavigationButtonsGlass
import io.github.barqallayl.burkan.designsystem.component.ScreenMargin
import io.github.barqallayl.burkan.designsystem.component.SegmentGap
import io.github.barqallayl.burkan.designsystem.component.SkeletonAppIcon
import io.github.barqallayl.burkan.designsystem.component.SkeletonCheckbox
import io.github.barqallayl.burkan.designsystem.component.Tone
import io.github.barqallayl.burkan.designsystem.component.accentTextColor
import io.github.barqallayl.burkan.designsystem.component.glassSource
import io.github.barqallayl.burkan.designsystem.component.listBottom
import io.github.barqallayl.burkan.designsystem.component.listInset
import io.github.barqallayl.burkan.designsystem.component.listTop
import io.github.barqallayl.burkan.designsystem.component.oneUiScrollFade
import io.github.barqallayl.burkan.designsystem.component.readableWidth
import io.github.barqallayl.burkan.designsystem.component.rememberBurkanAppBar
import io.github.barqallayl.burkan.designsystem.component.rememberSearchHeaderScroll
import io.github.barqallayl.burkan.designsystem.component.rememberSkeletonPulse
import io.github.barqallayl.burkan.designsystem.component.scrolledPx
import io.github.barqallayl.burkan.designsystem.component.searchHeaderScroll
import io.github.barqallayl.burkan.designsystem.component.segmentContainerColor
import io.github.barqallayl.burkan.designsystem.component.topBarScroll
import io.github.barqallayl.burkan.designsystem.illustration.Illustration
import io.github.barqallayl.burkan.designsystem.listRowMotion
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreview
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreviewTheme
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreviewWrapper
import io.github.barqallayl.burkan.designsystem.preview.LARGE_FONT_SCALE
import io.github.barqallayl.burkan.designsystem.rememberGlidesAfter
import io.github.barqallayl.burkan.feature.apply.data.FullApplyPlan
import io.github.barqallayl.burkan.feature.settings.model.AppFilter
import io.github.barqallayl.burkan.feature.settings.model.AppList
import io.github.barqallayl.burkan.feature.settings.model.ExcludableApp
import io.github.barqallayl.burkan.feature.settings.model.SettingsError
import io.github.barqallayl.burkan.feature.settings.model.matching
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@Composable
fun ExclusionsScreen() {
    val viewModel = metroViewModel<ExclusionsViewModel>()
    val state by viewModel.collectAsState()
    val navigator = LocalNavigator.current
    viewModel.collectSideEffect { effect ->
        when (effect) {
            ExclusionsSideEffect.Back -> navigator.pop()
        }
    }
    // What is typed lives with the field: it is not worth keeping once the screen is left.
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(AppFilter.All) }
    ExclusionsContent(
        state = state,
        query = query,
        filter = filter,
        onSearch = { query = it },
        onFilter = { filter = it },
        onToggle = viewModel::toggle,
        onRetry = viewModel::list,
        onBack = viewModel::back,
        icon = remember(viewModel) { IconLoader(viewModel::cachedIcon, viewModel::icon) },
    )
}

@Composable
internal fun ExclusionsContent(
    state: ExclusionsState,
    query: String,
    filter: AppFilter,
    onSearch: (String) -> Unit,
    onFilter: (AppFilter) -> Unit,
    onToggle: (PackageName) -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    icon: IconLoader,
) {
    val appBar = rememberBurkanAppBar(BarSize.Medium)
    val oneUi = LocalAppStyle.current == AppStyle.OneUi
    val listState = rememberLazyListState()
    val loaded = state.apps as? AppList.Loaded
    val loading = state.apps == AppList.Loading
    val pulse = rememberSkeletonPulse(loading = loading)
    // A locked app is still searchable even if there are no apps the user can select.
    val searches = loading || (loaded != null && (oneUi || loaded.apps.isNotEmpty() || !state.fixed.isNullOrEmpty()))
    // Material's search is the top bar, going as the list is scrolled on and back on the first scroll the other
    // way, and the title heads the list. One UI's search floats over the foot of the list. In both the filters are
    // part of the list.
    val header = searches && !oneUi
    val headerScroll = rememberSearchHeaderScroll(listState)
    val searchBlock: @Composable () -> Unit = {
        if (loaded == null) {
            BurkanFilterRowSkeleton(AppFilter.entries.size, pulse, Modifier.padding(top = 4.dp), chips = true)
        } else {
            Filters(filter, onFilter) { option -> loaded.apps.matching("", option, state.excluded).size }
        }
    }
    Scaffold(
        modifier = if (header) Modifier.searchHeaderScroll(headerScroll) else Modifier.topBarScroll(appBar),
        topBar = {
            if (header) {
                BurkanSearchAppBar(
                    query = query,
                    onSearch = onSearch,
                    placeholder = stringResource(R.string.exclusions_search),
                    clearLabel = stringResource(R.string.search_clear),
                    onBack = onBack,
                    scroll = headerScroll,
                    appBar = appBar,
                )
            } else {
                BurkanTopBar(
                    onBack = onBack,
                    appBar = appBar,
                    contentScroll = { listState.scrolledPx() },
                    title = stringResource(R.string.exclusions_title),
                )
            }
        },
        bottomBar = { NavigationButtonsGlass(appBar) },
    ) { innerPadding ->
        val found = remember(state.apps, query, filter, state.excluded) {
            (state.apps as? AppList.Loaded)?.apps?.matching(query, filter, state.excluded).orEmpty()
        }
        val fixedMatches = remember(state.fixed, query, filter) {
            if (query.isBlank() || filter != AppFilter.All) {
                emptyList()
            } else {
                state.fixed.orEmpty().matching(query)
            }
        }
        val glides = rememberGlidesAfter(found)
        Box(modifier = Modifier.fillMaxSize()) {
            val barInset = innerPadding.listInset()
            val loadingLabel = stringResource(R.string.exclusions_loading)
            LazyColumn(
                // The margin is content padding, so the row of chips can run to the screen's edges. The bar's height
                // is kept clear here instead, so the fade starts under it.
                modifier = Modifier
                    .fillMaxSize()
                    .glassSource(appBar)
                    .padding(top = innerPadding.listTop())
                    .oneUiScrollFade(listState)
                    .readableWidth(),
                state = listState,
                contentPadding = PaddingValues(
                    start = ScreenMargin,
                    // Material's bar and search grow and shrink as the list scrolls: as padding, the list
                    // moves with them wherever it is scrolled to, keeping its gap below them as One UI's
                    // item for the bar does.
                    top = if (oneUi) 0.dp else barInset + SegmentGap,
                    end = ScreenMargin,
                    bottom = innerPadding.listBottom() + GroupGap + FloatingSearchRoom,
                ),
                verticalArrangement = Arrangement.spacedBy(SegmentGap),
            ) {
                // In One UI the list runs under the bar: this keeps its start below it, and measures the scroll for it.
                if (oneUi && barInset > 0.dp) item(key = "bar") { Spacer(Modifier.height(barInset)) }
                val narrowed = query.isNotBlank() || filter != AppFilter.All
                if (header) item(key = "title") { BurkanListTitle(stringResource(R.string.exclusions_title)) }
                if (query.isBlank()) {
                    item {
                        // What the screen is for, in a card of its own ahead of the list.
                        BurkanSegment(
                            index = 0,
                            count = 1,
                            modifier = Modifier.padding(bottom = GroupGap),
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                BurkanIconBadge(MaterialSymbols.Outlined.Verified_user, tone = Tone.Accent)
                                Text(
                                    stringResource(R.string.exclusions_text),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                }
                if (loading || !loaded?.apps.isNullOrEmpty()) {
                    item(key = "search") {
                        Column(modifier = Modifier.padding(bottom = 8.dp)) { searchBlock() }
                    }
                }
                when (val apps = state.apps) {
                    AppList.Loading -> appSkeletonItems(loadingLabel, pulse)

                    is AppList.Failed -> item {
                        BurkanMessage(
                            picture = Illustration.Unavailable,
                            title = stringResource(R.string.exclusions_failed_title),
                            text = stringResource(apps.error.messageRes()),
                        ) {
                            BurkanTonalButton(onClick = onRetry) {
                                Text(stringResource(R.string.exclusions_retry))
                            }
                        }
                    }

                    is AppList.Loaded -> {
                        if (apps.apps.isEmpty() && !narrowed) {
                            item {
                                BurkanMessage(
                                    picture = Illustration.Apps,
                                    title = stringResource(R.string.exclusions_empty_title),
                                    text = stringResource(R.string.exclusions_empty_text),
                                )
                            }
                        } else if (found.isEmpty() && fixedMatches.isEmpty()) {
                            item {
                                BurkanMessage(
                                    picture = Illustration.Search,
                                    title = stringResource(R.string.exclusions_none_found_title),
                                    text = if (query.isBlank()) {
                                        stringResource(R.string.exclusions_none_in_filter_text)
                                    } else {
                                        stringResource(
                                            R.string.exclusions_none_found_text,
                                            query.trim(),
                                        )
                                    },
                                )
                            }
                        } else {
                            itemsIndexed(
                                found,
                                key = { _, app -> app.packageName.value },
                            ) { index, app ->
                                // Only just after the rows shown change: see rememberGlidesAfter.
                                Box(Modifier.listRowMotion(this, burkanMotion, glides = glides)) {
                                    AppItem(
                                        app = app,
                                        index = index,
                                        count = found.size,
                                        excluded = app.packageName in state.excluded,
                                        icon = icon,
                                        onToggle = { onToggle(app.packageName) },
                                    )
                                }
                            }
                        }
                    }
                }
                if (!narrowed) {
                    fixedItems(state.fixed, icon)
                } else if (fixedMatches.isNotEmpty()) {
                    fixedItems(fixedMatches, icon, searching = true)
                }
            }
            if (LocalAppStyle.current == AppStyle.OneUi && state.apps is AppList.Loaded) {
                BurkanFloatingSearch(
                    query = query,
                    onSearch = onSearch,
                    placeholder = stringResource(R.string.exclusions_search),
                    clearLabel = stringResource(R.string.search_clear),
                    glass = appBar,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        // Above the navigation bar, or above the keyboard while it is up: the keyboard's height already
                        // counts the navigation bar under it.
                        .padding(bottom = innerPadding.listBottom() + 12.dp),
                )
            }
        }
    }
}

/**
 * Rows in the shape of app rows, as many as fill a phone's screen, while the installed apps are read: an icon, a name
 * over a package name, a checkbox. The first says, to a screen reader, what is [loading].
 */
private fun LazyListScope.appSkeletonItems(loading: String, pulse: State<Float>?) {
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
            leading = { SkeletonAppIcon() },
            trailing = { SkeletonCheckbox() },
        )
    }
}

/** Names and package names of a few lengths, so the rows read as a list of apps and not as one block repeated. */
private val SkeletonWidths = listOf(
    listOf(0.35f, 0.7f),
    listOf(0.5f, 0.55f),
    listOf(0.3f, 0.8f),
    listOf(0.45f, 0.6f),
)

private const val SKELETON_ROWS = 8

private fun LazyListScope.fixedItems(fixed: List<ExcludableApp>?, icon: IconLoader, searching: Boolean = false) {
    item {
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .padding(top = GroupGap + 8.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    MaterialSymbols.Outlined.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    stringResource(R.string.exclusions_fixed_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = accentTextColor,
                )
            }
            if (!searching) {
                Text(
                    stringResource(R.string.exclusions_fixed_text),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    val fixedCount = FullApplyPlan.FixedExclusions.size
    if (fixed == null) {
        // Until it is known which are installed, the names alone.
        itemsIndexed(
            FullApplyPlan.FixedExclusions,
            key = { _, name -> "fixed:${name.value}" },
        ) { index, name ->
            BurkanSegmentItem(
                index,
                fixedCount,
                name.value,
                containerColor = lockedContainerColor,
                leading = { AppIcon(name, icon) },
                trailing = { LockMark() },
            )
        }
    } else {
        itemsIndexed(fixed, key = { _, app -> "fixed:${app.packageName.value}" }) { index, app ->
            BurkanSegmentItem(
                index = index,
                count = fixed.size,
                headline = app.label ?: app.packageName.value,
                supporting = if (app.label != null) app.packageName.value else notInstalled(),
                supportingOneLine = true,
                // An app with a name is read by its name; one without is read by its package name, the headline.
                supportingSpoken = app.label == null,
                containerColor = lockedContainerColor,
                leading = { AppIcon(app.packageName, icon) },
                trailing = { LockMark() },
            )
        }
    }
}

/**
 * The fill of a row that cannot be chosen. In Material it sits a tone under the rows that can, so the list of what is
 * always kept reads as fixed, not as more to choose from; One UI keeps its card's colour.
 */
private val lockedContainerColor: Color
    @Composable
    @ReadOnlyComposable
    get() = if (LocalAppStyle.current == AppStyle.OneUi) {
        segmentContainerColor
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }

/** Where a row that can be chosen has its checkbox: this one is kept, and that cannot be changed. */
@Composable
private fun LockMark() {
    Icon(
        MaterialSymbols.Outlined.Lock,
        contentDescription = stringResource(R.string.exclusions_fixed_mark),
        modifier = Modifier.size(20.dp),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** One filter at a time, with how many apps each holds. */
@Composable
private fun Filters(selected: AppFilter, onSelect: (AppFilter) -> Unit, count: (AppFilter) -> Int) {
    BurkanFilterRow(
        options = AppFilter.entries,
        selected = selected,
        onSelect = onSelect,
        label = { filter -> stringResource(R.string.filter_with_count, stringResource(filter.label), count(filter)) },
        modifier = Modifier.padding(top = 4.dp),
    )
}

private val AppFilter.label: Int
    get() = when (this) {
        AppFilter.All -> R.string.exclusions_filter_all
        AppFilter.Selected -> R.string.exclusions_filter_selected
        AppFilter.User -> R.string.exclusions_filter_user
        AppFilter.System -> R.string.exclusions_filter_system
    }

@Composable
private fun AppItem(
    app: ExcludableApp,
    index: Int,
    count: Int,
    excluded: Boolean,
    icon: IconLoader,
    onToggle: () -> Unit,
) {
    BurkanSegmentItem(
        index = index,
        count = count,
        // An app that is gone is known by its package, as it is in the list below: that is what tells one from
        // another.
        headline = app.label ?: app.packageName.value,
        supporting = if (app.label != null) app.packageName.value else notInstalled(),
        supportingOneLine = true,
        supportingSpoken = app.label == null,
        checked = excluded,
        onCheckedChange = { onToggle() },
        leading = { AppIcon(app.packageName, icon) },
        trailing = { Checkbox(checked = excluded, onCheckedChange = null) },
    )
}

@Composable
private fun notInstalled(): String = stringResource(R.string.exclusions_not_installed)

private val sampleApps = listOf(
    ExcludableApp(PackageName.known("com.example.calendar"), "Calendar"),
    ExcludableApp(PackageName.known("org.example.chat"), "Chat"),
    ExcludableApp(PackageName.known("com.example.maps"), "Maps"),
    ExcludableApp(PackageName.known("com.example.old"), label = null),
)

/** The fixed exclusions, two of them installed. */
private val sampleFixed = FullApplyPlan.FixedExclusions.mapIndexed { index, packageName ->
    ExcludableApp(packageName, listOf("Blue light filter", "Network stack").getOrNull(index))
}

private val sampleExclusions = ExclusionsState(
    apps = AppList.Loaded(sampleApps),
    excluded = setOf(PackageName.known("org.example.chat"), PackageName.known("com.example.old")),
    fixed = sampleFixed,
)

@Composable
private fun ExclusionsPreviewContent(
    state: ExclusionsState,
    query: String = "",
    filter: AppFilter = AppFilter.All,
) = ExclusionsContent(
    state = state,
    query = query,
    filter = filter,
    onSearch = {},
    onFilter = {},
    onToggle = {},
    onRetry = {},
    onBack = {},
    icon = IconLoader.None,
)

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun ExclusionsPreview() = ExclusionsPreviewContent(sampleExclusions)

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun ExclusionsSearchPreview() = ExclusionsPreviewContent(sampleExclusions, query = "ma")

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun ExclusionsFilterSelectedPreview() =
    ExclusionsPreviewContent(sampleExclusions, filter = AppFilter.Selected)

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun ExclusionsNoneFoundPreview() =
    ExclusionsPreviewContent(sampleExclusions, query = "zebra")

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun ExclusionsLoadingPreview() = ExclusionsPreviewContent(ExclusionsState())

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun ExclusionsEmptyPreview() =
    ExclusionsPreviewContent(
        ExclusionsState(
            apps = AppList.Loaded(emptyList()),
            fixed = sampleFixed,
        ),
    )

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun ExclusionsFailedPreview() =
    ExclusionsPreviewContent(
        ExclusionsState(
            apps = AppList.Failed(SettingsError.AppsNotListed),
            fixed = sampleFixed,
        ),
    )

@BurkanPreview
@Composable
private fun ExclusionsDarkPreview() {
    BurkanPreviewTheme(themeMode = ThemeMode.Dark) { ExclusionsPreviewContent(sampleExclusions) }
}

@BurkanPreview
@Composable
private fun ExclusionsLargeTextPreview() {
    BurkanPreviewTheme(fontScale = LARGE_FONT_SCALE) {
        ExclusionsPreviewContent(
            sampleExclusions,
        )
    }
}

@BurkanPreview
@Composable
private fun ExclusionsLoadingOneUiPreview() {
    BurkanPreviewTheme(appStyle = AppStyle.OneUi) { ExclusionsPreviewContent(ExclusionsState()) }
}

@BurkanPreview
@Composable
private fun ExclusionsOneUiDarkPreview() {
    BurkanPreviewTheme(themeMode = ThemeMode.Dark, appStyle = AppStyle.OneUi) {
        ExclusionsPreviewContent(sampleExclusions)
    }
}
