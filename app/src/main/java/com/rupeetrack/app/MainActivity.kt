package com.rupeetrack.app

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rupeetrack.app.data.local.TransactionCategory
import com.rupeetrack.app.data.local.TransactionEntity
import com.rupeetrack.app.ui.AccountSummary
import com.rupeetrack.app.ui.MainViewModel
import com.rupeetrack.app.ui.accounts.AccountDetailScreen
import com.rupeetrack.app.ui.accounts.AllAccountsScreen
import com.rupeetrack.app.ui.accounts.EditAccountBalanceDialog
import com.rupeetrack.app.ui.analytics.AnalyticsScreen
import com.rupeetrack.app.ui.cards.CreditCardsScreen
import com.rupeetrack.app.ui.components.AddCashSheet
import com.rupeetrack.app.ui.components.BulkCategoryPrompt
import com.rupeetrack.app.ui.components.BulkCategoryUpdateSheet
import com.rupeetrack.app.ui.components.RefreshBalanceSheet
import com.rupeetrack.app.ui.components.SmsPermissionDialog
import com.rupeetrack.app.ui.components.TransactionDetailSheet
import com.rupeetrack.app.ui.home.HomeScreen
import com.rupeetrack.app.ui.theme.RupeeTrackTheme
import com.rupeetrack.app.util.NotificationHelper

class MainActivity : ComponentActivity() {
    private var pendingOpenTransactionId by mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationHelper.ensureChannel(this)
        handleNotificationIntent(intent)
        val app = application as RupeeTrackApp

        setContent {
            RupeeTrackTheme {
                val vm: MainViewModel = viewModel(factory = MainViewModel.Factory(app.repository))
                RupeeTrackRoot(
                    viewModel = vm,
                    pendingOpenTransactionId = pendingOpenTransactionId,
                    onConsumePendingTransactionId = { pendingOpenTransactionId = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        val txId = intent?.getLongExtra(NotificationHelper.EXTRA_TRANSACTION_ID, -1L) ?: -1L
        if (txId > 0L) {
            pendingOpenTransactionId = txId
            intent?.removeExtra(NotificationHelper.EXTRA_TRANSACTION_ID)
        }
    }
}

private fun hasReadSmsPermission(context: Context): Boolean {
    return ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.READ_SMS
    ) == PackageManager.PERMISSION_GRANTED
}

private fun hasPostNotificationsPermission(context: Context): Boolean {
    return NotificationHelper.hasNotificationPermission(context)
}

private val genericMerchantNames = setOf(
    "cash expense",
    "cash received",
    "unknown",
    "upi",
    "transfer",
    "bank",
    "payment"
)

private fun isSameCategory(
    categoryA: TransactionCategory,
    customA: String?,
    categoryB: TransactionCategory,
    customB: String?
): Boolean {
    val cleanA = customA?.trim()?.takeIf { it.isNotEmpty() }
    val cleanB = customB?.trim()?.takeIf { it.isNotEmpty() }
    return if (cleanA != null || cleanB != null) {
        cleanA.equals(cleanB, ignoreCase = true)
    } else {
        categoryA == categoryB
    }
}

private fun findSameMerchantTransactions(
    allTransactions: List<TransactionEntity>,
    edited: TransactionEntity
): List<TransactionEntity> {
    val targetMerchant = edited.merchant.trim()
    if (targetMerchant.length < 2 || targetMerchant.lowercase() in genericMerchantNames) {
        return emptyList()
    }
    return allTransactions
        .filter { candidate ->
            candidate.id != edited.id &&
                candidate.merchant.trim().equals(targetMerchant, ignoreCase = true) &&
                !isSameCategory(
                    candidate.category,
                    candidate.customCategoryName,
                    edited.category,
                    edited.customCategoryName
                )
        }
        .sortedWith(compareByDescending<TransactionEntity> { it.timestamp }.thenByDescending { it.id })
}

@Composable
private fun RupeeTrackRoot(
    viewModel: MainViewModel,
    pendingOpenTransactionId: Long?,
    onConsumePendingTransactionId: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTab by remember { mutableIntStateOf(0) }
    var activeTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var bulkCategoryPrompt by remember { mutableStateOf<BulkCategoryPrompt?>(null) }
    var selectedAccountKey by remember { mutableStateOf<String?>(null) }
    var showAllAccounts by remember { mutableStateOf(false) }
    var showAddCashSheet by remember { mutableStateOf(false) }
    var refreshBalanceAccount by remember { mutableStateOf<AccountSummary?>(null) }
    var manualBalanceAccount by remember { mutableStateOf<AccountSummary?>(null) }
    var expectingBalanceSms by remember { mutableStateOf(false) }
    var wasReadSmsGranted by remember { mutableStateOf(hasReadSmsPermission(context)) }
    var showSmsPermissionDialog by remember { mutableStateOf(!hasReadSmsPermission(context)) }
    var needsSmsSettingsRedirect by remember { mutableStateOf(false) }
    var hasRequestedNotification by remember { mutableStateOf(false) }

    val openAppSettings: () -> Unit = {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Result handled automatically by system */ }

    val requestNotificationIfNeeded: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !hasRequestedNotification &&
            !hasPostNotificationsPermission(context)
        ) {
            hasRequestedNotification = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val readGranted = grants[Manifest.permission.READ_SMS] == true || hasReadSmsPermission(context)
        val shouldSync = !wasReadSmsGranted && readGranted
        wasReadSmsGranted = readGranted
        if (readGranted) {
            showSmsPermissionDialog = false
            needsSmsSettingsRedirect = false
            if (shouldSync || grants[Manifest.permission.READ_SMS] == true) {
                viewModel.syncSmsInbox(context, silentIfNoNew = false)
            }
            requestNotificationIfNeeded()
        } else {
            val activity = context as? Activity
            val canShowRationale = activity != null &&
                ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.READ_SMS)
            // When Android suppresses the popup (Restricted Settings / Don't Ask Again), guide user to App Info
            needsSmsSettingsRedirect = !canShowRationale
            showSmsPermissionDialog = true
        }
    }

