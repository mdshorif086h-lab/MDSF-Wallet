package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.FundAccount
import com.example.data.FundType
import com.example.data.SecurityUtils

enum class ServiceOperation {
    PAY_OTHER,
    AGENT_CASH_OUT,
    TRANSFER
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PayOtherDialog(
    currencySymbol: String,
    funds: List<FundAccount>,
    onDismiss: () -> Unit,
    onConfirm: (
        payeeName: String,
        category: String,
        amount: Double,
        fee: Double,
        fromFund: FundAccount?,
        note: String?
    ) -> Unit
) {
    var payeeName by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Merchant") }
    var amountText by remember { mutableStateOf("") }
    var feeText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var selectedFund by remember(funds) { mutableStateOf(funds.firstOrNull()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pay Other") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = payeeName,
                    onValueChange = { if (it.length <= 70) payeeName = it },
                    label = { Text("Payee / Store / Bill Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Merchant", "Bill", "Person", "Rent", "Service").forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Amount ($currencySymbol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = feeText,
                        onValueChange = { feeText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Fee (Opt.)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (funds.isNotEmpty()) {
                    Text("Pay From Wallet", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        funds.forEach { fund ->
                            FilterChip(
                                selected = selectedFund?.id == fund.id,
                                onClick = { selectedFund = fund },
                                label = { Text("${fund.name} (${SecurityUtils.formatMoney(fund.balance, currencySymbol)})") }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 200) note = it },
                    label = { Text("Reference / Note (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val amount = amountText.toDoubleOrNull() ?: 0.0
            val fee = feeText.toDoubleOrNull() ?: 0.0
            Button(
                onClick = {
                    if (payeeName.isNotBlank() && amount > 0.0) {
                        onConfirm(payeeName.trim(), category, amount, fee, selectedFund, note)
                        onDismiss()
                    }
                },
                enabled = payeeName.isNotBlank() && amount > 0.0,
                modifier = Modifier.testTag("confirm_pay_other_button")
            ) {
                Text("Pay Now")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AgentCashOutDialog(
    currencySymbol: String,
    funds: List<FundAccount>,
    onDismiss: () -> Unit,
    onConfirm: (
        agentName: String,
        amount: Double,
        fee: Double,
        sourceFund: FundAccount?,
        destinationCashFund: FundAccount?,
        note: String?
    ) -> Unit
) {
    val defaultMobileFund = remember(funds) {
        funds.firstOrNull { it.fundTypeEnum == FundType.MOBILE_BANKING } ?: funds.firstOrNull()
    }
    val defaultCashFund = remember(funds) {
        funds.firstOrNull { it.fundTypeEnum == FundType.CASH }
    }

    var agentName by remember { mutableStateOf("bKash / Nagad Agent") }
    var amountText by remember { mutableStateOf("") }
    var feeText by remember { mutableStateOf("") }
    var sourceFund by remember(funds) { mutableStateOf(defaultMobileFund) }
    var addToCashWallet by remember(defaultCashFund) { mutableStateOf(defaultCashFund != null) }
    var cashFund by remember(funds) { mutableStateOf(defaultCashFund) }
    var note by remember { mutableStateOf("") }

    val parsedAmount = amountText.toDoubleOrNull() ?: 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Agent Cash Out") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = agentName,
                    onValueChange = { if (it.length <= 60) agentName = it },
                    label = { Text("Agent / Channel Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Amount ($currencySymbol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = feeText,
                        onValueChange = { feeText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Charge ($currencySymbol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (parsedAmount > 0.0) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("0%" to 0.0, "1.49%" to 0.0149, "1.85%" to 0.0185).forEach { (label, rate) ->
                            val suggested = ((parsedAmount * rate) * 100.0).toLong() / 100.0
                            FilterChip(
                                selected = feeText.toDoubleOrNull() == suggested,
                                onClick = {
                                    feeText = if (suggested == 0.0) "0" else suggested.toString()
                                },
                                label = { Text("Fee $label") }
                            )
                        }
                    }
                }
                if (funds.isNotEmpty()) {
                    Text("Cash Out From", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        funds.forEach { fund ->
                            FilterChip(
                                selected = sourceFund?.id == fund.id,
                                onClick = { sourceFund = fund },
                                label = { Text("${fund.name} (${SecurityUtils.formatMoney(fund.balance, currencySymbol)})") }
                            )
                        }
                    }
                }
                if (funds.any { it.id != sourceFund?.id }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = addToCashWallet,
                            onCheckedChange = { addToCashWallet = it }
                        )
                        Text("Receive into Cash / Another Wallet", style = MaterialTheme.typography.bodySmall)
                    }
                    if (addToCashWallet) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            funds.filter { it.id != sourceFund?.id }.forEach { fund ->
                                FilterChip(
                                    selected = cashFund?.id == fund.id,
                                    onClick = { cashFund = fund },
                                    label = { Text(fund.name) }
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 200) note = it },
                    label = { Text("Agent Number / Note (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val amount = amountText.toDoubleOrNull() ?: 0.0
            val fee = feeText.toDoubleOrNull() ?: 0.0
            Button(
                onClick = {
                    if (amount > 0.0) {
                        onConfirm(
                            agentName.ifBlank { "Agent Cash Out" },
                            amount,
                            fee,
                            sourceFund,
                            if (addToCashWallet) cashFund else null,
                            note
                        )
                        onDismiss()
                    }
                },
                enabled = amount > 0.0,
                modifier = Modifier.testTag("confirm_cash_out_button")
            ) {
                Text("Cash Out")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransferFundDialog(
    currencySymbol: String,
    funds: List<FundAccount>,
    onDismiss: () -> Unit,
    onConfirm: (
        recipientLabel: String,
        amount: Double,
        fee: Double,
        fromFund: FundAccount?,
        toFund: FundAccount?,
        note: String?
    ) -> Unit
) {
    var isInternalTransfer by remember(funds) { mutableStateOf(funds.size >= 2) }
    var fromFund by remember(funds) { mutableStateOf(funds.firstOrNull()) }
    var toFund by remember(funds) { mutableStateOf(funds.getOrNull(1)) }
    var externalRecipient by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var feeText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Transfer Money") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = isInternalTransfer,
                        onClick = { isInternalTransfer = true },
                        label = { Text("Between My Wallets") }
                    )
                    FilterChip(
                        selected = !isInternalTransfer,
                        onClick = { isInternalTransfer = false },
                        label = { Text("Send / External") }
                    )
                }
                if (funds.isNotEmpty()) {
                    Text("From Account", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        funds.forEach { fund ->
                            FilterChip(
                                selected = fromFund?.id == fund.id,
                                onClick = {
                                    fromFund = fund
                                    if (toFund?.id == fund.id) {
                                        toFund = funds.firstOrNull { it.id != fund.id }
                                    }
                                },
                                label = { Text("${fund.name} (${SecurityUtils.formatMoney(fund.balance, currencySymbol)})") }
                            )
                        }
                    }
                }
                if (isInternalTransfer) {
                    val targets = funds.filter { it.id != fromFund?.id }
                    Text("To Account", style = MaterialTheme.typography.labelMedium)
                    if (targets.isEmpty()) {
                        Text(
                            "Add a second wallet in Manage Funds for wallet-to-wallet transfers.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            targets.forEach { fund ->
                                FilterChip(
                                    selected = toFund?.id == fund.id,
                                    onClick = { toFund = fund },
                                    label = { Text(fund.name) }
                                )
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = externalRecipient,
                        onValueChange = { if (it.length <= 60) externalRecipient = it },
                        label = { Text("Recipient / Account Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Amount ($currencySymbol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = feeText,
                        onValueChange = { feeText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Fee (Opt.)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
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
            val fee = feeText.toDoubleOrNull() ?: 0.0
            val validTarget = if (isInternalTransfer) toFund != null else externalRecipient.isNotBlank()
            Button(
                onClick = {
                    if (amount > 0.0 && validTarget) {
                        onConfirm(
                            if (isInternalTransfer) toFund?.name ?: "Wallet" else externalRecipient.trim(),
                            amount,
                            fee,
                            fromFund,
                            if (isInternalTransfer) toFund else null,
                            note
                        )
                        onDismiss()
                    }
                },
                enabled = amount > 0.0 && validTarget,
                modifier = Modifier.testTag("confirm_transfer_button")
            ) {
                Text("Transfer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
