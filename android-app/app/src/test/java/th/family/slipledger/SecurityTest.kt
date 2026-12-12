package th.family.slipledger

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class SecurityTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun secureFlagIsOnForUsersAndOffOnlyForInstrumentedDebugBuilds() {
        assertTrue(SecureWindow.wanted(debuggable = false, instrumented = false))
        assertTrue(SecureWindow.wanted(debuggable = false, instrumented = true))
        assertTrue(SecureWindow.wanted(debuggable = true, instrumented = false))
        assertFalse(SecureWindow.wanted(debuggable = true, instrumented = true))
    }

    @Test
    fun lockIsOffByDefaultAndNeverGatesWhenDisabled() {
        assertFalse(AppLock.enabled(context))
        val gate = AppLockGate(enabled = { false }, now = { 0L })
        gate.onStart()
        assertFalse(gate.locked)
    }

    @Test
    fun enabledLockGatesColdStartAndLongBackgroundButNotShortTrips() {
        var now = 0L
        val gate = AppLockGate(enabled = { true }, now = { now })
        gate.onStart()
        assertTrue(gate.locked)
        gate.unlocked()
        assertFalse(gate.locked)
        gate.onStop(); now += 10_000; gate.onStart()
        assertFalse("a picker round-trip must not relock", gate.locked)
        gate.onStop(); now += 61_000; gate.onStart()
        assertTrue(gate.locked)
    }

    @Test
    fun enablingPersists() {
        AppLock.setEnabled(context, true)
        assertTrue(AppLock.enabled(context))
        AppLock.setEnabled(context, false)
        assertEquals(false, AppLock.enabled(context))
    }

    @Test
    fun manifestRequestsNoInternetPermission() {
        val info = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        assertFalse(info.requestedPermissions.orEmpty().contains(Manifest.permission.INTERNET))
    }
}
