package th.family.slipledger

import java.time.LocalDate
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

private val legacyCategories =
    mapOf("อาหาร" to "Food", "บ้าน" to "Home", "แฟชั่น" to "Fashion", "อื่น ๆ" to "Other")

fun categoryName(value: String) = legacyCategories[value] ?: value

private fun ownerName(value: String) = if (value == "ฉัน") "You" else value

private fun kindName(value: String) =
    mapOf(
        "รายจ่าย" to "Expense",
        "รายรับ" to "Income",
        "โอนเอง" to "Transfer",
        "เงินคืน" to "Refund",
    )[value] ?: value

val categories = listOf("Food", "Home", "Fashion", "Other")

data class Entry(
    val id: String = UUID.randomUUID().toString(),
    val amount: Long = 0,
    val payee: String = "",
    val day: String = "",
    val category: String = "Other",
    val owner: String = "You",
    val account: String = "MAKE",
    val kind: String = "Expense",
    val confirmed: Boolean = false,
    val digest: String = "",
    val ocr: String = "",
    val time: String = "",
    val sender: String = "",
    val senderTail: String = "",
    val recipientTail: String = "",
    val reference: String = "",
    val fee: Long = 0,
    val confidence: Float = 0f,
    val supportedSlip: Boolean = false,
    val evidence: String = "",
) {
    fun json() =
        JSONObject()
            .put("id", id)
            .put("amount", amount)
            .put("payee", payee)
            .put("day", day)
            .put("category", category)
            .put("owner", owner)
            .put("account", account)
            .put("kind", kind)
            .put("confirmed", confirmed)
            .put("digest", digest)
            .put("ocr", ocr)
            .put("time", time)
            .put("sender", sender)
            .put("senderTail", senderTail)
            .put("recipientTail", recipientTail)
            .put("reference", reference)
            .put("fee", fee)
            .put("confidence", confidence.toDouble())
            .put("supportedSlip", supportedSlip)
            .put("evidence", evidence)

    companion object {
        fun from(j: JSONObject) =
            Entry(
                id = j.getString("id"),
                amount = j.getLong("amount"),
                payee = j.getString("payee"),
                day = j.getString("day"),
                category = categoryName(j.getString("category")),
                owner = ownerName(j.optString("owner", "You")),
                account = j.optString("account", "MAKE"),
                kind = kindName(j.optString("kind", "Expense")),
                confirmed = j.getBoolean("confirmed"),
                digest = j.optString("digest"),
                ocr = j.optString("ocr"),
                time = j.optString("time"),
                sender = j.optString("sender"),
                senderTail = j.optString("senderTail"),
                recipientTail = j.optString("recipientTail"),
                reference = j.optString("reference"),
                fee = j.optLong("fee"),
                confidence = j.optDouble("confidence", 0.0).toFloat(),
                supportedSlip = j.optBoolean("supportedSlip"),
                evidence = j.optString("evidence"),
            )
    }
}

data class CardProfile(
    val name: String,
    val last4: String = "",
    val type: String = "Physical",
    val creditLimit: Long = 0,
    val monthlyCap: Long = 0,
    val users: Set<String> = setOf("You"),
) {
    fun json() =
        JSONObject()
            .put("name", name)
            .put("last4", last4)
            .put("type", type)
            .put("creditLimit", creditLimit)
            .put("monthlyCap", monthlyCap)
            .put("users", JSONArray(users.toList()))

    companion object {
        fun from(j: JSONObject) =
            CardProfile(
                j.getString("name"),
                j.optString("last4"),
                j.optString("type", "Physical"),
                j.optLong("creditLimit"),
                j.optLong("monthlyCap"),
                j.strings("users").map(::ownerName).toSet(),
            )
    }
}

data class AgentPolicy(
    val name: String,
    val enabled: Boolean = true,
    val monthlyLimit: Long = 600000,
    val accounts: Set<String> = setOf("MAKE"),
    val categories: Set<String> = th.family.slipledger.categories.toSet(),
    val askBeforeSave: Boolean = true,
    val approvalThreshold: Long = 100000,
) {
    fun requiresApproval(amount: Long) = askBeforeSave && amount > approvalThreshold

    fun json() =
        JSONObject()
            .put("name", name)
            .put("enabled", enabled)
            .put("monthlyLimit", monthlyLimit)
            .put("accounts", JSONArray(accounts.toList()))
            .put("categories", JSONArray(categories.toList()))
            .put("askBeforeSave", askBeforeSave)
            .put("approvalThreshold", approvalThreshold)

    companion object {
        fun from(j: JSONObject) =
            AgentPolicy(
                j.getString("name"),
                j.getBoolean("enabled"),
                j.getLong("monthlyLimit"),
                j.strings("accounts").toSet(),
                j.strings("categories").map(::categoryName).toSet(),
                j.getBoolean("askBeforeSave"),
                j.optLong("approvalThreshold", 0L).coerceAtLeast(0L),
            )
    }
}