    LaunchedEffect(Unit) {
        val smsGranted = hasReadSmsPermission(context)
        if (smsGranted) {
            wasReadSmsGranted = true
            showSmsPermissionDialog = false
            needsSmsSettingsRedirect = false
            viewModel.syncSmsInbox(context, silentIfNoNew = true)
            requestNotificationIfNeeded()
        } else {
            wasReadSmsGranted = false
            showSmsPermissionDialog = true
        }
    }

    LaunchedEffect(pendingOpenTransactionId, uiState.allTransactions) {
        val targetId = pendingOpenTransactionId ?: return@LaunchedEffect
        val targetTx = uiState.allTransactions.find { it.id == targetId }
        if (targetTx != null) {
            selectedTab = 0
            selectedAccountKey = null
            showAllAccounts = false
            activeTransaction = targetTx
            onConsumePendingTransactionId()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val grantedNow = hasReadSmsPermission(context)
                if (grantedNow) {
                    showSmsPermissionDialog = false
                    needsSmsSettingsRedirect = false
                    if (!wasReadSmsGranted || expectingBalanceSms) {
                        expectingBalanceSms = false
                        viewModel.syncSmsInbox(context, silentIfNoNew = false)
                    }
                    if (!wasReadSmsGranted) {
                        requestNotificationIfNeeded()
                    }
                }
                wasReadSmsGranted = grantedNow
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeStatusMessage()
    }

    val requestSmsSync = {
        if (hasReadSmsPermission(context)) {
            wasReadSmsGranted = true
            showSmsPermissionDialog = false
            needsSmsSettingsRedirect = false
            viewModel.syncSmsInbox(context, silentIfNoNew = false)
        } else if (needsSmsSettingsRedirect) {
            showSmsPermissionDialog = true
        } else {
            smsPermissionLauncher.launch(
                arrayOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS)
            )
        }
    }

