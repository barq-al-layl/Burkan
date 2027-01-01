package io.github.barqallayl.burkan.feature.status.ui

import androidx.annotation.StringRes
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.outlined.Apps
import com.composables.icons.materialsymbols.outlined.Check
import com.composables.icons.materialsymbols.outlined.Check_circle
import com.composables.icons.materialsymbols.outlined.Error
import com.composables.icons.materialsymbols.outlined.Expand_more
import com.composables.icons.materialsymbols.outlined.Help
import com.composables.icons.materialsymbols.outlined.Home
import com.composables.icons.materialsymbols.outlined.Hourglass
import com.composables.icons.materialsymbols.outlined.Keyboard
import com.composables.icons.materialsymbols.outlined.Layers
import com.composables.icons.materialsymbols.outlined.Priority_high
import com.composables.icons.materialsymbols.outlined.Question_mark
import com.composables.icons.materialsymbols.outlined.Remove
import com.composables.icons.materialsymbols.outlined.Web_asset
import io.github.barqallayl.burkan.R
import io.github.barqallayl.burkan.core.model.Renderer
import io.github.barqallayl.burkan.core.model.RendererStatus
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.BurkanIcons
import io.github.barqallayl.burkan.designsystem.LocalAppStyle
import io.github.barqallayl.burkan.designsystem.burkanMotion
import io.github.barqallayl.burkan.designsystem.burkanStatusColors
import io.github.barqallayl.burkan.designsystem.component.BurkanIconBadge
import io.github.barqallayl.burkan.designsystem.component.BurkanSegmentItem
import io.github.barqallayl.burkan.designsystem.component.BurkanTooltip
import io.github.barqallayl.burkan.designsystem.component.SegmentGap
import io.github.barqallayl.burkan.designsystem.component.SegmentedColumn
import io.github.barqallayl.burkan.designsystem.component.Tone
import io.github.barqallayl.burkan.designsystem.component.accentTextColor
import io.github.barqallayl.burkan.designsystem.component.segmentContainerColor
import io.github.barqallayl.burkan.feature.apply.data.ApplyRunState
import io.github.barqallayl.burkan.feature.status.model.BehindApp
import io.github.barqallayl.burkan.feature.status.model.Headline
import kotlinx.coroutines.launch

/** The renderer an app that is behind is still on: the one new apps do not get. */
internal fun Renderer.other(): Renderer = if (this == Renderer.Vulkan) Renderer.OpenGL else Renderer.Vulkan

@get:StringRes
internal val Renderer.nameRes: Int
    get() = when (this) {
        Renderer.Vulkan -> R.string.renderer_vulkan
        Renderer.OpenGL -> R.string.renderer_opengl
        Renderer.NotDrawn -> R.string.renderer_not_drawn
        Renderer.Unknown -> R.string.renderer_unknown
    }

/** What the surfaces were before the run that is now changing them. */
internal const val STALE_ALPHA = 0.7f

/** Material's renderer grid and Open apps, replaced by a single explanation when the read fails. */
@Composable
internal fun Surfaces(state: HomeState, onShowBehind: () -> Unit, quiet: Boolean) {
    if (state.status is StatusState.Failed || state.headline == Headline.Unknown) {
        BurkanSegmentItem(
            index = 0,
            count = 1,
            headline = stringResource(R.string.home_surfaces_unknown),
            headlineStyle = MaterialTheme.typography.bodyLarge,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            leading = { Icon(materialMark(SurfaceMark.Unknown).first, contentDescription = null) },
        )
        return
    }
    val running = state.run is ApplyRunState.Running
    val renderers = (state.status as? StatusState.Loaded)?.status.takeUnless { running }
    val pending = if (running) Pending.Changing else Pending.Checking
    SegmentedColumn(modifier = Modifier.alpha(if (running) STALE_ALPHA else 1f)) {
        SurfaceGrid(renderers, pending, quiet)
        OpenAppsRow(
            1,
            2,
            renderers?.newApps,
            state.behind.takeUnless { running },
            state.isCheckingBehind,
            pending,
            onShowBehind.takeUnless { running },
        )
    }
}

/**
 * One UI's surfaces: the open apps, then one row for the other four, which opens to show each of them. That row
 * stands in only while the phone is being read or for a real, unanimous reading; when they differ, the four have
 * rows of their own. The open apps are read a second or two later, and keep the first place, so that nothing changes
 * places when they arrive.
 */
