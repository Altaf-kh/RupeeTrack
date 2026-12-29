package com.rupeetrack.app.data.repository

import android.content.Context
import com.rupeetrack.app.data.local.CustomCategoryEntity
import com.rupeetrack.app.data.local.TransactionDao
import com.rupeetrack.app.data.local.TransactionEntity
import com.rupeetrack.app.data.preferences.BudgetPreferences
import com.rupeetrack.app.sms.SmsReader
import kotlinx.coroutines.flow.Flow

class TransactionRepository(
    private val dao: TransactionDao,
    private val budgetPreferences: BudgetPreferences
) {
    val transactions: Flow<List<TransactionEntity>> = dao.observeAll()
    val customCategories: Flow<List<CustomCategoryEntity>> = dao.observeCustomCategories()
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

    suspend fun syncFromSmsInbox(context: Context): Int {
        val parsed = SmsReader.readInboxTransactions(context.applicationContext)
        if (parsed.isEmpty()) return 0
        val insertedIds = dao.insertAll(parsed)
        return insertedIds.count { it > 0L }
    }
}
