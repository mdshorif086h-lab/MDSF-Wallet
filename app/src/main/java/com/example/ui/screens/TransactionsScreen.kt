package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.LedgerTransaction
import com.example.data.SecurityUtils
import com.example.data.TransactionType
import com.example.ui.theme.LocalHisabColors

private enum class TxFilter(val label: String) {
    ALL("All"),
    INCOME("Income"),
    SHOPPING("Shopping"),
    EXPENSE("Expense"),
    PAY_TRANSFER("Pay / Transfer"),
    SAVINGS("Savings"),
    DUES("Dues")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    transactions: List<LedgerTransaction>,
    currencySymbol: String,
    hideAmounts: Boolean,
    onOpenQuickAdd: () -> Unit,
    onInspectTransaction: (LedgerTransaction) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(TxFilter.ALL) }
    val hisabColors = LocalHisabColors.current

    val filtered = remember(transactions, searchQuery, activeFilter) {
        transactions.filter { tx ->
            val matchesFilter = when (activeFilter) {
                TxFilter.ALL -> true
                TxFilter.INCOME -> tx.typeEnum == TransactionType.INCOME
                TxFilter.SHOPPING -> tx.typeEnum == TransactionType.SHOPPING
                TxFilter.EXPENSE -> tx.typeEnum == TransactionType.EXPENSE
                TxFilter.PAY_TRANSFER -> tx.typeEnum == TransactionType.PAY_OTHER ||
                    tx.typeEnum == TransactionType.AGENT_CASH_OUT ||
                    tx.typeEnum == TransactionType.TRANSFER
                TxFilter.SAVINGS -> tx.typeEnum == TransactionType.SAVING_DEPOSIT || tx.typeEnum == TransactionType.SAVING_WITHDRAW
                TxFilter.DUES -> tx.typeEnum == TransactionType.DUE_GIVEN || tx.typeEnum == TransactionType.DUE_RECEIVED
            }
            val q = searchQuery.trim().lowercase()
            val matchesSearch = q.isEmpty() ||
                tx.title.lowercase().contains(q) ||
                tx.category.lowercase().contains(q) ||
                tx.fundName.lowercase().contains(q) ||
                (tx.note?.lowercase()?.contains(q) == true)
            matchesFilter && matchesSearch
        }
    }

    val totalIn = remember(filtered) { filtered.filter { it.typeEnum.isCredit }.sumOf { it.amount } }
    val totalOut = remember(filtered) { filtered.filter { !it.typeEnum.isCredit }.sumOf { it.amount } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Transaction Details") },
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
                onClick = onOpenQuickAdd,
                containerColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("add_transaction_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "New Transaction")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search title, category, fund, or note...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TxFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = activeFilter == filter,
                        onClick = { activeFilter = filter },
                        label = { Text(filter.label) }
                    )
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, hisabColors.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Filtered Inflow", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            SecurityUtils.formatMoney(totalIn, currencySymbol, hideAmounts),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = hisabColors.profit
                        )
                    }
                    Column {
                        Text("Filtered Outflow", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            SecurityUtils.formatMoney(totalOut, currencySymbol, hideAmounts),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = hisabColors.expense
                        )
                    }
                    Column {
                        Text("Records", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "${filtered.size}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                EmptyServiceState(
                    icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                    title = "No matching transactions",
                    subtitle = "Add a new entry or clear your search filter."
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { tx ->
                        TransactionRowCard(
                            tx = tx,
                            currencySymbol = currencySymbol,
                            hideAmounts = hideAmounts,
                            onClick = { onInspectTransaction(tx) }
                        )
                    }
                    item { Spacer(Modifier.height(72.dp)) }
                }
            }
        }
    }
}
