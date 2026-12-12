package th.family.slipledger

import java.time.LocalDate

internal fun screenshotFixture(): LedgerState {
    val accounts = listOf("••4417", "••0932", "••7781")
    data class Row(
        val owner: String,
        val card: Int,
        val category: String,
        val amount: Long,
        val shop: String,
    )
    val shopOrder =
        listOf(
            "Taco Bell",
            "GrabFood",
            "7-Eleven",
            "Starbucks",
            "Amazon",
            "IKEA",
            "Shopee",
            "HomePro",
            "Uniqlo",
            "H&M",
            "Zara",
            "Netflix",
            "Agoda",
            "Spotify",
        )
    val rows =
        listOf(
            Row("You", 0, "Food", 1200, "Taco Bell"),
            Row("You", 0, "Food", 300, "GrabFood"),
            Row("You", 1, "Fashion", 1900, "Uniqlo"),
            Row("You", 1, "Fashion", 100, "H&M"),
            Row("You", 1, "Home", 300, "Amazon"),
            Row("Muse", 0, "Food", 600, "GrabFood"),
            Row("Muse", 0, "Food", 500, "7-Eleven"),
            Row("Muse", 0, "Food", 400, "Starbucks"),
            Row("Muse", 0, "Home", 1000, "Amazon"),
            Row("Muse", 0, "Other", 430, "Netflix"),
            Row("Muse", 0, "Other", 170, "Agoda"),
            Row("Muse", 1, "Home", 400, "Amazon"),
            Row("Muse", 1, "Home", 600, "IKEA"),
            Row("Muse", 1, "Other", 350, "Agoda"),
            Row("Muse", 1, "Other", 150, "Spotify"),
            Row("AI Agent", 2, "Home", 300, "IKEA"),
            Row("AI Agent", 2, "Home", 500, "Shopee"),
            Row("AI Agent", 2, "Home", 400, "HomePro"),
            Row("AI Agent", 2, "Fashion", 300, "H&M"),
            Row("AI Agent", 2, "Fashion", 300, "Zara"),
            Row("AI Agent", 2, "Other", 300, "Spotify"),
        )
    return LedgerState(
        entries =
            rows
                .sortedBy { shopOrder.indexOf(it.shop) }
                .mapIndexed { index, row ->
                    Entry(
                        id = "public-reference-$index",
                        amount = row.amount * 100,
                        payee = row.shop,
                        day = SCREENSHOT_DAY.toString(),
                        category = row.category,
                        owner = row.owner,
                        account = accounts[row.card],
                        confirmed = true,
                    )
                },
        accounts = accounts,
        cards =
            listOf(
                CardProfile(
                    accounts[0],
                    "4417",
                    creditLimit = 3000000,
                    monthlyCap = 500000,
                    users = setOf("You", "Muse"),
                ),
                CardProfile(
                    accounts[1],
                    "0932",
                    creditLimit = 2000000,
                    monthlyCap = 350000,
                    users = setOf("You", "Muse"),
                ),
                CardProfile(
                    accounts[2],
                    "7781",
                    type = "Virtual",
                    creditLimit = 5000000,
                    monthlyCap = 400000,
                    users = setOf("AI Agent"),
                ),
            ),
        budgets =
            mapOf(
                "Food" to 350000L,
                "Home" to 300000L,
                "Fashion" to 200000L,
                "Other" to 150000L,
            ),
        agents =
            listOf(
                AgentPolicy("Muse", accounts = setOf(accounts[0], accounts[1])),
                AgentPolicy(
                    "AI Agent",
                    monthlyLimit = 300000,
                    accounts = setOf(accounts[2]),
                    askBeforeSave = false,
                ),
            ),
    )
}

/** Fixed "today" for screenshot goldens so the Day label and month filter never drift. */
internal val SCREENSHOT_DAY: LocalDate = LocalDate.of(2026, 6, 15)

/** Ledger storage that lives only in memory, for JVM tests without AndroidKeyStore. */
internal class InMemoryLedgerStore(var stored: LedgerState = LedgerState()) : LedgerStore {
    override fun load() = stored
    override fun save(state: LedgerState) {
        stored = state
    }
    override fun saveEvidence(digest: String, bytes: ByteArray) = Unit
    override fun readEvidence(digest: String): ByteArray? = null
    override fun pruneEvidence(entries: List<Entry>) = Unit
}

/** Runs the main looper until the model has finished its background load. */
internal fun LedgerModel.awaitReady() {
    val deadline = System.currentTimeMillis() + 10_000
    while (!ready) {
        check(System.currentTimeMillis() < deadline) { "Ledger did not load" }
        Thread.sleep(5)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
    }
}
