package io.github.barqallayl.burkan.feature.status.ui

import io.github.barqallayl.burkan.core.model.AppErrorType
import io.github.barqallayl.burkan.core.model.Renderer
import io.github.barqallayl.burkan.feature.apply.data.ApplyRunState
import io.github.barqallayl.burkan.feature.log.ui.failureReason
import io.github.barqallayl.burkan.feature.status.model.Headline
import io.github.barqallayl.burkan.feature.status.model.headline

/** The answer the status card gives, once the status is read: null while it is read, and when it could not be. */
val HomeState.headline: Headline?
    get() = (status as? StatusState.Loaded)?.status?.headline(systemUiAtNextLock)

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
}

val HomeState.mainAction: MainAction
    get() = when {
        run is ApplyRunState.Running -> MainAction.Cancel
        runSteps.isNotEmpty() ->
            if (finishedRun?.failureReason == AppErrorType.KeyboardNotRestored) MainAction.ChooseKeyboard else MainAction.Done
        status is StatusState.Failed -> MainAction.Retry
        else -> when (headline) {
            Headline.VulkanActive -> behind?.takeIf { it.isNotEmpty() }?.let { MainAction.RestartBehind(it.size) }
                ?: MainAction.ApplyQuietly
            // System UI switches at the next lock by itself; applying now would lock the phone in front of its owner.
            Headline.WaitingForLock -> MainAction.ApplyQuietly
            Headline.NotApplied, Headline.PartlyApplied, Headline.Unknown, null -> MainAction.Apply
        }
    }
