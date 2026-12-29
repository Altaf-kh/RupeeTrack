package com.rupeetrack.app.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rupeetrack.app.data.local.TransactionCategory
import com.rupeetrack.app.data.local.TransactionEntity
import com.rupeetrack.app.data.local.TransactionType
import com.rupeetrack.app.ui.DateScopeFilter
import com.rupeetrack.app.ui.DayTransactionGroup
import com.rupeetrack.app.ui.MainUiState
import com.rupeetrack.app.ui.TypeFilter
import com.rupeetrack.app.ui.components.TransactionRow
import com.rupeetrack.app.ui.theme.CreditGreen
import com.rupeetrack.app.ui.theme.CreditGreenGlow
import com.rupeetrack.app.ui.theme.DebitRed
import com.rupeetrack.app.ui.theme.DebitRedGlow
import com.rupeetrack.app.ui.theme.HeroDeep
import com.rupeetrack.app.ui.theme.HeroGlow
import com.rupeetrack.app.ui.theme.HeroLight
import com.rupeetrack.app.ui.theme.HeroMid
import com.rupeetrack.app.ui.theme.WarningAmberGlow
import com.rupeetrack.app.ui.theme.bankAccentColor
import com.rupeetrack.app.ui.theme.color
import com.rupeetrack.app.ui.theme.icon
import com.rupeetrack.app.util.FormatUtils
import java.time.LocalDate

