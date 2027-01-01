package io.github.barqallayl.burkan.feature.apply

import androidx.compose.ui.graphics.ImageBitmap
import io.github.barqallayl.burkan.core.model.AppError
import io.github.barqallayl.burkan.core.shell.PackageName
import io.github.barqallayl.burkan.core.shell.SettingKey
import io.github.barqallayl.burkan.feature.apply.data.AutoApplyStorage
import io.github.barqallayl.burkan.feature.apply.data.BootCount
import io.github.barqallayl.burkan.feature.apply.data.CapturedSettingsStorage
import io.github.barqallayl.burkan.feature.apply.data.DeviceSettings
import io.github.barqallayl.burkan.feature.apply.data.FixedClock
import io.github.barqallayl.burkan.feature.apply.data.FixtureDevice
import io.github.barqallayl.burkan.feature.apply.data.LockEvents
import io.github.barqallayl.burkan.feature.apply.data.RecentApps
import io.github.barqallayl.burkan.feature.apply.data.RunAlerts
import io.github.barqallayl.burkan.feature.apply.data.RunAnnouncer
import io.github.barqallayl.burkan.feature.apply.data.SettingRead
import io.github.barqallayl.burkan.feature.apply.data.SystemUiRestarts
import io.github.barqallayl.burkan.feature.apply.data.UnfinishedRuns
import io.github.barqallayl.burkan.feature.apply.data.VulkanProbe
import io.github.barqallayl.burkan.feature.apply.data.WifiWatch
import io.github.barqallayl.burkan.feature.apply.model.ApplyKind
import io.github.barqallayl.burkan.feature.apply.model.AutoApplyState
import io.github.barqallayl.burkan.feature.apply.model.RestartScope
import io.github.barqallayl.burkan.feature.apply.model.RestoredSetting
import io.github.barqallayl.burkan.feature.apply.model.RunTrigger
import io.github.barqallayl.burkan.feature.log.model.RunLogEntry
import io.github.barqallayl.burkan.feature.settings.data.AppIcons
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

class FakeApplyLauncher : ApplyLauncher {
    val started = mutableListOf<ApplyKind>()
    val scopes = mutableListOf<RestartScope>()
    var automaticStarts = 0
    var lockWaits = 0
    var cancels = 0

    /** False plays Android refusing a foreground service started from the background. */
    var backgroundStartAllowed = true

    /** What each run was limited to: null for a run that was not. */
    val only = mutableListOf<Set<PackageName>?>()

    override fun start(kind: ApplyKind, scope: RestartScope, only: Set<PackageName>?) {
        started += kind
        scopes += scope
        this.only += only
    }

    /** Each run started with nobody watching: what, and why. */
    val unattended = mutableListOf<Pair<ApplyKind, RunTrigger>>()

    override fun startUnattended(kind: ApplyKind, trigger: RunTrigger): Boolean {
        if (!backgroundStartAllowed) return false
        unattended += kind to trigger
        return true
    }

    override fun awaitLock() {
        lockWaits++
    }

    override fun startAutomatic(): Boolean {
        if (!backgroundStartAllowed) return false
        automaticStarts++
        return true
    }

    override fun cancel() {
        cancels++
    }
}

class FakeAutoApplyStorage(initial: AutoApplyState = AutoApplyState()) : AutoApplyStorage {
    override val state = MutableStateFlow(initial)
    var lastBoot: Int? = null

    override suspend fun set(state: AutoApplyState) {
        this.state.value = state
    }

    override suspend fun lastBoot(): Int? = lastBoot

    override suspend fun setLastBoot(count: Int) {
        lastBoot = count
    }
}

/**
 * The phone's boot count, which a test raises to play a restart. The phone has just started, unless [startedAt] says
 * otherwise, as where only Android's core started again.
 */
class FakeBootCount(var count: Int? = 1, var startedAt: Instant = FixedClock.now()) : BootCount {
    override fun current(): Int? = count

    override fun startedAt(): Instant = startedAt
}

class FakeWifiWatch(var active: Long? = null) : WifiWatch {
    var watching = false

    /** How many times the watch was started, the first time and again. */
    var starts = 0

    override fun start() {
        watching = true
        starts++
    }

    override fun stop() {
        watching = false
    }

    override fun wifiNetwork(): Long? = active
}

class FakeRunAlerts : RunAlerts {
    val failures = mutableListOf<AppError?>()
    var readyToApply = 0

    override fun showFailure(error: AppError?) {
        failures += error
    }

    override fun showReadyToApply() {
        readyToApply++
    }

    /** Each run Android would not let start from the background, offered in a notification instead. */
    val notStarted = mutableListOf<ApplyKind>()