@Composable
internal fun OneUiSurfaces(state: HomeState, onShowBehind: () -> Unit) {
    val status = (state.status as? StatusState.Loaded)?.status
    val readings = surfaceReadings(status)
    val common = status?.newApps?.takeIf { renderer ->
        (renderer == Renderer.OpenGL || renderer == Renderer.Vulkan) && readings.all { it.renderer == renderer }
    }
    val summed = status == null || common != null
    var expanded by rememberSaveable(common) { mutableStateOf(false) }
    // Rows that differ from the renderer for new apps come first. Unknown is a separate reading too.
    val visible = if (summed && !expanded) emptyList() else readings.sortedBy { it.renderer == status?.newApps }
    val first = if (summed) 2 else 1
    val count = first + visible.size
    SegmentedColumn(modifier = Modifier.animateContentSize(burkanMotion.settle())) {
        OpenAppsRow(
            0,
            count,
            status?.newApps,
            state.behind,
            state.isCheckingBehind,
            Pending.Checking,
            onShowBehind.takeIf { status != null },
        )
        if (summed) SystemRow(count, common, expanded) { expanded = !expanded }
        visible.forEachIndexed { index, reading -> SurfaceRow(first + index, count, reading) }
    }
}

/**
 * The system and new apps in one row, under the open apps, all on [common]. Its mark says at a glance whether that is
 * good, as the four rows' own marks do. With [common] null they are still being read, and there is nothing to open.
 */
@Composable
private fun SystemRow(count: Int, common: Renderer?, expanded: Boolean, onToggle: () -> Unit) {
    val turn by animateFloatAsState(if (expanded) HALF_TURN else 0f, burkanMotion.move(), label = "readings")
    BurkanSegmentItem(
        index = 1,
        count = count,
        headline = stringResource(R.string.home_system_surfaces),
        supporting = if (common == null) {
            stringResource(Pending.Checking.value)
        } else {
            stringResource(R.string.home_open_apps_all, stringResource(common.nameRes))
        },
        leading = { Icon(MaterialSymbols.Outlined.Layers, contentDescription = null) },
        onClick = onToggle.takeIf { common != null },
        trailing = {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                if (common != null) {
                    Icon(
                        MaterialSymbols.Outlined.Expand_more,
                        contentDescription = stringResource(
                            if (expanded) R.string.home_hide_surfaces else R.string.home_show_surfaces,
                        ),
                        modifier = Modifier.rotate(turn),
                    )
                }
                // At the very end, in line with the marks of the rows above and below.
                OneUiMark(if (common == null) Pending.Checking.mark else surfaceMark(common))
            }
        },
    )
}

/**
 * What a row says while it has no renderer to show. During a run the last one read is not shown: the run is changing
 * it, and the old value would read as the current one.
 */
private enum class Pending(val value: Int, val mark: SurfaceMark) {
    Checking(R.string.home_value_checking, SurfaceMark.Checking),
    Changing(R.string.home_value_changing, SurfaceMark.Checking),
}

/** A single reading in One UI's expanded or mixed group. */
@Composable
private fun SurfaceRow(index: Int, count: Int, reading: SurfaceReading) {
    val renderer = requireNotNull(reading.renderer)
    SurfaceLine(
        index,
        count,
        reading.icon,
        stringResource(reading.name),
        stringResource(renderer.nameRes),
        surfaceMark(renderer),
    )
}

private fun surfaceMark(shown: Renderer): SurfaceMark = when (shown) {
    Renderer.Vulkan -> SurfaceMark.Good
    Renderer.OpenGL -> SurfaceMark.Behind
    Renderer.NotDrawn, Renderer.Unknown -> SurfaceMark.Unknown
}

private data class SurfaceReading(val icon: ImageVector, val name: Int, val hint: Int, val renderer: Renderer?)

internal fun surfaceColumns(width: Int, gap: Int, stripCell: Int, pairCell: Int): Int = when {
    STRIP_CELLS * stripCell + (STRIP_CELLS - 1) * gap <= width -> STRIP_CELLS
    2 * pairCell + gap <= width -> 2
    else -> 1
}

private fun surfaceReadings(renderers: RendererStatus?) = listOf(
    SurfaceReading(
        MaterialSymbols.Outlined.Apps,
        R.string.home_row_new_apps,
        R.string.home_row_new_apps_hint,
        renderers?.newApps,
    ),
    SurfaceReading(
        MaterialSymbols.Outlined.Layers,
        R.string.home_row_system_ui,
        R.string.home_row_system_ui_hint,
        renderers?.systemUi,
    ),
    SurfaceReading(
        MaterialSymbols.Outlined.Home,
        R.string.home_row_launcher,
        R.string.home_row_launcher_hint,
        renderers?.launcher,
    ),
    SurfaceReading(
        MaterialSymbols.Outlined.Keyboard,
        R.string.home_row_keyboard,
        R.string.home_row_keyboard_hint,
        renderers?.keyboard,
    ),
)

