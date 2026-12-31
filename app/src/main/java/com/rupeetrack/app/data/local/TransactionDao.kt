package com.rupeetrack.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY timestamp DESC, id DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query(
        "SELECT * FROM transactions " +
            "WHERE timestamp >= :startMillis AND timestamp < :endMillis " +
            "ORDER BY timestamp DESC, id DESC"
    )
    fun observeInRange(startMillis: Long, endMillis: Long): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE timestamp > :sinceTimestamp ORDER BY timestamp ASC, id ASC")
    suspend fun getTransactionsAfter(sinceTimestamp: Long): List<TransactionEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(transaction: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(transactions: List<TransactionEntity>): List<Long>

    @Update
    suspend fun update(transaction: TransactionEntity)

    @Query(
        "UPDATE transactions SET category = :category, customCategoryName = :customCategoryName " +
            "WHERE id IN (:ids)"
    )
    suspend fun updateCategoryForIds(
        ids: List<Long>,
        category: TransactionCategory,
        customCategoryName: String?
    ): Int

    @Delete
    suspend fun delete(transaction: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT EXISTS(SELECT 1 FROM transactions WHERE smsHash = :hash)")
    suspend fun existsByHash(hash: String): Boolean

    @Query("DELETE FROM transactions WHERE smsHash LIKE 'sample_%'")
    suspend fun deleteSampleTransactions(): Int

    @Query(
        "SELECT * FROM transactions " +
            "WHERE isManual = 0 AND rawSms IS NOT NULL AND bankName = 'Bank' " +
            "AND (accountLast4 IS NULL OR accountLast4 = '')"
    )
    suspend fun getUnclassifiedSmsTransactions(): List<TransactionEntity>

    @Query(
        "SELECT * FROM transactions " +
            "WHERE isManual = 0 AND rawSms IS NOT NULL " +
            "ORDER BY timestamp ASC, id ASC"
    )
    suspend fun getAllSmsTransactions(): List<TransactionEntity>

    @Query("SELECT COUNT(*) FROM transactions")
    suspend fun countAll(): Int

    @Query("UPDATE transactions SET availableBalance = :balance WHERE smsHash = :hash AND availableBalance IS NULL")
    suspend fun backfillBalanceByHash(hash: String, balance: Double): Int

    // Custom categories
    @Query("SELECT * FROM custom_categories ORDER BY name COLLATE NOCASE ASC")
    fun observeCustomCategories(): Flow<List<CustomCategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCustomCategory(category: CustomCategoryEntity): Long

    @Delete
    suspend fun deleteCustomCategory(category: CustomCategoryEntity)

    @Query("UPDATE transactions SET customCategoryName = NULL WHERE customCategoryName = :name")
    suspend fun clearCustomCategoryFromTransactions(name: String)

    // Accounts & real-time balances
    @Query("SELECT * FROM accounts")
    fun observeAccounts(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts WHERE accountKey = :key LIMIT 1")
    suspend fun getAccountByKey(key: String): AccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAccount(account: AccountEntity)

    @Query("DELETE FROM accounts WHERE accountKey = :key")
    suspend fun deleteAccountByKey(key: String)

    @Query("DELETE FROM transactions WHERE TRIM(bankName) = :bankName AND TRIM(IFNULL(accountLast4, '')) = :last4")
    suspend fun deleteTransactionsByAccount(bankName: String, last4: String): Int
}
