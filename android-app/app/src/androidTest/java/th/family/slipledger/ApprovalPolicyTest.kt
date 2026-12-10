package th.family.slipledger

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.time.LocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ApprovalPolicyTest {
    @Test
    fun freshPolicyAsksOnlyAboveOneThousandBaht() {
        val policy = AgentPolicy("Muse")
        assertEquals(100000L, policy.approvalThreshold)
        assertFalse(policy.requiresApproval(99999L))
        assertFalse(policy.requiresApproval(100000L))
        assertTrue(policy.requiresApproval(100001L))
        assertFalse(policy.copy(askBeforeSave = false).requiresApproval(100001L))
    }

    @Test
    fun legacyPolicyRetainsApprovalForEveryPositiveAmount() {
        val legacyJson = AgentPolicy("Muse").json().apply { remove("approvalThreshold") }
        val migrated = AgentPolicy.from(legacyJson)
        assertEquals(0L, migrated.approvalThreshold)
        assertTrue(migrated.requiresApproval(1L))
        assertTrue(migrated.requiresApproval(100000L))
        assertFalse(migrated.copy(askBeforeSave = false).requiresApproval(1L))
        val stateJson = LedgerCodec.encode(LedgerState()).apply {
            getJSONArray("agents").getJSONObject(0).remove("approvalThreshold")
        }
        assertTrue(LedgerCodec.decode(stateJson).agents.first().requiresApproval(1L))
    }

    @Test
    fun codecAndEncryptedBackupPreserveFreshAndLegacyThresholds() {
        val state = LedgerState(
            agents = listOf(
                AgentPolicy("Muse", approvalThreshold = 100000L),
                AgentPolicy("AI Agent", approvalThreshold = 0L),
            )
        )
        val decoded = LedgerCodec.decode(LedgerCodec.encode(state))
        assertEquals(state, decoded)
        val restored = PortableBackup.decode(
            PortableBackup.encode(state, "synthetic-policy-backup"),
            "synthetic-policy-backup",
        )
        assertEquals(state, restored)
        assertFalse(restored.agents[0].requiresApproval(100000L))
        assertTrue(restored.agents[0].requiresApproval(100001L))
        assertTrue(restored.agents[1].requiresApproval(1L))
    }

    @Test
    fun repositoryConfirmsBoundaryAndQueuesAmountOneSatangAboveIt() = runBlocking {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as SlipApp
        val repository = app.repository
        withTimeout(20000) { while (!repository.ready) delay(25) }
        val preferences = app.getSharedPreferences("gallery-v1", 0)
        val hadEnabled = preferences.contains("enabled")
        val wasEnabled = preferences.getBoolean("enabled", false)
        GalleryAccess.disable(app)
        withTimeout(60000) { while (repository.busy.value) delay(25) }
        val original = repository.state.value
        try {
            repository.update { LedgerState() }.join()
            val boundary = Entry(
                amount = 100000L, payee = "Synthetic boundary shop", day = LocalDate.now().toString(),
                category = "Food", account = "MAKE",
            )
            val above = boundary.copy(
                id = "synthetic-policy-above-boundary", amount = 100001L,
                payee = "Synthetic review shop",
            )
            repository.submitAgent("Muse", boundary).join()
            repository.submitAgent("Muse", above).join()
            val entries = repository.state.value.entries
            assertEquals(2, entries.size)
            assertTrue(entries.single { it.id == boundary.id }.confirmed)
            assertFalse(entries.single { it.id == above.id }.confirmed)
            assertEquals(100000L, MoneyGraph.from(entries.filter { it.confirmed }).total)
            val persisted = EncryptedLedger(app).load()
            assertEquals(repository.state.value, persisted)
            assertTrue(persisted.entries.single { it.id == boundary.id }.confirmed)
            assertFalse(persisted.entries.single { it.id == above.id }.confirmed)
        } finally {
            repository.update { original }.join()
            preferences.edit().apply {
                if (hadEnabled) putBoolean("enabled", wasEnabled) else remove("enabled")
            }.commit()
        }
    }
}