private data class SurfaceLayout(val columns: Int, val inset: Dp, val textHeight: Dp)

private val PairBadge = 32.dp
private val PairGap = 8.dp
private val RowBadge = 40.dp
private val RowGap = 16.dp

/** Reserve the same space while checking as for the longest result, even before the first reading arrives. */
@Composable
private fun SurfaceGrid(renderers: RendererStatus?, pending: Pending, quiet: Boolean) {
    val readings = surfaceReadings(renderers)
    // Hold the four names, the possible readings and the words of the multi-word reading.
    val measurer = rememberTextMeasurer(cacheSize = 20)
    val type = MaterialTheme.typography
    val gap = SegmentGap
    val names = readings.map { stringResource(it.name) }
    val values = readings.map { stringResource(it.renderer?.nameRes ?: pending.value) }
    val possible = Renderer.entries.map { stringResource(it.nameRes) } + stringResource(pending.value)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val layout = with(LocalDensity.current) {
            val name = names.maxOf { measurer.measure(it, type.labelLarge, softWrap = false).size.width }
            // Keep whole words. A longer phrase such as "Not drawn yet" can use a second line.
            val word = possible.flatMap { it.split(' ') }.maxOf {
                measurer.measure(it, type.labelMedium, softWrap = false).size.width
            }
            val textWidth = maxOf(name, word)
            val content = maxOf(textWidth, RowBadge.roundToPx())
            val width = constraints.maxWidth
            val spacing = gap.roundToPx()
            val strip = content + 2 * TightInset.roundToPx()
            // Below four columns the icon sits beside the text. Account for each rounded pixel as the row does.
            val pairIcon = PairBadge.roundToPx() + PairGap.roundToPx()
            val pair = textWidth + pairIcon + 2 * CellInset.roundToPx()
            val columns = surfaceColumns(width, spacing, strip, pair)
            val cell = (width - spacing * (columns - 1)) / columns
            val widest = possible.maxOf { measurer.measure(it, type.labelMedium, softWrap = false).size.width }
            val inset = when {
                columns == 1 -> 16.dp
                columns == 2 -> CellInset
                maxOf(content, widest) + 2 * CellInset.roundToPx() <= cell -> CellInset
                else -> TightInset
            }
            val iconSpace = when (columns) {
                1 -> RowBadge.roundToPx() + RowGap.roundToPx()
                2 -> pairIcon
                else -> 0
            }
            val room = (cell - 2 * inset.roundToPx() - iconSpace).coerceAtLeast(1)
            // Reserve space on the pair of labels, so short readings stay centred beside their icon.
            val textHeight = if (widest <= room) {
                0.dp
            } else {
                val limits = Constraints(maxWidth = room)
                val label = names.maxOf { measurer.measure(it, type.labelLarge, softWrap = false).size.height }
                val value = possible.maxOf { measurer.measure(it, type.labelMedium, constraints = limits).size.height }
                (label + value).toDp()
            }
            SurfaceLayout(columns, inset, textHeight)
        }
        val columns = layout.columns
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            repeat(STRIP_CELLS / columns) { row ->
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    repeat(columns) { column ->
                        val index = row * columns + column
                        SurfaceCell(
                            readings[index],
                            names[index],
                            values[index],
                            index,
                            layout,
                            quiet,
                            Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            }
        }
    }
}

private val CellInset = 8.dp
private val TightInset = 4.dp

/** A tap and a long press both explain the surface, even when it has a whole row. */
@Composable
private fun SurfaceCell(
    reading: SurfaceReading,
    name: String,
    value: String,
    position: Int,
    layout: SurfaceLayout,
    quiet: Boolean,
    modifier: Modifier,
) {
    val tone = when (reading.renderer) {
        Renderer.Vulkan -> Tone.Good
        // Not a fault: it is how every restart leaves things, and what wants attention.
        Renderer.OpenGL -> Tone.HeldUp
        else -> Tone.Neutral
    }
    // A tap on a cell does nothing else, so it shows the bubble as well as touch and hold does, and the bubble stays
    // until the next touch elsewhere: a sentence is read slower than the moment a tooltip usually lasts.
    val bubble = rememberTooltipState(isPersistent = true)
    val scope = rememberCoroutineScope()
    val shape = stripCellShape(position, layout.columns)
    // The cell's share of the strip is held by its segment: given to the tooltip, it did not reach the strip.
    Surface(
        modifier = modifier
            .clip(shape)
            .clickable(onClickLabel = stringResource(R.string.home_row_explain)) { scope.launch { bubble.show() } },
        shape = shape,
        color = segmentContainerColor,
    ) {
        BurkanTooltip(stringResource(reading.hint), Modifier.fillMaxSize(), above = true, state = bubble) {
            SurfaceCellContent(reading.icon, name, value, tone.takeUnless { quiet }, layout)
        }
    }
}