data class LedgerState(
    val entries: List<Entry> = emptyList(),
    val theme: Int = 0,
    val budgets: Map<String, Long> = categories.associateWith { 0L },
    val accounts: List<String> = listOf("MAKE"),
    val owners: List<String> = listOf("You"),
    val cards: List<CardProfile> = listOf(CardProfile("MAKE")),
    val agents: List<AgentPolicy> =
        listOf(AgentPolicy("Muse"), AgentPolicy("AI Agent", monthlyLimit = 300000)),
    val merchantRules: Map<String, String> = emptyMap(),
    val ownAccountTails: Set<String> = emptySet(),
    val autoConfirm: Boolean = false,
    val seenDigests: Set<String> = emptySet(),
    val scannedFiles: Map<String, String> = emptyMap(),
) {
    fun agentNames() = agents.map { it.name }.toSet()

    fun allOwners() = (owners + agents.map { it.name }).distinct()
}

private fun JSONObject.strings(name: String): List<String> =
    optJSONArray(name)?.let { a -> List(a.length()) { a.getString(it) } }.orEmpty()

object LedgerCodec {
    fun encode(s: LedgerState): JSONObject =
        JSONObject()
            .put("version", 1)
            .put("entries", JSONArray(s.entries.map { it.json() }))
            .put("theme", s.theme)
            .put("budgets", JSONObject(s.budgets))
            .put("accounts", JSONArray(s.accounts))
            .put("owners", JSONArray(s.owners))
            .put("cards", JSONArray(s.cards.map { it.json() }))
            .put("agents", JSONArray(s.agents.map { it.json() }))
            .put("merchantRules", JSONObject(s.merchantRules))
            .put("ownAccountTails", JSONArray(s.ownAccountTails.toList()))
            .put("autoConfirm", s.autoConfirm)
            .put("seenDigests", JSONArray(s.seenDigests.toList()))
            .put("scannedFiles", JSONObject(s.scannedFiles))

    fun decode(j: JSONObject): LedgerState {
        require(j.getInt("version") == 1)
        val a = j.getJSONArray("entries")
        val entries = List(a.length()) { Entry.from(a.getJSONObject(it)) }
        require(entries.map { it.id }.distinct().size == entries.size)
        require(
            entries.filter { it.digest.isNotEmpty() }.map { it.digest }.distinct().size ==
                entries.count { it.digest.isNotEmpty() }
        )
        entries.forEach { e ->
            require(e.amount in 0..999999999999L && e.fee in 0..999999999999L)
            require(
                e.category in categories &&
                    e.kind in listOf("Expense", "Income", "Transfer", "Refund")
            )
            if (e.confirmed) {
                require(e.amount > 0 && e.payee.isNotBlank())
                LocalDate.parse(e.day)
            }
        }
        val accounts =
            j.strings("accounts").also { require(it.isNotEmpty() && it.distinct().size == it.size) }
        val owners =
            j.strings("owners").map(::ownerName).distinct().also { require(it.isNotEmpty()) }
        val cards =
            j.optJSONArray("cards")?.let { rows ->
                List(rows.length()) { CardProfile.from(rows.getJSONObject(it)) }
            } ?: accounts.map { CardProfile(it) }
        val agents =
            j.optJSONArray("agents")?.let { rows ->
                List(rows.length()) { AgentPolicy.from(rows.getJSONObject(it)) }
            } ?: LedgerState().agents
        require(
            cards.all {
                it.creditLimit >= 0 &&
                    it.monthlyCap >= 0 &&
                    (it.last4.isEmpty() || it.last4.matches(Regex("[0-9]{4}")))
            }
        )
        require(
            agents.map { it.name }.distinct().size == agents.size &&
                agents.all { it.monthlyLimit >= 0 }
        )
        fun mapping(name: String): Map<String, String> =
            j.optJSONObject(name)
                ?.let { obj -> obj.keys().asSequence().associateWith { obj.getString(it) } }
                .orEmpty()
        return LedgerState(
            entries,
            j.getInt("theme").also { require(it in 0..13) },
            categories.associateWith {
                j.getJSONObject("budgets")
                    .let { obj ->
                        if (obj.has(it)) obj.getLong(it)
                        else
                            obj.optLong(
                                legacyCategories.entries
                                    .firstOrNull { entry -> entry.value == it }
                                    ?.key ?: it
                            )
                    }
                    .also { n -> require(n >= 0) }
            },
            accounts,
            owners,
            cards,
            agents,
            mapping("merchantRules")
                .mapValues { categoryName(it.value) }
                .also { require(it.values.all { value -> value in categories }) },
            j.strings("ownAccountTails").toSet().also {
                require(it.all { tail -> tail.matches(Regex("[0-9]{4}")) })
            },
            j.optBoolean("autoConfirm"),
            j.strings("seenDigests").toSet(),
            mapping("scannedFiles"),
        )
    }
}
