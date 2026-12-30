package io.github.barqallayl.burkan.feature.status.ui

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.outlined.Hourglass
import com.composables.icons.materialsymbols.outlined.Link
import com.composables.icons.materialsymbols.outlined.Lock
import io.github.barqallayl.burkan.R
import io.github.barqallayl.burkan.core.model.AppErrorType
import io.github.barqallayl.burkan.core.model.type
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.LocalAppStyle
import io.github.barqallayl.burkan.designsystem.burkanMotion
import io.github.barqallayl.burkan.designsystem.burkanStatusColors
import io.github.barqallayl.burkan.designsystem.component.BurkanIconBadge
import io.github.barqallayl.burkan.designsystem.component.BurkanSegment
import io.github.barqallayl.burkan.designsystem.component.BurkanTonalButton
import io.github.barqallayl.burkan.designsystem.component.GroupGap
import io.github.barqallayl.burkan.designsystem.component.Tone
import io.github.barqallayl.burkan.designsystem.component.burkanTonalButtonColors
import io.github.barqallayl.burkan.designsystem.component.segmentContainerColor
import io.github.barqallayl.burkan.feature.apply.model.WaitReason

/**
 * What the automatic apply is waiting for, if anything, and whether Android will end the pairing. Each notice opens
 * and closes its own room, with the gap above it, so the cards under it slide instead of jumping. In the Material
 * style they wait while Home is given over to a run: none of them is about it, and it is what the user is watching.
 */
@Composable
internal fun ColumnScope.Notices(state: HomeState, onOpenDeveloperOptions: () -> Unit, onKeepPairing: () -> Unit) {
    val held = LocalAppStyle.current == AppStyle.Material && state.showsRun
    // Each is said once: not where the status card already says the same.
    val noWifiShown = (state.status as? StatusState.Failed)?.error?.type() == AppErrorType.NoWifi
    val waitingFor = state.waitingFor.takeUnless { it == WaitReason.Wifi && noWifiShown }
    // The last reason is kept while its notice closes, so it does not empty before it has gone.
    var lastWait by remember { mutableStateOf(waitingFor) }
    if (waitingFor != null) lastWait = waitingFor
    SlidingNotice(visible = waitingFor != null && !held) {
        lastWait?.let { WaitingNotice(it, onOpenDeveloperOptions) }
    }
    // When System UI is all that is left, the headline says it; with more left, the notice says why System UI waits.
    SlidingNotice(visible = state.showsNextLockNotice && !held && state.runLine != RunLine.Postponed) { NextLockNotice() }
    SlidingNotice(visible = state.pairingCanLapse && !held) { PairingLapseNotice(onKeepPairing) }
}

@Composable
private fun ColumnScope.SlidingNotice(visible: Boolean, content: @Composable () -> Unit) {
    val motion = burkanMotion
    AnimatedVisibility(
        visible = visible,
        enter = motion.expandInPlace(),
        exit = motion.shrinkInPlace(),
    ) {
        Box(modifier = Modifier.padding(top = GroupGap)) { content() }
    }
}

/**
 * Something to know that is not the answer: an icon in a badge, then whatever it has to say. In the Material style it
 * is a segment like the others with only its badge in the held-up amber, so that the picture above stays the
 * strongest thing on the screen. One UI's is amber all over, apart from the status.
 */
@Composable
private fun NoticeCard(
    icon: ImageVector,
    centred: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = burkanStatusColors
    val oneUi = LocalAppStyle.current == AppStyle.OneUi
    BurkanSegment(
        index = 0,
        count = 1,
        containerColor = if (oneUi) colors.heldUpContainer else segmentContainerColor,
        contentColor = if (oneUi) colors.onHeldUpContainer else MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = if (centred) Alignment.CenterVertically else Alignment.Top,
        ) {
            if (oneUi) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(colors.onHeldUpContainer.copy(alpha = BADGE_TINT), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
                }
            } else {
                BurkanIconBadge(icon, tone = Tone.HeldUp)
            }
            Column(
                // A notice comes and goes by itself, so it is read out when it comes.
                modifier = Modifier
                    .weight(1f)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                verticalArrangement = Arrangement.spacedBy(4.dp),
                content = content,
            )
        }
    }
}

private const val BADGE_TINT = 0.14f

/** Something the automatic apply is waiting for. */
@Composable
private fun Notice(
    icon: ImageVector,
    title: Int,
    text: Int,
    action: (@Composable () -> Unit)? = null,
) {
    NoticeCard(icon) {
        Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
        Text(
            stringResource(text),
            style = MaterialTheme.typography.bodyMedium,
            color = LocalContentColor.current.copy(alpha = NOTICE_TEXT_ALPHA),
        )
        if (action != null) Box(Modifier.padding(top = 8.dp)) { action() }
    }
}

private const val NOTICE_TEXT_ALPHA = 0.8f

@Composable
private fun WaitingNotice(reason: WaitReason, onOpenDeveloperOptions: () -> Unit) {
    when (reason) {
        WaitReason.Wifi ->
            Notice(
                MaterialSymbols.Outlined.Hourglass,
                R.string.home_waiting_wifi_title,
                R.string.home_waiting_wifi_text,
            )

        WaitReason.TrustedNetwork -> Notice(
            MaterialSymbols.Outlined.Hourglass,
            R.string.home_waiting_network_title,
            R.string.home_waiting_network_text,
        ) { NoticeButton(R.string.home_waiting_open_developer_options, onOpenDeveloperOptions) }

        WaitReason.AnotherNetwork -> Notice(
            MaterialSymbols.Outlined.Hourglass,
            R.string.home_waiting_another_network_title,
            R.string.home_waiting_another_network_text,
        ) { NoticeButton(R.string.home_waiting_open_developer_options, onOpenDeveloperOptions) }
    }
}

/** One UI's is a pill in the notice's own tint: the scheme's button colours are not made to sit on amber. */
@Composable
private fun NoticeButton(@StringRes label: Int, onClick: () -> Unit) {
    val colors = burkanStatusColors
    BurkanTonalButton(
        onClick = onClick,
        colors = if (LocalAppStyle.current == AppStyle.OneUi) {
            ButtonDefaults.filledTonalButtonColors(
                containerColor = colors.onHeldUpContainer.copy(alpha = BADGE_TINT),
                contentColor = colors.onHeldUpContainer,
            )
        } else {
            burkanTonalButtonColors()
        },
    ) {
        Text(stringResource(label))
    }
}

@Composable
private fun NextLockNotice() {
    Notice(MaterialSymbols.Outlined.Lock, R.string.home_next_lock_title, R.string.home_next_lock_text)
}

/** Android ends a pairing some days after it was made, unless that limit is switched off. */
@Composable
private fun PairingLapseNotice(onKeepPairing: () -> Unit) {
    Notice(MaterialSymbols.Outlined.Link, R.string.home_pairing_lapse_title, R.string.pairing_limit_text) {
        NoticeButton(R.string.pairing_limit_action, onKeepPairing)
    }
}
