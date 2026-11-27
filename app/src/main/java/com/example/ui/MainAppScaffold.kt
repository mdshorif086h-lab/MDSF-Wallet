package com.example.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.LedgerTransaction
import com.example.data.SappRepository
import com.example.data.TransactionType
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.AgentCashOutDialog
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DuesScreen
import com.example.ui.screens.FundsScreen
import com.example.ui.screens.PayOtherDialog
import com.example.ui.screens.ProfilePinLockScreen
import com.example.ui.screens.ProfileSwitcherSheet
import com.example.ui.screens.QuickTransactionDialog
import com.example.ui.screens.SavingsScreen
import com.example.ui.screens.ServiceOperation
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShoppingAndProductsScreen
import com.example.ui.screens.TransactionDetailDialog
import com.example.ui.screens.TransactionsScreen
import com.example.ui.screens.TransferFundDialog
import com.example.ui.theme.LocalHisabColors

enum class AppDestination {
    DASHBOARD,
    SHOPPING,
    PRODUCTS,
    SAVINGS,
    TRANSACTIONS,
    FUNDS,
    DUES,
    ANALYTICS,
    CALCULATOR,
    SETTINGS
}

@Composable
fun MainAppScaffold(
    isDarkTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val repository = remember(appContext) { SappRepository(appContext) }

    val viewModel: HisabViewModel = viewModel(
        factory = androidx.lifecycle.viewmodel.viewModelFactory {
            addInitializer(HisabViewModel::class) {
                HisabViewModel(repository = repository)
            }
        }
    )

    val profilesState by viewModel.profilesState.collectAsStateWithLifecycle()
    val activeProfile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val unlockedProfileIds by viewModel.unlockedProfileIds.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val shoppingState by viewModel.shoppingItemsState.collectAsStateWithLifecycle()
    val savingsState by viewModel.savingsGoalsState.collectAsStateWithLifecycle()
    val fundsState by viewModel.fundsState.collectAsStateWithLifecycle()
    val duesState by viewModel.duesState.collectAsStateWithLifecycle()
    val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val hideAmounts by viewModel.hideAmounts.collectAsStateWithLifecycle()
    val showIncomeOnDashboard by viewModel.showIncomeOnDashboard.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()

    var destination by remember { mutableStateOf(AppDestination.DASHBOARD) }
    var showProfileSheet by remember { mutableStateOf(false) }
    var showQuickAddDialog by remember { mutableStateOf(false) }
    var quickAddInitialType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var quickAddInitialAmount by remember { mutableStateOf("") }
    var activeServiceOperation by remember { mutableStateOf<ServiceOperation?>(null) }
    var inspectingTx by remember { mutableStateOf<LedgerTransaction?>(null) }
    var pendingExportJson by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val json = pendingExportJson
        pendingExportJson = null
        if (uri != null && json != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(json.toByteArray(Charsets.UTF_8))
                }
                viewModel.showMessage("Backup saved successfully")
            } catch (e: Exception) {
                viewModel.showMessage(e.localizedMessage ?: "Failed to write backup file")
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val json = context.contentResolver.openInputStream(uri)
                    ?.bufferedReader(Charsets.UTF_8)
                    ?.use { it.readText() }
                if (!json.isNullOrBlank()) {
                    viewModel.importBackupJson(json)
                } else {
                    viewModel.showMessage("Selected backup file is empty")
                }
            } catch (e: Exception) {
                viewModel.showMessage(e.localizedMessage ?: "Failed to read backup file")
            }
        }
    }

    LaunchedEffect(actionMessage) {
        val msg = actionMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearMessage()
    }

    val profiles = (profilesState as? UiState.Success)?.data.orEmpty()
    val transactions = (transactionsState as? UiState.Success)?.data.orEmpty()
    val shoppingItems = (shoppingState as? UiState.Success)?.data.orEmpty()
    val savingsGoals = (savingsState as? UiState.Success)?.data.orEmpty()
    val funds = (fundsState as? UiState.Success)?.data.orEmpty()
    val dues = (duesState as? UiState.Success)?.data.orEmpty()

    if (showProfileSheet) {
        ProfileSwitcherSheet(
            profiles = profiles,
            activeProfileId = activeProfile?.id,
            unlockedProfileIds = unlockedProfileIds,
            onSelectProfile = { profile -> viewModel.selectProfile(profile.id) },
            onLockProfile = { pid -> viewModel.lockProfile(pid) },
            onDeleteProfile = { profile -> viewModel.deleteProfile(profile) },
            onCreateProfile = { name, cat, cur, pin ->
                viewModel.createProfile(name, cat, cur, pin)
            },
            onDismiss = { showProfileSheet = false }
        )
    }

    val currentProfile = activeProfile
    if (profilesState is UiState.Loading || currentProfile == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            when (val ps = profilesState) {
                is UiState.Error -> {
                    Text(
                        text = ps.message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(24.dp)
                    )
                }
                else -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            "Opening Sapp Vault...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        return
    }

    // Profile PIN lock gate
    if (currentProfile.hasPinLock && !unlockedProfileIds.contains(currentProfile.id)) {
        ProfilePinLockScreen(
            profile = currentProfile,
            onUnlockAttempt = { pin -> viewModel.unlockProfile(currentProfile, pin) },
            onSwitchProfileClick = { showProfileSheet = true }
        )
        return
    }

    if (showQuickAddDialog) {
        QuickTransactionDialog(
            currencySymbol = currentProfile.currencySymbol,
            funds = funds,
            initialType = quickAddInitialType,
            initialAmount = quickAddInitialAmount,
            onDismiss = {
                showQuickAddDialog = false
                quickAddInitialAmount = ""
            },
            onSave = { title, type, category, amount, cost, fund, note ->
                viewModel.addTransaction(title, type, category, amount, cost, fund, note)
            }
        )
    }

    inspectingTx?.let { tx ->
        TransactionDetailDialog(
            tx = tx,
            currencySymbol = currentProfile.currencySymbol,
            hideAmounts = hideAmounts,
            onDelete = { txId -> viewModel.deleteTransaction(txId) },
            onDismiss = { inspectingTx = null }
        )
    }

    when (activeServiceOperation) {
        ServiceOperation.PAY_OTHER -> PayOtherDialog(
            currencySymbol = currentProfile.currencySymbol,
            funds = funds,
            onDismiss = { activeServiceOperation = null },
            onConfirm = viewModel::recordPayOther
        )
        ServiceOperation.AGENT_CASH_OUT -> AgentCashOutDialog(
            currencySymbol = currentProfile.currencySymbol,
            funds = funds,
            onDismiss = { activeServiceOperation = null },
            onConfirm = viewModel::recordAgentCashOut
        )
        ServiceOperation.TRANSFER -> TransferFundDialog(
            currencySymbol = currentProfile.currencySymbol,
            funds = funds,
            onDismiss = { activeServiceOperation = null },
            onConfirm = viewModel::recordFundTransfer
        )
        null -> Unit
    }

    val showBottomBar = destination == AppDestination.DASHBOARD || destination == AppDestination.SETTINGS

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                VaultBottomBar(
                    selectedDestination = destination,
                    cartCount = metrics.cartItemCount,
                    onSelectDestination = { destination = it },
                    onOpenShoppingCart = { destination = AppDestination.SHOPPING }
                )
            }
        }
    ) { innerPadding ->
        Crossfade(targetState = destination, label = "screen_crossfade") { screen ->
            when (screen) {
                AppDestination.DASHBOARD -> DashboardScreen(
                    activeProfile = currentProfile,
                    metrics = metrics,
                    recentTransactions = transactions,
                    hideAmounts = hideAmounts,
                    showIncomeShortcut = showIncomeOnDashboard,
                    onToggleHideAmounts = viewModel::toggleHideAmounts,
                    onOpenProfileSwitcher = { showProfileSheet = true },
                    onNavigate = { destination = it },
                    onOpenQuickAdd = { txType ->
                        quickAddInitialType = txType
                        quickAddInitialAmount = ""
                        showQuickAddDialog = true
                    },
                    onOpenServiceOperation = { op -> activeServiceOperation = op },
                    onInspectTransaction = { inspectingTx = it },
                    contentPadding = innerPadding
                )
                AppDestination.SHOPPING -> ShoppingAndProductsScreen(
                    initialTab = 0,
                    items = shoppingItems,
                    funds = funds,
                    currencySymbol = currentProfile.currencySymbol,
                    hideAmounts = hideAmounts,
                    onAddItem = viewModel::addShoppingOrProductItem,
                    onUpdateItem = viewModel::updateShoppingItem,
                    onDeleteItem = viewModel::deleteShoppingItem,
                    onCheckoutCart = viewModel::checkoutCart,
                    onBack = { destination = AppDestination.DASHBOARD }
                )
                AppDestination.PRODUCTS -> ShoppingAndProductsScreen(
                    initialTab = 1,
                    items = shoppingItems,
                    funds = funds,
                    currencySymbol = currentProfile.currencySymbol,
                    hideAmounts = hideAmounts,
                    onAddItem = viewModel::addShoppingOrProductItem,
                    onUpdateItem = viewModel::updateShoppingItem,
                    onDeleteItem = viewModel::deleteShoppingItem,
                    onCheckoutCart = viewModel::checkoutCart,
                    onBack = { destination = AppDestination.DASHBOARD }
                )
                AppDestination.SAVINGS -> SavingsScreen(
                    goals = savingsGoals,
                    funds = funds,
                    currencySymbol = currentProfile.currencySymbol,
                    hideAmounts = hideAmounts,
                    onCreateGoal = viewModel::createSavingsGoal,
                    onRecordMovement = viewModel::recordSavingsMovement,
                    onDeleteGoal = viewModel::deleteSavingsGoal,
                    onBack = { destination = AppDestination.DASHBOARD }
                )
                AppDestination.TRANSACTIONS -> TransactionsScreen(
                    transactions = transactions,
                    currencySymbol = currentProfile.currencySymbol,
                    hideAmounts = hideAmounts,
                    onOpenQuickAdd = { showQuickAddDialog = true },
                    onInspectTransaction = { inspectingTx = it },
                    onBack = { destination = AppDestination.DASHBOARD }
                )
                AppDestination.FUNDS -> FundsScreen(
                    funds = funds,
                    currencySymbol = currentProfile.currencySymbol,
                    hideAmounts = hideAmounts,
                    onSaveFund = viewModel::saveFundAccount,
                    onDeleteFund = viewModel::deleteFundAccount,
                    onBack = { destination = AppDestination.DASHBOARD }
                )
                AppDestination.DUES -> DuesScreen(
                    dues = dues,
                    funds = funds,
                    currencySymbol = currentProfile.currencySymbol,
                    hideAmounts = hideAmounts,
                    onAddDue = viewModel::addDueRecord,
                    onSettleDue = viewModel::settleDueRecord,
                    onDeleteDue = viewModel::deleteDueRecord,
                    onBack = { destination = AppDestination.DASHBOARD }
                )
                AppDestination.ANALYTICS -> AnalyticsScreen(
                    transactions = transactions,
                    currencySymbol = currentProfile.currencySymbol,
                    hideAmounts = hideAmounts,
                    onBack = { destination = AppDestination.DASHBOARD }
                )
                AppDestination.CALCULATOR -> CalculatorScreen(
                    currencySymbol = currentProfile.currencySymbol,
                    canSaveToLedger = true,
                    onSaveToLedger = { calculatedValue ->
                        quickAddInitialType = TransactionType.EXPENSE
                        quickAddInitialAmount = if (calculatedValue % 1.0 == 0.0) {
                            calculatedValue.toLong().toString()
                        } else {
                            calculatedValue.toString()
                        }
                        showQuickAddDialog = true
                    },
                    onBack = { destination = AppDestination.DASHBOARD }
                )
                AppDestination.SETTINGS -> SettingsScreen(
                    activeProfile = currentProfile,
                    transactions = transactions,
                    isDarkTheme = isDarkTheme,
                    showIncomeOnDashboard = showIncomeOnDashboard,
                    onToggleTheme = onToggleTheme,
                    onToggleIncomeOnDashboard = viewModel::setShowIncomeOnDashboard,
                    onOpenIncomeEntry = {
                        quickAddInitialType = TransactionType.INCOME
                        quickAddInitialAmount = ""
                        showQuickAddDialog = true
                    },
                    onUpdateProfileSecurity = viewModel::updateActiveProfileSecurity,
                    onLockNow = { pid ->
                        viewModel.lockProfile(pid)
                        destination = AppDestination.DASHBOARD
                    },
                    onDeleteActiveProfile = {
                        viewModel.deleteProfile(currentProfile)
                        destination = AppDestination.DASHBOARD
                    },
                    onExportBackup = {
                        viewModel.prepareBackupExport { json ->
                            pendingExportJson = json
                            exportBackupLauncher.launch("sapp_hisab_backup_${System.currentTimeMillis()}.json")
                        }
                    },
                    onImportBackup = {
                        importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    },
                    contentPadding = innerPadding
                )
            }
        }
    }
}

