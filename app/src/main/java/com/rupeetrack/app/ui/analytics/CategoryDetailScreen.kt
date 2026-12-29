package com.rupeetrack.app.ui.analytics

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rupeetrack.app.data.local.CustomCategoryEntity
import com.rupeetrack.app.data.local.TransactionCategory
import com.rupeetrack.app.data.local.TransactionEntity
import com.rupeetrack.app.data.local.TransactionType
import com.rupeetrack.app.ui.DayTransactionGroup
import com.rupeetrack.app.ui.MonthlyCategoryPoint
import com.rupeetrack.app.ui.categoryGroupKey
import com.rupeetrack.app.ui.components.PaperCard
import com.rupeetrack.app.ui.components.PaperDashedDivider
import com.rupeetrack.app.ui.components.TransactionRow
import com.rupeetrack.app.ui.theme.CategoryCircleIcon
import com.rupeetrack.app.ui.theme.DebitRed
import com.rupeetrack.app.ui.theme.resolveCategoryColor
import com.rupeetrack.app.util.FormatUtils
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun CategoryDetailScreen(
    categoryKey: String,
    category: TransactionCategory,
    customCategoryName: String?,
    displayName: String,
    initialMonth: YearMonth,
    allTransactions: List<TransactionEntity>,
    customCategories: List<CustomCategoryEntity>,
    onBack: () -> Unit,
    onTransactionClick: (TransactionEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var activeMonth by remember(categoryKey, initialMonth) { mutableStateOf(initialMonth) }
    val catColor = resolveCategoryColor(category, customCategoryName, customCategories)

    // All transactions in this category (across all months for the 7-month bar chart)
    val categoryAllTxs = remember(allTransactions, categoryKey) {
        allTransactions.filter { it.categoryGroupKey() == categoryKey }
    }

    // 7-month history ending at initialMonth (or activeMonth if scrolled earlier)
    val chartEndMonth = remember(initialMonth) { initialMonth }
    val monthlyPoints = remember(categoryAllTxs, chartEndMonth, activeMonth) {
        (6 downTo 0).map { monthsAgo ->
            val ym = chartEndMonth.minusMonths(monthsAgo.toLong())
            val (start, end) = FormatUtils.monthRangeMillis(ym)
            val sum = categoryAllTxs
                .filter {
                    it.timestamp in start until end &&
                        !it.isExcludedFromSpend &&
                        it.type == TransactionType.DEBIT
                }
                .sumOf { it.amount }
            MonthlyCategoryPoint(
                yearMonth = ym,
                label = ym.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
                amount = sum,
                isSelected = ym == activeMonth
            )
        }
    }

    // Date-wise grouped transactions for the active selected month (newest first!)
    val groupedForMonth = remember(categoryAllTxs, activeMonth) {
        val (start, end) = FormatUtils.monthRangeMillis(activeMonth)
        categoryAllTxs
            .filter { it.timestamp in start until end }
            .groupBy { FormatUtils.toLocalDate(it.timestamp) }
            .entries
            .sortedByDescending { it.key }
            .map { (date, list) ->
                val activeDay = list.filterNot { it.isExcludedFromSpend }
                DayTransactionGroup(
                    date = date,
                    transactions = list.sortedWith(
                        compareByDescending<TransactionEntity> { it.timestamp }.thenByDescending { it.id }
                    ),
                    totalDebit = activeDay.filter { it.type == TransactionType.DEBIT }.sumOf { it.amount },
                    totalCredit = activeDay.filter { it.type == TransactionType.CREDIT }.sumOf { it.amount }
                )
            }
    }

    val activeMonthTotal = remember(groupedForMonth) {
        groupedForMonth.sumOf { it.totalDebit }
    }
    val activeMonthCount = remember(groupedForMonth) {
        groupedForMonth.sumOf { it.transactions.size }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header with Back Arrow, Category Badge, Title & Month
        item(key = "header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Spacer(modifier = Modifier.width(2.dp))
                    CategoryCircleIcon(
                        category = category,
                        customCategoryName = customCategoryName,
                        customColor = catColor,
                        size = 40.dp,
                        iconSize = 20.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${FormatUtils.formatMonthYear(activeMonth)}  •  $activeMonthCount ${if (activeMonthCount == 1) "Spend" else "Spends"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Monthly total stamp
                    Box(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(catColor.copy(alpha = 0.11f))
                            .border(
                                BorderStroke(1.dp, catColor.copy(alpha = 0.45f)),
                                RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = FormatUtils.formatCurrency(activeMonthTotal, false),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = catColor
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }

        // 7-Month Interactive History Bar Chart (matching Screenshot 2!)
        item(key = "history_chart") {
            PaperCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                cornerRadius = 14.dp,
                shadowOffset = 2.5.dp,
                accentStripColor = catColor
            ) {
                CategoryMonthlyBarChart(
                    points = monthlyPoints,
                    accentColor = catColor,
                    onSelectMonth = { activeMonth = it },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)
                )
            }
        }

        // Date-Wise Transaction List Header
        if (groupedForMonth.isEmpty()) {
            item(key = "empty") {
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
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No transactions in ${FormatUtils.formatMonthYear(activeMonth)}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap another month bar above to view past spends.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            groupedForMonth.forEach { group ->
                item(key = "date_${group.date}") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp)
                            .padding(top = 6.dp, bottom = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = FormatUtils.formatDateHeader(group.date).uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    letterSpacing = 0.8.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (group.totalDebit > 0.0) {
                                    "-${FormatUtils.formatCurrency(group.totalDebit, false)}"
                                } else {
                                    "${group.transactions.size} txn${if (group.transactions.size == 1) "" else "s"}"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (group.totalDebit > 0.0) DebitRed else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        PaperDashedDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.85f))
                    }
                }

                items(group.transactions, key = { it.id }) { tx ->
                    TransactionRow(
                        transaction = tx,
                        customCategories = customCategories,
                        onClick = { onTransactionClick(tx) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryMonthlyBarChart(
    points: List<MonthlyCategoryPoint>,
    accentColor: Color,
    onSelectMonth: (YearMonth) -> Unit,
    modifier: Modifier = Modifier
) {
    val maxAmount = (points.maxOfOrNull { it.amount } ?: 0.0).coerceAtLeast(1.0)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "MONTHLY TREND (TAP A MONTH)",
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            points.forEach { point ->
                val targetRatio = if (point.amount > 0.0) {
                    (point.amount / maxAmount).toFloat().coerceIn(0.06f, 1f)
                } else {
                    0.02f
                }
                val animatedRatio by animateFloatAsState(
                    targetValue = targetRatio,
                    animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
                    label = "cat_month_${point.yearMonth}"
                )

                val colBg = if (point.isSelected) {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
                } else {
                    Color.Transparent
                }
                val colBorder = if (point.isSelected) {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                } else {
                    null
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colBg)
                        .then(if (colBorder != null) Modifier.border(colBorder, RoundedCornerShape(10.dp)) else Modifier)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelectMonth(point.yearMonth) }
                        .padding(vertical = 8.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    // Compact amount readout above bar (e.g., 39.0K, 9.1K, 860)
                    Text(
                        text = if (point.amount > 0.0) formatCompactAmount(point.amount) else "0",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = if (point.isSelected) FontWeight.Bold else FontWeight.Medium,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (point.isSelected) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Box(
                        modifier = Modifier
                            .height(106.dp)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .width(14.dp)
                                .height((106.dp * animatedRatio))
                                .clip(RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                                .background(
                                    if (point.amount > 0.0) {
                                        if (point.isSelected) accentColor else accentColor.copy(alpha = 0.65f)
                                    } else {
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                    }
                                )
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = point.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (point.isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (point.isSelected) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun formatCompactAmount(amount: Double): String {
    return when {
        amount >= 100_000 -> "${"%.1f".format(amount / 100_000)}L"
        amount >= 1_000 -> "${"%.1f".format(amount / 1_000)}K"
        else -> "${amount.toInt()}"
    }
}
