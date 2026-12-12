package th.family.slipledger

import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyTest {
    @Test
    fun formatsSatangAsBaht() {
        assertEquals("THB 1,234,567.89", money(123456789))
        assertEquals("THB 0.05", money(5))
        assertEquals("THB -30.00", money(-3000))
    }

    @Test
    fun expenseCountsFeesRefundsAndTransfers() {
        val e = Entry(amount = 10000, fee = 250)
        assertEquals(10250L, expense(e))
        assertEquals(-10000L, expense(e.copy(kind = "Refund")))
        assertEquals(250L, expense(e.copy(kind = "Transfer")))
        assertEquals(0L, expense(e.copy(kind = "Income")))
    }
}
