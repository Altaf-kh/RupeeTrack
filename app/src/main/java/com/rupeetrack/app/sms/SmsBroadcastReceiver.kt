package com.rupeetrack.app.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.rupeetrack.app.data.local.AccountEntity
import com.rupeetrack.app.data.local.AppDatabase
import com.rupeetrack.app.data.local.buildAccountKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SmsBroadcastReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        val grouped = messages.groupBy { it.originatingAddress.orEmpty() }
        val pendingResult = goAsync()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val dao = AppDatabase.getInstance(context).transactionDao()
                for ((sender, parts) in grouped) {
                    val fullBody = parts.joinToString(separator = "") { it.messageBody.orEmpty() }
                    val timestamp = parts.maxOfOrNull { it.timestampMillis } ?: System.currentTimeMillis()
                    val parsed = SmsParser.parse(body = fullBody, sender = sender, timestamp = timestamp)
                    if (parsed != null) {
                        dao.insert(parsed.toEntity())
                        if (parsed.availableBalance != null) {
                            val key = buildAccountKey(parsed.bankName, parsed.accountLast4)
                            val existing = dao.getAccountByKey(key)
                            if (existing == null || timestamp >= existing.balanceTimestamp) {
                                dao.upsertAccount(
                                    AccountEntity(
                                        accountKey = key,
                                        bankName = parsed.bankName,
                                        accountLast4 = parsed.accountLast4,
                                        lastKnownBalance = parsed.availableBalance,
                                        balanceTimestamp = timestamp,
                                        isManualBalance = false
                                    )
                                )
                            }
                        }
                    } else {
                        val bal = SmsParser.parseBalanceAlert(fullBody, sender, timestamp)
                        if (bal != null) {
                            val key = buildAccountKey(bal.bankName, bal.accountLast4)
                            val existing = dao.getAccountByKey(key)
                            if (existing == null || timestamp >= existing.balanceTimestamp) {
                                dao.upsertAccount(
                                    AccountEntity(
                                        accountKey = key,
                                        bankName = bal.bankName,
                                        accountLast4 = bal.accountLast4,
                                        lastKnownBalance = bal.balance,
                                        balanceTimestamp = timestamp,
                                        isManualBalance = false
                                    )
                                )
                            }
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
