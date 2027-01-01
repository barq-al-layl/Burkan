package io.github.barqallayl.burkan.feature.apply.data

import arrow.core.Either
import arrow.core.getOrElse
import io.github.barqallayl.burkan.core.model.AppError
import io.github.barqallayl.burkan.core.model.Renderer
import io.github.barqallayl.burkan.core.shell.RendererReader
import io.github.barqallayl.burkan.core.shell.SettingKey
import io.github.barqallayl.burkan.core.shell.ShellCommand
import io.github.barqallayl.burkan.core.shell.ShellCommands
import io.github.barqallayl.burkan.core.shell.ShellError
import io.github.barqallayl.burkan.core.shell.ShellExecutor
import io.github.barqallayl.burkan.core.shell.parseSettingValue
import io.github.barqallayl.burkan.feature.apply.model.AppProgress
import io.github.barqallayl.burkan.feature.apply.model.ApplyError
import io.github.barqallayl.burkan.feature.apply.model.StepKind
import io.github.barqallayl.burkan.feature.apply.model.StepRecord
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.seconds

/**
 * Executes an [ApplyPlan] through the shell. [shell] should reconnect by itself: restarting System UI brings up the
 * lock screen, which restarts adbd under the run. [mayRestartSystemUi] is asked immediately before System UI is
 * crashed; the run at the lock passes whether the phone is still locked. [captured] keeps what the plan has to put
 * back until it is back, and writes it back where the shell no longer can.
 *
 * [vulkanProbe] and [crashWatch] are for a plan that moves parts of the phone to Vulkan, and null for any other, which
 * the caller has to say. The probe is asked once a run, when new processes get Vulkan and before any part is restarted
 * on it. The watch is asked after each step whether parts of the phone keep crashing. Either stops the run as a failed
 * step does. One runner is for one run.
 */
