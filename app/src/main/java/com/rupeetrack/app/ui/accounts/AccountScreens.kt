package com.rupeetrack.app.ui.accounts

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rupeetrack.app.data.local.CustomCategoryEntity
import com.rupeetrack.app.data.local.TransactionEntity
import com.rupeetrack.app.data.local.TransactionType
import com.rupeetrack.app.ui.AccountSummary
import com.rupeetrack.app.ui.DayTransactionGroup
import com.rupeetrack.app.ui.components.AccountSplitCard
import com.rupeetrack.app.ui.components.PaperCard
import com.rupeetrack.app.ui.components.PaperDashedDivider
import com.rupeetrack.app.ui.components.TransactionRow
import com.rupeetrack.app.ui.components.formatAccountUpdated
import com.rupeetrack.app.ui.theme.CreditGreen
import com.rupeetrack.app.ui.theme.DebitRed
import com.rupeetrack.app.ui.theme.HeroDeep
import com.rupeetrack.app.ui.theme.HeroGlow
import com.rupeetrack.app.ui.theme.HeroMid
import com.rupeetrack.app.ui.theme.bankAccentColor
import com.rupeetrack.app.util.FormatUtils

@Composable
fun AllAccountsScreen(
    accounts: List<AccountSummary>,
    totalBalance: Double?,
    onBack: () -> Unit,
    onAccountClick: (AccountSummary) -> Unit,
    onRefreshClick: () -> Unit,
    onAccountRefreshClick: (AccountSummary) -> Unit,
    onAddAccount: (bankName: String, accountLast4: String?, initialBalance: Double?) -> Unit,
    onDeleteAccount: (account: AccountSummary, deleteTransactions: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var showAddDialog by remember { mutableStateOf(false) }
    var accountToDelete by remember { mutableStateOf<AccountSummary?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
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
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Accounts",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${accounts.size} tracked • real-time balance",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    PaperCard(
                        cornerRadius = 8.dp,
                        shadowOffset = 1.5.dp,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                        onClick = { showAddDialog = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Add account",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Add",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    IconButton(onClick = onRefreshClick) {
                        Icon(Icons.Rounded.Sync, contentDescription = "Sync SMS", tint = MaterialTheme.colorScheme.primary)
                    }
                }
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }

        // Total Balance Summary Passbook Card
        item(key = "total_balance") {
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
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "TOTAL AVAILABLE BALANCE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 0.9.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = HeroGlow
                    )
                    Text(
                        text = totalBalance?.let { FormatUtils.formatCurrency(it, true) } ?: "Set account balance",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 28.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = Color(0xFFFFFDF8)
                    )
                    Text(
                        text = "Auto-updated from bank SMS & live transactions. Tap any account to calibrate or trash icon to remove.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFFFFDF8).copy(alpha = 0.78f)
                    )
                }
            }
        }

        if (accounts.isEmpty()) {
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
                            text = "No accounts added yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap below to add a bank or wallet account manually, or sync your bank SMS.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = { showAddDialog = true },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add New Account")
                        }
                    }
                }
            }
        } else {
            items(accounts, key = { it.accountKey }) { acc ->
                AccountSplitCard(
                    account = acc,
                    cardWidth = null,
                    onClick = { onAccountClick(acc) },
                    onRefreshClick = { onAccountRefreshClick(acc) },
                    onDeleteClick = { accountToDelete = acc },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            item(key = "add_account_footer") {
                PaperCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    cornerRadius = 12.dp,
                    shadowOffset = 2.dp,
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                    onClick = { showAddDialog = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Add New Account",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddAccountDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { bankName, last4, balance ->
                showAddDialog = false
                onAddAccount(bankName, last4, balance)
            }
        )
    }

    accountToDelete?.let { acc ->
        DeleteAccountDialog(
            account = acc,
            onDismiss = { accountToDelete = null },
            onConfirm = { deleteTransactions ->
                accountToDelete = null
                onDeleteAccount(acc, deleteTransactions)
            }
        )
    }
}

@Composable
fun AccountDetailScreen(
    account: AccountSummary,
    allTransactions: List<TransactionEntity>,
    customCategories: List<CustomCategoryEntity>,
    onBack: () -> Unit,
    onRefreshClick: () -> Unit,
    onUpdateBalance: (Double) -> Unit,
    onDeleteAccount: (deleteTransactions: Boolean) -> Unit,
    onTransactionClick: (TransactionEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var showEditBalanceDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    val accent = bankAccentColor(account.bankName)

    val groupedTxs = remember(allTransactions, account.accountKey) {
        allTransactions
            .filter { it.accountKey.equals(account.accountKey, ignoreCase = true) }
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
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = account.displayTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = account.balanceSourceLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    PaperCard(
                        cornerRadius = 8.dp,
                        shadowOffset = 1.5.dp,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                        onClick = { showEditBalanceDialog = true }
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
                                text = "Edit Bal",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete account",
                            tint = DebitRed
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

        // Split Account Card
        item(key = "card") {
            AccountSplitCard(
                account = account,
                cardWidth = null,
                onClick = { showEditBalanceDialog = true },
                onRefreshClick = onRefreshClick,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        // Reconciliation & Flow Summary Row
        item(key = "metrics") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PaperCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 10.dp,
                    shadowOffset = 2.dp,
                    accentStripColor = DebitRed
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "MONTH SPENT",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = FormatUtils.formatCurrency(account.monthlySpent, false),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = DebitRed
                        )
                    }
                }
                PaperCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 10.dp,
                    shadowOffset = 2.dp,
                    accentStripColor = CreditGreen
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "MONTH CREDITED",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "+${FormatUtils.formatCurrency(account.monthlyCredit, false)}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = CreditGreen
                        )
                    }
                }
            }
        }

        // Last Balance Snapshot Note
        item(key = "snapshot_note") {
            PaperCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                cornerRadius = 10.dp,
                shadowOffset = 1.5.dp,
                borderColor = accent.copy(alpha = 0.4f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = account.balanceSourceLabel,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (account.lastBalanceTimestamp > 0L) {
                                    "Base balance updated ${formatAccountUpdated(account.lastBalanceTimestamp)}"
                                } else {
                                    "Tap 'Edit Bal' to enter your exact current balance once"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (account.deltaTxCount > 0) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .border(
                                        BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                                        RoundedCornerShape(6.dp)
                                    )
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "+${account.deltaTxCount} live",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    if (account.baseBalance != null && account.currentBalance != null && account.deltaTxCount > 0) {
                        PaperDashedDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Base ${FormatUtils.formatCurrency(account.baseBalance, true)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                            Text(
                                text = "+${FormatUtils.formatCurrency(account.deltaCredit, true)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = CreditGreen,
                                maxLines = 1
                            )
                            Text(
                                text = "-${FormatUtils.formatCurrency(account.deltaDebit, true)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = DebitRed,
                                maxLines = 1
                            )
                            Text(
                                text = "= ${FormatUtils.formatCurrency(account.currentBalance, true)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Date-wise history for this account
        if (groupedTxs.isEmpty()) {
            item(key = "empty") {
                Text(
                    text = "No transactions recorded for this account yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)
                )
            }
        } else {
            groupedTxs.forEach { group ->
                item(key = "acc_date_${group.date}") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp)
                            .padding(top = 6.dp, bottom = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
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
                                text = "${group.transactions.size} txn${if (group.transactions.size == 1) "" else "s"}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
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

    if (showEditBalanceDialog) {
        EditAccountBalanceDialog(
            accountTitle = account.displayTitle,
            currentBalance = account.currentBalance,
            onDismiss = { showEditBalanceDialog = false },
            onSave = { newBal ->
                showEditBalanceDialog = false
                onUpdateBalance(newBal)
            }
        )
    }

    if (showDeleteDialog) {
        DeleteAccountDialog(
            account = account,
            onDismiss = { showDeleteDialog = false },
            onConfirm = { deleteTransactions ->
                showDeleteDialog = false
                onDeleteAccount(deleteTransactions)
            }
        )
    }
}

private val quickBankNames = listOf("HDFC", "SBI", "ICICI", "Kotak", "Axis", "Cash", "Paytm")

@Composable
private fun AddAccountDialog(
    onDismiss: () -> Unit,
    onAdd: (bankName: String, accountLast4: String?, initialBalance: Double?) -> Unit
) {
    var bankName by remember { mutableStateOf("") }
    var last4 by remember { mutableStateOf("") }
    var balanceText by remember { mutableStateOf("") }
    var nameError by remember { mutableStateOf<String?>(null) }
    var balanceError by remember { mutableStateOf<String?>(null) }
    val isCash = bankName.trim().equals("Cash", ignoreCase = true)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Add New Account") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Add a bank account or cash wallet to track its real-time balance.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickBankNames.forEach { preset ->
                        FilterChip(
                            selected = bankName.trim().equals(preset, ignoreCase = true),
                            onClick = {
                                bankName = preset
                                nameError = null
                                if (preset.equals("Cash", ignoreCase = true)) {
                                    last4 = ""
                                }
                            },
                            label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = bankName,
                    onValueChange = {
                        bankName = it
                        nameError = null
                    },
                    label = { Text("Bank / Account Name") },
                    placeholder = { Text("e.g. HDFC, SBI, Wallet") },
                    isError = nameError != null,
                    supportingText = nameError?.let { msg -> { Text(msg) } },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (!isCash) {
                    OutlinedTextField(
                        value = last4,
                        onValueChange = { input ->
                            if (input.length <= 4 && input.all { it.isDigit() }) {
                                last4 = input
                            }
                        },
                        label = { Text("Last 4 Digits (Optional)") },
                        placeholder = { Text("e.g. 4821") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = balanceText,
                    onValueChange = {
                        if (it.matches(Regex("""^-?\d*\.?\d{0,2}$"""))) {
                            balanceText = it
                            balanceError = null
                        }
                    },
                    label = { Text("Current Balance (₹, Optional)") },
                    prefix = { Text("₹ ") },
                    isError = balanceError != null,
                    supportingText = balanceError?.let { msg -> { Text(msg) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = bankName.trim()
                    if (cleanName.isEmpty()) {
                        nameError = "Enter a bank or account name"
                        return@Button
                    }
                    val trimmedBal = balanceText.trim()
                    val parsedBalance = if (trimmedBal.isEmpty()) {
                        null
                    } else {
                        val v = trimmedBal.toDoubleOrNull()
                        if (v == null) {
                            balanceError = "Enter a valid amount"
                            return@Button
                        }
                        v
                    }
                    val cleanLast4 = if (isCash) null else last4.trim().takeIf { it.isNotEmpty() }
                    onAdd(cleanName, cleanLast4, parsedBalance)
                },
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Add Account")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun DeleteAccountDialog(
    account: AccountSummary,
    onDismiss: () -> Unit,
    onConfirm: (deleteTransactions: Boolean) -> Unit
) {
    var deleteTransactions by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Delete ${account.displayTitle}?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "This removes the account card from Accounts & Total Balance. It won't come back on SMS sync (unless you add it again).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (account.transactionCount > 0) {
                    val noun = if (account.transactionCount == 1) "transaction" else "transactions"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { deleteTransactions = !deleteTransactions }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = deleteTransactions,
                            onCheckedChange = { deleteTransactions = it }
                        )
                        Text(
                            text = "Also delete its ${account.transactionCount} $noun",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(deleteTransactions) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = DebitRed,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Delete")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun EditAccountBalanceDialog(
    accountTitle: String,
    currentBalance: Double?,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    var text by remember {
        mutableStateOf(
            currentBalance?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else "%.2f".format(it)
            }.orEmpty()
        )
    }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Update $accountTitle Balance") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Enter your exact current balance from your bank app. Future SMS debits & credits will auto-update this balance in real time.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        if (it.matches(Regex("""^-?\d*\.?\d{0,2}$"""))) {
                            text = it
                            error = null
                        }
                    },
                    label = { Text("Current Balance (₹)") },
                    prefix = { Text("₹ ") },
                    isError = error != null,
                    supportingText = error?.let { msg -> { Text(msg) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val value = text.toDoubleOrNull()
                    if (value == null) {
                        error = "Enter a valid balance"
                    } else {
                        onSave(value)
                    }
                },
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Save Balance")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