@Composable
private fun VaultBottomBar(
    selectedDestination: AppDestination,
    cartCount: Int,
    onSelectDestination: (AppDestination) -> Unit,
    onOpenShoppingCart: () -> Unit
) {
    val hisabColors = LocalHisabColors.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, hisabColors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(68.dp)
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavItem(
                    label = "Dashboard",
                    icon = Icons.Rounded.Dashboard,
                    selected = selectedDestination == AppDestination.DASHBOARD,
                    onClick = { onSelectDestination(AppDestination.DASHBOARD) },
                    modifier = Modifier.testTag("nav_dashboard")
                )

                // Center Elevated Shopping Cart FAB
                Box(
                    modifier = Modifier
                        .offset(y = (-14).dp)
                        .size(58.dp)
                        .shadow(10.dp, RoundedCornerShape(18.dp))
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable(onClick = onOpenShoppingCart)
                        .testTag("nav_cart_fab"),
                    contentAlignment = Alignment.Center
                ) {
                    if (cartCount > 0) {
                        BadgedBox(
                            badge = {
                                Badge(
                                    containerColor = hisabColors.savings,
                                    contentColor = Color.Black
                                ) {
                                    Text("$cartCount")
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ShoppingCart,
                                contentDescription = "Shopping Cart",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.ShoppingCart,
                            contentDescription = "Shopping Cart",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                BottomNavItem(
                    label = "Settings",
                    icon = Icons.Rounded.Settings,
                    selected = selectedDestination == AppDestination.SETTINGS,
                    onClick = { onSelectDestination(AppDestination.SETTINGS) },
                    modifier = Modifier.testTag("nav_settings")
                )
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint
        )
    }
}
