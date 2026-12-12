package th.family.slipledger

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AgentTest {
    @Test
    fun agentProposalsRequireApprovalAndPausedAgentsCannotRecord() =
        kotlinx.coroutines.runBlocking {
            val context =
                androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
                    .targetContext
            val repo = (context.applicationContext as SlipApp).repository
            kotlinx.coroutines.withTimeout(20000) {
                while (!repo.ready) kotlinx.coroutines.delay(25)
            }
            val before = repo.state.value
            try {
                repo.update { LedgerState() }.join()
                val proposal =
                    Entry(
                        amount = 120000,
                        payee = "Test shop",
                        day = "2026-12-10",
                        category = "Food",
                    )
                repo.submitAgent("Muse", proposal).join()
                val pending = repo.state.value.entries.single()
                assertEquals("Muse", pending.owner)
                assertFalse(pending.confirmed)
                repo.save(pending.copy(confirmed = true)).join()
                assertEquals(120000L, MoneyGraph.from(repo.state.value.entries).total)
                repo
                    .update {
                        it.copy(
                            agents =
                                it.agents.map { a ->
                                    if (a.name == "Muse") a.copy(enabled = false) else a
                                }
                        )
                    }
                    .join()
                repo.submitAgent("Muse", proposal.copy(id = "paused-proposal")).join()
                assertEquals(1, repo.state.value.entries.size)
                assertTrue(repo.message.value.contains("paused"))
            } finally {
                repo.update { before }.join()
            }
        }
}
