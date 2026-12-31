package com.rupeetrack.app.util

import com.rupeetrack.app.data.local.AccountEntity
import com.rupeetrack.app.data.local.TransactionEntity
import com.rupeetrack.app.data.local.TransactionType
import kotlin.math.roundToLong

data class AccountBalanceComputation(
    val baseBalance: Double?,
    val baseTimestamp: Long,
    val isManualBase: Boolean,
    val liveBalance: Double?,
    val deltaDebit: Double,
    val deltaCredit: Double,
    val deltaTxCount: Int
)

/**
 * Single source of truth for real-time bank account balance arithmetic.
 *
 * Uses integer paise (× 100) to guarantee zero floating-point drift when applying
 * dozens or hundreds of debits/credits after the newest authoritative balance snapshot
 * (either an SMS Avl Bal / balance-enquiry alert or a manual calibration).
 */
object AccountBalanceCalculator {

    private fun Double.toPaise(): Long = (this * 100.0).roundToLong()
    private fun Long.toRupees(): Double = this / 100.0

    fun compute(
        storedAccount: AccountEntity?,
        accountTransactions: List<TransactionEntity>
    ): AccountBalanceComputation {
        val sortedDesc = accountTransactions.sortedWith(
            compareByDescending<TransactionEntity> { it.timestamp }.thenByDescending { it.id }
        )
        val latestTxWithBal = sortedDesc.firstOrNull { it.availableBalance != null }

        val baseBalance: Double?
        val baseTimestamp: Long
        val isManualBase: Boolean

        when {
            storedAccount?.lastKnownBalance != null && latestTxWithBal != null -> {
                if (storedAccount.balanceTimestamp >= latestTxWithBal.timestamp) {
                    baseBalance = storedAccount.lastKnownBalance
                    baseTimestamp = storedAccount.balanceTimestamp
                    isManualBase = storedAccount.isManualBalance
                } else {
                    baseBalance = latestTxWithBal.availableBalance
                    baseTimestamp = latestTxWithBal.timestamp
                    isManualBase = false
                }
            }
            storedAccount?.lastKnownBalance != null -> {
                baseBalance = storedAccount.lastKnownBalance
                baseTimestamp = storedAccount.balanceTimestamp
                isManualBase = storedAccount.isManualBalance
            }
            latestTxWithBal != null -> {
                baseBalance = latestTxWithBal.availableBalance
                baseTimestamp = latestTxWithBal.timestamp
                isManualBase = false
            }
            else -> {
                baseBalance = null
                baseTimestamp = 0L
                isManualBase = false
            }
        }

        if (baseBalance == null) {
            return AccountBalanceComputation(
                baseBalance = null,
                baseTimestamp = 0L,
                isManualBase = false,
                liveBalance = null,
                deltaDebit = 0.0,
                deltaCredit = 0.0,
                deltaTxCount = 0
            )
        }

        // Apply EVERY debit & credit strictly newer than the snapshot timestamp
        // (including excluded/transferred/reversed pairs so -200 + 200 cancels to exact ₹0).
        val newerTxs = sortedDesc.filter { it.timestamp > baseTimestamp }
        var balancePaise = baseBalance.toPaise()
        var deltaDebitPaise = 0L
        var deltaCreditPaise = 0L

        newerTxs.forEach { tx ->
            val amtPaise = tx.amount.toPaise()
            if (tx.type == TransactionType.CREDIT) {
                balancePaise += amtPaise
                deltaCreditPaise += amtPaise
            } else {
                balancePaise -= amtPaise
                deltaDebitPaise += amtPaise
            }
        }

        return AccountBalanceComputation(
            baseBalance = baseBalance.toPaise().toRupees(),
            baseTimestamp = baseTimestamp,
            isManualBase = isManualBase,
            liveBalance = balancePaise.toRupees(),
            deltaDebit = deltaDebitPaise.toRupees(),
            deltaCredit = deltaCreditPaise.toRupees(),
            deltaTxCount = newerTxs.size
        )
    }

    /**
     * Normalizes an accountKey case-insensitively and routes a bank-only key (e.g. "Kotak:")
     * to the user's single numbered account for that bank (e.g. "Kotak:3723") when unambiguous.
     */
    fun canonicalizeKey(
        rawKey: String,
        numberedKeysByBankLower: Map<String, List<String>>
    ): String {
        val parts = rawKey.split(":", limit = 2)
        val bankLower = parts.getOrNull(0)?.trim()?.lowercase().orEmpty()
        val last4 = parts.getOrNull(1)?.trim().orEmpty()
        if (last4.isEmpty()) {
            val matching = numberedKeysByBankLower[bankLower].orEmpty()
            if (matching.size == 1) {
                return matching.first()
            }
        }
        return "$bankLower:$last4"
    }
}