    override fun showNotStarted(kind: ApplyKind) {
        notStarted += kind
    }

    var applied = 0

    /** How many open apps each notice said were behind. */
    val appliedBehind = mutableListOf<Int>()

    override fun showApplied(behind: Int) {
        applied++
        appliedBehind += behind
    }
}

/** Remembers every run it was told of, oldest first, and which of them left System UI for the lock. */
class FakeRunAnnouncer : RunAnnouncer {
    val finished = mutableListOf<RunLogEntry>()
    val waitsForLock = mutableListOf<Boolean>()

    override fun finished(run: RunLogEntry, waitsForLock: Boolean) {
        finished += run
        this.waitsForLock += waitsForLock
    }
}

/** Usage access as the phone would have it: refused until [allowed], then [recent], most recent first. */
class FakeRecentApps(var allowed: Boolean = false, var recent: List<PackageName> = emptyList()) : RecentApps {
    override fun isAllowed(): Boolean = allowed

    override suspend fun byRecency(): List<PackageName> = if (allowed) recent else emptyList()
}

/** The phone locks when a test says so, and stays locked until [locked] is set back to false: the user unlocked. */
class FakeLockEvents : LockEvents {
    private val mutableLocks = MutableSharedFlow<Unit>()
    override val locks: Flow<Unit> = mutableLocks
    var locked = false

    suspend fun lock() {
        locked = true
        mutableLocks.emit(Unit)
    }

    override fun isLocked(): Boolean = locked
}

/** A graphics driver that works, unless it [breaks]. */
class FakeVulkanProbe(var breaks: Boolean = false) : VulkanProbe {
    var trials = 0
    var whileTrying: () -> Unit = {}

    override suspend fun crashes(): Boolean {
        trials++
        whileTrying()
        // As the real one, which waits for an answer.
        delay(100.milliseconds)
        return breaks
    }
}

/** [unfinished] while a run is under way; [inARow] is how many restarts in a row have cut one short so far. */
class FakeUnfinishedRuns(var inARow: Int = 0) : UnfinishedRuns {
    private var beganAt: Instant? = null
    val unfinished: Boolean get() = beganAt != null

    /** How many runs set about putting the phone on Vulkan. */
    var begun = 0

    override suspend fun begins(at: Instant) {
        beganAt = at
        begun++
    }

    override suspend fun ended() {
        beganAt = null
    }

    override suspend fun began(): Instant? = beganAt

    override suspend fun countRestart(at: Instant): Int {
        inARow = if (UnfinishedRuns.cutsShort(beganAt, at)) inARow + 1 else 0
        beganAt = null
        return inARow
    }
}

class FakeSystemUiRestarts : SystemUiRestarts {
    private var last: Instant? = null

    override suspend fun last(): Instant? = last

    override suspend fun record(at: Instant) {
        last = at
    }
}

/**
 * Takes every write, unless it [refuses]: Android will not let the app write, and nothing is written. Read, it holds
 * [values], which start as the fixture phone's; [unreadable] plays Android refusing the app's reads.
 */
class FakeDeviceSettings(var refuses: Boolean = false, var unreadable: Boolean = false) : DeviceSettings {
    val written = mutableListOf<Pair<SettingKey, String>>()
    val values = mutableMapOf(
        SettingKey.AutoRotation to "1",
        SettingKey.AccessibilityServices to FixtureDevice.ACCESSIBILITY,
        SettingKey.EdgeEnabled to "1",
    )

    override fun get(key: SettingKey): SettingRead =
        if (unreadable) SettingRead.Refused else SettingRead.Value(values[key])

    override fun put(key: SettingKey, value: String): Boolean {
        if (refuses) return false
        written += key to value
        return true
    }
}

class FakeCapturedSettingsStorage(
    var kept: Map<RestoredSetting, String> = emptyMap(),
    var keptAt: Instant? = null,
) : CapturedSettingsStorage {
    /** Every write fails and leaves what was kept as it was, as a full disk would. */
    var failWrites = false

    override suspend fun get(): Map<RestoredSetting, String> = kept

    override suspend fun keptAt(): Instant? = keptAt

    override suspend fun set(values: Map<RestoredSetting, String>, at: Instant?): Boolean {
        if (failWrites) return false
        kept = values
        keptAt = at.takeIf { values.isNotEmpty() }
        return true
    }
}

/** Has no icons: every row keeps its placeholder. */
class FakeAppIcons : AppIcons {
    override fun cached(packageName: PackageName): ImageBitmap? = null

    override suspend fun icon(packageName: PackageName): ImageBitmap? = null
}
