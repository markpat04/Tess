package th.family.slipledger

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class LedgerCodecTest {
    private val row = Entry(id = "a", amount = 12000, payee = "ร้านกาแฟ", day = "2026-12-10", category = "Food", confirmed = true)

    @Test
    fun stateRoundTripsThroughJson() {
        val original = LedgerState(
            entries = listOf(row), autoConfirm = true, ownAccountTails = setOf("1234"),
            merchantRules = mapOf("ร้านกาแฟ" to "Food"), scannedFiles = mapOf("content://test/1" to "10:20"),
        )
        assertEquals(original, LedgerCodec.decode(JSONObject(LedgerCodec.encode(original).toString())))
    }

    @Test
    fun olderSavedDataGetsDefaults() {
        val old = LedgerCodec.encode(LedgerState(entries = listOf(row)))
        listOf("agents", "cards", "ownAccountTails", "autoConfirm", "merchantRules", "scannedFiles", "seenDigests")
            .forEach { old.remove(it) }
        val migrated = LedgerCodec.decode(old)
        assertEquals(listOf(row), migrated.entries)
        assertEquals(listOf("MAKE"), migrated.cards.map { it.name })
        assertEquals(listOf("Muse", "AI Agent"), migrated.agents.map { it.name })
        assertFalse(migrated.autoConfirm)
    }

    @Test
    fun legacyThaiLabelsMigrateWhileBankTextIsPreserved() {
        val payload = LedgerCodec.encode(LedgerState(entries = listOf(row.copy(ocr = "ข้อความจากธนาคาร"))))
        payload.getJSONArray("entries").getJSONObject(0).put("category", "อาหาร").put("owner", "ฉัน").put("kind", "รายจ่าย")
        payload.put("owners", JSONArray(listOf("ฉัน")))
        payload.put("budgets", JSONObject(mapOf("อาหาร" to 500000, "บ้าน" to 0, "แฟชั่น" to 0, "อื่น ๆ" to 0)))
        payload.put("merchantRules", JSONObject(mapOf("ร้านกาแฟ" to "อาหาร")))
        val migrated = LedgerCodec.decode(payload)
        val e = migrated.entries.single()
        assertEquals(listOf("Food", "You", "Expense"), listOf(e.category, e.owner, e.kind))
        assertEquals("ข้อความจากธนาคาร", e.ocr)
        assertEquals(listOf("You"), migrated.owners)
        assertEquals(500000L, migrated.budgets["Food"])
        assertEquals("Food", migrated.merchantRules["ร้านกาแฟ"])
    }

    @Test
    fun corruptLedgersAreRejected() {
        fun rejects(edit: (JSONObject) -> Unit) {
            val j = LedgerCodec.encode(LedgerState(entries = listOf(row))).also(edit)
            assertThrows(Exception::class.java) { LedgerCodec.decode(j) }
        }
        rejects { it.put("version", 2) }
        rejects { it.put("theme", 14) }
        rejects { it.getJSONArray("entries").getJSONObject(0).put("amount", -1) }
        rejects { it.getJSONArray("entries").getJSONObject(0).put("day", "not-a-day") }
        rejects { it.getJSONArray("entries").put(it.getJSONArray("entries").getJSONObject(0)) }
        rejects { it.put("ownAccountTails", JSONArray(listOf("12a4"))) }
    }

    @Test
    fun legacyPolicyWithoutThresholdApprovesEveryPositiveAmount() {
        val stateJson = LedgerCodec.encode(LedgerState()).apply {
            getJSONArray("agents").getJSONObject(0).remove("approvalThreshold")
        }
        val policy = LedgerCodec.decode(stateJson).agents.first()
        assertEquals(0L, policy.approvalThreshold)
        assertTrue(policy.requiresApproval(1L))
        assertFalse(policy.copy(askBeforeSave = false).requiresApproval(1L))
    }

    @Test
    fun freshPolicyAsksOnlyAboveOneThousandBaht() {
        val policy = AgentPolicy("Muse")
        assertFalse(policy.requiresApproval(100000L))
        assertTrue(policy.requiresApproval(100001L))
        assertFalse(policy.copy(askBeforeSave = false).requiresApproval(100001L))
    }
}
