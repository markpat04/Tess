package th.family.slipledger

import org.junit.Assert.*
import org.junit.Test

class ImportPolicyTest {
    private val parsed = Entry(amount = 5000, payee = "Shop", sender = "Me", day = "2026-12-10",
        senderTail = "1111", recipientTail = "2222", confidence = .97f, supportedSlip = true)
    private val state = LedgerState(autoConfirm = true, ownAccountTails = setOf("1111"), merchantRules = mapOf("shop" to "Food"))

    @Test
    fun outgoingFromOwnAccountIsAConfirmedExpenseWithMerchantRule() {
        val e = ImportPolicy.apply(parsed, state)
        assertEquals(listOf("Expense", "Food"), listOf(e.kind, e.category))
        assertTrue(e.confirmed)
    }

    @Test
    fun incomingUsesSenderAsPayeeAndOwnToOwnIsTransfer() {
        val incoming = ImportPolicy.apply(parsed, state.copy(ownAccountTails = setOf("2222")))
        assertEquals("Income" to "Me", incoming.kind to incoming.payee)
        assertEquals("Transfer", ImportPolicy.apply(parsed, state.copy(ownAccountTails = setOf("1111", "2222"))).kind)
    }

    @Test
    fun lowConfidenceUnknownAccountsOrAutoConfirmOffStayPending() {
        assertFalse(ImportPolicy.apply(parsed.copy(confidence = .9f), state).confirmed)
        assertFalse(ImportPolicy.apply(parsed, state.copy(ownAccountTails = emptySet())).confirmed)
        assertFalse(ImportPolicy.apply(parsed, state.copy(autoConfirm = false)).confirmed)
        assertEquals("Other", ImportPolicy.apply(parsed.copy(payee = "Else"), state).category)
    }
}
