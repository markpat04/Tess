package th.family.slipledger

import java.util.Locale
import kotlin.math.abs

data class MoneyNode(val stage: Int, val name: String) {
    val key: String
        get() = "$stage:$name"
}

data class MoneyPath(val nodes: List<MoneyNode>, val amount: Long, val entryIds: Set<String>)

data class MoneyEdge(val from: MoneyNode, val to: MoneyNode, val amount: Long)

data class MoneyGraph(val paths: List<MoneyPath>) {
    val nodes: List<MoneyNode>
        get() = paths.flatMap { it.nodes }.distinct()

    val edges: List<MoneyEdge>
        get() =
            paths
                .flatMap { p -> p.nodes.zipWithNext().map { (a, b) -> MoneyEdge(a, b, p.amount) } }
                .groupBy { it.from to it.to }
                .map { (pair, rows) ->
                    MoneyEdge(pair.first, pair.second, rows.sumOf { it.amount })
                }

    val total: Long
        get() = paths.sumOf { it.amount }

    companion object {
        fun from(entries: List<Entry>): MoneyGraph =
            MoneyGraph(
                entries
                    .filter { it.confirmed && expense(it) != 0L }
                    .groupBy { listOf(it.owner, it.account, it.category, it.payee) }
                    .map { (names, rows) ->
                        MoneyPath(
                            names.mapIndexed { i, name -> MoneyNode(i, name) },
                            rows.sumOf(::expense),
                            rows.map { it.id }.toSet(),
                        )
                    }
                    .filter { it.amount != 0L }
            )
    }
}

data class AgentAnswer(val text: String, val graph: MoneyGraph, val matches: Set<String>)

object LocalAgent {
    private val categoryAliases =
        mapOf(
            "Food" to listOf("อาหาร", "กิน", "food", "coffee", "กาแฟ"),
            "Home" to listOf("บ้าน", "ของใช้", "home"),
            "Fashion" to listOf("แฟชั่น", "เสื้อ", "fashion", "แต่งตัว"),
            "Other" to listOf("อื่น", "other", "subscription"),
        )

    fun answer(query: String, entries: List<Entry>, state: LedgerState): AgentAnswer {
        val text = query.trim().lowercase(Locale.ROOT)
        val graph = MoneyGraph.from(entries)
        fun includes(term: String): Boolean {
            val needle = term.lowercase(Locale.ROOT)
            if (needle.isBlank()) return false
            return if (needle.matches(Regex("[a-z0-9 ]+")))
                Regex("(?<![a-z0-9])" + Regex.escape(needle) + "(?![a-z0-9])").containsMatchIn(text)
            else text.contains(needle)
        }
        val groups =
            (0..3).associateWith { stage ->
                graph.nodes
                    .filter { node ->
                        node.stage == stage &&
                            (includes(node.name) ||
                                (stage == 0 &&
                                    node.name == "You" &&
                                    listOf("you", "me", "เรา", "ตัวเอง").any(::includes)) ||
                                (stage == 0 &&
                                    node.name in state.agentNames() &&
                                    listOf("ai", "เอไอ", "agent", "เอเจน", "บอท")
                                        .any(::includes)) ||
                                (stage == 1 &&
                                    state.cards.any {
                                        it.name == node.name &&
                                            it.last4.isNotBlank() &&
                                            includes(it.last4)
                                    }) ||
                                (stage == 2 &&
                                    categoryAliases[node.name].orEmpty().any(::includes)))
                    }
                    .toSet()
            }
        val hasTerms = groups.values.any { it.isNotEmpty() }
        val asksTotal =
            listOf(
                    "ทั้งหมด",
                    "รวม",
                    "Expense",
                    "เท่าไหร่",
                    "เท่าไร",
                    "total",
                    "spent",
                    "spending",
                    "ใช้ไป",
                )
                .any(::includes)
        if (!hasTerms && !asksTotal)
            return AgentAnswer(
                "Ask about a person, account, last 4 digits, category or shop. Try “Food total”.",
                MoneyGraph(emptyList()),
                emptySet(),
            )
        val filtered =
            MoneyGraph(
                graph.paths.filter { p ->
                    groups.all { (stage, terms) -> terms.isEmpty() || p.nodes[stage] in terms }
                }
            )
        val ids = filtered.paths.flatMap { it.entryIds }.toSet()
        val count = ids.size
        val main = filtered.paths.maxByOrNull { abs(it.amount) }
        val budgetCategory = groups[2].orEmpty().singleOrNull()?.name
        val budget = state.budgets[budgetCategory] ?: 0
        val budgetText =
            if (
                budgetCategory != null &&
                    budget > 0 &&
                    listOf("เหลือ", "งบ", "budget", "left").any(::includes)
            )
                " · Budget remaining ${money(budget-filtered.total)}"
            else ""
        return AgentAnswer(
            if (count == 0) "No matching transactions this month."
            else
                "Found $count ${if(count==1) "transaction" else "transactions"} · Total ${money(filtered.total)}$budgetText" +
                    (main?.let {
                        "\nMain path ${it.nodes.joinToString(" → "){n->n.name}} · ${money(it.amount)}"
                    } ?: ""),
            filtered,
            ids,
        )
    }

    fun violation(policy: AgentPolicy, candidate: Entry, state: LedgerState): String? {
        if (!policy.enabled) return "${policy.name} is paused"
        if (candidate.account !in policy.accounts)
            return "${policy.name} is not allowed to use ${candidate.account}"
        if (candidate.category !in policy.categories)
            return "${policy.name} is not allowed to use ${candidate.category}"
        val spent =
            state.entries
                .filter {
                    it.confirmed &&
                        it.id != candidate.id &&
                        it.owner == policy.name &&
                        it.day.take(7) == candidate.day.take(7)
                }
                .sumOf(::expense)
        if (spent + expense(candidate) > policy.monthlyLimit)
            return "${policy.name} would exceed its monthly limit"
        return null
    }
}
