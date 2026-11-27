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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.ShoppingCartCheckout
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.FundAccount
import com.example.data.SecurityUtils
import com.example.data.ShoppingProductItem
import com.example.ui.theme.LocalHisabColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ShoppingAndProductsScreen(
    initialTab: Int = 0,
    items: List<ShoppingProductItem>,
    funds: List<FundAccount>,
    currencySymbol: String,
    hideAmounts: Boolean,
    onAddItem: (
        name: String,
        category: String,
        unitPrice: Double,
        costPrice: Double,
        quantity: Long,
        stockQuantity: Long,
        inCart: Boolean
    ) -> Unit,
    onUpdateItem: (ShoppingProductItem, Long, Long, Boolean, Boolean) -> Unit,
    onDeleteItem: (Long) -> Unit,
    onCheckoutCart: (List<ShoppingProductItem>, Boolean, FundAccount?, String?) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var isPosSale by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedFund by remember(funds) { mutableStateOf(funds.firstOrNull()) }
    var checkoutNote by remember { mutableStateOf("") }
    val hisabColors = LocalHisabColors.current

    val cartItems = remember(items) { items.filter { it.inCart } }
    val catalogItems = remember(items) { items }
    val cartTotal = remember(cartItems) { cartItems.sumOf { it.unitPrice * it.quantity } }

    if (showAddDialog) {
        AddShoppingProductDialog(
            currencySymbol = currencySymbol,
            defaultInCart = selectedTab == 0,
            onDismiss = { showAddDialog = false },
            onSave = onAddItem
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(if (selectedTab == 0) "Shopping & Cart" else "Products & Stock") },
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
                modifier = Modifier.testTag("add_shopping_item_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add Item")
            }
        },
        bottomBar = {
            if (selectedTab == 0 && cartItems.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, hisabColors.cardBorder),
                    shadowElevation = 8.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (funds.isNotEmpty()) {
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
                            value = checkoutNote,
                            onValueChange = { if (it.length <= 120) checkoutNote = it },
                            label = { Text("Receipt Note (Optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${cartItems.sumOf { it.quantity }} units • ${if (isPosSale) "Sale Total" else "Shopping Total"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = SecurityUtils.formatMoney(cartTotal, currencySymbol, hideAmounts),
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isPosSale) hisabColors.profit else MaterialTheme.colorScheme.primary
                                )
                            }
                            Button(
                                onClick = {
                                    onCheckoutCart(cartItems, isPosSale, selectedFund, checkoutNote)
                                    checkoutNote = ""
                                },
                                modifier = Modifier.testTag("checkout_cart_button")
                            ) {
                                Icon(Icons.Rounded.ShoppingCartCheckout, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isPosSale) "Complete Sale" else "Save Purchase")
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.background
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Cart (${cartItems.size})") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Catalog (${catalogItems.size})") }
                )
            }

            if (selectedTab == 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !isPosSale,
                        onClick = { isPosSale = false },
                        label = { Text("Shopping Expense") }
                    )
                    FilterChip(
                        selected = isPosSale,
                        onClick = { isPosSale = true },
                        label = { Text("POS / Customer Sale") }
                    )
                }

                if (cartItems.isEmpty()) {
                    EmptyServiceState(
                        icon = Icons.Rounded.ShoppingCart,
                        title = "Your cart is empty",
                        subtitle = "Tap + to add shopping items or add products directly from the Catalog tab."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(cartItems, key = { it.id }) { item ->
                            CartItemCard(
                                item = item,
                                currencySymbol = currencySymbol,
                                hideAmounts = hideAmounts,
                                onTogglePurchased = {
                                    onUpdateItem(item, item.quantity, item.stockQuantity, item.inCart, !item.purchased)
                                },
                                onChangeQty = { nextQty ->
                                    if (nextQty <= 0L) {
                                        onUpdateItem(item, 1L, item.stockQuantity, false, item.purchased)
                                    } else {
                                        onUpdateItem(item, nextQty, item.stockQuantity, true, item.purchased)
                                    }
                                },
                                onRemoveFromCart = {
                                    onUpdateItem(item, item.quantity, item.stockQuantity, false, item.purchased)
                                }
                            )
                        }
                        item { Spacer(Modifier.height(96.dp)) }
                    }
                }
            } else {
                if (catalogItems.isEmpty()) {
                    EmptyServiceState(
                        icon = Icons.Rounded.Inventory2,
                        title = "No products in catalog",
                        subtitle = "Add products with unit price, cost price, and stock count for fast billing."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(catalogItems, key = { it.id }) { item ->
                            ProductCatalogCard(
                                item = item,
                                currencySymbol = currencySymbol,
                                hideAmounts = hideAmounts,
                                onAddToCart = {
                                    onUpdateItem(item, item.quantity.coerceAtLeast(1L), item.stockQuantity, true, false)
                                },
                                onDelete = { onDeleteItem(item.id) }
                            )
                        }
                        item { Spacer(Modifier.height(80.dp)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun CartItemCard(
    item: ShoppingProductItem,
    currencySymbol: String,
    hideAmounts: Boolean,
    onTogglePurchased: () -> Unit,
    onChangeQty: (Long) -> Unit,
    onRemoveFromCart: () -> Unit
) {
    val hisabColors = LocalHisabColors.current
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, hisabColors.cardBorder),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Checkbox(checked = item.purchased, onCheckedChange = { onTogglePurchased() })
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.category} • ${SecurityUtils.formatMoney(item.unitPrice, currencySymbol, hideAmounts)} each",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Subtotal: ${SecurityUtils.formatMoney(item.unitPrice * item.quantity, currencySymbol, hideAmounts)}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onChangeQty(item.quantity - 1) }) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Decrease quantity")
                }
                Text(
                    text = "${item.quantity}",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                IconButton(onClick = { onChangeQty(item.quantity + 1) }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Increase quantity")
                }
            }
            IconButton(onClick = onRemoveFromCart) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = "Remove from cart",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ProductCatalogCard(
    item: ShoppingProductItem,
    currencySymbol: String,
    hideAmounts: Boolean,
    onAddToCart: () -> Unit,
    onDelete: () -> Unit
) {
    val hisabColors = LocalHisabColors.current
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, hisabColors.cardBorder),
        shape = MaterialTheme.shapes.medium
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
                    .background(hisabColors.violetContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Inventory2,
                    contentDescription = null,
                    tint = hisabColors.violet
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.category} • Stock: ${item.stockQuantity}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Price: ${SecurityUtils.formatMoney(item.unitPrice, currencySymbol, hideAmounts)}  Cost: ${SecurityUtils.formatMoney(item.costPrice, currencySymbol, hideAmounts)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = hisabColors.profit
                )
            }
            IconButton(onClick = onAddToCart) {
                Icon(
                    imageVector = if (item.inCart) Icons.Rounded.CheckCircle else Icons.Rounded.AddShoppingCart,
                    contentDescription = "Add to cart",
                    tint = if (item.inCart) hisabColors.profit else MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete product",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddShoppingProductDialog(
    currencySymbol: String,
    defaultInCart: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, Double, Double, Long, Long, Boolean) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Groceries") }
    var unitPriceText by remember { mutableStateOf("") }
    var costPriceText by remember { mutableStateOf("") }
    var qtyText by remember { mutableStateOf("1") }
    var stockText by remember { mutableStateOf("10") }
    var addToCart by remember { mutableStateOf(defaultInCart) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (defaultInCart) "Add Shopping / Cart Item" else "Add Catalog Product") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 80) name = it },
                    label = { Text("Item / Product Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Groceries", "Electronics", "Household", "Fashion", "Retail").forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = unitPriceText,
                        onValueChange = { unitPriceText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Price ($currencySymbol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = costPriceText,
                        onValueChange = { costPriceText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Cost ($currencySymbol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Cart Qty") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = stockText,
                        onValueChange = { stockText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Stock Qty") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = addToCart, onCheckedChange = { addToCart = it })
                    Text("Stage directly in Shopping Cart", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            val price = unitPriceText.toDoubleOrNull() ?: 0.0
            val cost = costPriceText.toDoubleOrNull() ?: 0.0
            val qty = (qtyText.toLongOrNull() ?: 1L).coerceAtLeast(1L)
            val stock = stockText.toLongOrNull() ?: 0L
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(name.trim(), category, price, cost, qty, stock, addToCart)
                        onDismiss()
                    }
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("save_shopping_item_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun EmptyServiceState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(44.dp)
            )
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
