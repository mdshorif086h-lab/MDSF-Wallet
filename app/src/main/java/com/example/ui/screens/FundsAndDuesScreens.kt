package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.DueRecord
import com.example.data.DueType
import com.example.data.FundAccount
import com.example.data.FundType
import com.example.data.SecurityUtils
import com.example.ui.theme.LocalHisabColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FundsScreen(
    funds: List<FundAccount>,
    currencySymbol: String,
    hideAmounts: Boolean,
    onSaveFund: (FundAccount?, String, FundType, Double) -> Unit,
    onDeleteFund: (Long) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var editingFund by remember { mutableStateOf<FundAccount?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    val hisabColors = LocalHisabColors.current
    val totalBalance = remember(funds) { funds.sumOf { it.balance } }

    if (showCreateDialog || editingFund != null) {
        val target = editingFund
        var name by remember(target) { mutableStateOf(target?.name ?: "") }
        var fundType by remember(target) { mutableStateOf(target?.fundTypeEnum ?: FundType.CASH) }
        var balanceText by remember(target) {
            mutableStateOf(if (target != null) target.balance.toString() else "0")
        }

        AlertDialog(
            onDismissRequest = {
                showCreateDialog = false
                editingFund = null
            },
            title = { Text(if (target == null) "Add Wallet / Fund" else "Update ${target.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { if (it.length <= 40) name = it },
                        label = { Text("Account Name (e.g., Cash, bKash, Bank)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FundType.entries.forEach { ft ->
                            FilterChip(
                                selected = fundType == ft,
                                onClick = { fundType = ft },
                                label = { Text(ft.label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = balanceText,
                        onValueChange = { balanceText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == '-' } },
                        label = { Text("Balance ($currencySymbol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                val bal = balanceText.toDoubleOrNull() ?: 0.0
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onSaveFund(target, name.trim(), fundType, bal)
                            showCreateDialog = false
                            editingFund = null
                        }
                    },
                    enabled = name.isNotBlank()
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showCreateDialog = false
                        editingFund = null
                    }
                ) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Manage Funds") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = hisabColors.profit,
                modifier = Modifier.testTag("add_fund_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add Fund")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, hisabColors.cardBorder),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "Combined Accounts Balance",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            SecurityUtils.formatMoney(totalBalance, currencySymbol, hideAmounts),
                            style = MaterialTheme.typography.displaySmall,
                            color = hisabColors.profit
                        )
                        Text(
                            "${funds.size} active accounts in this profile",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (funds.isEmpty()) {
                item {
                    EmptyServiceState(
                        icon = Icons.Rounded.AccountBalance,
                        title = "No funds added",
                        subtitle = "Add Cash, bKash, Nagad, or Bank accounts to track balances automatically."
                    )
                }
            } else {
                items(funds, key = { it.id }) { fund ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, hisabColors.cardBorder),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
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
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(hisabColors.profitContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = fundIcon(fund.fundTypeEnum),
                                    contentDescription = fund.name,
                                    tint = hisabColors.profit
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(fund.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    fund.fundTypeEnum.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                SecurityUtils.formatMoney(fund.balance, currencySymbol, hideAmounts),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            IconButton(onClick = { editingFund = fund }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit Fund")
                            }
                            IconButton(onClick = { onDeleteFund(fund.id) }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete Fund",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }
}

private fun fundIcon(type: FundType): ImageVector = when (type) {
    FundType.CASH -> Icons.Rounded.Payments
    FundType.MOBILE_BANKING -> Icons.Rounded.PhoneAndroid
    FundType.BANK -> Icons.Rounded.AccountBalance
    FundType.CARD -> Icons.Rounded.CreditCard
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DuesScreen(
    dues: List<DueRecord>,
    funds: List<FundAccount>,
    currencySymbol: String,
    hideAmounts: Boolean,
    onAddDue: (String, String?, DueType, Double, String?) -> Unit,
    onSettleDue: (DueRecord, FundAccount?) -> Unit,
    onDeleteDue: (Long) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var showAddDialog by remember { mutableStateOf(false) }
    var showSettled by remember { mutableStateOf(false) }
    var dueToSettle by remember { mutableStateOf<DueRecord?>(null) }
    val hisabColors = LocalHisabColors.current

    val activeDues = remember(dues) { dues.filter { !it.settled } }
    val settledDues = remember(dues) { dues.filter { it.settled } }
    val totalReceivable = remember(activeDues) {
        activeDues.filter { it.dueTypeEnum == DueType.RECEIVABLE }.sumOf { it.amount }
    }
    val totalPayable = remember(activeDues) {
        activeDues.filter { it.dueTypeEnum == DueType.PAYABLE }.sumOf { it.amount }
    }

    if (showAddDialog) {
        var personName by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var dueType by remember { mutableStateOf(DueType.RECEIVABLE) }
        var amountText by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Record Due / Baki") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DueType.entries.forEach { dt ->
                            FilterChip(
                                selected = dueType == dt,
                                onClick = { dueType = dt },
                                label = { Text(dt.label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = personName,
                        onValueChange = { if (it.length <= 60) personName = it },
                        label = { Text("Person / Store Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Amount ($currencySymbol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { if (it.length <= 25) phone = it },
                        label = { Text("Phone (Optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { if (it.length <= 200) note = it },
                        label = { Text("Note (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                val amount = amountText.toDoubleOrNull() ?: 0.0
                Button(
                    onClick = {
                        if (personName.isNotBlank() && amount > 0.0) {
                            onAddDue(personName.trim(), phone, dueType, amount, note)
                            showAddDialog = false
                        }
                    },
                    enabled = personName.isNotBlank() && amount > 0.0
                ) {
                    Text("Save Due")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }

    dueToSettle?.let { due ->
        var selectedFund by remember(funds) { mutableStateOf(funds.firstOrNull()) }
        AlertDialog(
            onDismissRequest = { dueToSettle = null },
            title = { Text("Settle ${due.personName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Mark ${SecurityUtils.formatMoney(due.amount, currencySymbol, hideAmounts)} as settled and log to transaction history?",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (funds.isNotEmpty()) {
                        Text("Select Account", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            funds.forEach { fund ->
                                FilterChip(
                                    selected = selectedFund?.id == fund.id,
                                    onClick = { selectedFund = fund },
                                    label = { Text(fund.name) }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSettleDue(due, selectedFund)
                        dueToSettle = null
                    }
                ) {
                    Text("Settle Now")
                }
            },
            dismissButton = {
                TextButton(onClick = { dueToSettle = null }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Due / Baki Ledger") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("add_due_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add Due")
            }
        }
    ) { innerPadding ->
        val list = if (showSettled) settledDues else activeDues
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, hisabColors.cardBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Text("Will Receive", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                SecurityUtils.formatMoney(totalReceivable, currencySymbol, hideAmounts),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = hisabColors.profit
                            )
                        }
                    }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, hisabColors.cardBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Text("Will Pay", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                SecurityUtils.formatMoney(totalPayable, currencySymbol, hideAmounts),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = hisabColors.expense
                            )
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !showSettled,
                        onClick = { showSettled = false },
                        label = { Text("Active (${activeDues.size})") }
                    )
                    FilterChip(
                        selected = showSettled,
                        onClick = { showSettled = true },
                        label = { Text("Settled (${settledDues.size})") }
                    )
                }
            }

            if (list.isEmpty()) {
                item {
                    EmptyServiceState(
                        icon = Icons.Rounded.People,
                        title = if (showSettled) "No settled dues" else "No active dues",
                        subtitle = "Keep track of customer credits or personal loans cleanly."
                    )
                }
            } else {
                items(list, key = { it.id }) { due ->
                    val isReceivable = due.dueTypeEnum == DueType.RECEIVABLE
                    val accent = if (isReceivable) hisabColors.profit else hisabColors.expense
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, hisabColors.cardBorder),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(due.personName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    buildString {
                                        append(if (isReceivable) "Receivable" else "Payable")
                                        if (!due.phone.isNullOrBlank()) append(" • ${due.phone}")
                                        if (!due.note.isNullOrBlank()) append(" • ${due.note}")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!due.settled) {
                                Text(
                                    SecurityUtils.formatMoney(due.amount, currencySymbol, hideAmounts),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = accent
                                )
                                IconButton(onClick = { dueToSettle = due }) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = "Mark Settled",
                                        tint = hisabColors.profit
                                    )
                                }
                            } else {
                                StatusPill("Settled", hisabColors.profitContainer, hisabColors.profit)
                            }
                            IconButton(onClick = { onDeleteDue(due.id) }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete Due",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }
}
