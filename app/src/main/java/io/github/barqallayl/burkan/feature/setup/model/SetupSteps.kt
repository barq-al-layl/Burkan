package io.github.barqallayl.burkan.feature.setup.model

import io.github.barqallayl.burkan.core.model.AppError
import io.github.barqallayl.burkan.core.model.ShellBackend

/**
 * Every step setup has. The order they are declared in is not the order the user does them in: that is [stepsFor],
 * and differs with the way to a shell.
 */
enum class SetupStep {
    Notifications,
    DeveloperOptions,
    WirelessDebugging,
    Pair,

    /** Connects, then has the app grant itself `WRITE_SECURE_SETTINGS`: the app's work, with nothing to decide. */
    Finishing,

    /** Switches off the limit after which Android ends the pairing. It covers every computer, so the user is asked. */
    KeepPairing,
    Battery,
    Shizuku,
}

/** The setup checklist for [backend], in the order the user works down it. */
fun stepsFor(backend: ShellBackend): List<SetupStep> = when (backend) {
    ShellBackend.WirelessDebugging -> listOf(
        SetupStep.Notifications,
        SetupStep.DeveloperOptions,
        SetupStep.WirelessDebugging,
        SetupStep.Pair,
        SetupStep.Finishing,
        SetupStep.KeepPairing,
        SetupStep.Battery,
    )

    ShellBackend.Shizuku -> listOf(
        SetupStep.Notifications,
        SetupStep.Shizuku,
        SetupStep.Finishing,
        SetupStep.Battery,
    )
}

/**
 * The steps the user sees, one page each. Finishing is the app's work with nothing to decide, so it has no page of
 * its own: it is the end of the step before it, pairing or Shizuku's, which says it is connecting.
 */
fun pagesFor(backend: ShellBackend): List<SetupStep> = stepsFor(backend).filter { it != SetupStep.Finishing }

/** The page [step] is shown on: its own, or for Finishing the one before it. */
fun SetupStep.page(backend: ShellBackend): SetupStep {
    if (this != SetupStep.Finishing) return this
    val steps = stepsFor(backend)
    return steps[steps.indexOf(this) - 1]
}

/**
 * What the stored count of finished steps counts in. Version 1 had Connect and Permission as two steps; version 2 has
 * them as one, [SetupStep.Finishing]; version 3 adds [SetupStep.KeepPairing]. A count stored before there was a
 * version is a version 1 count.
 */
const val SETUP_STEPS_VERSION = 3

/**
 * A count of finished steps from [version], in today's steps for [backend]. Someone who had connected but not yet
 * granted the permission lands on Finishing, which does both, and someone who had reached Battery on KeepPairing, which
 * now comes before it. Everyone further on keeps their place.
 */
fun stepsDoneNow(count: Int, version: Int, backend: ShellBackend): Int {
    var done = count
    // In version 1, Connect stood where Finishing stands now, and Permission right after it.
    val connectAt = stepsFor(backend).indexOf(SetupStep.Finishing)
    if (version < 2 && done > connectAt) done--
    // Version 2 went from Finishing straight to Battery.
    val keepAt = stepsFor(backend).indexOf(SetupStep.KeepPairing)
    if (version < 3 && keepAt >= 0 && done > keepAt) done++
    return done
}

/**
 * How many steps both ways to a shell start with. Changing from one to the other keeps these done and goes through
 * the rest again.
 */
val SHARED_STEPS: Int = stepsFor(ShellBackend.WirelessDebugging)
    .zip(stepsFor(ShellBackend.Shizuku))
    .takeWhile { (wirelessDebugging, shizuku) -> wirelessDebugging == shizuku }
    .size

/**
 * The steps of [steps] that are done: the first [stepsDone] of them, each finished by the user in its turn. A step is
 * looked at only once the user is on it, so nothing further down is done ahead of time. Pairing is the exception that
 * can be undone: a key the phone stops accepting sends setup back to it. Without pairing in [steps], there is none.
 */
fun doneSteps(steps: List<SetupStep>, stepsDone: Int, paired: Boolean): Set<SetupStep> {
    val pairAt = steps.indexOf(SetupStep.Pair)
    val reached = if (paired || pairAt < 0) stepsDone else minOf(stepsDone, pairAt)
    return steps.take(reached).toSet()
}

/** The first of [steps] not done, which is the one the user acts on; null once setup is complete. */
fun Set<SetupStep>.currentStep(steps: List<SetupStep>): SetupStep? = steps.firstOrNull { it !in this }

/** The models setup is tested on: the Galaxy S23, S23+ and S23 Ultra. */
fun isTestedModel(model: String): Boolean = TESTED_MODELS.any { model.startsWith(it) }

private val TESTED_MODELS = listOf("SM-S911", "SM-S916", "SM-S918")

sealed interface SetupError : AppError {
    /** `pm grant` ran but did not grant the permission. */
    data object GrantFailed : SetupError
}
