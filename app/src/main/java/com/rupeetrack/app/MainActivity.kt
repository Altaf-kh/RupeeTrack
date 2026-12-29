package com.rupeetrack.app

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material3.ExtendedFloatingActionButton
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
import com.rupeetrack.app.data.local.TransactionEntity
import com.rupeetrack.app.ui.MainViewModel
import com.rupeetrack.app.ui.analytics.AnalyticsScreen
import com.rupeetrack.app.ui.components.AddCashSheet
import com.rupeetrack.app.ui.components.TransactionDetailSheet
import com.rupeetrack.app.ui.home.HomeScreen
import com.rupeetrack.app.ui.theme.RupeeTrackTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as RupeeTrackApp

        setContent {
            RupeeTrackTheme {
                val vm: MainViewModel = viewModel(factory = MainViewModel.Factory(app.repository))
                RupeeTrackRoot(viewModel = vm)
            }
        }
    }
}

private fun hasReadSmsPermission(context: Context): Boolean {
    return ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.READ_SMS
    ) == PackageManager.PERMISSION_GRANTED
}

@Composable
private fun RupeeTrackRoot(viewModel: MainViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTab by remember { mutableIntStateOf(0) }
    var activeTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var showAddCashSheet by remember { mutableStateOf(false) }
    var wasReadSmsGranted by remember { mutableStateOf(hasReadSmsPermission(context)) }
    var hasRequestedOnLaunch by remember { mutableStateOf(false) }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val readGranted = grants[Manifest.permission.READ_SMS] == true
        wasReadSmsGranted = readGranted
        if (readGranted) {
            viewModel.syncSmsInbox(context, silentIfNoNew = false)
        }
    }

    // On first open: auto-sync all SMS if allowed, otherwise request SMS permission right away
    LaunchedEffect(Unit) {
        if (hasReadSmsPermission(context)) {
            wasReadSmsGranted = true
            viewModel.syncSmsInbox(context, silentIfNoNew = true)
        } else if (!hasRequestedOnLaunch) {
            hasRequestedOnLaunch = true
            smsPermissionLauncher.launch(
                arrayOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS)
            )
        }
    }

    // If user goes to Settings -> Allow restricted settings -> SMS -> Allow and comes back,
    // immediately read all SMS from inbox on resume
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val grantedNow = hasReadSmsPermission(context)
                if (grantedNow && !wasReadSmsGranted) {
                    viewModel.syncSmsInbox(context, silentIfNoNew = false)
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
            viewModel.syncSmsInbox(context, silentIfNoNew = false)
        } else {
            smsPermissionLauncher.launch(
                arrayOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS)
            )
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            if (selectedTab == 0) {
                ExtendedFloatingActionButton(
                    onClick = { showAddCashSheet = true },
                    shape = RoundedCornerShape(12.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null
                        )
                    },
                    text = {
                        Text(
                            text = "Cash",
                            fontWeight = FontWeight.Bold
                        )
                    }
                )
            }
        },
        bottomBar = {
            androidx.compose.foundation.layout.Column {
                androidx.compose.material3.HorizontalDivider(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f),
                    thickness = 1.dp
                )
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = {
                            Icon(
                                Icons.AutoMirrored.Rounded.ReceiptLong,
                                contentDescription = "Home"
                            )
                        },
                        label = { Text("Home", fontWeight = FontWeight.SemiBold) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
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
        when (selectedTab) {
            0 -> HomeScreen(
                uiState = uiState,
                onSearchQueryChange = viewModel::onSearchQueryChange,
                onTypeFilterChange = viewModel::onTypeFilterChange,
                onDateScopeChange = viewModel::onDateScopeChange,
                onCategoryFilterToggle = viewModel::onCategoryFilterToggle,
                onClearFilters = viewModel::clearFilters,
                onTransactionClick = { activeTransaction = it },
                onSyncSmsClick = requestSmsSync,
                modifier = Modifier.padding(innerPadding)
            )

            1 -> AnalyticsScreen(
                uiState = uiState,
                onShiftMonth = viewModel::shiftMonth,
                onUpdateBudget = viewModel::setMonthlyBudget,
                onTransactionClick = { activeTransaction = it },
                modifier = Modifier.padding(innerPadding)
            )
        }
    }

    activeTransaction?.let { tx ->
        TransactionDetailSheet(
            transaction = tx,
            customCategories = uiState.customCategories,
            onAddCustomCategory = viewModel::addCustomCategory,
            onDeleteCustomCategory = viewModel::deleteCustomCategory,
            onDismiss = { activeTransaction = null },
            onSave = { updated ->
                viewModel.updateTransaction(updated)
                activeTransaction = null
            },
            onDelete = { toDelete ->
                viewModel.deleteTransaction(toDelete)
                activeTransaction = null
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
                viewModel.addCashTransaction(amount, type, merchant, category, customName, note)
                showAddCashSheet = false
            }
        )
    }
}