@Composable
private fun SurfaceCellContent(icon: ImageVector, name: String, value: String, tone: Tone?, layout: SurfaceLayout) {
    val strip = layout.columns == STRIP_CELLS
    val badge: @Composable (Dp) -> Unit = { size ->
        if (tone != null) {
            BurkanIconBadge(icon, tone = tone, size = size)
        } else {
            Box(Modifier.size(size), contentAlignment = Alignment.Center) {
                Icon(
                    icon,
                    contentDescription = null,
                    modifier = Modifier.size(size * MARK_GLYPH_SHARE),
                    tint = burkanStatusColors.good,
                )
            }
        }
    }
    val text: @Composable () -> Unit = {
        Column(
            modifier = Modifier.heightIn(min = layout.textHeight),
            horizontalAlignment = if (strip) Alignment.CenterHorizontally else Alignment.Start,
            verticalArrangement = if (strip) Arrangement.Top else Arrangement.Center,
        ) {
            Text(name, style = MaterialTheme.typography.labelLarge)
            Text(
                value,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = if (strip && layout.textHeight > 0.dp) TextAlign.Center else TextAlign.Unspecified,
            )
        }
    }
    if (!strip) {
        val paired = layout.columns == 2
        Row(
            modifier = Modifier.fillMaxWidth()
                .padding(horizontal = layout.inset, vertical = if (paired) 8.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (paired) PairGap else RowGap),
        ) {
            badge(if (paired) PairBadge else RowBadge)
            text()
        }
    } else {
        val wrapped = layout.textHeight > 0.dp
        Column(
            modifier = Modifier.fillMaxWidth()
                .padding(start = layout.inset, end = layout.inset, top = 12.dp, bottom = if (wrapped) 4.dp else 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (wrapped) 4.dp else 8.dp),
        ) {
            badge(if (wrapped) 36.dp else 40.dp)
            text()
        }
    }
}

/** A mark's glyph and colour in the Material style, as the open apps row draws it. */
@Composable
private fun materialMark(mark: SurfaceMark): Pair<ImageVector, Color> {
    val scheme = MaterialTheme.colorScheme
    val status = burkanStatusColors
    return when (mark) {
        SurfaceMark.Good -> MaterialSymbols.Outlined.Check_circle to status.good
        // Not a fault: it is how every restart leaves things. It wants attention, so it is held up's amber, and the
        // error colour is kept for what has failed.
        SurfaceMark.Behind -> MaterialSymbols.Outlined.Error to status.heldUp
        SurfaceMark.Even -> MaterialSymbols.Outlined.Remove to scheme.onSurfaceVariant
        SurfaceMark.Unknown -> MaterialSymbols.Outlined.Help to scheme.onSurfaceVariant
        SurfaceMark.Checking -> MaterialSymbols.Outlined.Hourglass to scheme.onSurfaceVariant
    }
}

/**
 * The open apps, as one more row of the list: how many still draw with the renderer new apps no longer get, or
 * that all of them have caught up. With some behind, the row opens their names and the offer to restart them.
 * [behind] null while [checking] is a placeholder: they are read after the status, and take a second or two
 * longer. Null afterwards, they could not be read. With [newApps] null, the row says what [pending] says.
 */
@Composable
private fun OpenAppsRow(
    index: Int,
    count: Int,
    newApps: Renderer?,
    behind: List<BehindApp>?,
    checking: Boolean,
    pending: Pending,
    onShow: (() -> Unit)?,
) {
    val label = stringResource(R.string.home_row_open_apps)
    when {
        newApps == null -> SurfaceLine(
            index,
            count,
            MaterialSymbols.Outlined.Web_asset,
            label,
            stringResource(pending.value),
            pending.mark,
        )

        newApps == Renderer.Unknown || behind == null -> {
            // Still being read only while the apps themselves are asked about.
            val unknown = newApps == Renderer.Unknown || !checking
            SurfaceLine(
                index,
                count,
                MaterialSymbols.Outlined.Web_asset,
                label,
                stringResource(if (unknown) R.string.renderer_unknown else R.string.home_value_checking),
                if (unknown) SurfaceMark.Unknown else SurfaceMark.Checking,
            )
        }

        behind.isEmpty() -> SurfaceLine(
            index,
            count,
            MaterialSymbols.Outlined.Web_asset,
            label,
            stringResource(R.string.home_open_apps_all, stringResource(newApps.nameRes)),
            // Caught up with whatever new apps get, which after going back is OpenGL: neither good nor bad then.
            if (newApps == Renderer.Vulkan) SurfaceMark.Good else SurfaceMark.Even,
        )

        else -> SurfaceLine(
            index,
            count,
            MaterialSymbols.Outlined.Web_asset,
            label,
            pluralStringResource(
                R.plurals.home_open_apps_behind,
                behind.size,
                behind.size,
                stringResource(newApps.other().nameRes),
            ),
            SurfaceMark.Behind,
            onClick = onShow,
        )
    }
}

