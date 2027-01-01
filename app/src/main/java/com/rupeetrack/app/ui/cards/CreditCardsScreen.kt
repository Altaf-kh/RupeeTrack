package com.rupeetrack.app.ui.cards

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rupeetrack.app.data.local.TransactionEntity
import com.rupeetrack.app.data.local.TransactionType
import com.rupeetrack.app.ui.CreditCardSummary
import com.rupeetrack.app.ui.DayTransactionGroup
import com.rupeetrack.app.ui.MainUiState
import com.rupeetrack.app.ui.TypeFilter
import com.rupeetrack.app.ui.components.PaperCard
import com.rupeetrack.app.ui.components.PaperDashedDivider
import com.rupeetrack.app.ui.components.TransactionRow
import com.rupeetrack.app.ui.components.bankPastelSurface
import com.rupeetrack.app.ui.components.formatAccountUpdated
import com.rupeetrack.app.ui.theme.CreditGreen
import com.rupeetrack.app.ui.theme.DebitRed
import com.rupeetrack.app.ui.theme.HeroDeep
import com.rupeetrack.app.ui.theme.HeroGlow
import com.rupeetrack.app.ui.theme.HeroMid
import com.rupeetrack.app.ui.theme.bankAccentColor
import com.rupeetrack.app.util.FormatUtils

