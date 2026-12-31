package com.rupeetrack.app.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.rupeetrack.app.data.local.AccountEntity
import com.rupeetrack.app.data.local.AppDatabase
import com.rupeetrack.app.data.local.TransactionType
import com.rupeetrack.app.data.local.buildAccountKey
import com.rupeetrack.app.data.repository.TransactionRepository
import com.rupeetrack.app.util.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SmsBroadcastReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        val appContext = context.applicationContext
        val grouped = messages.groupBy { it.originatingAddress.orEmpty() }
        val pendingResult = goAsync()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val dao = AppDatabase.getInstance(appContext).transactionDao()
                for ((sender, parts) in grouped) {
                    val fullBody = parts.joinToString(separator = "") { it.messageBody.orEmpty() }
                    val timestamp = parts.maxOfOrNull { it.timestampMillis } ?: System.currentTimeMillis()
                    val parsed = SmsParser.parse(body = fullBody, sender = sender, timestamp = timestamp)
                    if (parsed != null) {
                        val entity = parsed.toEntity()
                        val key = buildAccountKey(parsed.bankName, parsed.accountLast4)

                        // Skip duplicate broadcasts carrying the exact same bank/UPI Ref No., type & amount
                        val isRefDuplicate = TransactionRepository.hasRefDuplicate(dao, entity)
                        val insertedId = if (isRefDuplicate) 0L else dao.insert(entity)
                        val existing = dao.getAccountByKey(key)

                        if (parsed.availableBalance != null) {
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

                        if (insertedId > 0L) {
                            if (parsed.type == TransactionType.CREDIT &&
                                SmsParser.isExplicitReversalOrRefundCredit(fullBody)
                            ) {
                                TransactionRepository.reconcileAll(dao)
                            }
                            val liveBalance = if (parsed.availableBalance != null) {
                                parsed.availableBalance
                            } else {
                                existing?.lastKnownBalance?.let { startBal ->
                                    var bal = startBal
                                    val newerTxs = dao.getTransactionsAfter(existing.balanceTimestamp)
                                        .filter { it.accountKey == key }
                                    newerTxs.forEach { tx ->
                                        if (tx.type == TransactionType.CREDIT) bal += tx.amount else bal -= tx.amount
                                    }
                                    bal
                                }
                            }
                            NotificationHelper.showTransactionNotification(
                                context = appContext,
                                transaction = entity.copy(id = insertedId),
                                liveBalance = liveBalance
                            )
                        }
                    } else {
                        val bal = SmsParser.parseBalanceAlert(fullBody, sender, timestamp)
                        if (bal != null) {
                            val key = buildAccountKey(bal.bankName, bal.accountLast4)
                            val existing = dao.getAccountByKey(key)
                            val shouldUpdate = existing == null || timestamp >= existing.balanceTimestamp
                            val isNewUpdate = existing == null ||
                                timestamp > existing.balanceTimestamp ||
                                existing.lastKnownBalance != bal.balance
                            if (shouldUpdate) {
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
                                if (isNewUpdate) {
                                    NotificationHelper.showBalanceUpdateNotification(
                                        context = appContext,
                                        bankName = bal.bankName,
                                        accountLast4 = bal.accountLast4,
                                        balance = bal.balance
                                    )
                                }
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
