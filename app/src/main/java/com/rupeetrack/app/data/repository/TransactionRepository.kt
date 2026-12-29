package com.rupeetrack.app.data.repository

import android.content.Context
import com.rupeetrack.app.data.local.AccountEntity
import com.rupeetrack.app.data.local.CustomCategoryEntity
import com.rupeetrack.app.data.local.TransactionDao
import com.rupeetrack.app.data.local.TransactionEntity
import com.rupeetrack.app.data.local.buildAccountKey
import com.rupeetrack.app.data.preferences.BudgetPreferences
import com.rupeetrack.app.sms.SmsReader
import kotlinx.coroutines.flow.Flow

class TransactionRepository(
    private val dao: TransactionDao,
    private val budgetPreferences: BudgetPreferences
) {
    val transactions: Flow<List<TransactionEntity>> = dao.observeAll()
    val customCategories: Flow<List<CustomCategoryEntity>> = dao.observeCustomCategories()
    val accounts: Flow<List<AccountEntity>> = dao.observeAccounts()
    val monthlyBudgetLimit: Flow<Double> = budgetPreferences.monthlyBudgetLimit

    suspend fun insert(transaction: TransactionEntity): Long = dao.insert(transaction)

    suspend fun update(transaction: TransactionEntity) = dao.update(transaction)

    suspend fun delete(transaction: TransactionEntity) = dao.delete(transaction)

    suspend fun setMonthlyBudgetLimit(limit: Double) {
        budgetPreferences.setMonthlyBudgetLimit(limit)
    }

    suspend fun removeLegacySampleData(): Int = dao.deleteSampleTransactions()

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
        dao.upsertAccount(
            AccountEntity(
                accountKey = key,
                bankName = bankName,
                accountLast4 = accountLast4,
                lastKnownBalance = newBalance,
                balanceTimestamp = timestamp,
                isManualBalance = true
            )
        )
    }

    suspend fun syncFromSmsInbox(context: Context): Int {
        val scan = SmsReader.readInboxAll(context.applicationContext)
        val insertedCount = if (scan.transactions.isNotEmpty()) {
            val insertedIds = dao.insertAll(scan.transactions)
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

        return insertedCount
    }
}
