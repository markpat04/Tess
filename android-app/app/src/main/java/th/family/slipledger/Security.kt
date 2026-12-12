package th.family.slipledger

import th.family.slipledger.designsystem.*
import android.app.Activity
import android.content.Context
import android.content.pm.ApplicationInfo
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.CancellationSignal
import android.os.SystemClock
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.sp

/**
 * FLAG_SECURE keeps ledger contents out of screenshots, screen recordings and the recents
 * thumbnail. It is only lifted for debuggable builds driven by instrumentation, so CI evidence
 * screenshots (UiAutomation.takeScreenshot) keep working.
 */
object SecureWindow {
    fun wanted(debuggable: Boolean, instrumented: Boolean) = !(debuggable && instrumented)

    fun apply(activity: Activity) {
        val debuggable = activity.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        if (wanted(debuggable, instrumented())) {
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    private fun instrumented() =
        runCatching { Class.forName("androidx.test.platform.app.InstrumentationRegistry") }.isSuccess
}

/** Opt-in BIOMETRIC_STRONG app lock. Off by default. */
object AppLock {
    private const val PREFS = "security-v1"
    private const val KEY = "biometric-lock"

    fun enabled(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY, enabled).apply()
    }

    fun available(context: Context) =
        context.getSystemService(BiometricManager::class.java)
            ?.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) ==
            BiometricManager.BIOMETRIC_SUCCESS

    fun prompt(activity: Activity, onUnlocked: () -> Unit) {
        BiometricPrompt.Builder(activity)
            .setTitle("Unlock TESS")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .setNegativeButton("Cancel", activity.mainExecutor) { _, _ -> }
            .build()
            .authenticate(
                CancellationSignal(),
                activity.mainExecutor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) =
                        onUnlocked()
                },
            )
    }
}

/**
 * Decides when the lock overlay shows: on cold start and after the app has been in the background
 * longer than [graceMillis], so short trips to the system pickers do not relock.
 */
class AppLockGate(
    private val enabled: () -> Boolean,
    private val now: () -> Long = SystemClock::elapsedRealtime,
    private val graceMillis: Long = 60_000,
) {
    var locked by mutableStateOf(false)
        private set
    private var unlockedOnce = false
    private var stoppedAt: Long? = null

    fun onStart() {
        if (!enabled()) {
            locked = false
            return
        }
        val away = stoppedAt?.let { now() - it }
        if (!unlockedOnce || away == null || away > graceMillis) locked = true
        stoppedAt = null
    }

    fun onStop() {
        stoppedAt = now()
    }

    fun unlocked() {
        unlockedOnce = true
        locked = false
    }
}

/** Full-screen cover shown while [AppLockGate.locked]; uses only the active theme and fonts. */
@androidx.compose.runtime.Composable
fun AppLockOverlay(theme: AppTheme, onUnlock: () -> Unit) {
    androidx.compose.foundation.layout.Box(
        androidx.compose.ui.Modifier.fillMaxSize()
            .background(theme.brush)
            .clickable(onClick = onUnlock),
        contentAlignment = androidx.compose.ui.Alignment.Center,
    ) {
        androidx.compose.foundation.layout.Column(
            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
        ) {
            androidx.compose.material3.Text("TESS is locked", color = theme.ink, fontFamily = sans, fontSize = 20.sp)
            androidx.compose.material3.Text("Tap to unlock", color = theme.accent, fontFamily = mono, fontSize = 12.sp)
        }
    }
}
