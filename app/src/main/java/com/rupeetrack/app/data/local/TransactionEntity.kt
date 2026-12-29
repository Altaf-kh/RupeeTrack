package com.rupeetrack.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["smsHash"], unique = true),
        Index(value = ["timestamp"])
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val amount: Double,
    val type: TransactionType,
    val merchant: String,
    val bankName: String,
    val accountLast4: String? = null,
    val category: TransactionCategory,
    val timestamp: Long,
    val rawSms: String? = null,
    val sender: String? = null,
    val note: String = "",
    val isExcludedFromSpend: Boolean = false,
    val smsHash: String? = null,
    val isManual: Boolean = false,
    val customCategoryName: String? = null,
    val availableBalance: Double? = null
) {
    val accountBadge: String
        get() = if (!accountLast4.isNullOrBlank()) {
            "$bankName ••$accountLast4"
        } else {
            bankName
        }

    val accountKey: String
        get() = buildAccountKey(bankName, accountLast4)

    val displayCategoryName: String
        get() = customCategoryName?.takeIf { it.isNotBlank() } ?: category.displayName
}
