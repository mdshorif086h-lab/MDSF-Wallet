package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AccountProfile
import com.example.data.LedgerTransaction
import com.example.data.SecurityUtils
import com.example.data.TransactionType
import com.example.ui.AppDestination
import com.example.ui.DashboardMetrics
import com.example.ui.theme.LocalHisabColors

@Composable
fun DashboardScreen(
    activeProfile: AccountProfile,
    metrics: DashboardMetrics,
    recentTransactions: List<LedgerTransaction>,
    hideAmounts: Boolean,
    showIncomeShortcut: Boolean,
    onToggleHideAmounts: () -> Unit,
    onOpenProfileSwitcher: () -> Unit,
    onNavigate: (AppDestination) -> Unit,
    onOpenQuickAdd: (TransactionType) -> Unit,
    onOpenServiceOperation: (ServiceOperation) -> Unit,
    onInspectTransaction: (LedgerTransaction) -> Unit,
    contentPadding: PaddingValues
) {
    var expandedMetrics by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    val hisabColors = LocalHisabColors.current
    val currency = activeProfile.currencySymbol

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = { Text("Sapp • Hisab Guide") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "• Tap your profile name at the top to switch or create separate Personal, Shop, or Family profiles with optional 4-digit PIN locks.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "• All transactions, shopping carts, savings goals, funds, and dues are stored 100% offline on your device for instant speed and privacy.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "• Export or restore full JSON backups anytime from Settings, and tap the eye icon to hide or reveal amounts.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showHelpDialog = false }) { Text("Got it") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Top Profile Switcher Header (matching screenshot layout)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(MaterialTheme.shapes.medium)
                        .clickable(onClick = onOpenProfileSwitcher)
                        .padding(vertical = 4.dp)
                        .testTag("profile_switcher_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(3.dp)
                            .clip(CircleShape)
                            .background(hisabColors.surfaceElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = activeProfile.name.take(1).uppercase(),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = activeProfile.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Switch Profile",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                text = activeProfile.categoryEnum.label,
                                containerColor = hisabColors.surfaceElevated,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (activeProfile.hasPinLock) {
                                StatusPill(
                                    text = "PIN",
                                    icon = Icons.Rounded.Lock,
                                    containerColor = hisabColors.violetContainer,
                                    contentColor = hisabColors.violet
                                )
                            }
                            StatusPill(
                                text = "Offline Safe",
                                icon = Icons.Rounded.VerifiedUser,
                                containerColor = hisabColors.profitContainer,
                                contentColor = hisabColors.profit
                            )
                        }
                    }
                }

                IconButton(
                    onClick = { showHelpDialog = true },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                        contentDescription = "Help",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 2. Hero Summary Card (Today's Revenue / Balance + Margin Ring + 3 Metrics)
        item {
            val animatedProgress by animateFloatAsState(
                targetValue = metrics.marginPercent / 100f,
                animationSpec = tween(durationMillis = 550),
                label = "margin_ring"
            )
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, hisabColors.cardBorder),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Today's Inflow",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                IconButton(
                                    onClick = onToggleHideAmounts,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("toggle_privacy_button")
                                ) {
                                    Icon(
                                        imageVector = if (hideAmounts) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (hideAmounts) "Show amounts" else "Hide amounts",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = SecurityUtils.formatMoney(metrics.todayRevenue, currency, hideAmounts),
                                style = MaterialTheme.typography.displaySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        // Margin / Net Ratio Ring
                        Box(
                            modifier = Modifier.size(84.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val trackColor = hisabColors.surfaceElevated
                            val ringColor = MaterialTheme.colorScheme.primary
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = 8.dp.toPx()
                                drawArc(
                                    color = trackColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = stroke)
                                )
                                drawArc(
                                    color = ringColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f * animatedProgress,
                                    useCenter = false,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${metrics.marginPercent}%",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Margin",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // 3-Column Metrics Strip
                    Surface(
                        color = hisabColors.surfaceElevated,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp, horizontal = 10.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HeroMetricItem(
                                icon = Icons.Rounded.ArrowUpward,
                                tint = hisabColors.profit,
                                container = hisabColors.profitContainer,
                                value = SecurityUtils.formatMoney(metrics.todayProfit, currency, hideAmounts),
                                label = "Net Profit",
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(38.dp)
                                    .background(hisabColors.cardBorder)
                            )
                            HeroMetricItem(
                                icon = Icons.Rounded.ArrowDownward,
                                tint = hisabColors.expense,
                                container = hisabColors.expenseContainer,
                                value = SecurityUtils.formatMoney(metrics.todaySpending, currency, hideAmounts),
                                label = "Spending",
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(38.dp)
                                    .background(hisabColors.cardBorder)
                            )
                            HeroMetricItem(
                                icon = Icons.Rounded.ShoppingBag,
                                tint = MaterialTheme.colorScheme.primary,
                                container = MaterialTheme.colorScheme.primaryContainer,
                                value = "${metrics.todayCount}",
                                label = "Entries",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    AnimatedVisibility(visible = expandedMetrics) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            HorizontalDivider(color = hisabColors.cardBorder)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "Total Funds Balance",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    SecurityUtils.formatMoney(metrics.totalFundsBalance, currency, hideAmounts),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "Savings Vault Total",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    SecurityUtils.formatMoney(metrics.totalSavings, currency, hideAmounts),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = hisabColors.savings
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "Due Receivable / Payable",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "${SecurityUtils.formatMoney(metrics.totalReceivable, currency, hideAmounts)} / ${SecurityUtils.formatMoney(metrics.totalPayable, currency, hideAmounts)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = hisabColors.info
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .clickable { expandedMetrics = !expandedMetrics }
                            .padding(vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (expandedMetrics) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = "Toggle balance overview",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 2b. Fast Quick-Hisab Action Bar (- Expense, Calculator, and optional + Income from Settings)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (showIncomeShortcut) {
                    QuickActionPill(
                        label = "+ Income",
                        icon = Icons.Rounded.ArrowDownward,
                        tint = hisabColors.profit,
                        container = hisabColors.profitContainer,
                        onClick = { onOpenQuickAdd(TransactionType.INCOME) },
                        modifier = Modifier.weight(1f)
                    )
                }
                QuickActionPill(
                    label = "- Expense",
                    icon = Icons.Rounded.ArrowUpward,
                    tint = hisabColors.expense,
                    container = hisabColors.expenseContainer,
                    onClick = { onOpenQuickAdd(TransactionType.EXPENSE) },
                    modifier = Modifier.weight(1f)
                )
                QuickActionPill(
                    label = "Calculator",
                    icon = Icons.Rounded.Calculate,
                    tint = MaterialTheme.colorScheme.primary,
                    container = MaterialTheme.colorScheme.primaryContainer,
                    onClick = { onNavigate(AppDestination.CALCULATOR) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 3. Offline Safe & Cloud Backup Pager Banner (matching screenshot banner)
        item {
            val pagerState = rememberPagerState(pageCount = { 2 })
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HorizontalPager(
                    state = pagerState,
                    pageSpacing = 12.dp,
                    modifier = Modifier.fillMaxWidth()
                ) { page ->
                    val isFirst = page == 0
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (isFirst) onNavigate(AppDestination.SETTINGS) else onOpenProfileSwitcher()
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                            MaterialTheme.colorScheme.surface
                                        )
                                    )
                                )
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isFirst) Icons.Rounded.Storage else Icons.Rounded.Security,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isFirst) "Fast Offline Vault & Backup" else "Multi-Profile PIN Shield",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isFirst) {
                                        "All entries stay fast & safe offline on your device. Export JSON backups in Settings."
                                    } else {
                                        "Protect Shop, Personal, or Family ledgers with independent 4-digit PINs."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(2) { idx ->
                        val active = pagerState.currentPage == idx
                        Box(
                            modifier = Modifier
                                .width(if (active) 16.dp else 6.dp)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else hisabColors.cardBorder
                                )
                        )
                    }
                }
            }
        }

        // 4. Management & All Services Grid (matching screenshot)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "All Services",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )

                val services = listOf(
                    ServiceTileData("Shopping", Icons.Rounded.ShoppingCart, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, AppDestination.SHOPPING, null, "service_shopping"),
                    ServiceTileData("Savings", Icons.Rounded.Savings, hisabColors.savings, hisabColors.savingsContainer, AppDestination.SAVINGS, null, "service_savings"),
                    ServiceTileData("Transactions", Icons.AutoMirrored.Rounded.ReceiptLong, hisabColors.info, hisabColors.infoContainer, AppDestination.TRANSACTIONS, null, "service_transactions"),
                    ServiceTileData("Products", Icons.Rounded.Inventory2, hisabColors.violet, hisabColors.violetContainer, AppDestination.PRODUCTS, null, "service_products"),
                    ServiceTileData("Manage Funds", Icons.Rounded.AccountBalance, hisabColors.profit, hisabColors.profitContainer, AppDestination.FUNDS, null, "service_funds"),
                    ServiceTileData("Due / Baki", Icons.Rounded.People, hisabColors.expense, hisabColors.expenseContainer, AppDestination.DUES, null, "service_dues"),
                    ServiceTileData("Pay Other", Icons.Rounded.Payments, hisabColors.expense, hisabColors.expenseContainer, null, ServiceOperation.PAY_OTHER, "service_pay_other"),
                    ServiceTileData("Agent Cash Out", Icons.Rounded.Storefront, hisabColors.savings, hisabColors.savingsContainer, null, ServiceOperation.AGENT_CASH_OUT, "service_agent_cash_out"),
                    ServiceTileData("Transfer", Icons.Rounded.SwapHoriz, hisabColors.info, hisabColors.infoContainer, null, ServiceOperation.TRANSFER, "service_transfer"),
                    ServiceTileData("Analytics", Icons.Rounded.Analytics, hisabColors.violet, hisabColors.violetContainer, AppDestination.ANALYTICS, null, "service_analytics"),
                    ServiceTileData("Calculator", Icons.Rounded.Calculate, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, AppDestination.CALCULATOR, null, "service_calculator")
                )

                services.chunked(4).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { item ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(MaterialTheme.shapes.medium)
                                    .clickable {
                                        when {
                                            item.destination != null -> onNavigate(item.destination)
                                            item.operation != null -> onOpenServiceOperation(item.operation)
                                            else -> onOpenQuickAdd(TransactionType.EXPENSE)
                                        }
                                    }
                                    .padding(vertical = 6.dp)
                                    .testTag(item.tag),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(item.container),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.title,
                                        tint = item.tint,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                        if (rowItems.size < 4) {
                            repeat(4 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // 5. Recent Transactions Details Preview
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Transactions",
                    style = MaterialTheme.typography.titleLarge
                )
                TextButton(onClick = { onNavigate(AppDestination.TRANSACTIONS) }) {
                    Text("View All")
                }
            }
        }

        if (recentTransactions.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, hisabColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "No transactions yet in ${activeProfile.name}",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Tap Quick Add or the Cart button below to record your first entry.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(recentTransactions.take(6), key = { it.id }) { tx ->
                TransactionRowCard(
                    tx = tx,
                    currencySymbol = currency,
                    hideAmounts = hideAmounts,
                    onClick = { onInspectTransaction(tx) }
                )
            }
        }
    }
}

private data class ServiceTileData(
    val title: String,
    val icon: ImageVector,
    val tint: Color,
    val container: Color,
    val destination: AppDestination?,
    val operation: ServiceOperation?,
    val tag: String
)

@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    icon: ImageVector? = null
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor
            )
        }
    }
}

@Composable
private fun HeroMetricItem(
    icon: ImageVector,
    tint: Color,
    container: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(container),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun TransactionRowCard(
    tx: LedgerTransaction,
    currencySymbol: String,
    hideAmounts: Boolean,
    onClick: () -> Unit
) {
    val hisabColors = LocalHisabColors.current
    val isCredit = tx.typeEnum.isCredit
    val accent = if (isCredit) hisabColors.profit else hisabColors.expense
    val container = if (isCredit) hisabColors.profitContainer else hisabColors.expenseContainer

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, hisabColors.cardBorder),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(container),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isCredit) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                    contentDescription = tx.typeEnum.label,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${tx.typeEnum.label} • ${tx.fundName} • ${SecurityUtils.formatDateTime(tx.occurredAtMillis)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "${if (isCredit) "+" else "-"}${SecurityUtils.formatMoney(tx.amount, currencySymbol, hideAmounts)}",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
        }
    }
}

@Composable
private fun QuickActionPill(
    label: String,
    icon: ImageVector,
    tint: Color,
    container: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = container,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
            .height(48.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
