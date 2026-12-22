package io.github.barqallayl.burkan.feature.setup.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.outlined.Chevron_right
import com.composables.icons.materialsymbols.outlined.Expand_more
import com.composables.icons.materialsymbols.outlined.Touch_app
import io.github.barqallayl.burkan.R
import io.github.barqallayl.burkan.designsystem.burkanMotion
import io.github.barqallayl.burkan.designsystem.component.ActionHeight
import io.github.barqallayl.burkan.designsystem.component.BurkanSegment
import io.github.barqallayl.burkan.designsystem.component.BurkanTextButton
import io.github.barqallayl.burkan.designsystem.component.BurkanTopBar
import io.github.barqallayl.burkan.designsystem.component.GroupGap
import io.github.barqallayl.burkan.designsystem.component.ScreenMargin
import io.github.barqallayl.burkan.designsystem.component.SegmentedColumn
import io.github.barqallayl.burkan.designsystem.component.burkanButtonShapes
import io.github.barqallayl.burkan.designsystem.component.burkanTonalButtonColors
import io.github.barqallayl.burkan.designsystem.component.readableWidth
import io.github.barqallayl.burkan.designsystem.emphasis
import kotlinx.coroutines.launch

/**
 * How far through setup the user is: [step] of [count], counted from 1, with [done] of them finished. The bar shows
 * what is done; TalkBack reads the step.
 */
internal data class StepProgress(val step: Int, val count: Int, val done: Int)

/**
 * The frame every screen of getting started after Welcome shares, as Material's setup flows have it: a bar with the
 * way back and, in [actions], what else can be done, one bar of progress under it, then the page. The page brings its
 * own action docked at its foot, so that it slides in and out with it.
 */
@Composable
internal fun GettingStartedFrame(
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    progress: StepProgress? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable () -> Unit,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            Column {
                // The page's own heading names it: the bar holds only the way back and the menu.
                BurkanTopBar(title = "", onBack = onBack, actions = actions)
                if (progress != null) StepBar(progress)
            }
        },
    ) { innerPadding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding()),
        ) {
            content()
        }
    }
}

/** One bar for the whole of setup, filling as steps are done. It is the only count of them on the screen. */
@Composable
private fun StepBar(progress: StepProgress) {
    val motion = burkanMotion
    val fraction by animateFloatAsState(
        progress.done.toFloat() / progress.count,
        animationSpec = motion.move(),
        label = "setup progress",
    )
    val label = stringResource(R.string.setup_step_of, progress.step, progress.count)
    LinearProgressIndicator(
        progress = { fraction },
        modifier = Modifier
            .padding(horizontal = ScreenMargin)
            .readableWidth()
            // After the cap: an indicator left to its own width is a short one.
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = label },
    )
}

/**
 * A page of getting started: what it is about in its header, what it holds under it, scrolling if the text is large,
 * and [dock], its actions, held at the foot in reach of the thumb whatever the text above does.
 */
@Composable
internal fun GettingStartedPage(
    dock: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenMargin)
                .padding(top = 32.dp, bottom = GroupGap)
                .readableWidth(),
            verticalArrangement = Arrangement.spacedBy(GroupGap),
            content = content,
        )
        dock()
    }
}

/** A page's mark, its heading and what it asks, set as Material's setup screens set theirs. */
@Composable
internal fun PageHeader(icon: @Composable () -> Unit, title: String, text: String) {
    Column(modifier = Modifier.padding(horizontal = 8.dp)) {
        icon()
        Text(
            title,
            style = emphasis(
                MaterialTheme.typography.headlineMedium,
                MaterialTheme.typography.headlineMediumEmphasized,
            ),
            modifier = Modifier
                .padding(top = 24.dp)
                .semantics { heading() },
        )
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp),
        )
    }
}

/** The size of a page's mark. */
internal val PageMarkSize = 64.dp

/**
 * A page's actions, docked: the [primary] action filled and as wide as the page, or beside a [secondary]. The
 * secondary is tonal and shares the width when it is a choice as good as the primary; [secondaryQuiet] makes it a text
 * button at the start, as Material's setup sets a Skip, when it is only the way past. A page with nothing to do, as
 * while it works or shows its tick, keeps the room, so that nothing above it moves. A change of what it offers
 * cross-fades.
 */