    val isShowingAccountScreen = selectedAccountKey != null || showAllAccounts

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            if (selectedTab == 0 && !isShowingAccountScreen) {
                ExtendedFloatingActionButton(
                    onClick = { showAddCashSheet = true },
                    shape = RoundedCornerShape(12.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    icon = { Icon(imageVector = Icons.Rounded.Add, contentDescription = null) },
                    text = { Text(text = "Cash", fontWeight = FontWeight.Bold) }
                )
            }
        },
        bottomBar = {
            Column {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f),
                    thickness = 1.dp
                )
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = {
                            selectedTab = 0
                            selectedAccountKey = null
                            showAllAccounts = false
                        },
                        icon = { Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = "Home") },
                        label = { Text("Home", fontWeight = FontWeight.SemiBold) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = {
                            selectedTab = 1
                            selectedAccountKey = null
                            showAllAccounts = false
                        },
                        icon = { Icon(Icons.Rounded.CreditCard, contentDescription = "Cards") },
                        label = { Text("Cards", fontWeight = FontWeight.SemiBold) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = {
                            selectedTab = 2
                            selectedAccountKey = null
                            showAllAccounts = false
                        },
                        icon = { Icon(Icons.Rounded.DonutLarge, contentDescription = "Analytics") },
                        label = { Text("Analytics", fontWeight = FontWeight.SemiBold) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        val selectedAccount = selectedAccountKey?.let { key ->
            uiState.accountSummaries.find { it.accountKey == key }
        }

        when {
            selectedAccount != null -> AccountDetailScreen(
                account = selectedAccount,
                allTransactions = uiState.allTransactions,
                customCategories = uiState.customCategories,
                onBack = { selectedAccountKey = null },
                onRefreshClick = { refreshBalanceAccount = selectedAccount },
                onUpdateBalance = { newBal ->
                    viewModel.setManualAccountBalance(
                        bankName = selectedAccount.bankName,
                        accountLast4 = selectedAccount.accountLast4,
                        newBalance = newBal
                    )
                },
                onDeleteAccount = { deleteTransactions ->
                    viewModel.deleteAccount(selectedAccount, deleteTransactions)
                    selectedAccountKey = null
                },
                onTransactionClick = { activeTransaction = it },
                modifier = Modifier.padding(innerPadding)
            )

            showAllAccounts -> AllAccountsScreen(
                accounts = uiState.accountSummaries,
                totalBalance = uiState.totalAccountBalance,
                onBack = { showAllAccounts = false },
                onAccountClick = { selectedAccountKey = it.accountKey },
                onRefreshClick = requestSmsSync,
                onAccountRefreshClick = { refreshBalanceAccount = it },
                onAddAccount = viewModel::addAccount,
                onDeleteAccount = viewModel::deleteAccount,
                modifier = Modifier.padding(innerPadding)
            )

            selectedTab == 0 -> HomeScreen(
                uiState = uiState,
                onSearchQueryChange = viewModel::onSearchQueryChange,
                onTypeFilterChange = viewModel::onTypeFilterChange,
                onDateScopeChange = viewModel::onDateScopeChange,
                onCategoryFilterToggle = viewModel::onCategoryFilterToggle,
                onClearFilters = viewModel::clearFilters,
                onTransactionClick = { activeTransaction = it },
                onAccountClick = { selectedAccountKey = it.accountKey },
                onAccountRefreshClick = { refreshBalanceAccount = it },
                onViewAllAccountsClick = { showAllAccounts = true },
                onSyncSmsClick = requestSmsSync,
                isSmsPermissionGranted = wasReadSmsGranted,
                needsSmsSettingsRedirect = needsSmsSettingsRedirect,
                onAllowSmsClick = { showSmsPermissionDialog = true },
                modifier = Modifier.padding(innerPadding)
            )

            selectedTab == 1 -> CreditCardsScreen(
                uiState = uiState,
                onTransactionClick = { activeTransaction = it },
                onSyncSmsClick = requestSmsSync,
                modifier = Modifier.padding(innerPadding)
            )

            else -> AnalyticsScreen(
                uiState = uiState,
                onShiftMonth = viewModel::shiftMonth,
                onUpdateBudget = viewModel::setMonthlyBudget,
                onTransactionClick = { activeTransaction = it },
                modifier = Modifier.padding(innerPadding)
            )
        }
    }

    if (showSmsPermissionDialog && !wasReadSmsGranted) {
        SmsPermissionDialog(
            needsSettingsRedirect = needsSmsSettingsRedirect,
            onAllowClick = {
                smsPermissionLauncher.launch(
                    arrayOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS)
                )
            },
            onOpenSettingsClick = openAppSettings,
            onDismiss = { showSmsPermissionDialog = false }
        )
    }

    refreshBalanceAccount?.let { acc ->
        RefreshBalanceSheet(
            account = acc,
            onDismiss = { refreshBalanceAccount = null },
            onSyncSmsInbox = requestSmsSync,
            onEnquiryLaunched = { expectingBalanceSms = true },
            onEditBalanceClick = { manualBalanceAccount = acc }
        )
    }

    manualBalanceAccount?.let { acc ->
        EditAccountBalanceDialog(
            accountTitle = acc.displayTitle,
            currentBalance = acc.currentBalance,
            onDismiss = { manualBalanceAccount = null },
            onSave = { newBal ->
                viewModel.setManualAccountBalance(
                    bankName = acc.bankName,
                    accountLast4 = acc.accountLast4,
                    newBalance = newBal
                )
                manualBalanceAccount = null
            }
        )
    }

    activeTransaction?.let { tx ->
        TransactionDetailSheet(
            transaction = tx,
            customCategories = uiState.customCategories,
            onAddCustomCategory = viewModel::addCustomCategory,
            onDeleteCustomCategory = viewModel::deleteCustomCategory,
            onDismiss = { activeTransaction = null },
            onSave = { updated ->
                val categoryChanged = !isSameCategory(
                    tx.category,
                    tx.customCategoryName,
                    updated.category,
                    updated.customCategoryName
                )
                viewModel.updateTransaction(updated)
                activeTransaction = null

                if (categoryChanged) {
                    val matches = findSameMerchantTransactions(uiState.allTransactions, updated)
                    if (matches.isNotEmpty()) {
                        bulkCategoryPrompt = BulkCategoryPrompt(
                            merchant = updated.merchant,
                            targetCategory = updated.category,
                            targetCustomCategoryName = updated.customCategoryName,
                            targetDisplayName = updated.displayCategoryName,
                            matchingTransactions = matches
                        )
                    }
                }
            },
            onDelete = { toDelete ->
                viewModel.deleteTransaction(toDelete)
                activeTransaction = null
            }
        )
    }

    bulkCategoryPrompt?.let { prompt ->
        BulkCategoryUpdateSheet(
            prompt = prompt,
            customCategories = uiState.customCategories,
            onDismiss = { bulkCategoryPrompt = null },
            onConfirm = { selectedIds ->
                viewModel.bulkUpdateCategory(
                    ids = selectedIds,
                    category = prompt.targetCategory,
                    customCategoryName = prompt.targetCustomCategoryName,
                    displayCategoryName = prompt.targetDisplayName
                )
                bulkCategoryPrompt = null
            }
        )
    }

    if (showAddCashSheet) {
        AddCashSheet(
            customCategories = uiState.customCategories,
            onAddCustomCategory = viewModel::addCustomCategory,
            onDeleteCustomCategory = viewModel::deleteCustomCategory,
            onDismiss = { showAddCashSheet = false },
            onAdd = { amount, type, merchant, category, customName, note ->
                viewModel.addCashTransaction(amount, type, merchant, category, customName, note, context)
                showAddCashSheet = false
            }
        )
    }
}
