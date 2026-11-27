package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.FundAccount
import com.example.data.GoalIconKey
import com.example.data.SavingsGoal
import com.example.data.SecurityUtils
import com.example.ui.theme.LocalHisabColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SavingsScreen(
    goals: List<SavingsGoal>,
    funds: List<FundAccount>,
    currencySymbol: String,
    hideAmounts: Boolean,
    onCreateGoal: (String, Double, Double, GoalIconKey) -> Unit,
    onRecordMovement: (SavingsGoal, Double, Boolean, FundAccount?, String?) -> Unit,
    onDeleteGoal: (Long) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var showCreateDialog by remember { mutableStateOf(false) }
    var activeMovement by remember { mutableStateOf<Pair<SavingsGoal, Boolean>?>(null) }
    val hisabColors = LocalHisabColors.current
    val totalSaved = remember(goals) { goals.sumOf { it.savedAmount } }
    val totalTarget = remember(goals) { goals.sumOf { it.targetAmount } }

    if (showCreateDialog) {
        var title by remember { mutableStateOf("") }
        var targetText by remember { mutableStateOf("") }
        var initialText by remember { mutableStateOf("0") }
        var iconKey by remember { mutableStateOf(GoalIconKey.VAULT) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("New Savings Goal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { if (it.length <= 60) title = it },
                        label = { Text("Goal Name (e.g., Emergency Fund)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = targetText,
                        onValueChange = { targetText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Target Amount ($currencySymbol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = initialText,
                        onValueChange = { initialText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Initial Saved ($currencySymbol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Icon", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GoalIconKey.entries.forEach { key ->
                            FilterChip(
                                selected = iconKey == key,
                                onClick = { iconKey = key },
                                label = { Text(key.label) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                val target = targetText.toDoubleOrNull() ?: 0.0
                val initial = initialText.toDoubleOrNull() ?: 0.0
                Button(
                    onClick = {
                        if (title.isNotBlank() && target > 0.0) {
                            onCreateGoal(title.trim(), target, initial, iconKey)
                            showCreateDialog = false
                        }
                    },
                    enabled = title.isNotBlank() && target > 0.0,
                    modifier = Modifier.testTag("save_goal_button")
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }

    activeMovement?.let { (goal, isDeposit) ->
        var amountText by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        var selectedFund by remember(funds) { mutableStateOf(funds.firstOrNull()) }

        AlertDialog(
            onDismissRequest = { activeMovement = null },
            title = { Text(if (isDeposit) "Deposit to ${goal.title}" else "Withdraw from ${goal.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Amount ($currencySymbol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (funds.isNotEmpty()) {
                        Text("Linked Account", style = MaterialTheme.typography.labelMedium)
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
                        if (amount > 0.0) {
                            onRecordMovement(goal, amount, isDeposit, selectedFund, note)
                            activeMovement = null
                        }
                    },
                    enabled = amount > 0.0
                ) {
                    Text(if (isDeposit) "Deposit" else "Withdraw")
                }
            },
            dismissButton = {
                TextButton(onClick = { activeMovement = null }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Savings Vault") },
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
                containerColor = hisabColors.savings,
                modifier = Modifier.testTag("add_savings_goal_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "New Goal")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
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
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Total Vault Savings",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = SecurityUtils.formatMoney(totalSaved, currencySymbol, hideAmounts),
                            style = MaterialTheme.typography.displaySmall,
                            color = hisabColors.savings
                        )
                        Text(
                            text = "Target: ${SecurityUtils.formatMoney(totalTarget, currencySymbol, hideAmounts)} across ${goals.size} goals",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (goals.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, hisabColors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Savings,
                                contentDescription = null,
                                tint = hisabColors.savings,
                                modifier = Modifier.size(36.dp)
                            )
                            Text("Create your first savings jar", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Every deposit and withdrawal is automatically saved offline and logged in your ledger.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(goals, key = { it.id }) { goal ->
                    val progress by animateFloatAsState(goal.progressFraction, label = "goal_progress")
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, hisabColors.cardBorder),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(hisabColors.savingsContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = goalIconFor(goal.iconEnum),
                                        contentDescription = goal.title,
                                        tint = hisabColors.savings
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = goal.title,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "${SecurityUtils.formatMoney(goal.savedAmount, currencySymbol, hideAmounts)} of ${SecurityUtils.formatMoney(goal.targetAmount, currencySymbol, hideAmounts)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${(goal.progressFraction * 100).toInt()}%",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = hisabColors.savings
                                )
                                IconButton(onClick = { onDeleteGoal(goal.id) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete goal",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = hisabColors.savings,
                                trackColor = hisabColors.surfaceElevated,
                                strokeCap = StrokeCap.Round
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { activeMovement = goal to false },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Withdraw")
                                }
                                Button(
                                    onClick = { activeMovement = goal to true },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Deposit")
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }
}

private fun goalIconFor(key: GoalIconKey): ImageVector = when (key) {
    GoalIconKey.EMERGENCY -> Icons.Rounded.LocalHospital
    GoalIconKey.TRAVEL -> Icons.Rounded.Flight
    GoalIconKey.GADGET -> Icons.Rounded.Devices
    GoalIconKey.HOME -> Icons.Rounded.Home
    GoalIconKey.EDUCATION -> Icons.Rounded.School
    GoalIconKey.VAULT -> Icons.Rounded.Savings
}
