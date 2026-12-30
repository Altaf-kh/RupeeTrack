package com.rupeetrack.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rupeetrack.app.ui.AccountSummary
import com.rupeetrack.app.util.BankEnquiryHelper
import com.rupeetrack.app.util.FormatUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RefreshBalanceSheet(
    account: AccountSummary,
    onDismiss: () -> Unit,
    onSyncSmsInbox: () -> Unit,
    onEnquiryLaunched: () -> Unit,
    onEditBalanceClick: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val enquiry = BankEnquiryHelper.lookup(account.bankName, account.accountLast4)
    val titleSuffix = account.accountLast4?.takeIf { it.isNotBlank() }?.let { " - $it" }.orEmpty()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp)
        ) {
            Text(
                text = "Balance for ${account.bankName}$titleSuffix",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            account.currentBalance?.let { bal ->
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Current tracked: ${FormatUtils.formatCurrency(bal, false)}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = FontFamily.Monospace
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            PaperDashedDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.85f))

            if (enquiry?.missedCallNumber != null) {
                RefreshOptionRow(
                    icon = Icons.Rounded.Call,
                    title = "Call To refresh",
                    subtitle = "Give a missed call @${enquiry.missedCallNumber} to get latest account balance. Standard CALL charges may apply.",
                    onClick = {
                        val opened = BankEnquiryHelper.openDialer(context, enquiry.missedCallNumber)
                        if (opened) onEnquiryLaunched()
                        onDismiss()
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
            }

            if (enquiry?.smsNumber != null && enquiry.smsBody != null) {
                RefreshOptionRow(
                    icon = Icons.Rounded.Sms,
                    title = "SMS to ${enquiry.smsNumber}",
                    subtitle = "Send \"${enquiry.smsBody}\" to your bank to get latest account balance. Standard SMS rate may apply.",
                    onClick = {
                        val opened = BankEnquiryHelper.openSmsComposer(context, enquiry.smsNumber, enquiry.smsBody)
                        if (opened) onEnquiryLaunched()
                        onDismiss()
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
            }

            RefreshOptionRow(
                icon = Icons.Rounded.Sync,
                title = "Sync SMS Inbox",
                subtitle = "Already received the bank balance SMS? Re-read inbox to recalculate right now.",
                onClick = {
                    onDismiss()
                    onSyncSmsInbox()
                }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

            RefreshOptionRow(
                icon = Icons.Rounded.Edit,
                title = "Update Balance Manually",
                subtitle = "Enter the exact balance from your bank or UPI app to fix any mismatch.",
                onClick = {
                    onDismiss()
                    onEditBalanceClick()
                }
            )

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = if (enquiry != null) {
                    "Use your bank-registered SIM. When the bank replies by SMS, RupeeTrack auto-updates your balance."
                } else {
                    "Missed call number isn't preset for ${account.bankName}. Use Sync SMS Inbox or enter your balance manually."
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
            )
        }
    }
}

@Composable
private fun RefreshOptionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