@Composable
fun CreditCardsScreen(
    uiState: MainUiState,
    onTransactionClick: (TransactionEntity) -> Unit,
    onSyncSmsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCardKey by remember { mutableStateOf<String?>(null) }
    var typeFilter by remember { mutableStateOf(TypeFilter.ALL) }

    val cards = uiState.creditCards
    val allCardTxs = uiState.creditCardTransactions

    val filteredTxs = remember(allCardTxs, selectedCardKey, typeFilter) {
        allCardTxs.filter { tx ->
            val matchesCard = selectedCardKey == null || tx.accountKey.equals(selectedCardKey, ignoreCase = true)
            val matchesType = when (typeFilter) {
                TypeFilter.ALL -> true
                TypeFilter.CREDIT -> tx.type == TransactionType.CREDIT
                TypeFilter.DEBIT -> tx.type == TransactionType.DEBIT
            }
            matchesCard && matchesType
        }
    }

    val groupedDays = remember(filteredTxs) {
        filteredTxs
            .groupBy { FormatUtils.toLocalDate(it.timestamp) }
            .entries
            .sortedByDescending { it.key }
            .map { (date, list) ->
                val active = list.filterNot { it.isExcludedFromSpend }
                DayTransactionGroup(
                    date = date,
                    transactions = list.sortedWith(
                        compareByDescending<TransactionEntity> { it.timestamp }.thenByDescending { it.id }
                    ),
                    totalDebit = active.filter { it.type == TransactionType.DEBIT }.sumOf { it.amount },
                    totalCredit = active.filter { it.type == TransactionType.CREDIT }.sumOf { it.amount }
                )
            }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Masthead Header
        item(key = "cc_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 12.dp, bottom = 2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Credit Cards",
                            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 24.sp),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${cards.size} card${if (cards.size == 1) "" else "s"}  •  ${FormatUtils.formatMonthYear(uiState.selectedMonth).uppercase()}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 0.6.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    PaperCard(
                        cornerRadius = 10.dp,
                        shadowOffset = 2.dp,
                        onClick = if (!uiState.isSyncing) onSyncSmsClick else null
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (uiState.isSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(15.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Syncing",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Sync,
                                    contentDescription = "Sync SMS",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Sync",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f), thickness = 1.dp)
            }
        }

        // Credit Cards Passbook Hero Summary
        item(key = "cc_hero") {
            PaperCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                cornerRadius = 14.dp,
                shadowOffset = 3.dp,
                containerColor = HeroMid,
                borderColor = HeroDeep,
                accentStripColor = HeroGlow
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "CARD SPEND THIS MONTH",
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 0.9.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = HeroGlow
                        )
                        Icon(
                            imageVector = Icons.Rounded.CreditCard,
                            contentDescription = null,
                            tint = HeroGlow,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Text(
                        text = FormatUtils.formatCurrency(uiState.creditCardMonthlyDebit, true),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 30.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = Color(0xFFFFFDF8)
                    )

                    PaperDashedDivider(color = Color(0xFFFFFDF8).copy(alpha = 0.2f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "CREDITED / REFUNDS",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    letterSpacing = 0.6.sp
                                ),
                                color = Color(0xFFFFFDF8).copy(alpha = 0.7f)
                            )
                            Text(
                                text = "+${FormatUtils.formatCurrency(uiState.creditCardMonthlyCredit, true)}",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = Color(0xFF9BE7B8)
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "TOTAL AVL LIMIT",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    letterSpacing = 0.6.sp
                                ),
                                color = Color(0xFFFFFDF8).copy(alpha = 0.7f)
                            )
                            Text(
                                text = uiState.creditCardTotalAvlLimit?.let {
                                    FormatUtils.formatCurrency(it, true)
                                } ?: "—",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = Color(0xFFFFFDF8)
                            )
                        }
                    }
                }
            }
        }

        // Empty state when no credit card SMS found yet
        if (cards.isEmpty() && allCardTxs.isEmpty()) {
            item(key = "cc_empty") {
                PaperCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    cornerRadius = 14.dp,
                    shadowOffset = 2.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CreditCard,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Text(
                            text = "No credit card SMS yet",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Credit card spends, bill payments, refunds & available limits from HDFC, SBI Card, ICICI, Kotak, Axis, Amex & OneCard will automatically show here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = onSyncSmsClick,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sync SMS Inbox", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            // Individual Credit Cards Carousel
            if (cards.isNotEmpty()) {
                item(key = "cc_carousel") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "YOUR CARDS",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.9.sp
                                ),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Tap card to filter",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(cards, key = { it.accountKey }) { card ->
                                val isSelected = selectedCardKey.equals(card.accountKey, ignoreCase = true)
                                CreditCardItemCard(
                                    card = card,
                                    isSelected = isSelected,
                                    onClick = {
                                        selectedCardKey = if (isSelected) null else card.accountKey
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Card & Type filter chips
            item(key = "cc_filters") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TypeFilter.entries.forEach { tf ->
                        FilterChip(
                            selected = typeFilter == tf,
                            onClick = { typeFilter = tf },
                            label = {
                                Text(
                                    text = tf.label,
                                    fontWeight = if (typeFilter == tf) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                    if (selectedCardKey != null) {
                        FilterChip(
                            selected = true,
                            onClick = { selectedCardKey = null },
                            label = { Text("All Cards", fontWeight = FontWeight.Bold) }
                        )
                    }
                }
            }

            // Transactions Section Header
            item(key = "cc_ledger_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val activeCard = selectedCardKey?.let { key ->
                        cards.find { it.accountKey.equals(key, ignoreCase = true) }
                    }
                    Text(
                        text = activeCard?.displayTitle ?: "Card Transactions",
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Serif),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${filteredTxs.size} entr${if (filteredTxs.size == 1) "y" else "ies"}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (groupedDays.isEmpty()) {
                item(key = "cc_no_matches") {
                    Text(
                        text = "No matching card transactions for this filter.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                    )
                }
            } else {
                groupedDays.forEach { group ->
                    item(key = "cc_day_${group.date}") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp)
                                .padding(top = 4.dp, bottom = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${FormatUtils.formatDateHeader(group.date).uppercase()}  (${group.transactions.size})",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        letterSpacing = 0.8.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (group.totalCredit > 0.0) {
                                        Text(
                                            text = "+${FormatUtils.formatCurrency(group.totalCredit, true)}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = CreditGreen
                                        )
                                    }
                                    if (group.totalDebit > 0.0) {
                                        Text(
                                            text = "-${FormatUtils.formatCurrency(group.totalDebit, true)}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = DebitRed
                                        )
                                    }
                                }
                            }
                            PaperDashedDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.85f))
                        }
                    }

                    items(group.transactions, key = { "cc_tx_${it.id}" }) { tx ->
                        TransactionRow(
                            transaction = tx,
                            customCategories = uiState.customCategories,
                            onClick = { onTransactionClick(tx) },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CreditCardItemCard(
    card: CreditCardSummary,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val pastelBg = bankPastelSurface(card.bankName)
    val accent = bankAccentColor(card.bankName)
    val maskedDigits = card.cardLast4?.takeIf { it.isNotBlank() }?.let { "•••• $it" } ?: "Card"

    PaperCard(
        modifier = Modifier.width(268.dp),
        cornerRadius = 14.dp,
        shadowOffset = if (isSelected) 3.5.dp else 2.dp,
        borderColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        accentStripColor = if (isSelected) MaterialTheme.colorScheme.primary else null,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
        ) {
            // Top pastel bank banner
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(pastelBg)
                    .padding(horizontal = 13.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(32.dp),
                        shape = CircleShape,
                        color = accent,
                        border = BorderStroke(1.5.dp, Color.White)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.CreditCard,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = card.bankName,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF1F1A17),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = maskedDigits,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = Color(0xFF4F463E)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color.White.copy(alpha = 0.72f))
                        .border(BorderStroke(0.8.dp, accent.copy(alpha = 0.5f)), RoundedCornerShape(5.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "CREDIT",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp
                        ),
                        color = accent
                    )
                }
            }

            // Bottom metrics panel
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 13.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "SPENT",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = FormatUtils.formatCurrency(card.monthlyDebit, true),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = DebitRed
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "CREDITED",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "+${FormatUtils.formatCurrency(card.monthlyCredit, true)}",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = CreditGreen
                        )
                    }
                }

                PaperDashedDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = card.availableLimit?.let {
                            "Limit ${FormatUtils.formatCurrency(it, true)}"
                        } ?: "Limit not in SMS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = formatAccountUpdated(card.lastUpdatedTimestamp),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
