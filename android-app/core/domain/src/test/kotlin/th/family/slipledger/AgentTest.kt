package th.family.slipledger

import org.junit.Assert.*
import org.junit.Test

class AgentTest {
    private val rows = listOf(
        Entry(amount = 12000, payee = "ร้านกาแฟ", day = "2026-12-10", category = "Food", owner = "You", confirmed = true),
        Entry(amount = 23000, payee = "ร้านอาหาร", day = "2026-12-10", category = "Food", owner = "Muse", confirmed = true),
        Entry(amount = 9000, payee = "ร้านของใช้", day = "2026-12-10", category = "Home", owner = "AI Agent", confirmed = true),
    )

    @Test
    fun assistantFiltersActualPathsAndTotals() {
        val answer = LocalAgent.answer("What did AI spend on Food?", rows, LedgerState())
        assertEquals(23000L, answer.graph.total)
        assertEquals(setOf(rows[1].id), answer.matches)
        assertEquals(listOf("Muse", "MAKE", "Food", "ร้านอาหาร"), answer.graph.paths.single().nodes.map { it.name })
        assertTrue(answer.text, answer.text.startsWith("Found 1 transaction · Total THB 230.00"))
    }

    @Test
    fun unrelatedQuestionsGetAHint() {
        val answer = LocalAgent.answer("hello", rows, LedgerState())
        assertTrue(answer.matches.isEmpty())
        assertEquals(0L, answer.graph.total)
    }

    @Test
    fun nodeSelectionKeepsEqualNamesSeparateByDimension() {
        val graph = MoneyGraph.from(listOf(rows[0].copy(owner = "MAKE", payee = "MAKE")))
        assertEquals(4, graph.nodes.size)
        assertEquals(3, graph.edges.size)
        assertEquals(12000L, graph.total)
    }

    @Test
    fun graphIgnoresUnconfirmedAndKeepsExactSatang() {
        val fee = rows[0].copy(amount = 10000, fee = 250)
        val refund = rows[0].copy(id = "refund", amount = 3000, kind = "Refund")
        val transfer = rows[0].copy(id = "transfer", amount = 90000, kind = "Transfer")
        val pending = rows[0].copy(id = "pending", confirmed = false)
        assertEquals(7250L, MoneyGraph.from(listOf(fee, refund, transfer, pending)).total)
    }

    @Test
    fun pausePermissionsAndLimitsAreEnforced() {
        val state = LedgerState(entries = rows)
        val proposal = rows[1].copy(id = "proposal", amount = 10000)
        assertNull(LocalAgent.violation(AgentPolicy("Muse"), proposal, state))
        assertNotNull(LocalAgent.violation(AgentPolicy("Muse", enabled = false), proposal, state))
        assertNotNull(LocalAgent.violation(AgentPolicy("Muse", accounts = emptySet()), proposal, state))
        assertNotNull(LocalAgent.violation(AgentPolicy("Muse", categories = setOf("Home")), proposal, state))
        assertNotNull(LocalAgent.violation(AgentPolicy("Muse", monthlyLimit = 30000), proposal, state))
    }
}
