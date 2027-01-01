package io.github.barqallayl.burkan.feature.crash

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import co.touchlab.kermit.Severity
import io.github.barqallayl.burkan.RoborazziTestApplication
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** A crash with no screen of the app showing: with one, the handler ends the process, which here is the test's. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = RoborazziTestApplication::class)
class CrashHandlerTest {

    private val application: Application = ApplicationProvider.getApplicationContext()
    private val before = Thread.getDefaultUncaughtExceptionHandler()
    private val leftToAndroid = mutableListOf<Throwable>()

    @Before
    fun setAndroidsHandler() = Thread.setDefaultUncaughtExceptionHandler { _, error -> leftToAndroid += error }

    @After
    fun putBackTheHandler() = Thread.setDefaultUncaughtExceptionHandler(before)

    @Test
    fun `the report is written with the log's last lines, and the crash left to Android`() {
        val log = RecentLog().apply { log(Severity.Warn, "Connecting to 192.168.1.20:41003 failed", "Burkan", null) }
        val error = IllegalStateException("No such state")
        CrashHandler.install(application, log)

        assertNotNull(Thread.getDefaultUncaughtExceptionHandler()).uncaughtException(Thread.currentThread(), error)

        val report = assertNotNull(CrashReportFile(application).read())
        assertTrue("java.lang.IllegalStateException: No such state" in report)
        assertTrue("Warn: Connecting to <address>:41003 failed" in report)
        assertEquals(listOf<Throwable>(error), leftToAndroid)
    }
}
