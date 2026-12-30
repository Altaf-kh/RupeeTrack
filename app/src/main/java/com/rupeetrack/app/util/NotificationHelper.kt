package com.rupeetrack.app.util

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.rupeetrack.app.MainActivity
import com.rupeetrack.app.R
import com.rupeetrack.app.data.local.TransactionEntity
import com.rupeetrack.app.data.local.TransactionType
import com.rupeetrack.app.data.local.buildAccountKey

object NotificationHelper {
    const val CHANNEL_TRANSACTIONS = "rupeetrack_transactions"
    const val EXTRA_TRANSACTION_ID = "extra_transaction_id"

    private const val NOTIFICATION_ID_SYNC_SUMMARY = 9001
    private const val COLOR_FOREST_GREEN = 0xFF1E4D40.toInt()
    private const val COLOR_CRIMSON = 0xFFB8322A.toInt()

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_TRANSACTIONS,
                "Transaction Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Instant alerts whenever a bank transaction, cash entry, or balance update is recorded."
                enableVibration(true)
                setShowBadge(true)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun canPost(context: Context): Boolean {
        if (!hasNotificationPermission(context)) return false
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    private fun loadLargeIcon(context: Context) = runCatching {
        BitmapFactory.decodeResource(context.resources, R.drawable.ic_brand_passbook)
    }.getOrNull()

    private fun buildContentIntent(
        context: Context,
        requestCode: Int,
        transactionId: Long? = null
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (transactionId != null && transactionId > 0L) {
                putExtra(EXTRA_TRANSACTION_ID, transactionId)
            }
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    @SuppressLint("MissingPermission")
    fun showTransactionNotification(
        context: Context,
        transaction: TransactionEntity,
        liveBalance: Double? = null
    ) {
        ensureChannel(context)
        if (!canPost(context)) return

        val isCredit = transaction.type == TransactionType.CREDIT
        val signedAmount = FormatUtils.formatSignedCurrency(transaction.amount, isCredit)
        val title = "$signedAmount • ${transaction.merchant}"

        val details = buildList {
            add(transaction.accountBadge)
            add(transaction.displayCategoryName)
            if (liveBalance != null) {
                add("Bal ${FormatUtils.formatCurrency(liveBalance)}")
            }
        }.joinToString(" • ")

        val notificationId = (transaction.id and 0x7FFFFFFFL).toInt().takeIf { it > 0 }
            ?: (System.currentTimeMillis() and 0x7FFFFFFFL).toInt()

        val builder = NotificationCompat.Builder(context, CHANNEL_TRANSACTIONS)
            .setSmallIcon(R.drawable.ic_notification_rupee)
            .setColor(if (isCredit) COLOR_FOREST_GREEN else COLOR_CRIMSON)
            .setContentTitle(title)
            .setContentText(details)
            .setStyle(NotificationCompat.BigTextStyle().bigText(details))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setWhen(transaction.timestamp)
            .setShowWhen(true)
            .setContentIntent(buildContentIntent(context, notificationId, transaction.id))

        loadLargeIcon(context)?.let { builder.setLargeIcon(it) }

        NotificationManagerCompat.from(context).notify(notificationId, builder.build())
    }

    @SuppressLint("MissingPermission")
    fun showBalanceUpdateNotification(
        context: Context,
        bankName: String,
        accountLast4: String?,
        balance: Double
    ) {
        ensureChannel(context)
        if (!canPost(context)) return

        val accountLabel = if (!accountLast4.isNullOrBlank()) "$bankName ••$accountLast4" else bankName
        val title = "Balance Updated • ${FormatUtils.formatCurrency(balance)}"
        val details = "$accountLabel • Live balance synced from SMS"
        val accountKey = buildAccountKey(bankName, accountLast4)
        val notificationId = 0x50000000 or (accountKey.hashCode() and 0x0FFFFFFF)

        val builder = NotificationCompat.Builder(context, CHANNEL_TRANSACTIONS)
            .setSmallIcon(R.drawable.ic_notification_rupee)
            .setColor(COLOR_FOREST_GREEN)
            .setContentTitle(title)
            .setContentText(details)
            .setStyle(NotificationCompat.BigTextStyle().bigText(details))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setAutoCancel(true)
            .setContentIntent(buildContentIntent(context, notificationId))

        loadLargeIcon(context)?.let { builder.setLargeIcon(it) }

        NotificationManagerCompat.from(context).notify(notificationId, builder.build())
    }

    @SuppressLint("MissingPermission")
    fun showSyncSummaryNotification(
        context: Context,
        importedCount: Int
    ) {
        if (importedCount <= 0) return
        ensureChannel(context)
        if (!canPost(context)) return

        val noun = if (importedCount == 1) "transaction" else "transactions"
        val title = "RupeeTrack Synced"
        val details = "Imported $importedCount new $noun from SMS"

        val builder = NotificationCompat.Builder(context, CHANNEL_TRANSACTIONS)
            .setSmallIcon(R.drawable.ic_notification_rupee)
            .setColor(COLOR_FOREST_GREEN)
            .setContentTitle(title)
            .setContentText(details)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setAutoCancel(true)
            .setContentIntent(buildContentIntent(context, NOTIFICATION_ID_SYNC_SUMMARY))

        loadLargeIcon(context)?.let { builder.setLargeIcon(it) }

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_SYNC_SUMMARY, builder.build())
    }
}