/** What a row of the surfaces list says at a glance, beside its words. */
private enum class SurfaceMark {
    Good,
    Behind,

    /** Known, and neither good nor bad: a question mark would say it was not known. */
    Even,
    Unknown,
    Checking,
}

@Composable
private fun SurfaceLine(
    index: Int,
    count: Int,
    icon: ImageVector,
    label: String,
    value: String,
    surfaceMark: SurfaceMark,
    onClick: (() -> Unit)? = null,
) {
    if (LocalAppStyle.current == AppStyle.OneUi) {
        BurkanSegmentItem(
            index = index,
            count = count,
            headline = label,
            supporting = value,
            // One UI's rows carry no chevron: a row that opens something has its value in the accent instead.
            supportingColor = if (onClick != null) accentTextColor else null,
            onClick = onClick,
            leading = { Icon(icon, contentDescription = null) },
            trailing = { OneUiMark(surfaceMark) },
        )
        return
    }
    val (mark, markColor) = materialMark(surfaceMark)
    val measurer = rememberTextMeasurer()
    val type = MaterialTheme.typography
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Row insets, leading icon, text gaps, status mark and optional chevron.
        val chrome = 32.dp + 24.dp + 32.dp + 30.dp + if (onClick != null) 34.dp else 0.dp
        val room = with(LocalDensity.current) { (maxWidth - chrome).roundToPx() }
        val below = measurer.measure(label, type.titleMedium, softWrap = false).size.width +
            measurer.measure(value, type.bodyMedium, softWrap = false).size.width > room
        BurkanSegmentItem(
            index = index,
            count = count,
            headline = label,
            supporting = value.takeIf { below },
            onClick = onClick,
            leading = { Icon(icon, contentDescription = null) },
            trailing = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!below) TrailingText(value)
                    Icon(mark, contentDescription = null, modifier = Modifier.size(20.dp), tint = markColor)
                    // The one row here that opens something says so, as the rows that do elsewhere on the screen.
                    if (onClick != null) Icon(BurkanIcons.Next, contentDescription = null)
                }
            },
        )
    }
}

/** A surface's mark in One UI: a solid disc at the end of its row. */
@Composable
private fun OneUiMark(mark: SurfaceMark) {
    val (icon, tone) = when (mark) {
        SurfaceMark.Good -> MaterialSymbols.Outlined.Check to Tone.Good
        // Not a fault: it is how every restart leaves things. It is what wants attention, so it is orange.
        SurfaceMark.Behind -> MaterialSymbols.Outlined.Priority_high to Tone.HeldUp
        SurfaceMark.Even -> MaterialSymbols.Outlined.Remove to Tone.Neutral
        SurfaceMark.Unknown -> MaterialSymbols.Outlined.Question_mark to Tone.Neutral
        SurfaceMark.Checking -> MaterialSymbols.Outlined.Hourglass to Tone.Neutral
    }
    StatusMark(icon, tone, 24.dp)
}

/** What a row says at its end, in Material: a value that only informs. */
@Composable
private fun TrailingText(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** The strip's cells, side by side at the top of their group. */
private const val STRIP_CELLS = 4

/**
 * The shape of the strip's cell at [position]: the group's large corners at its outer top corners, Material's extra
 * small ones wherever it meets another segment, beside it or under it.
 */
@Composable
@ReadOnlyComposable
private fun stripCellShape(position: Int, columns: Int): Shape {
    val outer = MaterialTheme.shapes.large
    val inner = MaterialTheme.shapes.extraSmall
    return outer.copy(
        topStart = if (position == 0) outer.topStart else inner.topStart,
        topEnd = if (position == columns - 1) outer.topEnd else inner.topEnd,
        bottomStart = inner.bottomStart,
        bottomEnd = inner.bottomEnd,
    )
}
