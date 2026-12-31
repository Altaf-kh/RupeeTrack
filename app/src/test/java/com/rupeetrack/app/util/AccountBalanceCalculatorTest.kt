package com.rupeetrack.app.util

import com.rupeetrack.app.data.local.AccountEntity
import com.rupeetrack.app.data.local.TransactionCategory
import com.rupeetrack.app.data.local.TransactionEntity
import com.rupeetrack.app.data.local.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class AccountBalanceCalculatorTest {

    private fun tx(
        id: Long,
        amount: Double,
        type: TransactionType,
        timestamp: Long,
        availableBalance: Double? = null,
        excluded: Boolean = false,
        bankName: String = "Kotak",
        last4: String? = "3723"
    ) = TransactionEntity(
        id = id,
        amount = amount,
        type = type,
        merchant = "Merchant $id",
        bankName = bankName,
        accountLast4 = last4,
        category = TransactionCategory.OTHER,
        timestamp = timestamp,
        isExcludedFromSpend = excluded,
        availableBalance = availableBalance
    )

    @Test
    fun automaticMath_appliesDebitsAndCreditsInExactPaise() {
        val stored = AccountEntity(
            accountKey = "Kotak:3723",
            bankName = "Kotak",
            accountLast4 = "3723",
            lastKnownBalance = 10_000.00,
            balanceTimestamp = 1_000L,
            isManualBalance = false
        )
        val txs = listOf(
            // Older than snapshot — must NOT be double counted
            tx(id = 1, amount = 500.00, type = TransactionType.DEBIT, timestamp = 900L),
            // Same timestamp as snapshot — already reflected in snapshot
            tx(id = 2, amount = 100.00, type = TransactionType.DEBIT, timestamp = 1_000L),
            // Strictly newer debit & credit with paise
            tx(id = 3, amount = 512.36, type = TransactionType.DEBIT, timestamp = 2_000L),
            tx(id = 4, amount = 250.11, type = TransactionType.CREDIT, timestamp = 3_000L),
            tx(id = 5, amount = 0.05, type = TransactionType.DEBIT, timestamp = 4_000L)
        )

        val result = AccountBalanceCalculator.compute(stored, txs)
        assertNotNull(result.liveBalance)
        assertEquals(10_000.00, result.baseBalance!!, 0.0001)
        assertEquals(512.41, result.deltaDebit, 0.0001)
        assertEquals(250.11, result.deltaCredit, 0.0001)
        assertEquals(3, result.deltaTxCount)
        assertEquals(9_737.70, result.liveBalance!!, 0.0001)
    }

    @Test
    fun newerSmsBalanceSnapshot_overridesOldManualCalibrationAndContinuesMath() {
        val storedManual = AccountEntity(
            accountKey = "Kotak:3723",
            bankName = "Kotak",
            accountLast4 = "3723",
            lastKnownBalance = 5_000.00,
            balanceTimestamp = 1_000L,
            isManualBalance = true
        )
        val txs = listOf(
            // Newer SMS arrives with authoritative bank balance Rs.4,500
            tx(id = 1, amount = 500.00, type = TransactionType.DEBIT, timestamp = 2_000L, availableBalance = 4_500.00),
            // Subsequent debit without Avl Bal subtracts from Rs.4,500
            tx(id = 2, amount = 300.00, type = TransactionType.DEBIT, timestamp = 3_000L)
        )

        val result = AccountBalanceCalculator.compute(storedManual, txs)
        assertEquals(4_500.00, result.baseBalance!!, 0.0001)
        assertEquals(false, result.isManualBase)
        assertEquals(4_200.00, result.liveBalance!!, 0.0001)
        assertEquals(1, result.deltaTxCount)
    }

    @Test
    fun reversedPairAndExcludedTransfers_cancelOutAccuratelyInBankBalance() {
        val stored = AccountEntity(
            accountKey = "Kotak:3723",
            bankName = "Kotak",
            accountLast4 = "3723",
            lastKnownBalance = 4_000.00,
            balanceTimestamp = 1_000L,
            isManualBalance = false
        )
        val txs = listOf(
            // Auto-reversed pair: -200 then +200 -> net 0
            tx(id = 1, amount = 200.00, type = TransactionType.DEBIT, timestamp = 2_000L, excluded = true),
            tx(id = 2, amount = 200.00, type = TransactionType.CREDIT, timestamp = 3_000L, excluded = true),
            // Excluded self-transfer still reduces real bank balance!
            tx(id = 3, amount = 1_000.00, type = TransactionType.DEBIT, timestamp = 4_000L, excluded = true)
        )

        val result = AccountBalanceCalculator.compute(stored, txs)
        assertEquals(3_000.00, result.liveBalance!!, 0.0001)
        assertEquals(1_200.00, result.deltaDebit, 0.0001)
        assertEquals(200.00, result.deltaCredit, 0.0001)
    }

    @Test
    fun canonicalizeKey_mergesCaseAndUnnumberedBankSmsWhenUnambiguous() {
        val singleKotak = mapOf("kotak" to listOf("kotak:3723"))
        assertEquals("kotak:3723", AccountBalanceCalculator.canonicalizeKey("Kotak:3723", singleKotak))
        assertEquals("kotak:3723", AccountBalanceCalculator.canonicalizeKey("kotak:3723", singleKotak))
        assertEquals("kotak:3723", AccountBalanceCalculator.canonicalizeKey("Kotak:", singleKotak))

        val multiHdfc = mapOf("hdfc" to listOf("hdfc:4821", "hdfc:3319"))
        assertEquals("hdfc:", AccountBalanceCalculator.canonicalizeKey("HDFC:", multiHdfc))
    }
}
