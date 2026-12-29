package com.rupeetrack.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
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

private fun hasReadSmsPermission(context: android.content.Context): Boolean {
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
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            if (selectedTab == 0) {
                FloatingActionButton(
                    onClick = { showAddCashSheet = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add cash transaction"
                    )
                }
            }
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Rounded.ReceiptLong, contentDescription = "Home") },
                    label = { Text("Home") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Rounded.DonutLarge, contentDescription = "Analytics") },
                    label = { Text("Analytics") }
                )
            }
        }
    ) { innerPadding ->
        when (selectedTab) {
            0 -> HomeScreen(
                uiState = uiState,
                onSearchQueryChange = viewModel::onSearchQueryChange,
                onTypeFilterChange = viewModel::onTypeFilterChange,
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
                modifier = Modifier.padding(innerPadding)
            )
        }
    }

    activeTransaction?.let { tx ->
        TransactionDetailSheet(
            transaction = tx,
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
            onDismiss = { showAddCashSheet = false },
            onAdd = { amount, type, merchant, category, note ->
                viewModel.addCashTransaction(amount, type, merchant, category, note)
                showAddCashSheet = false
            }
        )
    }
}
