package com.rupeetrack.app.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rupeetrack.app.data.local.CustomCategoryEntity
import com.rupeetrack.app.data.local.TransactionCategory
import com.rupeetrack.app.data.local.TransactionEntity
import com.rupeetrack.app.data.local.TransactionType
import com.rupeetrack.app.ui.DateScopeFilter
import com.rupeetrack.app.ui.DayTransactionGroup
import com.rupeetrack.app.ui.MainUiState
import com.rupeetrack.app.ui.TypeFilter
import com.rupeetrack.app.ui.components.PaperCard
import com.rupeetrack.app.ui.components.PaperDashedDivider
import com.rupeetrack.app.ui.components.TransactionRow
import com.rupeetrack.app.ui.theme.CategoryCircleIcon
import com.rupeetrack.app.ui.theme.CreditGreen
import com.rupeetrack.app.ui.theme.CreditGreenGlow
import com.rupeetrack.app.ui.theme.DebitRed
import com.rupeetrack.app.ui.theme.DebitRedGlow
import com.rupeetrack.app.ui.theme.HeroDeep
import com.rupeetrack.app.ui.theme.HeroGlow
import com.rupeetrack.app.ui.theme.HeroMid
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.rounded.ChevronRight
import com.rupeetrack.app.ui.AccountSummary
import com.rupeetrack.app.ui.components.AccountSplitCard
import com.rupeetrack.app.ui.components.SmsPermissionBanner
import com.rupeetrack.app.ui.theme.WarningAmberGlow
import com.rupeetrack.app.ui.theme.bankAccentColor
import com.rupeetrack.app.ui.theme.color
import com.rupeetrack.app.ui.theme.resolveCategoryColor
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
    onAccountClick: (AccountSummary) -> Unit,
    onAccountRefreshClick: (AccountSummary) -> Unit,
    onViewAllAccountsClick: () -> Unit,
    onSyncSmsClick: () -> Unit,
    isSmsPermissionGranted: Boolean = true,
    needsSmsSettingsRedirect: Boolean = false,
    onAllowSmsClick: () -> Unit = onSyncSmsClick,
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
        // Editorial Masthead Header
        item(key = "header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PaperCard(
                            cornerRadius = 10.dp,
                            shadowOffset = 2.dp,
                            containerColor = HeroMid,
                            borderColor = HeroDeep
                        ) {
                            androidx.compose.foundation.Image(
                                painter = androidx.compose.ui.res.painterResource(
                                    id = com.rupeetrack.app.R.drawable.ic_brand_passbook
                                ),
                                contentDescription = "RupeeTrack",
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                modifier = Modifier.size(42.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "RupeeTrack",
                                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 24.sp),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "${FormatUtils.formatMonthYear(uiState.selectedMonth).uppercase()}  •  PERSONAL LEDGER",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    letterSpacing = 0.6.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Paper-stamped Sync SMS button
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

        // Prominent Allow SMS Banner when permission isn't granted yet
        if (!isSmsPermissionGranted) {
            item(key = "sms_permission_banner") {
                SmsPermissionBanner(
                    needsSettingsRedirect = needsSmsSettingsRedirect,
                    onAllowClick = onAllowSmsClick,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        // Passbook Hero Ledger Card
        item(key = "hero") {
            PassbookHeroCard(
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

        // Daily Pulse Index Cards (Today Out, Today In, Yesterday)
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

        // Accounts Carousel (Real-time bank balances matching user screenshot)
        if (!hasActiveFilters) {
            item(key = "accounts_carousel") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ACCOUNTS",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.9.sp
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(onClick = onViewAllAccountsClick)
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (uiState.accountSummaries.isEmpty()) "Add / Manage" else "Manage",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Manage accounts",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    if (uiState.accountSummaries.isNotEmpty()) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(uiState.accountSummaries, key = { it.accountKey }) { acc ->
                                AccountSplitCard(
                                    account = acc,
                                    onClick = { onAccountClick(acc) },
                                    onRefreshClick = { onAccountRefreshClick(acc) },
                                    cardWidth = 276.dp
                                )
                            }
                        }
                    } else {
                        PaperCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            cornerRadius = 12.dp,
                            shadowOffset = 2.dp,
                            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                            onClick = onViewAllAccountsClick
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Tap to add a bank or cash account",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "+ Add",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Horizontal Latest Activity Paper Slips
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
                        Text(
                            text = "LATEST ENTRIES",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.9.sp
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Newest first →",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(uiState.recentTransactions, key = { "quick_${it.id}" }) { tx ->
                            QuickRecentPaperSlip(
                                transaction = tx,
                                customCategories = uiState.customCategories,
                                onClick = { onTransactionClick(tx) }
                            )
                        }
                    }
                }
            }
        }

        // Stationery Search Input
        item(key = "search") {
            PaperCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                cornerRadius = 10.dp,
                shadowOffset = 2.dp
            ) {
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
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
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
                        shape = RoundedCornerShape(8.dp),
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
                            containerColor = MaterialTheme.colorScheme.surface,
                            selectedContainerColor = HeroMid,
                            selectedLabelColor = Color(0xFFFFFDF8),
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
                        shape = RoundedCornerShape(8.dp),
                        label = { Text(filter.label, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surface,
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
                        shape = RoundedCornerShape(8.dp),
                        label = { Text(category.displayName, style = MaterialTheme.typography.labelMedium) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) Color(0xFFFFFDF8) else catColor)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            selectedContainerColor = catColor,
                            selectedLabelColor = Color(0xFFFFFDF8)
                        )
                    )
                }
            }
        }

        // Section Heading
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
                        DateScopeFilter.TODAY -> "Today's Ledger"
                        DateScopeFilter.WEEK -> "Last 7 Days"
                        DateScopeFilter.ALL -> "Recent Transactions"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${uiState.filteredTransactions.size} entries",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(
                            BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            RoundedCornerShape(6.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        // Date-Grouped Transaction Ledger List
        if (uiState.groupedDayTransactions.isEmpty()) {
            item(key = "empty") {
                EmptyTransactionsState(
                    isSyncing = uiState.isSyncing,
                    hasActiveFilters = hasActiveFilters,
                    onClearFilters = onClearFilters,
                    onSyncSmsClick = onSyncSmsClick,
                    modifier = Modifier.padding(vertical = 24.dp)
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
                        customCategories = uiState.customCategories,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PassbookHeroCard(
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

    PaperCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 16.dp,
        shadowOffset = 3.5.dp,
        containerColor = HeroMid,
        borderColor = HeroDeep,
        accentStripColor = HeroGlow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "MONTHLY OUTFLOW",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = HeroGlow
                    )
                    Text(
                        text = FormatUtils.formatCurrency(spent, showDecimalsIfNonZero = false),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 32.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = Color(0xFFFFFDF8)
                    )
                }

                // Stamped Income Slip
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(CreditGreenGlow.copy(alpha = 0.14f))
                        .border(
                            BorderStroke(1.dp, CreditGreenGlow.copy(alpha = 0.45f)),
                            RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "CREDITED",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            letterSpacing = 0.9.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = CreditGreenGlow
                    )
                    Text(
                        text = "+${FormatUtils.formatCurrency(income, false)}",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = Color(0xFFFFFDF8)
                    )
                }
            }

            PaperDashedDivider(color = Color(0xFFFFFDF8).copy(alpha = 0.24f))

            if (budget > 0.0) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = barColor,
                        trackColor = Color(0xFFFFFDF8).copy(alpha = 0.16f),
                        strokeCap = StrokeCap.Butt
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val pct = (progress * 100f).toInt()
                        Text(
                            text = when {
                                isExceeded -> "OVER BUDGET ($pct%)"
                                isWarning -> "NEAR LIMIT ($pct%)"
                                else -> "$pct% OF ${FormatUtils.formatCurrency(budget, false)}"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (isExceeded || isWarning) barColor else Color(0xFFFFFDF8).copy(alpha = 0.85f)
                        )
                        Text(
                            text = if (net >= 0) {
                                "NET +${FormatUtils.formatCurrency(net, false)}"
                            } else {
                                "SAFE ${FormatUtils.formatCurrency(safeDailyLeft, false)}/DAY"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color(0xFFFFFDF8).copy(alpha = 0.92f)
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
        PulseIndexCard(
            label = "TODAY OUT",
            value = FormatUtils.formatCurrency(todaySpent, false),
            subtitle = "$todayCount txn${if (todayCount == 1) "" else "s"}",
            accent = DebitRed,
            highlighted = isTodayFiltered,
            icon = Icons.Rounded.ArrowUpward,
            onClick = onTodayClick,
            modifier = Modifier.weight(1f)
        )
        PulseIndexCard(
            label = "TODAY IN",
            value = FormatUtils.formatCurrency(todayIncome, false),
            subtitle = "Credited",
            accent = CreditGreen,
            highlighted = false,
            icon = Icons.Rounded.ArrowDownward,
            onClick = onTodayClick,
            modifier = Modifier.weight(1f)
        )
        PulseIndexCard(
            label = "YESTERDAY",
            value = FormatUtils.formatCurrency(yesterdaySpent, false),
            subtitle = "Outflow",
            accent = HeroGlow,
            highlighted = false,
            icon = null,
            onClick = null,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun PulseIndexCard(
    label: String,
    value: String,
    subtitle: String,
    accent: Color,
    highlighted: Boolean,
    icon: ImageVector?,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    PaperCard(
        modifier = modifier,
        cornerRadius = 10.dp,
        shadowOffset = 2.dp,
        accentStripColor = accent,
        borderColor = if (highlighted) accent else null,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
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
                        modifier = Modifier.size(11.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        letterSpacing = 0.5.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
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
private fun QuickRecentPaperSlip(
    transaction: TransactionEntity,
    customCategories: List<CustomCategoryEntity>,
    onClick: () -> Unit
) {
    val isCredit = transaction.type == TransactionType.CREDIT
    val catColor = resolveCategoryColor(transaction.category, transaction.customCategoryName, customCategories)
    val bankColor = bankAccentColor(transaction.bankName)
    val amountColor = if (isCredit) CreditGreen else DebitRed

    PaperCard(
        modifier = Modifier.width(150.dp),
        cornerRadius = 10.dp,
        shadowOffset = 2.dp,
        accentStripColor = catColor,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(bankColor)
                    )
                    Text(
                        text = transaction.bankName.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                CategoryCircleIcon(
                    category = transaction.category,
                    customCategoryName = transaction.customCategoryName,
                    customColor = catColor,
                    size = 28.dp,
                    iconSize = 15.dp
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
                    text = FormatUtils.formatTime(transaction.timestamp),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            PaperDashedDivider()

            Text(
                text = FormatUtils.formatSignedCurrency(transaction.amount, isCredit),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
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
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 2.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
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
                    text = FormatUtils.formatDateHeader(group.date).uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.8.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "(${group.transactions.size})",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (group.totalCredit > 0.0) {
                    Text(
                        text = "+${FormatUtils.formatCurrency(group.totalCredit, false)}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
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
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = DebitRed
                    )
                }
            }
        }
        PaperDashedDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.85f))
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
    PaperCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        cornerRadius = 14.dp,
        shadowOffset = 2.5.dp,
        accentStripColor = HeroGlow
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
                    modifier = Modifier.size(42.dp),
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Reading your bank SMS…",
                    style = MaterialTheme.typography.titleLarge,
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
                        .size(58.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .border(
                            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = if (hasActiveFilters) "No matching entries" else "Ledger is empty",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (hasActiveFilters) {
                        "Try adjusting your search or filter stamps."
                    } else {
                        "Allow SMS permission to load all bank messages, or tap + Cash."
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
                        shape = RoundedCornerShape(10.dp)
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
