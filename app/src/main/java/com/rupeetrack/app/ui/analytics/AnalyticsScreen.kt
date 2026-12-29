package com.rupeetrack.app.ui.analytics

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rupeetrack.app.data.local.TransactionCategory
import com.rupeetrack.app.ui.CategorySpend
import com.rupeetrack.app.ui.MainUiState
import com.rupeetrack.app.ui.components.DailyBarChart
import com.rupeetrack.app.ui.components.InteractiveDonutChart
import com.rupeetrack.app.ui.components.PaperCard
import com.rupeetrack.app.ui.components.PaperDashedDivider
import com.rupeetrack.app.ui.theme.CreditGreen
import com.rupeetrack.app.ui.theme.DebitRed
import com.rupeetrack.app.ui.theme.HeroGlow
import com.rupeetrack.app.ui.theme.WarningAmber
import com.rupeetrack.app.ui.theme.WarningAmberSoft
import com.rupeetrack.app.ui.theme.color
import com.rupeetrack.app.ui.theme.icon
import com.rupeetrack.app.util.FormatUtils

@Composable
fun AnalyticsScreen(
    uiState: MainUiState,
    onShiftMonth: (Long) -> Unit,
    onUpdateBudget: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember(uiState.selectedMonth) { mutableStateOf<TransactionCategory?>(null) }
    var showBudgetDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column {
                    Text(
                        text = "Analytics",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "SPENDING REPORT  •  CATEGORY SUMMARY",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 0.7.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f))

                // Month Selector Paper Card
                PaperCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 10.dp,
                    shadowOffset = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = { onShiftMonth(-1) }) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month")
                        }
                        Text(
                            text = FormatUtils.formatMonthYear(uiState.selectedMonth),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(onClick = { onShiftMonth(1) }) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month")
                        }
                    }
                }
            }
        }

        // Monthly Budget Ledger Card
        item {
            MonthlyBudgetCard(
                spent = uiState.monthlySpent,
                budgetLimit = uiState.monthlyBudgetLimit,
                progress = uiState.budgetProgress,
                safeDailyLeft = uiState.safeDailyBudgetLeft,
                isWarning = uiState.isBudgetWarning,
                isExceeded = uiState.isBudgetExceeded,
                onEditClick = { showBudgetDialog = true }
            )
        }

        // 3-Column Index Tiles
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricMiniCard(
                    label = "SPENT",
                    value = FormatUtils.formatCurrency(uiState.monthlySpent, false),
                    accentColor = DebitRed,
                    modifier = Modifier.weight(1f)
                )
                MetricMiniCard(
                    label = "INCOME",
                    value = FormatUtils.formatCurrency(uiState.monthlyIncome, false),
                    accentColor = CreditGreen,
                    modifier = Modifier.weight(1f)
                )
                MetricMiniCard(
                    label = "NET",
                    value = (if (uiState.monthlyNet >= 0) "+" else "-") +
                        FormatUtils.formatCurrency(uiState.monthlyNet, false),
                    accentColor = if (uiState.monthlyNet >= 0) CreditGreen else DebitRed,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Graph-Paper Last 7 Days Bar Chart
        item {
            PaperCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 14.dp,
                shadowOffset = 2.5.dp
            ) {
                DailyBarChart(
                    points = uiState.dailySpendLast7Days,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        // Interactive Donut Chart Paper Card
        item {
            PaperCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 14.dp,
                shadowOffset = 2.5.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Category Breakdown",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${uiState.categoryBreakdown.size} active categories",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (selectedCategory != null) {
                            TextButton(onClick = { selectedCategory = null }) {
                                Text("Reset")
                            }
                        }
                    }

                    InteractiveDonutChart(
                        items = uiState.categoryBreakdown,
                        totalSpent = uiState.monthlySpent,
                        selectedCategory = selectedCategory,
                        onSelectCategory = { selectedCategory = it },
                        chartSize = 236.dp
                    )

                    if (uiState.monthlyExcludedCount > 0) {
                        Text(
                            text = "${uiState.monthlyExcludedCount} excluded (${FormatUtils.formatCurrency(uiState.monthlyExcludedAmount, false)}) omitted",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .border(
                                    BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
                                    RoundedCornerShape(6.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Category Ledger Rows
        if (uiState.categoryBreakdown.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "SPENDING BY CATEGORY",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                    PaperDashedDivider()
                }
            }

            items(uiState.categoryBreakdown, key = { it.category.name }) { item ->
                CategoryLegendRow(
                    item = item,
                    isSelected = selectedCategory == item.category,
                    onClick = {
                        selectedCategory = if (selectedCategory == item.category) null else item.category
                    }
                )
            }
        }
    }

    if (showBudgetDialog) {
        BudgetLimitDialog(
            currentLimit = uiState.monthlyBudgetLimit,
            onDismiss = { showBudgetDialog = false },
            onConfirm = { newLimit ->
                showBudgetDialog = false
                onUpdateBudget(newLimit)
            }
        )
    }
}

@Composable
private fun MonthlyBudgetCard(
    spent: Double,
    budgetLimit: Double,
    progress: Float,
    safeDailyLeft: Double,
    isWarning: Boolean,
    isExceeded: Boolean,
    onEditClick: () -> Unit
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "budget_bar"
    )
    val accentColor = when {
        isExceeded -> DebitRed
        isWarning -> WarningAmber
        else -> MaterialTheme.colorScheme.primary
    }
    val percentInt = (progress * 100f).toInt()
    val remaining = budgetLimit - spent

    PaperCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 14.dp,
        shadowOffset = 2.5.dp,
        accentStripColor = if (isExceeded || isWarning) accentColor else HeroGlow
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Monthly Budget",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${FormatUtils.formatCurrency(spent, false)} of ${FormatUtils.formatCurrency(budgetLimit, false)}",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                PaperCard(
                    cornerRadius = 8.dp,
                    shadowOffset = 1.5.dp,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                    onClick = onEditClick
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Set Limit",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // Crisp rectangular ruled budget bar
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .border(BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline), RoundedCornerShape(3.dp)),
                color = accentColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Butt
            )

            PaperDashedDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (remaining >= 0.0) {
                        "${FormatUtils.formatCurrency(remaining, false)} left  •  ${FormatUtils.formatCurrency(safeDailyLeft, false)}/day"
                    } else {
                        "${FormatUtils.formatCurrency(-remaining, false)} over budget"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (remaining >= 0.0) MaterialTheme.colorScheme.onSurface else DebitRed
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(accentColor.copy(alpha = 0.14f))
                        .border(BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)), RoundedCornerShape(5.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "$percentInt%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        ),
                        color = accentColor
                    )
                }
            }

            if (isWarning || isExceeded) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isExceeded) DebitRed.copy(alpha = 0.10f) else WarningAmberSoft)
                        .border(
                            BorderStroke(1.dp, if (isExceeded) DebitRed.copy(alpha = 0.4f) else WarningAmber.copy(alpha = 0.5f)),
                            RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = if (isExceeded) DebitRed else WarningAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isExceeded) {
                            "You have exceeded your monthly spending budget."
                        } else {
                            "Heads up! You've used over 80% of your monthly budget."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isExceeded) DebitRed else Color(0xFF7D4B09)
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricMiniCard(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    PaperCard(
        modifier = modifier,
        cornerRadius = 10.dp,
        shadowOffset = 2.dp,
        accentStripColor = accentColor
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.sp,
                    letterSpacing = 0.6.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CategoryLegendRow(
    item: CategorySpend,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val catColor = item.category.color()
    val animatedShare by animateFloatAsState(
        targetValue = (item.percentage / 100f).coerceIn(0.02f, 1f),
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "share_${item.category.name}"
    )

    PaperCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 12.dp,
        shadowOffset = 2.dp,
        borderColor = if (isSelected) catColor else null,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(catColor.copy(alpha = 0.12f))
                        .border(BorderStroke(1.dp, catColor.copy(alpha = 0.35f)), RoundedCornerShape(9.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.category.icon(),
                        contentDescription = null,
                        tint = catColor,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.category.displayName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${item.count} entry${if (item.count == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = FormatUtils.formatCurrency(item.amount, false),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${"%.1f".format(item.percentage)}%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        ),
                        color = catColor
                    )
                }
            }

            LinearProgressIndicator(
                progress = { animatedShare },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = catColor,
                trackColor = catColor.copy(alpha = 0.15f),
                strokeCap = StrokeCap.Butt
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BudgetLimitDialog(
    currentLimit: Double,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    var text by remember { mutableStateOf(currentLimit.toLong().toString()) }
    var error by remember { mutableStateOf<String?>(null) }
    val presets = listOf(10_000, 20_000, 35_000, 50_000)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Set Monthly Budget") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        if (it.matches(Regex("""^\d*\.?\d{0,2}$"""))) {
                            text = it
                            error = null
                        }
                    },
                    label = { Text("Monthly limit (₹)") },
                    prefix = { Text("₹ ") },
                    isError = error != null,
                    supportingText = error?.let { msg -> { Text(msg) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    presets.forEach { preset ->
                        AssistChip(
                            onClick = {
                                text = preset.toString()
                                error = null
                            },
                            label = { Text(FormatUtils.formatCurrency(preset.toDouble(), false)) },
                            shape = RoundedCornerShape(8.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val value = text.toDoubleOrNull()
                    if (value == null || value <= 0.0) {
                        error = "Enter a valid budget greater than 0"
                    } else {
                        onConfirm(value)
                    }
                },
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