class ApplyRunner(
    private val shell: ShellExecutor,
    private val cooldown: SystemUiCooldown,
    private val captured: CapturedSettings,
    private val vulkanProbe: VulkanProbe?,
    private val crashWatch: CrashWatch?,
    private val mayRestartSystemUi: () -> Boolean = { true },
) {

    /** The trial of Vulkan has been made, or none is due. */
    private var tried = vulkanProbe == null

    /**
     * Runs [plan], reporting each step to [onStepStarted] as it begins and to [onStep] once it has finished. A step
     * sent in batches also reports to [onProgress], from none done before its first batch to all of them after its
     * last. Stops at the first failed step. The restore steps run afterwards in every case: after success, after a
     * failure, and after cancellation, which is rethrown once the settings are back. System UI is restarted last, and
     * only when nothing failed.
     *
     * A run cancelled while Vulkan crashes the phone is not rethrown: its step ends in that, as it would have, for the
     * caller to go back to OpenGL.
     *
     * Returns true when System UI was due but [mayRestartSystemUi] said no: it was left alone, and no step recorded.
     */
    suspend fun run(
        plan: ApplyPlan,
        onStepStarted: (StepKind) -> Unit = {},
        onProgress: (StepKind, AppProgress) -> Unit = { _, _ -> },
        onStep: (StepRecord) -> Unit,
    ): Boolean {
        // Kept from before the first step, so that a run whose process dies under it can still be undone. What cannot
        // be kept is not changed: the first step fails without being sent, and there is nothing to put back.
        if (!captured.keep(plan.restore.associate { it.setting to it.value })) {
            plan.steps.firstOrNull()?.let { first ->
                onStepStarted(first.kind)
                onStep(StepRecord(first.kind, ApplyError.SettingsNotKept))
            }
            return false
        }
        var failed = false
        try {
            for (step in plan.steps) {
                onStepStarted(step.kind)
                val failure = watched { perform(step) { onProgress(step.kind, it) } }
                onStep(StepRecord(step.kind, failure))
                if (failure != null) {
                    failed = true
                    break
                }
            }
        } finally {
            withContext(NonCancellable) {
                var allBack = true
                plan.restore.forEach { step ->
                    onStepStarted(step.kind)
                    val failure = restore(step)
                    if (failure != null) allBack = false
                    onStep(StepRecord(step.kind, failure))
                }
                // One that is not back stays kept, to be tried again when the app next opens or runs. A plan with
                // nothing to put back kept nothing, and what another left is not its to let go of.
                if (!allBack) {
                    failed = true
                } else if (plan.restore.isNotEmpty()) {
                    captured.letGo()
                }
            }
        }
        if (plan.restartSystemUi && !failed) {
            onStepStarted(StepKind.RestartSystemUi)
            var left = false
            val failure = watched {
                trial() ?: when {
                    // As late as it can be asked. Between it and the crash there is only the cooldown, a local write.
                    !mayRestartSystemUi() -> null.also { left = true }
                    cooldown.claim() -> restartSystemUi(plan.target)
                    else -> ApplyError.SystemUiRestartedRecently
                }
            }
            if (left && failure == null) return true
            onStep(StepRecord(StepKind.RestartSystemUi, failure))
        }
        return false
    }

    /**
     * Takes [step], with the trial of Vulkan where it belongs: as soon as the property is set, or, in a run that found
     * it set, before anything is restarted on it.
     */
    private suspend fun perform(step: ApplyStep.Run, onProgress: (AppProgress) -> Unit): AppError? = when (step.kind) {
        StepKind.SetRenderer -> {
            currentCoroutineContext().ensureActive()
            // Cancelled between the two, new processes would be left with a Vulkan nobody has tried.
            withContext(NonCancellable) { execute(step) ?: trial() }
        }

        StepKind.RestartKeyboard -> trial() ?: keepingDefaultKeyboard(step)
        else -> trial() ?: execute(step, onProgress)
    }

    /** What [step] came to, or that parts of the phone keep crashing after it. */
    private suspend fun watched(step: suspend () -> AppError?): AppError? = try {
        step() ?: crashes()
    } catch (e: CancellationException) {
        if (crashWatch?.crashingThoughCancelled().isNullOrEmpty()) throw e
        ApplyError.CrashesOnVulkan
    }

    /**
     * Crashes System UI, the only way to restart it, then asks until the new process answers on [target]. The lock
     * screen it brings up restarts adbd, so the crash usually loses its connection: that is the expected outcome, and
     * the shell reconnects for the checks after it.
     */
    private suspend fun restartSystemUi(target: Renderer): AppError? {
        shell.run(ShellCommands.crash(ShellCommands.SystemUi)).fold(
            ifLeft = { error -> if (error != ShellError.ConnectionLost) return error },
            ifRight = { result ->
                if (result.exitCode != 0) return ApplyError.CommandFailed(result.exitCode, result.stderr)
            },
        )
        return awaitSystemUi(target)
    }

    /** Asks until System UI, which is on its way down or up, answers on [target]. Null once it does. */
    suspend fun awaitSystemUi(target: Renderer): AppError? {
        val reader = RendererReader(shell)
        repeat(VERIFY_ATTEMPTS) {
            delay(VERIFY_PAUSE)
            // Until the old process is gone it still answers, on its old renderer; until the new one is up, nothing
            // does.
            if (reader.rendererOf(ShellCommands.SystemUi).getOrElse { return it } == target) return null
            crashes()?.let { return it }
        }
        return if (target == Renderer.Vulkan) ApplyError.SystemUiNotOnVulkan else ApplyError.SystemUiStillOnVulkan
    }

    /** Not cancelled part way: what it finds is what the phone would be left with. */
    private suspend fun trial(): AppError? {
        if (tried) return null
        tried = true
        return if (withContext(NonCancellable) { vulkanProbe?.crashes() } == true) ApplyError.TrialCrashed else null
    }

    private suspend fun crashes(): AppError? =
        if (crashWatch?.crashing().isNullOrEmpty()) null else ApplyError.CrashesOnVulkan

    /**
     * Runs [step], which restarts the keyboard, and puts the default keyboard back if the restart changed it: with
     * `ime set`, and failing that by writing the setting.
     */
    private suspend fun keepingDefaultKeyboard(step: ApplyStep.Run): AppError? {
        val before = defaultKeyboard().getOrElse { return it }
        execute(step)?.let { return it }
        if (before == null) return null
        delay(KEYBOARD_SETTLE)
        if (defaultKeyboard().getOrElse { return it } == before) return null
        val restores = listOf(ShellCommands.setInputMethod(before), ShellCommands.putSetting(DefaultKeyboard, before))
        for (restore in restores) {
            shell.run(restore).leftOrNull()?.let { return it }
            if (defaultKeyboard().getOrElse { return it } == before) return null
        }
        return ApplyError.KeyboardNotRestored
    }

    /** The default keyboard's component, `package/class`, or null when none is set. */
    private suspend fun defaultKeyboard(): Either<AppError, String?> =
        shell.run(ShellCommands.getSetting(DefaultKeyboard)).map { parseSettingValue(it.stdout) }

    /**
     * Runs [step]'s commands in order, stopping at the first that fails. One sent in batches reports how far it has
     * got to [onProgress], and a cancelled run stops between batches, as it does between steps, rather than after
     * the last.
     */
    private suspend fun execute(step: ApplyStep.Run, onProgress: (AppProgress) -> Unit = {}): AppError? {
        val batched = step.commands.size > 1 && step.appCounts.size == step.commands.size
        val total = step.appCounts.sum()
        var done = 0
        if (batched) onProgress(AppProgress(0, total))
        step.commands.forEachIndexed { index, command ->
            if (index > 0) currentCoroutineContext().ensureActive()
            execute(command)?.let { return it }
            if (batched) {
                done += step.appCounts[index]
                onProgress(AppProgress(done, total))
            }
        }
        return null
    }

    private suspend fun execute(command: ShellCommand): AppError? =
        shell.run(command).fold(
            ifLeft = { it },
            ifRight = { result ->
                if (result.exitCode == 0) null else ApplyError.CommandFailed(result.exitCode, result.stderr)
            },
        )

    /**
     * Writes the value and reads it back, retrying with a pause while it does not match: the original scripts needed
     * this for rotation and accessibility. When the shell does not answer, the app writes the value itself.
     */
    private suspend fun restore(step: ApplyStep.RestoreSetting): AppError? {
        val key = step.setting.key
        var failure: AppError = ApplyError.SettingNotRestored(step.setting)
        repeat(RESTORE_ATTEMPTS) { attempt ->
            if (attempt > 0) delay(RESTORE_PAUSE)
            val written = shell.run(ShellCommands.putSetting(key, step.value))
                .getOrElse { return withoutShell(step, it) }
            if (written.exitCode != 0) {
                failure = ApplyError.CommandFailed(written.exitCode, written.stderr)
                return@repeat
            }
            val readBack = shell.run(ShellCommands.getSetting(key)).getOrElse { return withoutShell(step, it) }
            if (parseSettingValue(readBack.stdout) == step.value) return null
            failure = ApplyError.SettingNotRestored(step.setting)
        }
        return failure
    }

    /**
     * The shell did not answer: the connection has gone and would not come back, or the command hung. The app
     * writes the value itself. [lost] is the step's failure when Android will not take the value from the app
     * either.
     */
    private fun withoutShell(step: ApplyStep.RestoreSetting, lost: ShellError): AppError? =
        if (captured.putBack(step.setting, step.value)) null else lost

    private companion object {
        const val RESTORE_ATTEMPTS = 3
        val RESTORE_PAUSE = 1.seconds
        val DefaultKeyboard = SettingKey.DefaultInputMethod
        val KEYBOARD_SETTLE = 1.seconds
        const val VERIFY_ATTEMPTS = 15
        val VERIFY_PAUSE = 1.seconds
    }
}
