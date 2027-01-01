package io.github.barqallayl.burkan.feature.apply.data

import io.github.barqallayl.burkan.core.model.Renderer
import io.github.barqallayl.burkan.core.shell.PackageName
import io.github.barqallayl.burkan.core.shell.SettingKey
import io.github.barqallayl.burkan.core.shell.ShellCommand
import io.github.barqallayl.burkan.core.shell.ShellCommands
import io.github.barqallayl.burkan.feature.apply.model.RestoredSetting
import io.github.barqallayl.burkan.feature.apply.model.StepKind

/** One step of a run. */
sealed interface ApplyStep {
    val kind: StepKind

    /**
     * Runs [commands] in order; a non-zero exit fails the step at that command. A step over many apps sends them a
     * batch at a time, and [appCounts] says how many apps each command covers, so the run can say how far it has got;
     * it is empty for a step that counts nothing.
     */
    data class Run(
        override val kind: StepKind,
        val commands: List<ShellCommand>,
        val appCounts: List<Int> = emptyList(),
    ) : ApplyStep {
        constructor(kind: StepKind, command: ShellCommand) : this(kind, listOf(command))
    }

    /** Writes a captured [value] back, then reads it back until it matches. */
    data class RestoreSetting(val setting: RestoredSetting, val value: String) : ApplyStep {
        override val kind: StepKind = StepKind.RestoreSetting(setting)
    }
}

/**
 * What a run does: [steps] in order, stopping at the first failure, then [restore], which runs whatever happened
 * to [steps], including cancellation. Last of all, when nothing failed and [restartSystemUi] is set, System UI is
 * restarted: that brings up the lock screen, which restarts adbd and drops the connection, so nothing that matters may
 * come after it. [target] is the renderer the plan leaves the phone on, which System UI is checked against.
 */
data class ApplyPlan(
    val steps: List<ApplyStep.Run>,
    val restore: List<ApplyStep.RestoreSetting> = emptyList(),
    val restartSystemUi: Boolean = false,
    val target: Renderer = Renderer.Vulkan,
) {
    /** Every step the plan means to take, in the order it takes them. */
    val kinds: List<StepKind>
        get() = steps.map { it.kind } + restore.map { it.kind } +
            listOfNotNull(StepKind.RestartSystemUi.takeIf { restartSystemUi })

    /** True when there is nothing to do: the property and every surface are on the target already. */
    val changesNothing: Boolean
        get() = steps.isEmpty() && !restartSystemUi
}

/**
 * The step that makes new apps start on [target], or null when [now], what the property gives them already, is it.
 * Vulkan is set by name. OpenGL is the phone's own default, so the property is cleared, as a restart leaves it.
 */
fun rendererStep(now: Renderer, target: Renderer): ApplyStep.Run? = when {
    now == target -> null
    target == Renderer.Vulkan -> ApplyStep.Run(StepKind.SetRenderer, ShellCommands.setVulkanRenderer())
    else -> ApplyStep.Run(StepKind.ClearRenderer, ShellCommands.clearRenderer())
}

/**
 * A step over [packages], sent [APPS_PER_COMMAND] at a time by [command], which is told whether its batch is the last.
 * One command for six hundred apps runs for most of a minute with nothing to show for it, and cannot be stopped part
 * way; in batches, Home and the notification show how far it has got, and Cancel takes effect at the next batch.
 */
fun appsStep(
    kind: StepKind,
    packages: List<PackageName>,
    command: (batch: List<PackageName>, last: Boolean) -> ShellCommand,
): ApplyStep.Run {
    val batches = packages.chunked(APPS_PER_COMMAND)
    return ApplyStep.Run(
        kind,
        commands = batches.mapIndexed { index, batch -> command(batch, index == batches.lastIndex) },
        appCounts = batches.map { it.size },
    )
}

/**
 * Apps a command, in a step over many: enough that the connection's round trips stay a small part of the time, few
 * enough that a bar moves every second or two. Not yet measured on a phone.
 */
const val APPS_PER_COMMAND = 25

/**
 * Whether the keyboard, reporting [now], has to be restarted to be on [target]. One that reports nothing is not
 * running (`dumpsys gfxinfo` answers "No process found"), and starts on whatever the property gives when it is next
 * shown, so there is nothing to restart.
 */
fun keyboardNeedsRestart(now: Renderer, target: Renderer): Boolean = now != target && now != Renderer.Unknown

val RestoredSetting.key: SettingKey
    get() = when (this) {
        RestoredSetting.AutoRotation -> SettingKey.AutoRotation
        RestoredSetting.AccessibilityServices -> SettingKey.AccessibilityServices
        RestoredSetting.EdgeEnabled -> SettingKey.EdgeEnabled
        RestoredSetting.EdgePanels -> SettingKey.EdgePanels
    }

/**
 * Whether [value] is one this setting could hold. Asked before the app writes a value itself, with its own
 * permission: a switch is `0` or `1`, and the accessibility services are `package/class` names with colons between.
 * What Samsung keeps in its Edge panels key is not documented, so there only the characters are checked.
 */
fun RestoredSetting.accepts(value: String): Boolean = when (this) {
    RestoredSetting.AutoRotation, RestoredSetting.EdgeEnabled -> value == "0" || value == "1"
    RestoredSetting.AccessibilityServices -> value.split(':').all(COMPONENT::matches)
    RestoredSetting.EdgePanels -> PLAIN_VALUE.matches(value)
}

private val COMPONENT = Regex("[A-Za-z0-9_.]+/[A-Za-z0-9_.$]+")
private val PLAIN_VALUE = Regex("[A-Za-z0-9_.$/:;,|-]{1,2000}")
