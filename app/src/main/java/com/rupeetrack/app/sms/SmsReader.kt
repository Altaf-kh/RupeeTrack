package com.rupeetrack.app.sms

import android.content.Context
import android.provider.Telephony
import com.rupeetrack.app.data.local.TransactionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class InboxScanResult(
    val transactions: List<TransactionEntity>,
    val balanceAlerts: List<ParsedBalanceAlert>
)

object SmsReader {
    suspend fun readInboxAll(
        context: Context,
        sinceTimestamp: Long = 0L,
        limit: Int = Int.MAX_VALUE
    ): InboxScanResult = withContext(Dispatchers.IO) {
        val transactions = mutableListOf<TransactionEntity>()
        val balanceAlerts = mutableListOf<ParsedBalanceAlert>()
        val projection = arrayOf(
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE
        )
        val selection = if (sinceTimestamp > 0L) "${Telephony.Sms.DATE} >= ?" else null
        val selectionArgs = if (sinceTimestamp > 0L) arrayOf(sinceTimestamp.toString()) else null
        val sortOrder = "${Telephony.Sms.DATE} DESC"

        runCatching {
            context.contentResolver.query(
                Telephony.Sms.Inbox.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                sortOrder
            )?.use { cursor ->
                val addressIdx = cursor.getColumnIndex(Telephony.Sms.ADDRESS)
                val bodyIdx = cursor.getColumnIndex(Telephony.Sms.BODY)
                val dateIdx = cursor.getColumnIndex(Telephony.Sms.DATE)

                var count = 0
                while (cursor.moveToNext() && count < limit) {
                    count++
                    val sender = if (addressIdx >= 0) cursor.getString(addressIdx) else null
                    val body = if (bodyIdx >= 0) cursor.getString(bodyIdx) else continue
                    val timestamp = if (dateIdx >= 0) cursor.getLong(dateIdx) else System.currentTimeMillis()

                    val parsed = SmsParser.parse(body = body, sender = sender, timestamp = timestamp)
                    if (parsed != null) {
                        transactions.add(parsed.toEntity())
                        if (parsed.availableBalance != null) {
                            balanceAlerts.add(
                                ParsedBalanceAlert(
                                    bankName = parsed.bankName,
                                    accountLast4 = parsed.accountLast4,
                                    balance = parsed.availableBalance,
                                    timestamp = timestamp
                                )
                            )
                        }
                    } else {
                        val balAlert = SmsParser.parseBalanceAlert(
                            body = body,
                            sender = sender,
                            timestamp = timestamp
                        )
                        if (balAlert != null) {
                            balanceAlerts.add(balAlert)
                        }
                    }
                }
            }
        }
        InboxScanResult(transactions = transactions, balanceAlerts = balanceAlerts)
    }
}
