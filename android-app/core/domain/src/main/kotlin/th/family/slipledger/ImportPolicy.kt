package th.family.slipledger

object ImportPolicy {
    fun apply(parsed: Entry, state: LedgerState): Entry {
        val category = state.merchantRules[parsed.payee.trim().lowercase()] ?: "Other"
        val outgoing = parsed.senderTail.isNotBlank() && parsed.senderTail in state.ownAccountTails
        val incoming =
            parsed.recipientTail.isNotBlank() && parsed.recipientTail in state.ownAccountTails
        val kind =
            when {
                outgoing && incoming -> "Transfer"
                incoming -> "Income"
                else -> "Expense"
            }
        val valid =
            parsed.supportedSlip &&
                parsed.amount > 0 &&
                parsed.day.isNotBlank() &&
                parsed.payee.isNotBlank() &&
                parsed.confidence >= .95f &&
                (outgoing || incoming)
        return parsed.copy(
            category = category,
            kind = kind,
            payee =
                if (incoming && !outgoing) parsed.sender.ifBlank { parsed.payee } else parsed.payee,
            confirmed = state.autoConfirm && valid,
        )
    }
}
