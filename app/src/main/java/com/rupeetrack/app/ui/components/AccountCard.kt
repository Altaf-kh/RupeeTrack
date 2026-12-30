package com.rupeetrack.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rupeetrack.app.ui.AccountSummary
import com.rupeetrack.app.ui.theme.DebitRed
import com.rupeetrack.app.ui.theme.bankAccentColor
import com.rupeetrack.app.util.FormatUtils
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val accountTimestampFormatter = DateTimeFormatter.ofPattern("h:mm a • d, MMM", Locale("en", "IN"))

fun bankPastelSurface(bankName: String): Color {
    return when {
        bankName.contains("Kotak", ignoreCase = true) -> Color(0xFFFAD1D5)
        bankName.contains("SBI", ignoreCase = true) -> Color(0xFFBAE8F9)
        bankName.contains("HDFC", ignoreCase = true) -> Color(0xFFD6E4FF)
        bankName.contains("ICICI", ignoreCase = true) -> Color(0xFFFDE1CC)
        bankName.contains("Axis", ignoreCase = true) -> Color(0xFFF5CCD9)
        bankName.contains("Cash", ignoreCase = true) -> Color(0xFFCDEFD9)
        bankName.contains("Paytm", ignoreCase = true) -> Color(0xFFC9F2F8)
        bankName.contains("PhonePe", ignoreCase = true) -> Color(0xFFE6DCFB)
        bankName.contains("GPay", ignoreCase = true) -> Color(0xFFD6E6FF)
        bankName.contains("PNB", ignoreCase = true) -> Color(0xFFFDECC8)
        bankName.contains("BOB", ignoreCase = true) -> Color(0xFFFDE0CC)
        bankName.contains("IDFC", ignoreCase = true) -> Color(0xFFF3D1D8)
        else -> Color(0xFFE6E1D6)
    }
}

fun formatAccountUpdated(timestampMillis: Long): String {
    if (timestampMillis <= 0L) return "Not synced yet"
    return Instant.ofEpochMilli(timestampMillis)
        .atZone(ZoneId.systemDefault())
        .format(accountTimestampFormatter)
}

/**
 * Split-panel bank Account Card matching the user's screenshot:
 * Left pastel brand panel (logo emblem, bank name, xxLAST4) +
 * Right crisp white panel (monthly spend ↗, timestamp, wallet icon + live balance, refresh/delete buttons).
 */
@Composable
fun AccountSplitCard(
    account: AccountSummary,
    onClick: () -> Unit,
    onRefreshClick: () -> Unit,
    modifier: Modifier = Modifier,
    cardWidth: Dp? = 276.dp,
    onDeleteClick: (() -> Unit)? = null
) {
    val pastelBg = bankPastelSurface(account.bankName)
    val accent = bankAccentColor(account.bankName)
    val maskedDigits = account.accountLast4?.takeIf { it.isNotBlank() }?.let { "xx$it" }
        ?: if (account.bankName.equals("Cash", ignoreCase = true)) "Wallet" else "Primary"

    PaperCard(
        modifier = modifier
            .then(if (cardWidth != null) Modifier.width(cardWidth) else Modifier.fillMaxWidth()),
        cornerRadius = 14.dp,
        shadowOffset = 2.5.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            // Left pastel tinted bank panel
            Column(
                modifier = Modifier
                    .weight(0.41f)
                    .fillMaxHeight()
                    .background(pastelBg)
                    .padding(horizontal = 13.dp, vertical = 13.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    modifier = Modifier.size(36.dp),
                    shape = CircleShape,
                    color = accent,
                    border = BorderStroke(1.5.dp, Color.White)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (account.bankName.equals("Cash", ignoreCase = true)) {
                            Icon(
                                imageVector = Icons.Rounded.Payments,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        } else if (account.bankName.length <= 3) {
                            Text(
                                text = account.bankName.uppercase(),
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalance,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = account.bankName,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color(0xFF1F1A17),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = maskedDigits,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace
                        ),
                        color = Color(0xFF4F463E),
                        maxLines = 1
                    )
                }
            }

            // Right crisp white balance & spend panel
            Column(
                modifier = Modifier
                    .weight(0.59f)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(start = 13.dp, end = 6.dp, top = 12.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top-right: Monthly Spend + ↗ badge
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 6.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = FormatUtils.formatCurrency(account.monthlySpent, false),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NorthEast,
                            contentDescription = "Monthly spend",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Bottom: timestamp + wallet/live balance + refresh icon
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = formatAccountUpdated(account.lastUpdatedTimestamp),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = if (account.currentBalance != null) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = account.currentBalance?.let {
                                    FormatUtils.formatCurrency(it, false)
                                } ?: "Set balance",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (account.currentBalance != null) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onDeleteClick != null) {
                            IconButton(
                                onClick = onDeleteClick,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete account",
                                    tint = DebitRed.copy(alpha = 0.85f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = onRefreshClick,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Sync account SMS",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
