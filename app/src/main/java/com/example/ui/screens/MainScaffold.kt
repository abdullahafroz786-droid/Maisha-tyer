package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppPermission
import com.example.model.BusinessTransaction
import com.example.model.CostingMethod
import com.example.model.MainNavTab
import com.example.model.SecondaryScreen
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.PermissionDeniedCard
import com.example.ui.components.PrintPreviewDialog
import com.example.viewmodel.BusinessViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScaffold(
    viewModel: BusinessViewModel,
    onSignOutOrExit: () -> Unit
) {
    val snapshot by viewModel.snapshot.collectAsStateWithLifecycle()
    val metrics by viewModel.metrics.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()
    val activeRole by viewModel.activeRole.collectAsStateWithLifecycle()
    val saleCart by viewModel.saleCart.collectAsStateWithLifecycle()
    val purchaseCart by viewModel.purchaseCart.collectAsStateWithLifecycle()
    val lastCreatedTx by viewModel.lastCreatedTx.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(MainNavTab.DASHBOARD) }
    var secondaryScreen by remember { mutableStateOf(SecondaryScreen.NONE) }
    var lowStockFilter by remember { mutableStateOf(false) }
    var previewTx by remember { mutableStateOf<BusinessTransaction?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(feedback) {
        feedback?.let {
            snackbarHostState.showSnackbar(it.text)
            viewModel.clearFeedback()
        }
    }

    LaunchedEffect(lastCreatedTx) {
        lastCreatedTx?.let {
            previewTx = it
            viewModel.clearLastCreatedTx()
        }
    }

    BackHandler(enabled = secondaryScreen != SecondaryScreen.NONE) {
        secondaryScreen = SecondaryScreen.NONE
    }

    val topTitle = if (secondaryScreen != SecondaryScreen.NONE) {
        secondaryScreen.titleBn
    } else {
        when (currentTab) {
            MainNavTab.DASHBOARD -> snapshot.settings.businessName
            else -> currentTab.labelBn
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    MainNavTab.entries.forEach { tab ->
                        val selected = secondaryScreen == SecondaryScreen.NONE && currentTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = {
                                secondaryScreen = SecondaryScreen.NONE
                                lowStockFilter = false
                                currentTab = tab
                            },
                            icon = { Icon(tabIcon(tab, selected), contentDescription = tab.labelBn) },
                            label = { Text(tab.labelBn, maxLines = 1) }
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    Column {
                        TopAppBar(
                            title = {
                                Text(
                                    text = topTitle,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            navigationIcon = {
                                if (secondaryScreen != SecondaryScreen.NONE) {
                                    IconButton(onClick = { secondaryScreen = SecondaryScreen.NONE }) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "পিছনে যান")
                                    }
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                titleContentColor = MaterialTheme.colorScheme.primary
                            )
                        )
                        if (viewModel.isDemoMode) {
                            DemoModeBanner(onReset = { viewModel.resetDemoData() })
                        }
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar {
                            MainNavTab.entries.forEach { tab ->
                                val selected = secondaryScreen == SecondaryScreen.NONE && currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        secondaryScreen = SecondaryScreen.NONE
                                        lowStockFilter = false
                                        currentTab = tab
                                    },
                                    icon = { Icon(tabIcon(tab, selected), contentDescription = tab.labelBn) },
                                    label = { Text(tab.labelBn, maxLines = 1) }
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isLoading && snapshot.products.isEmpty()) {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    } else if (secondaryScreen != SecondaryScreen.NONE) {
                        when (secondaryScreen) {
                            SecondaryScreen.PURCHASES -> if (viewModel.hasPermission(AppPermission.PURCHASES)) {
                                TransactionBuilderScreen(
                                    isPurchase = true,
                                    products = snapshot.products,
                                    parties = snapshot.parties,
                                    cart = purchaseCart,
                                    onAddToCart = viewModel::addToPurchaseCart,
                                    onUpdateLine = viewModel::updatePurchaseCartLine,
                                    onClearCart = viewModel::clearPurchaseCart,
                                    onSubmit = viewModel::submitPurchase
                                )
                            } else PermissionDeniedCard(SecondaryScreen.PURCHASES.titleBn)

                            SecondaryScreen.ACCOUNTS -> if (viewModel.hasPermission(AppPermission.ACCOUNTS)) {
                                AccountsScreen(
                                    parties = snapshot.parties,
                                    payments = snapshot.payments,
                                    onSaveParty = viewModel::saveParty,
                                    onRecordPayment = viewModel::recordPayment
                                )
                            } else PermissionDeniedCard(SecondaryScreen.ACCOUNTS.titleBn)

                            SecondaryScreen.INVOICES -> InvoicesArchiveScreen(
                                transactions = snapshot.transactions,
                                onPrintClick = { previewTx = it },
                                onReturnClick = { viewModel.submitReturn(it, "অ্যাপ থেকে ফেরত") }
                            )

                            SecondaryScreen.REPORTS -> if (viewModel.hasPermission(AppPermission.REPORTS)) {
                                ReportsScreen(
                                    metrics = metrics,
                                    costingMethod = CostingMethod.safeValueOf(snapshot.settings.costingMethod)
                                )
                            } else PermissionDeniedCard(SecondaryScreen.REPORTS.titleBn)

                            SecondaryScreen.EMPLOYEES -> if (viewModel.hasPermission(AppPermission.EMPLOYEES)) {
                                EmployeesScreen(
                                    employees = snapshot.employees,
                                    onSaveEmployee = viewModel::saveEmployee
                                )
                            } else PermissionDeniedCard(SecondaryScreen.EMPLOYEES.titleBn)

                            SecondaryScreen.SETTINGS -> if (viewModel.hasPermission(AppPermission.SETTINGS)) {
                                SettingsBackupScreen(
                                    snapshot = snapshot,
                                    isDemoMode = viewModel.isDemoMode,
                                    onSaveSettings = viewModel::updateSettings
                                )
                            } else PermissionDeniedCard(SecondaryScreen.SETTINGS.titleBn)

                            SecondaryScreen.AUDIT_LOGS -> if (viewModel.hasPermission(AppPermission.AUDIT_LOGS)) {
                                AuditLogsScreen(logs = snapshot.auditLogs)
                            } else PermissionDeniedCard(SecondaryScreen.AUDIT_LOGS.titleBn)

                            SecondaryScreen.DEPLOY_GUIDE -> DeployGuideScreen()
                            SecondaryScreen.NONE -> Unit
                        }
                    } else {
                        when (currentTab) {
                            MainNavTab.DASHBOARD -> DashboardScreen(
                                snapshot = snapshot,
                                metrics = metrics,
                                onQuickSale = { currentTab = MainNavTab.SALES },
                                onQuickPurchase = { secondaryScreen = SecondaryScreen.PURCHASES },
                                onOpenAccounts = { secondaryScreen = SecondaryScreen.ACCOUNTS },
                                onOpenReports = { secondaryScreen = SecondaryScreen.REPORTS },
                                onOpenLowStock = {
                                    lowStockFilter = true
                                    currentTab = MainNavTab.PRODUCTS
                                },
                                onTransactionClick = { previewTx = it }
                            )

                            MainNavTab.PRODUCTS -> if (viewModel.hasPermission(AppPermission.PRODUCTS)) {
                                ProductsScreen(
                                    products = snapshot.products,
                                    suppliers = snapshot.parties,
                                    unitCostMap = metrics.unitCostMap,
                                    lowStockOnlyInitial = lowStockFilter,
                                    onSaveProduct = viewModel::saveProduct,
                                    onAddToSale = { p ->
                                        viewModel.addToSaleCart(p)
                                        currentTab = MainNavTab.SALES
                                    }
                                )
                            } else PermissionDeniedCard(MainNavTab.PRODUCTS.labelBn)

                            MainNavTab.SALES -> if (viewModel.hasPermission(AppPermission.SALES)) {
                                TransactionBuilderScreen(
                                    isPurchase = false,
                                    products = snapshot.products,
                                    parties = snapshot.parties,
                                    cart = saleCart,
                                    onAddToCart = viewModel::addToSaleCart,
                                    onUpdateLine = viewModel::updateSaleCartLine,
                                    onClearCart = viewModel::clearSaleCart,
                                    onSubmit = viewModel::submitSale
                                )
                            } else PermissionDeniedCard(MainNavTab.SALES.labelBn)

                            MainNavTab.FINANCE -> if (viewModel.hasPermission(AppPermission.FINANCE)) {
                                FinanceScreen(
                                    expenses = snapshot.expenses,
                                    metrics = metrics,
                                    onAddExpense = viewModel::addExpense,
                                    onOpenReports = { secondaryScreen = SecondaryScreen.REPORTS }
                                )
                            } else PermissionDeniedCard(MainNavTab.FINANCE.labelBn)

                            MainNavTab.MORE -> MoreHubScreen(
                                isDemoMode = viewModel.isDemoMode,
                                activeRole = activeRole,
                                onOpenSecondary = { secondaryScreen = it },
                                onSwitchRolePreview = viewModel::switchRolePreview,
                                onSignOutOrExit = onSignOutOrExit
                            )
                        }
                    }
                }
            }
        }
    }

    previewTx?.let { tx ->
        PrintPreviewDialog(
            transaction = tx,
            settings = snapshot.settings,
            onDismiss = { previewTx = null }
        )
    }
}

private fun tabIcon(tab: MainNavTab, selected: Boolean): ImageVector = when (tab) {
    MainNavTab.DASHBOARD -> if (selected) Icons.Filled.Dashboard else Icons.Outlined.Dashboard
    MainNavTab.PRODUCTS -> if (selected) Icons.Filled.Inventory2 else Icons.Outlined.Inventory2
    MainNavTab.SALES -> if (selected) Icons.Filled.PointOfSale else Icons.Outlined.PointOfSale
    MainNavTab.FINANCE -> if (selected) Icons.Filled.AccountBalanceWallet else Icons.Outlined.AccountBalanceWallet
    MainNavTab.MORE -> if (selected) Icons.Filled.Menu else Icons.Outlined.Menu
}
