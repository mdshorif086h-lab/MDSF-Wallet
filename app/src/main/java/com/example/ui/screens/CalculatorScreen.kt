package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalHisabColors
import java.text.DecimalFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorScreen(
    currencySymbol: String = "৳",
    canSaveToLedger: Boolean = true,
    onSaveToLedger: ((Double) -> Unit)? = null,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val hisabColors = LocalHisabColors.current
    var expression by remember { mutableStateOf("") }
    var displayResult by remember { mutableStateOf("0") }
    val history = remember { mutableStateListOf<Pair<String, String>>() }

    fun formatNum(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return "Error"
        val df = DecimalFormat("#,##0.####")
        return df.format(value)
    }

    fun evaluateExpr(expr: String): Double? {
        if (expr.isBlank()) return 0.0
        return try {
            ExpressionParser(expr.replace("×", "*").replace("÷", "/")).parse()
        } catch (_: Exception) {
            null
        }
    }

    fun onKeyPress(key: String) {
        when (key) {
            "AC" -> {
                expression = ""
                displayResult = "0"
            }
            "DEL" -> {
                if (expression.isNotEmpty()) {
                    expression = expression.dropLast(1)
                    val evaluated = evaluateExpr(expression)
                    displayResult = if (expression.isEmpty()) "0" else evaluated?.let { formatNum(it) } ?: displayResult
                }
            }
            "=" -> {
                val evaluated = evaluateExpr(expression)
                if (evaluated != null && !evaluated.isNaN() && !evaluated.isInfinite()) {
                    val formatted = formatNum(evaluated)
                    if (expression.isNotBlank()) {
                        history.add(0, expression to formatted)
                        if (history.size > 10) history.removeAt(history.lastIndex)
                    }
                    displayResult = formatted
                    expression = DecimalFormat("0.####").format(evaluated)
                }
            }
            "%" -> {
                val evaluated = evaluateExpr(expression)
                if (evaluated != null) {
                    val pct = evaluated / 100.0
                    displayResult = formatNum(pct)
                    expression = DecimalFormat("0.####").format(pct)
                }
            }
            "+", "-", "×", "÷" -> {
                if (expression.isEmpty()) {
                    if (key == "-") expression = "-"
                } else {
                    val last = expression.last()
                    expression = if (last in listOf('+', '-', '×', '÷')) {
                        expression.dropLast(1) + key
                    } else {
                        expression + key
                    }
                }
            }
            "." -> {
                val lastToken = expression.split('+', '-', '×', '÷').lastOrNull().orEmpty()
                if (!lastToken.contains('.')) {
                    expression += if (lastToken.isEmpty()) "0." else "."
                }
            }
            else -> {
                expression += key
                val evaluated = evaluateExpr(expression)
                if (evaluated != null) {
                    displayResult = formatNum(evaluated)
                }
            }
        }
    }

    val numericResult = remember(displayResult, expression) {
        evaluateExpr(expression) ?: displayResult.replace(",", "").toDoubleOrNull()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Hisab Calculator") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (history.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        items(history) { (expr, res) ->
                            Surface(
                                color = hisabColors.surfaceElevated,
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(1.dp, hisabColors.cardBorder),
                                modifier = Modifier.clickable {
                                    expression = res.replace(",", "")
                                    displayResult = res
                                }
                            ) {
                                Text(
                                    text = "$expr = $res",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, hisabColors.cardBorder),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = expression.ifEmpty { "0" },
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.End
                        )
                        Text(
                            text = "$currencySymbol $displayResult",
                            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (canSaveToLedger && onSaveToLedger != null && (numericResult ?: 0.0) > 0.0) {
                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = { numericResult?.let { onSaveToLedger(it) } },
                                modifier = Modifier.testTag("save_calc_to_ledger_button")
                            ) {
                                Icon(Icons.Rounded.AddCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Save to Ledger")
                            }
                        }
                    }
                }
            }

            val rows = listOf(
                listOf("AC", "DEL", "%", "÷"),
                listOf("7", "8", "9", "×"),
                listOf("4", "5", "6", "-"),
                listOf("1", "2", "3", "+"),
                listOf("00", "0", ".", "=")
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        row.forEach { key ->
                            val isEquals = key == "="
                            val isOperator = key in listOf("÷", "×", "-", "+", "%")
                            val isAction = key in listOf("AC", "DEL")
                            val bg = when {
                                isEquals -> MaterialTheme.colorScheme.primary
                                isOperator -> MaterialTheme.colorScheme.primaryContainer
                                isAction -> hisabColors.expenseContainer
                                else -> MaterialTheme.colorScheme.surface
                            }
                            val fg = when {
                                isEquals -> Color.White
                                isOperator -> MaterialTheme.colorScheme.primary
                                isAction -> hisabColors.expense
                                else -> MaterialTheme.colorScheme.onSurface
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(62.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(bg)
                                    .clickable { onKeyPress(key) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (key == "DEL") {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                        contentDescription = "Backspace",
                                        tint = fg
                                    )
                                } else {
                                    Text(
                                        text = key,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = fg
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private class ExpressionParser(private val str: String) {
    private var pos = -1
    private var ch = 0

    private fun nextChar() {
        ch = if (++pos < str.length) str[pos].code else -1
    }

    private fun eat(charToEat: Int): Boolean {
        while (ch == ' '.code) nextChar()
        if (ch == charToEat) {
            nextChar()
            return true
        }
        return false
    }

    fun parse(): Double {
        nextChar()
        val x = parseExpression()
        if (pos < str.length) throw RuntimeException("Unexpected character")
        return x
    }

    private fun parseExpression(): Double {
        var x = parseTerm()
        while (true) {
            when {
                eat('+'.code) -> x += parseTerm()
                eat('-'.code) -> x -= parseTerm()
                else -> return x
            }
        }
    }

    private fun parseTerm(): Double {
        var x = parseFactor()
        while (true) {
            when {
                eat('*'.code) -> x *= parseFactor()
                eat('/'.code) -> {
                    val divisor = parseFactor()
                    x = if (divisor == 0.0) Double.NaN else x / divisor
                }
                else -> return x
            }
        }
    }

    private fun parseFactor(): Double {
        if (eat('+'.code)) return parseFactor()
        if (eat('-'.code)) return -parseFactor()
        val startPos = pos
        if (ch in '0'.code..'9'.code || ch == '.'.code) {
            while (ch in '0'.code..'9'.code || ch == '.'.code) nextChar()
            return str.substring(startPos, pos).toDouble()
        }
        throw RuntimeException("Unexpected factor")
    }
}
