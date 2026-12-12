package th.family.slipledger

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class LedgerModelTest {
    @Test
    fun loadsFromStoreAndPersistsUpdates() {
        val store = InMemoryLedgerStore(screenshotFixture())
        val model = LedgerModel(ApplicationProvider.getApplicationContext(), store)
        model.awaitReady()
        assertEquals(21, model.state.value.entries.size)

        model.update { it.copy(theme = 8) }
        ShadowLooper.idleMainLooper()

        assertEquals(8, model.state.value.theme)
        assertEquals(8, store.stored.theme)
    }
}
