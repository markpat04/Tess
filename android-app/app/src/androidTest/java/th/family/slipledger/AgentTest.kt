package th.family.slipledger

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AgentTest {
    private val rows =
        listOf(
            Entry(
                amount = 12000,
                payee = "ร้านกาแฟ",
                day = "2026-12-10",
                category = "Food",
                owner = "You",
                account = "MAKE",
                confirmed = true,
            ),
            Entry(
                amount = 23000,
                payee = "ร้านอาหาร",
                day = "2026-12-10",
                category = "Food",
                owner = "Muse",
                account = "MAKE",
                confirmed = true,
            ),
            Entry(
                amount = 9000,
                payee = "ร้านของใช้",
                day = "2026-12-10",
                category = "Home",
                owner = "AI Agent",
                account = "MAKE",
                confirmed = true,
            ),
        )

    @Test
    fun assistantFiltersActualPathsAndTotals() {
        val answer = LocalAgent.answer("What did AI spend on Food?", rows, LedgerState())
        assertEquals(23000L, answer.graph.total)
        assertEquals(setOf(rows[1].id), answer.matches)
        assertEquals(
            listOf("Muse", "MAKE", "Food", "ร้านอาหาร"),
            answer.graph.paths.single().nodes.map { it.name },
        )
    }

    @Test
    fun nodeSelectionKeepsEqualNamesSeparateByDimension() {
        val graph = MoneyGraph.from(listOf(rows[0].copy(owner = "MAKE", payee = "MAKE")))
        assertEquals(4, graph.nodes.size)
        assertEquals(3, graph.edges.size)
        assertEquals(12000L, graph.total)
    }

    @Test
    fun pausePermissionsAndLimitsAreEnforced() {
        val state = LedgerState(entries = rows)
        val proposal = rows[1].copy(id = "proposal", amount = 10000)
        assertNull(LocalAgent.violation(AgentPolicy("Muse"), proposal, state))
        assertNotNull(LocalAgent.violation(AgentPolicy("Muse", enabled = false), proposal, state))
        assertNotNull(
            LocalAgent.violation(AgentPolicy("Muse", accounts = emptySet()), proposal, state)
        )
        assertNotNull(
            LocalAgent.violation(AgentPolicy("Muse", categories = setOf("Home")), proposal, state)
        )
        assertNotNull(
            LocalAgent.violation(AgentPolicy("Muse", monthlyLimit = 30000), proposal, state)
        )
    }

    @Test
    fun olderSavedDataMigratesAndNewSettingsRoundTrip() {
        val original =
            LedgerState(
                entries = rows,
                autoConfirm = true,
                ownAccountTails = setOf("1234"),
                merchantRules = mapOf("ร้านกาแฟ" to "Food"),
                scannedFiles = mapOf("content://test/1" to "10:20"),
            )
        assertEquals(original, LedgerCodec.decode(LedgerCodec.encode(original)))
        val old = LedgerCodec.encode(original)
        listOf(
                "agents",
                "cards",
                "ownAccountTails",
                "autoConfirm",
                "merchantRules",
                "scannedFiles",
                "seenDigests",
            )
            .forEach { old.remove(it) }
        val migrated = LedgerCodec.decode(old)
        assertEquals(rows, migrated.entries)
        assertEquals(listOf("MAKE"), migrated.cards.map { it.name })
        assertFalse(migrated.autoConfirm)
    }

    @Test
    fun refundsAndFeesKeepExactSatang() {
        val fee = rows[0].copy(amount = 10000, fee = 250)
        val refund = rows[0].copy(id = "refund", amount = 3000, kind = "Refund")
        val transfer = rows[0].copy(id = "transfer", amount = 90000, kind = "Transfer")
        assertEquals(7250L, MoneyGraph.from(listOf(fee, refund, transfer)).total)
    }

    @Test
    fun legacyThaiLabelsMigrateWhileOriginalBankTextIsPreserved() {
        val original =
            Entry(
                amount = 12345,
                payee = "ผู้รับสมมติ",
                day = "2026-12-10",
                confirmed = true,
                ocr = "ข้อความจากธนาคาร",
            )
        val payload = LedgerCodec.encode(LedgerState(entries = listOf(original)))
        val entry = payload.getJSONArray("entries").getJSONObject(0)
        entry.put("category", "อาหาร").put("owner", "ฉัน").put("kind", "รายจ่าย")
        payload.put("owners", org.json.JSONArray(listOf("ฉัน")))
        payload.put(
            "budgets",
            org.json.JSONObject(mapOf("อาหาร" to 500000, "บ้าน" to 0, "แฟชั่น" to 0, "อื่น ๆ" to 0)),
        )
        payload.put("merchantRules", org.json.JSONObject(mapOf("ผู้รับสมมติ" to "อาหาร")))
        val migrated = LedgerCodec.decode(payload)
        assertEquals("Food", migrated.entries.single().category)
        assertEquals("You", migrated.entries.single().owner)
        assertEquals("Expense", migrated.entries.single().kind)
        assertEquals(12345L, migrated.entries.single().amount)
        assertEquals(original.payee, migrated.entries.single().payee)
        assertEquals(original.ocr, migrated.entries.single().ocr)
        assertEquals(500000L, migrated.budgets["Food"])
        assertEquals("Food", migrated.merchantRules[original.payee])
    }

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
