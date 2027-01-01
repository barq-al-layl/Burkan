package io.github.barqallayl.burkan.feature.apply.model

import io.github.barqallayl.burkan.core.model.AppError

/** What a run does. */
enum class ApplyKind {
    /** Set the property and restart the three system surfaces. */
    Light,

    /** Restart every app, then put back what that disturbs. */
    Full,

    /**
     * Restart only the apps that are open and still draw with the renderer new apps no longer get, then put back
     * what that disturbs. The system surfaces are left as they are.
     */
    OpenApps,

    /** Clear the property and restart the three system surfaces, so the phone is back on OpenGL. */
    Revert,
}

/**
 * How many apps a full apply restarts, chosen each time one is started: every app unless the user picks fewer.
 * [limit] is the number of most recently used apps to restart; null restarts every app.
 */
enum class RestartScope(val limit: Int?) {
    All(null),
    Recent30(30),
    Recent70(70),
}

/** What started a run. */
enum class RunTrigger {
    Manual,

    /** The automatic apply after a restart. The user has just unlocked, so System UI is left for the next lock. */
    Boot,

    /** The rest of the automatic apply after a restart: System UI, restarted once the phone has locked. */
    AtLock,

    /**
     * Something outside the app's own screens: its shortcut, or another app that the user lets start runs. Nobody
     * was asked first, so System UI is restarted only if the phone is locked, and left for the next lock otherwise.
     */
    External,
}

/** True for a run nobody confirmed on the screen just before: it must not lock a phone that is in use. */
val RunTrigger.isUnattended: Boolean
    get() = this == RunTrigger.External

/** The device settings a full apply disturbs, and puts back. */
enum class RestoredSetting {
    AutoRotation,
    AccessibilityServices,
    EdgeEnabled,
    EdgePanels,
}

/** What a step of a run does, in terms a person can be shown. */
sealed interface StepKind {
    data object SetRenderer : StepKind

    /** The property is cleared, so new apps start on OpenGL again. */
    data object ClearRenderer : StepKind
    data class StopApps(val count: Int) : StepKind
    data object RestartSystemUi : StepKind
    data object RestartLauncher : StepKind
    data class RelaunchApps(val count: Int) : StepKind
    data object RestartKeyboard : StepKind
    data class RestoreSetting(val setting: RestoredSetting) : StepKind

    /** Everything back on OpenGL, after parts of the phone kept crashing on Vulkan. */
    data object GoBack : StepKind
}

/** How far a step over many apps has got: [done] of its [total] apps. */
data class AppProgress(val done: Int, val total: Int) {
    val fraction: Float get() = if (total == 0) 0f else done.toFloat() / total
}

/** One finished step: [failure] is null when it succeeded. */
data class StepRecord(val kind: StepKind, val failure: AppError? = null)

sealed interface ApplyError : AppError {
    /** The command ran but reported failure. */
    data class CommandFailed(val exitCode: Int, val stderr: String) : ApplyError

    /** `pm list packages` listed nothing, so a full apply has nothing to work from. */
    data object NoPackagesListed : ApplyError

    /** Android would not say which apps were used lately, so a run limited to those had nothing to go by. */
    data object RecentAppsUnknown : ApplyError

    /** The value was written but did not read back the same after every retry. */
    data class SettingNotRestored(val setting: RestoredSetting) : ApplyError

    /** System UI was restarted less than a minute ago, so it was left alone: see `SystemUiCooldown`. */
    data object SystemUiRestartedRecently : ApplyError

    /** System UI came back, or was still answering, on a renderer other than Vulkan. */
    data object SystemUiNotOnVulkan : ApplyError

    /** Going back to OpenGL, System UI came back, or was still answering, on Vulkan. */
    data object SystemUiStillOnVulkan : ApplyError

    /** Restarting the keyboard changed the default keyboard, and it could not be put back. */
    data object KeyboardNotRestored : ApplyError

    /**
     * The settings a full apply has to put back could not be kept before it changed anything, so it changed nothing:
     * had its process died, nothing would have put them back.
     */
    data object SettingsNotKept : ApplyError

    /** Vulkan does not work on this phone as it is now: applying it unasked, after a restart, is over with these. */
    sealed interface VulkanTrouble : ApplyError

    /** Burkan tried Vulkan on itself first, and that crashed. Nothing of the phone was moved to it. */
    data object TrialCrashed : VulkanTrouble

    /** Parts of the phone kept crashing on Vulkan. The run went back to OpenGL. */
    data object CrashesOnVulkan : VulkanTrouble

    /** They kept crashing, and the run could not go back to OpenGL. A restart of the phone does. */
    data object NotBackOnOpenGl : VulkanTrouble

    /**
     * The run went back to OpenGL, but for System UI, which had come up well on Vulkan. Restarting it once more would
     * lock the phone again, and One UI takes two restarts within a minute badly.
     */
    data object SystemUiLeftOnVulkan : VulkanTrouble

    /** The phone restarted in the middle of a run to Vulkan, twice in a row. */
    data object RestartedDuringRuns : VulkanTrouble
}

/** What the automatic apply after a restart is waiting for before it can connect. */
enum class WaitReason {
    /** The phone is not on Wi-Fi. */
    Wifi,

    /** Android refused wireless debugging on this network until the user allows it. */
    TrustedNetwork,

    /**
     * Wireless debugging did not start on this network, as from Android 17 on. The network may not be allowed, or it is
     * and starting failed: Android does not say which.
     */
    AnotherNetwork,
}

/**
 * Where the automatic apply after a restart stands. [triedNetwork] is the handle of the network the last attempt was
 * made on, so that network coming up again does not start the same failing attempt. [systemUiAtNextLock] is set when
 * the run after a restart left System UI for the next time the phone locks, so as not to lock a phone the user has
 * just unlocked. [lockRetries] counts the runs at the lock that could not connect and are tried again.
 */
data class AutoApplyState(
    val waitingFor: WaitReason? = null,
    val triedNetwork: Long? = null,
    val systemUiAtNextLock: Boolean = false,
    val lockRetries: Int = 0,
)
