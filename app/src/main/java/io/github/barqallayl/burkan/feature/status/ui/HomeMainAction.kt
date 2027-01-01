package io.github.barqallayl.burkan.feature.status.ui

import io.github.barqallayl.burkan.core.model.AppErrorType
import io.github.barqallayl.burkan.core.model.Renderer
import io.github.barqallayl.burkan.core.model.settingsPage
import io.github.barqallayl.burkan.feature.apply.data.ApplyRunState
import io.github.barqallayl.burkan.feature.apply.model.RestoredSetting
import io.github.barqallayl.burkan.feature.log.ui.failureReason
import io.github.barqallayl.burkan.feature.log.ui.unrestoredSetting
import io.github.barqallayl.burkan.feature.status.model.Headline
import io.github.barqallayl.burkan.feature.status.model.headline

/** The answer the status card gives, once the status is read: null while it is read, and when it could not be. */
val HomeState.headline: Headline?
    get() {
        val read = (status as? StatusState.Loaded)?.status ?: return null
        if (read.newApps == Renderer.Unknown && read.systemUi == Renderer.Unknown &&
            read.launcher == Renderer.Unknown && read.keyboard == Renderer.Unknown
        ) {
            return Headline.Unknown
        }
        return read.headline(systemUiAtNextLock)
    }

/**
 * Whether Home says that System UI waits for the next lock, beside a status that has more than System UI left. When
 * System UI is all that is left the headline says it, and until the phone has been read there is nothing to say it
 * beside: the notice speaks of what was read, never of what was last known.
 */
val HomeState.showsNextLockNotice: Boolean
    get() {
        val read = (status as? StatusState.Loaded)?.status ?: return false
        return systemUiAtNextLock && read.systemUi == Renderer.OpenGL && headline == Headline.PartlyApplied
    }

/**
 * What Home offers as its one main action, which follows what there is to do. Material docks it at the foot of the
 * screen; One UI puts it first in the summary card.
 */
sealed interface MainAction {
    /** Something is not on Vulkan: Apply now, as the action that matters. */
    data object Apply : MainAction

    /** Nothing is left to do, or what is left happens by itself: Apply now is still there, but quiet. */
    data object ApplyQuietly : MainAction

    /** Vulkan is active and [count] open apps are left behind: restarting them is what is left to do. */
    data class RestartBehind(val count: Int) : MainAction

    /** The phone cannot be asked, so nothing can be applied either: asking it again is what there is to do. */
    data object Retry : MainAction

    /** A run is under way, and the action stops it. */
    data object Cancel : MainAction

    /** A run has ended and its steps are still shown: the user puts them away once they have seen how it went. */
    data object Done : MainAction

    /**
     * A run has ended and could not put the user's keyboard back: choosing it again is the one thing left to do, and
     * puts the run away as [Done] would.
     */
    data object ChooseKeyboard : MainAction

    /**
     * A run has ended and could not put [setting] back: opening its page in Settings is what is left to do, and puts
     * the run away as [Done] would. Only for a setting that has a page to open.
     */
    data class OpenSetting(val setting: RestoredSetting) : MainAction
}

val HomeState.mainAction: MainAction
    get() = when {
        run is ApplyRunState.Running -> MainAction.Cancel
        runSteps.isNotEmpty() -> {
            val setting = finishedRun?.unrestoredSetting?.takeIf { it.settingsPage != null }
            when {
                finishedRun?.failureReason == AppErrorType.KeyboardNotRestored -> MainAction.ChooseKeyboard
                setting != null -> MainAction.OpenSetting(setting)
                else -> MainAction.Done
            }
        }
        status is StatusState.Failed -> MainAction.Retry
        else -> when (headline) {
            Headline.VulkanActive -> behind?.takeIf { it.isNotEmpty() }?.let { MainAction.RestartBehind(it.size) }
                ?: MainAction.ApplyQuietly
            // System UI switches at the next lock by itself; applying now would lock the phone in front of its owner.
            Headline.WaitingForLock -> MainAction.ApplyQuietly
            Headline.Unknown -> MainAction.Retry
            Headline.NotApplied, Headline.PartlyApplied, null -> MainAction.Apply
        }
    }

/**
 * The same spot on Home can turn from Apply into Cancel, or from Done back into Apply, between two taps.
 * Remember the first tap across those changes, including when the system skips animations.
 */
internal class HomeActionGuard(private val timeoutMillis: Long, private val now: () -> Long) {
    private var lastTap: Long? = null

    fun guard(action: () -> Unit): () -> Unit = { perform(action) }

    fun perform(action: () -> Unit) {
        val time = now()
        val previous = lastTap
        if (previous != null && time - previous <= timeoutMillis) return
        lastTap = time
        action()
    }

    // A confirmation is a separate decision. Guard the control revealed underneath it, not the confirmation.
    fun confirmed(action: () -> Unit) {
        lastTap = now()
        action()
    }
}

/** Why one of the rarer actions in Material's split button menu cannot be taken now. */
enum class MenuBlock {
    /** The phone cannot be asked, so it cannot be told to do anything either. */
    Unreachable,

    /** The phone is being read: what is on Vulkan is not known yet. */
    Reading,

    /** Nothing is on Vulkan, so there is nothing to go back from. */
    NothingOnVulkan,
}

/**
 * Whether the split button's menu opens. Not while a run is under way, nor until the user has seen how one went:
 * Done is then the one thing to do. A phone that cannot be read does not close it: the menu then says why each of
 * its actions cannot be taken.
 */
val HomeState.menuOpens: Boolean
    get() = run == ApplyRunState.Idle && runSteps.isEmpty()

/** Why Restart all apps cannot be taken now, or null when it can. */
val HomeState.restartAllBlock: MenuBlock?
    get() = if (status is StatusState.Failed) MenuBlock.Unreachable else null

/** Why Back to OpenGL cannot be taken now, or null when it can: only once something is on Vulkan. */
val HomeState.revertBlock: MenuBlock?
    get() = when (status) {
        is StatusState.Failed -> MenuBlock.Unreachable
        StatusState.Loading -> MenuBlock.Reading
        is StatusState.Loaded -> when (headline) {
            Headline.VulkanActive, Headline.PartlyApplied, Headline.WaitingForLock -> null
            Headline.NotApplied, Headline.Unknown, null -> MenuBlock.NothingOnVulkan
        }
    }
