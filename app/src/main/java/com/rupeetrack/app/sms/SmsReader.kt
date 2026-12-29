package com.rupeetrack.app.sms

import android.content.Context
import android.provider.Telephony
import com.rupeetrack.app.data.local.TransactionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object SmsReader {
    suspend fun readInboxTransactions(
        context: Context,
        sinceTimestamp: Long = 0L,
        limit: Int = Int.MAX_VALUE
    ): List<TransactionEntity> = withContext(Dispatchers.IO) {
        val results = mutableListOf<TransactionEntity>()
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
                        results.add(parsed.toEntity())
                    }
                }
            }
        }
        results
    }
}
