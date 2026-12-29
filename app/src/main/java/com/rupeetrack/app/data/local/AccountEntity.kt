package com.rupeetrack.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey
    val accountKey: String,
    val bankName: String,
    val accountLast4: String? = null,
    val lastKnownBalance: Double? = null,
    val balanceTimestamp: Long = 0L,
    val isManualBalance: Boolean = false
)

fun buildAccountKey(bankName: String, accountLast4: String?): String {
    val cleanBank = bankName.trim().ifBlank { "Bank" }
    val cleanLast4 = accountLast4?.trim().orEmpty()
    return "$cleanBank:$cleanLast4"
}