@Composable
fun HomeScreen(
    uiState: MainUiState,
    onSearchQueryChange: (String) -> Unit,
    onTypeFilterChange: (TypeFilter) -> Unit,
    onDateScopeChange: (DateScopeFilter) -> Unit,
    onCategoryFilterToggle: (TransactionCategory) -> Unit,
    onClearFilters: () -> Unit,
    onTransactionClick: (TransactionEntity) -> Unit,
    onSyncSmsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasActiveFilters = uiState.searchQuery.isNotBlank() ||
        uiState.typeFilter != TypeFilter.ALL ||
        uiState.dateScope != DateScopeFilter.ALL ||
        uiState.categoryFilter != null

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Brand Header
        item(key = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(
                                Brush.linearGradient(listOf(HeroDeep, HeroLight))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "₹",
                            color = HeroGlow,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Column {
                        Text(
                            text = "RupeeTrack",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.4).sp
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${FormatUtils.formatMonthYear(uiState.selectedMonth)} • Offline",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Pill Sync SMS button
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = !uiState.isSyncing, onClick = onSyncSmsClick)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (uiState.isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Syncing",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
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
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Hero Spend & Budget Card
        item(key = "hero") {
            HeroSpendCard(
                spent = uiState.monthlySpent,
                income = uiState.monthlyIncome,
                net = uiState.monthlyNet,
                budget = uiState.monthlyBudgetLimit,
                progress = uiState.budgetProgress,
                isWarning = uiState.isBudgetWarning,
                isExceeded = uiState.isBudgetExceeded,
                safeDailyLeft = uiState.safeDailyBudgetLeft,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        // Daily Pulse KPI Strip (Today Spent, Today In, Yesterday)
        item(key = "daily_pulse") {
            DailyPulseRow(
                todaySpent = uiState.todaySpent,
                todayIncome = uiState.todayIncome,
                todayCount = uiState.todayCount,
                yesterdaySpent = uiState.yesterdaySpent,
                onTodayClick = {
                    onDateScopeChange(
                        if (uiState.dateScope == DateScopeFilter.TODAY) DateScopeFilter.ALL
                        else DateScopeFilter.TODAY
                    )
                },
                isTodayFiltered = uiState.dateScope == DateScopeFilter.TODAY,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        // Horizontal Quick Recent Activity Strip (latest 6 transactions)
        if (uiState.recentTransactions.isNotEmpty() && !hasActiveFilters) {
            item(key = "recent_strip") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(HeroGlow)
                            )
                            Text(
                                text = "Latest Activity",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Text(
                            text = "Newest first",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(uiState.recentTransactions, key = { "quick_${it.id}" }) { tx ->
                            QuickRecentCard(
                                transaction = tx,
                                onClick = { onTransactionClick(tx) }
                            )
                        }
                    }
                }
            }
        }

        // Search Bar
        item(key = "search") {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Search merchant, bank or amount…") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search"
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            )
        }

        // Date Scope + Type + Category Filter Chips
        item(key = "filters") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(DateScopeFilter.entries) { scope ->
                    val selected = uiState.dateScope == scope
                    FilterChip(
                        selected = selected,
                        onClick = { onDateScopeChange(scope) },
                        label = { Text(scope.label, style = MaterialTheme.typography.labelMedium) },
                        leadingIcon = if (scope == DateScopeFilter.TODAY) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Today,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = HeroMid,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = HeroGlow
                        )
                    )
                }

                item {
                    Box(
                        modifier = Modifier
                            .height(22.dp)
                            .width(1.dp)
                            .background(MaterialTheme.colorScheme.outline)
                    )
                }

                items(TypeFilter.entries) { filter ->
                    val selected = uiState.typeFilter == filter
                    FilterChip(
                        selected = selected,
                        onClick = { onTypeFilterChange(filter) },
                        label = { Text(filter.label, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }

                item {
                    Box(
                        modifier = Modifier
                            .height(22.dp)
                            .width(1.dp)
                            .background(MaterialTheme.colorScheme.outline)
                    )
                }

                items(TransactionCategory.entries) { category ->
                    val selected = uiState.categoryFilter == category
                    val catColor = category.color()
                    FilterChip(
                        selected = selected,
                        onClick = { onCategoryFilterToggle(category) },
                        label = { Text(category.displayName, style = MaterialTheme.typography.labelMedium) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) Color.White else catColor)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = catColor,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        // Recent Transactions Section Title
        item(key = "tx_section_title") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when (uiState.dateScope) {
                        DateScopeFilter.TODAY -> "Today's Transactions"
                        DateScopeFilter.WEEK -> "Last 7 Days"
                        DateScopeFilter.ALL -> "Recent Transactions"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = "${uiState.filteredTransactions.size} total",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        // Date-Grouped Transaction List
        if (uiState.groupedDayTransactions.isEmpty()) {
            item(key = "empty") {
                EmptyTransactionsState(
                    isSyncing = uiState.isSyncing,
                    hasActiveFilters = hasActiveFilters,
                    onClearFilters = onClearFilters,
                    onSyncSmsClick = onSyncSmsClick,
                    modifier = Modifier.padding(vertical = 32.dp)
                )
            }
        } else {
            val today = LocalDate.now()
            uiState.groupedDayTransactions.forEach { group ->
                item(key = "header_${group.date}") {
                    DayGroupHeader(
                        group = group,
                        isToday = group.date == today,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                }

                items(group.transactions, key = { it.id }) { tx ->
                    TransactionRow(
                        transaction = tx,
                        onClick = { onTransactionClick(tx) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroSpendCard(
    spent: Double,
    income: Double,
    net: Double,
    budget: Double,
    progress: Float,
    isWarning: Boolean,
    isExceeded: Boolean,
    safeDailyLeft: Double,
    modifier: Modifier = Modifier
) {
    val barColor = when {
        isExceeded -> DebitRedGlow
        isWarning -> WarningAmberGlow
        else -> HeroGlow
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(HeroDeep, HeroMid, HeroLight)
                )
            )
    ) {
        // Decorative ambient glow orbs
        Box(
            modifier = Modifier
                .size(140.dp)
                .align(Alignment.TopEnd)
                .offset(x = 40.dp, y = (-40).dp)
                .clip(CircleShape)
                .background(HeroGlow.copy(alpha = 0.14f))
        )
        Box(
            modifier = Modifier
                .size(96.dp)
                .align(Alignment.BottomStart)
                .offset(x = (-24).dp, y = 32.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.06f))
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Spent this month",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                    Text(
                        text = FormatUtils.formatCurrency(spent, showDecimalsIfNonZero = false),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 30.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = Color.White
                    )
                }

                // Income Pill
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CreditGreenGlow.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, CreditGreenGlow.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "INCOME",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                letterSpacing = 0.8.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = CreditGreenGlow
                        )
                        Text(
                            text = "+${FormatUtils.formatCurrency(income, showDecimalsIfNonZero = false)}",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = Color.White
                        )
                    }
                }
            }

            // Budget bar
            if (budget > 0.0) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = barColor,
                        trackColor = Color.White.copy(alpha = 0.16f),
                        strokeCap = StrokeCap.Round
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val pct = (progress * 100f).toInt()
                        Text(
                            text = when {
                                isExceeded -> "Over budget ($pct%)"
                                isWarning -> "Near limit ($pct%)"
                                else -> "$pct% of ${FormatUtils.formatCurrency(budget, false)}"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = if (isExceeded || isWarning) barColor else Color.White.copy(alpha = 0.86f)
                        )
                        Text(
                            text = if (net >= 0) {
                                "Net +${FormatUtils.formatCurrency(net, false)}"
                            } else {
                                "Safe ${FormatUtils.formatCurrency(safeDailyLeft, false)}/day"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyPulseRow(
    todaySpent: Double,
    todayIncome: Double,
    todayCount: Int,
    yesterdaySpent: Double,
    onTodayClick: () -> Unit,
    isTodayFiltered: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PulseTile(
            label = "Today Out",
            value = FormatUtils.formatCurrency(todaySpent, false),
            subtitle = "$todayCount txn${if (todayCount == 1) "" else "s"}",
            accent = DebitRed,
            highlighted = isTodayFiltered,
            icon = Icons.Rounded.ArrowUpward,
            onClick = onTodayClick,
            modifier = Modifier.weight(1f)
        )
        PulseTile(
            label = "Today In",
            value = FormatUtils.formatCurrency(todayIncome, false),
            subtitle = "Credited",
            accent = CreditGreen,
            highlighted = false,
            icon = Icons.Rounded.ArrowDownward,
            onClick = onTodayClick,
            modifier = Modifier.weight(1f)
        )
        PulseTile(
            label = "Yesterday",
            value = FormatUtils.formatCurrency(yesterdaySpent, false),
            subtitle = "Spent",
            accent = MaterialTheme.colorScheme.primary,
            highlighted = false,
            icon = null,
            onClick = null,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun PulseTile(
    label: String,
    value: String,
    subtitle: String,
    accent: Color,
    highlighted: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(16.dp),
        color = if (highlighted) accent.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (highlighted) 1.5.dp else 1.dp,
            color = if (highlighted) accent.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(12.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = accent,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun QuickRecentCard(
    transaction: TransactionEntity,
    onClick: () -> Unit
) {
    val isCredit = transaction.type == TransactionType.CREDIT
    val catColor = transaction.category.color()
    val bankColor = bankAccentColor(transaction.bankName)
    val amountColor = if (isCredit) CreditGreen else DebitRed

    Surface(
        modifier = Modifier
            .width(148.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(catColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = transaction.category.icon(),
                        contentDescription = null,
                        tint = catColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(bankColor)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = transaction.merchant,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${transaction.bankName} • ${FormatUtils.formatTime(transaction.timestamp)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = FormatUtils.formatSignedCurrency(transaction.amount, isCredit),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum"
                ),
                color = amountColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DayGroupHeader(
    group: DayTransactionGroup,
    isToday: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (isToday) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(HeroGlow)
                )
            }
            Text(
                text = FormatUtils.formatDateHeader(group.date),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "• ${group.transactions.size}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (group.totalCredit > 0.0) {
                Text(
                    text = "+${FormatUtils.formatCurrency(group.totalCredit, false)}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = CreditGreen
                )
            }
            if (group.totalDebit > 0.0) {
                Text(
                    text = "-${FormatUtils.formatCurrency(group.totalDebit, false)}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = DebitRed
                )
            }
        }
    }
}

@Composable
private fun EmptyTransactionsState(
    isSyncing: Boolean,
    hasActiveFilters: Boolean,
    onClearFilters: () -> Unit,
    onSyncSmsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (isSyncing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(44.dp),
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Reading your bank SMS…",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Scanning all messages offline on your device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = if (hasActiveFilters) "No matching transactions" else "No transactions yet",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (hasActiveFilters) {
                        "Try adjusting your search or filter chips."
                    } else {
                        "Allow SMS permission to automatically load all bank transactions, or tap + Cash."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                if (hasActiveFilters) {
                    TextButton(onClick = onClearFilters) {
                        Text("Clear filters")
                    }
                } else {
                    Button(
                        onClick = onSyncSmsClick,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Allow & Sync SMS")
                    }
                }
            }
        }
    }
}
