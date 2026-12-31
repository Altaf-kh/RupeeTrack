package com.rupeetrack.app.data.repository

import android.content.Context
import com.rupeetrack.app.data.local.AccountEntity
import com.rupeetrack.app.data.local.CustomCategoryEntity
import com.rupeetrack.app.data.local.TransactionCategory
import com.rupeetrack.app.data.local.TransactionDao
import com.rupeetrack.app.data.local.TransactionEntity
import com.rupeetrack.app.data.local.TransactionType
import com.rupeetrack.app.data.local.buildAccountKey
import com.rupeetrack.app.data.preferences.BudgetPreferences
import com.rupeetrack.app.sms.SmsParser
import com.rupeetrack.app.sms.SmsReader
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlin.math.abs

class TransactionRepository(
    private val dao: TransactionDao,
    private val budgetPreferences: BudgetPreferences
) {
    val transactions: Flow<List<TransactionEntity>> = dao.observeAll()
    val customCategories: Flow<List<CustomCategoryEntity>> = dao.observeCustomCategories()
    val accounts: Flow<List<AccountEntity>> = dao.observeAccounts()
    val monthlyBudgetLimit: Flow<Double> = budgetPreferences.monthlyBudgetLimit
    val hiddenAccountKeys: Flow<Set<String>> = budgetPreferences.hiddenAccountKeys

    suspend fun insert(transaction: TransactionEntity): Long = dao.insert(transaction)

    suspend fun update(transaction: TransactionEntity) = dao.update(transaction)

    suspend fun bulkUpdateCategory(
        ids: List<Long>,
        category: TransactionCategory,
        customCategoryName: String?
    ): Int {
        if (ids.isEmpty()) return 0
        return dao.updateCategoryForIds(ids, category, customCategoryName)
    }

    suspend fun delete(transaction: TransactionEntity) = dao.delete(transaction)

    suspend fun setMonthlyBudgetLimit(limit: Double) {
        budgetPreferences.setMonthlyBudgetLimit(limit)
    }

    suspend fun removeLegacySampleData(): Int = dao.deleteSampleTransactions()

    suspend fun cleanupNonBankReceiptTransactions(): Int {
        val candidates = dao.getUnclassifiedSmsTransactions()
        var removed = 0
        candidates.forEach { tx ->
            val raw = tx.rawSms ?: return@forEach
            if (SmsParser.isNonBankReceiptSms(raw, tx.sender)) {
                dao.deleteById(tx.id)
                removed++
            }
        }
        return removed
    }

    suspend fun reconcileSmsTransactions(): Int = reconcileAll(dao)

    suspend fun addCustomCategory(name: String, colorHex: Long): Long {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return -1L
        return dao.insertCustomCategory(CustomCategoryEntity(name = trimmed, colorHex = colorHex))
    }

    suspend fun deleteCustomCategory(category: CustomCategoryEntity) {
        dao.clearCustomCategoryFromTransactions(category.name)
        dao.deleteCustomCategory(category)
    }

    suspend fun updateAccountBalance(
        bankName: String,
        accountLast4: String?,
        newBalance: Double,
        timestamp: Long = System.currentTimeMillis()
    ) {
        val key = buildAccountKey(bankName, accountLast4)
        budgetPreferences.unhideAccount(key)
        dao.upsertAccount(
            AccountEntity(
                accountKey = key,
                bankName = bankName.trim().ifBlank { "Bank" },
                accountLast4 = accountLast4?.trim()?.takeIf { it.isNotEmpty() },
                lastKnownBalance = newBalance,
                balanceTimestamp = timestamp,
                isManualBalance = true
            )
        )
    }

    suspend fun addOrUpdateAccount(
        bankName: String,
        accountLast4: String?,
        initialBalance: Double?,
        timestamp: Long = System.currentTimeMillis()
    ): String {
        val cleanBank = bankName.trim().ifBlank { "Bank" }
        val cleanLast4 = accountLast4?.trim()?.takeIf { it.isNotEmpty() }
        val key = buildAccountKey(cleanBank, cleanLast4)
        budgetPreferences.unhideAccount(key)
        dao.upsertAccount(
            AccountEntity(
                accountKey = key,
                bankName = cleanBank,
                accountLast4 = cleanLast4,
                lastKnownBalance = initialBalance,
                balanceTimestamp = if (initialBalance != null) timestamp else 0L,
                isManualBalance = initialBalance != null
            )
        )
        return key
    }

    suspend fun deleteAccount(
        accountKey: String,
        bankName: String,
        accountLast4: String?,
        deleteTransactions: Boolean
    ) {
        budgetPreferences.hideAccount(accountKey)
        dao.deleteAccountByKey(accountKey)
        if (deleteTransactions) {
            dao.deleteTransactionsByAccount(
                bankName = bankName.trim().ifBlank { "Bank" },
                last4 = accountLast4?.trim().orEmpty()
            )
        }
    }

    suspend fun syncFromSmsInbox(context: Context): Int {
        val scan = SmsReader.readInboxAll(context.applicationContext)
        val hiddenKeys = budgetPreferences.hiddenAccountKeys.first()
        val insertedCount = if (scan.transactions.isNotEmpty()) {
            // Skip duplicate SMS carrying the exact same bank/UPI Ref No., account, type & amount
            val existingSms = dao.getAllSmsTransactions()
            val seenRefs = existingSms.mapNotNull { tx ->
                val ref = tx.rawSms?.let { SmsParser.extractRefNumber(it) } ?: return@mapNotNull null
                refKey(tx.accountKey, tx.type, tx.amount, ref)
            }.toMutableSet()

            val uniqueToInsert = scan.transactions.filter { tx ->
                val ref = tx.rawSms?.let { SmsParser.extractRefNumber(it) } ?: return@filter true
                seenRefs.add(refKey(tx.accountKey, tx.type, tx.amount, ref))
            }

            val insertedIds = if (uniqueToInsert.isNotEmpty()) dao.insertAll(uniqueToInsert) else emptyList()
            // Backfill availableBalance on already-stored transactions from v1.0.5
            scan.transactions.forEach { tx ->
                val hash = tx.smsHash
                val bal = tx.availableBalance
                if (hash != null && bal != null) {
                    dao.backfillBalanceByHash(hash, bal)
                }
            }
            insertedIds.count { it > 0L }
        } else {
            0
        }

        // Keep each account's latest SMS balance snapshot up to date (without overwriting a newer manual calibration)
        val latestByAccount = scan.balanceAlerts
            .groupBy { buildAccountKey(it.bankName, it.accountLast4) }
            .filterKeys { it !in hiddenKeys }
            .mapValues { (_, list) -> list.maxByOrNull { it.timestamp }!! }

        latestByAccount.forEach { (key, alert) ->
            val existing = dao.getAccountByKey(key)
            val shouldUpdate = when {
                existing == null -> true
                existing.lastKnownBalance == null -> true
                existing.isManualBalance -> alert.timestamp > existing.balanceTimestamp
                else -> alert.timestamp >= existing.balanceTimestamp
            }
            if (shouldUpdate) {
                dao.upsertAccount(
                    AccountEntity(
                        accountKey = key,
                        bankName = alert.bankName,
                        accountLast4 = alert.accountLast4,
                        lastKnownBalance = alert.balance,
                        balanceTimestamp = alert.timestamp,
                        isManualBalance = false
                    )
                )
            }
        }

        // Reconcile failed alerts, reversed credits, truncated honorifics & matching debit/reversal pairs
        reconcileAll(dao)

        return insertedCount
    }

    companion object {
        private const val REVERSAL_MATCH_WINDOW_MS = 72L * 60L * 60L * 1000L // 72 hours
        private const val AUTO_REVERSED_NOTE = "Auto-reversed / Refunded"
        private val BARE_HONORIFICS = setOf("mr", "mrs", "ms", "dr", "shri", "sh", "smt", "m/s", "prof")

        private fun refKey(accountKey: String, type: TransactionType, amount: Double, refNo: String): String {
            val paise = kotlin.math.round(amount * 100.0).toLong()
            return "$accountKey|${type.name}|$paise|$refNo"
        }

        suspend fun hasRefDuplicate(dao: TransactionDao, candidate: TransactionEntity): Boolean {
            val raw = candidate.rawSms ?: return false
            val ref = SmsParser.extractRefNumber(raw) ?: return false
            val targetKey = refKey(candidate.accountKey, candidate.type, candidate.amount, ref)
            val windowStart = candidate.timestamp - 24L * 60L * 60L * 1000L
            return dao.getTransactionsAfter(windowStart).any { existing ->
                val existingRef = existing.rawSms?.let { SmsParser.extractRefNumber(it) } ?: return@any false
                refKey(existing.accountKey, existing.type, existing.amount, existingRef) == targetKey
            }
        }

        /**
         * Safely reconciles stored SMS transactions:
         * 1. Deletes failed / pending-refund alerts that should never appear as debits.
         * 2. Flips misclassified reversal/refund/return credits from DEBIT -> CREDIT.
         * 3. Repairs merchant names truncated at honorific dots (e.g. "Mr" -> "Mr Rajesh Kumar").
         * 4. Deduplicates retried SMS broadcasts with the exact same Ref No., account, type & amount.
         * 5. Auto-pairs each reversal/refund CREDIT with its matching DEBIT (within 72h) and marks
         *    both excluded from spending totals ("REVERSED") while keeping live bank balance exact.
         */
        suspend fun reconcileAll(dao: TransactionDao): Int {
            var changes = 0
            val all = dao.getAllSmsTransactions().toMutableList()
            val survivors = mutableListOf<TransactionEntity>()
            val seenRefKeys = mutableSetOf<String>()

            for (tx in all) {
                val raw = tx.rawSms ?: continue

                // 1. Delete failed / pending-refund SMS alerts
                if (SmsParser.isFailedOrPendingRefundSms(raw)) {
                    dao.deleteById(tx.id)
                    changes++
                    continue
                }

                // 2. Flip misclassified reversal/refund rows DEBIT -> CREDIT + fix honorifics
                var current = tx
                var updated = false
                if (current.type == TransactionType.DEBIT && SmsParser.isExplicitReversalOrRefundCredit(raw)) {
                    current = current.copy(type = TransactionType.CREDIT)
                    updated = true
                }
                if (current.merchant.trim().lowercase() in BARE_HONORIFICS) {
                    val reparsed = SmsParser.parse(raw, current.sender, current.timestamp)
                    if (reparsed != null && reparsed.merchant.length > current.merchant.length) {
                        current = current.copy(merchant = reparsed.merchant)
                        updated = true
                    }
                }

                // 3. Deduplicate exact duplicate Ref-No. SMS broadcasts
                val ref = SmsParser.extractRefNumber(raw)
                if (ref != null) {
                    val key = refKey(current.accountKey, current.type, current.amount, ref)
                    if (!seenRefKeys.add(key)) {
                        dao.deleteById(current.id)
                        changes++
                        continue
                    }
                }

                if (updated) {
                    dao.update(current)
                    changes++
                }
                survivors.add(current)
            }

            // 4. Auto-pair explicit reversal/refund CREDIT with matching DEBIT (same account & amount within 72h)
            val pairedIds = mutableSetOf<Long>()
            val debits = survivors.filter { it.type == TransactionType.DEBIT }
            val reversals = survivors.filter {
                it.type == TransactionType.CREDIT &&
                    it.rawSms != null &&
                    SmsParser.isExplicitReversalOrRefundCredit(it.rawSms)
            }

            for (rev in reversals) {
                if (rev.id in pairedIds) continue
                val revRef = rev.rawSms?.let { SmsParser.extractRefNumber(it) }

                val candidates = debits.filter { debit ->
                    debit.id !in pairedIds &&
                        debit.accountKey == rev.accountKey &&
                        abs(debit.amount - rev.amount) < 0.01 &&
                        debit.timestamp <= rev.timestamp + 60_000L &&
                        (rev.timestamp - debit.timestamp) <= REVERSAL_MATCH_WINDOW_MS
                }

                val match = candidates.firstOrNull { debit ->
                    revRef != null && debit.rawSms?.let { SmsParser.extractRefNumber(it) } == revRef
                } ?: candidates.lastOrNull { debit ->
                    debit.merchant.equals(rev.merchant, ignoreCase = true) &&
                        !debit.merchant.equals("Bank Debit", ignoreCase = true)
                } ?: candidates.lastOrNull()

                if (match != null) {
                    pairedIds.add(match.id)
                    pairedIds.add(rev.id)

                    if (!match.isExcludedFromSpend || match.note.isBlank()) {
                        dao.update(
                            match.copy(
                                isExcludedFromSpend = true,
                                note = match.note.ifBlank { AUTO_REVERSED_NOTE }
                            )
                        )
                        changes++
                    }
                    if (!rev.isExcludedFromSpend || rev.note.isBlank()) {
                        dao.update(
                            rev.copy(
                                isExcludedFromSpend = true,
                                note = rev.note.ifBlank { AUTO_REVERSED_NOTE }
                            )
                        )
                        changes++
                    }
                }
            }

            return changes
        }
    }
}