@Composable
internal fun PageDock(
    primary: String?,
    onPrimary: () -> Unit,
    secondary: String? = null,
    onSecondary: () -> Unit = {},
    secondaryQuiet: Boolean = false,
) {
    val motion = burkanMotion
    AnimatedContent(
        targetState = primary to secondary,
        transitionSpec = { fadeIn(motion.appear()) togetherWith fadeOut(motion.vanish()) },
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = ScreenMargin)
            .padding(top = 12.dp, bottom = GroupGap)
            .readableWidth()
            .heightIn(min = ActionHeight),
        label = "page actions",
    ) { (primaryLabel, secondaryLabel) ->
        // Full width even with nothing in it, so a button fading away fades in place, not squeezed to nothing.
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (secondaryLabel != null && secondaryQuiet) {
                BurkanTextButton(onClick = onSecondary, modifier = Modifier.heightIn(min = ActionHeight)) {
                    Text(secondaryLabel, style = ButtonDefaults.textStyleFor(ActionHeight))
                }
            } else if (secondaryLabel != null) {
                FilledTonalButton(
                    onClick = onSecondary,
                    shapes = burkanButtonShapes(ActionHeight),
                    colors = burkanTonalButtonColors(),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = ActionHeight),
                ) {
                    Text(secondaryLabel, style = ButtonDefaults.textStyleFor(ActionHeight))
                }
            }
            if (primaryLabel != null) {
                Button(
                    onClick = onPrimary,
                    shapes = burkanButtonShapes(ActionHeight),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = ActionHeight),
                ) {
                    Text(
                        primaryLabel,
                        textAlign = TextAlign.Center,
                        style = ButtonDefaults.textStyleFor(ActionHeight),
                    )
                }
            }
        }
    }
}

/**
 * Where a step is done in Settings, drawn as the rows the user goes through: each screen's row in turn, and last the
 * one to act on, picked out with what to do there. The rows look like Settings' own and open it as they promise:
 * any of them does [onClick], the page's own action. TalkBack does not offer them as buttons, since the page's docked
 * button is the same action with a name of its own; they hear the way as one line instead, since the page's text leaves it to the rows.
 */
@Composable
internal fun SettingsPath(rows: List<String>, target: String, act: String, onClick: () -> Unit) {
    val way = (rows + target).joinToString(" › ") + ": " + act
    SegmentedColumn(modifier = Modifier.clearAndSetSemantics { contentDescription = way }) {
        val count = rows.size + 1
        rows.forEachIndexed { index, row ->
            BurkanSegment(index = index, count = count, onClick = onClick) {
                PathRow(
                    row,
                    trailing = {
                        Icon(
                            MaterialSymbols.Outlined.Chevron_right,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    },
                )
            }
        }
        BurkanSegment(
            index = rows.size,
            count = count,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            onClick = onClick,
        ) {
            PathRow(
                target,
                leading = { Icon(MaterialSymbols.Outlined.Touch_app, contentDescription = null) },
                trailing = {
                    Text(
                        act,
                        style = emphasis(
                            MaterialTheme.typography.labelLarge,
                            MaterialTheme.typography.labelLargeEmphasized,
                        ),
                    )
                },
            )
        }
    }
}

@Composable
private fun PathRow(
    text: String,
    leading: (@Composable () -> Unit)? = null,
    trailing: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading?.invoke()
        Text(text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        trailing()
    }
}

/**
 * "Can't find it?": the help for a step done in Settings, closed until asked for, so the page leads with what most
 * people need. TalkBack hears whether it is open.
 */
@Composable
internal fun FindHelp(text: String) {
    val motion = burkanMotion
    var open by rememberSaveable { mutableStateOf(false) }
    val rotation by animateFloatAsState(if (open) 180f else 0f, motion.move(), label = "help arrow")
    val state = stringResource(if (open) R.string.setup_help_open else R.string.setup_help_closed)
    val requester = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    Column(
        modifier = Modifier
            .animateContentSize(motion.settle())
            // Opened near the foot of the page, the help would open under the docked action: the page follows it
            // as it grows.
            .bringIntoViewRequester(requester)
            .onSizeChanged { if (open) scope.launch { requester.bringIntoView() } },
    ) {
        BurkanTextButton(
            onClick = { open = !open },
            modifier = Modifier.semantics { stateDescription = state },
        ) {
            Text(stringResource(R.string.setup_help))
            Spacer(Modifier.size(ButtonDefaults.IconSpacing))
            Icon(
                MaterialSymbols.Outlined.Expand_more,
                contentDescription = null,
                modifier = Modifier
                    .size(ButtonDefaults.IconSize)
                    .rotate(rotation),
            )
        }
        AnimatedVisibility(visible = open, enter = motion.expandInPlace(), exit = motion.shrinkInPlace()) {
            Text(
                text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 4.dp),
            )
        }
    }
}

/** A line under a page's heading with an icon to its side: what the page found, or what stands in its way. */
@Composable
internal fun PageNote(icon: @Composable () -> Unit, text: String, color: Color? = null) {
    Row(
        modifier = Modifier.padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon()
        Text(
            text,
            style = emphasis(MaterialTheme.typography.bodyLarge, MaterialTheme.typography.bodyLargeEmphasized),
            color = color ?: MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}

/** An icon the size of a page note's text, for its side. */
@Composable
internal fun NoteIcon(icon: ImageVector, tint: Color = MaterialTheme.colorScheme.primary) {
    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
}
