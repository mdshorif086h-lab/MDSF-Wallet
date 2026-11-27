package com.example.data

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class SappRepository(private val dao: SappDao) {
    constructor(context: Context) : this(SappDatabase.getInstance(context).sappDao())

    fun observeProfiles(): Flow<List<AccountProfile>> = dao.observeProfiles()
    fun observeTransactions(profileId: Long): Flow<List<LedgerTransaction>> = dao.observeTransactions(profileId)
    fun observeShoppingItems(profileId: Long): Flow<List<ShoppingProductItem>> = dao.observeShoppingItems(profileId)
    fun observeSavingsGoals(profileId: Long): Flow<List<SavingsGoal>> = dao.observeSavingsGoals(profileId)
    fun observeFunds(profileId: Long): Flow<List<FundAccount>> = dao.observeFunds(profileId)
    fun observeDues(profileId: Long): Flow<List<DueRecord>> = dao.observeDues(profileId)

    suspend fun ensureDefaultProfileSetup(): Result<Long?> = runSafe {
        if (dao.getProfileCount() > 0) return@runSafe null
        dao.createProfileWithDefaultFunds(
            AccountProfile(
                name = "Personal",
                category = ProfileCategory.PERSONAL.name,
                currencySymbol = "৳",
                primaryProfile = true
            )
        )
    }

    suspend fun createProfile(
        name: String,
        category: ProfileCategory,
        currencySymbol: String,
        pin: String?
    ): Result<Long> = runSafe {
        val cleanName = name.trim()
        require(cleanName.length in 1..40) { "Profile name must be 1 to 40 characters." }
        val cleanCurrency = currencySymbol.trim().ifEmpty { "৳" }.take(4)
        val cleanPin = pin?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanPin != null) {
            require(cleanPin.length == 4 && cleanPin.all { it.isDigit() }) { "PIN must be 4 digits." }
        }
        dao.createProfileWithDefaultFunds(
            AccountProfile(
                name = cleanName,
                category = category.name,
                currencySymbol = cleanCurrency,
                pinHash = cleanPin?.let { SecurityUtils.sha256Hex(it) },
                primaryProfile = false
            )
        )
    }

    suspend fun updateProfileSecurityAndCurrency(
        profile: AccountProfile,
        name: String,
        currencySymbol: String,
        newPin: String?
    ): Result<Unit> = runSafe {
        val cleanName = name.trim()
        require(cleanName.length in 1..40) { "Profile name must be 1 to 40 characters." }
        val cleanCurrency = currencySymbol.trim().ifEmpty { "৳" }.take(4)
        val nextPinHash = when {
            newPin == null -> profile.pinHash
            newPin.isEmpty() -> null
            else -> {
                require(newPin.length == 4 && newPin.all { it.isDigit() }) { "PIN must be 4 digits." }
                SecurityUtils.sha256Hex(newPin)
            }
        }
        dao.updateProfile(
            profile.copy(
                name = cleanName,
                currencySymbol = cleanCurrency,
                pinHash = nextPinHash
            )
        )
    }

    suspend fun deleteProfile(profileId: Long): Result<Unit> = runSafe {
        dao.deleteProfileById(profileId)
    }

    suspend fun addTransaction(
        profileId: Long,
        title: String,
        type: TransactionType,
        category: String,
        amount: Double,
        costAmount: Double,
        fundAccount: FundAccount?,
        note: String?,
        itemCount: Long = 1L
    ): Result<Unit> = runSafe {
        val cleanTitle = title.trim()
        require(cleanTitle.length in 1..80) { "Title must be 1 to 80 characters." }
        require(amount >= 0.0 && costAmount >= 0.0) { "Amount cannot be negative." }
        val tx = LedgerTransaction(
            profileId = profileId,
            title = cleanTitle,
            type = type.name,
            category = category.trim().ifEmpty { "General" }.take(40),
            amount = amount,
            costAmount = costAmount,
            fundName = (fundAccount?.name ?: "Cash").take(40),
            note = note?.trim()?.takeIf { it.isNotEmpty() }?.take(300),
            itemCount = itemCount.coerceIn(0L, 10_000L),
            occurredAtMillis = System.currentTimeMillis()
        )
        dao.insertTransactionAndAdjustFund(tx, fundAccount)
    }

    suspend fun deleteTransaction(txId: Long): Result<Unit> = runSafe {
        dao.deleteTransactionById(txId)
    }

    suspend fun addShoppingItem(
        profileId: Long,
        name: String,
        category: String,
        unitPrice: Double,
        costPrice: Double,
        quantity: Long,
        stockQuantity: Long,
        inCart: Boolean
    ): Result<Unit> = runSafe {
        val cleanName = name.trim()
        require(cleanName.length in 1..80) { "Item name must be 1 to 80 characters." }
        require(unitPrice >= 0.0 && costPrice >= 0.0) { "Price cannot be negative." }
        dao.insertShoppingItem(
            ShoppingProductItem(
                profileId = profileId,
                name = cleanName,
                category = category.trim().ifEmpty { "General" }.take(40),
                unitPrice = unitPrice,
                costPrice = costPrice,
                quantity = quantity.coerceIn(1L, 100_000L),
                stockQuantity = stockQuantity.coerceIn(0L, 1_000_000L),
                inCart = inCart,
                purchased = false
            )
        )
        Unit
    }

    suspend fun updateShoppingItem(
        item: ShoppingProductItem,
        quantity: Long,
        stockQuantity: Long,
        inCart: Boolean,
        purchased: Boolean
    ): Result<Unit> = runSafe {
        dao.updateShoppingItem(
            item.copy(
                quantity = quantity.coerceIn(0L, 100_000L),
                stockQuantity = stockQuantity.coerceIn(0L, 1_000_000L),
                inCart = inCart,
                purchased = purchased,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteShoppingItem(itemId: Long): Result<Unit> = runSafe {
        dao.deleteShoppingItemById(itemId)
    }

    suspend fun checkoutCart(
        profileId: Long,
        cartItems: List<ShoppingProductItem>,
        isPosSale: Boolean,
        fundAccount: FundAccount?,
        note: String?
    ): Result<Unit> = runSafe {
        require(cartItems.isNotEmpty()) { "Cart is empty." }
        val totalAmount = cartItems.sumOf { it.unitPrice * it.quantity }
        val totalCost = cartItems.sumOf {
            (if (it.costPrice > 0.0) it.costPrice else it.unitPrice) * it.quantity
        }
        val totalUnits = cartItems.sumOf { it.quantity }.coerceIn(1L, 10_000L)
        val summaryTitle = if (isPosSale) {
            "Sale (${cartItems.size} items)"
        } else {
            "Shopping (${cartItems.size} items)"
        }.take(80)
        val itemNamesSummary = cartItems.joinToString(", ") { "${it.name} x${it.quantity}" }
        val combinedNote = listOfNotNull(itemNamesSummary, note?.trim()?.takeIf { it.isNotEmpty() })
            .joinToString(" • ")
            .take(300)

        val txType = if (isPosSale) TransactionType.INCOME else TransactionType.SHOPPING
        val tx = LedgerTransaction(
            profileId = profileId,
            title = summaryTitle,
            type = txType.name,
            category = if (isPosSale) "Sales" else "Shopping",
            amount = totalAmount,
            costAmount = if (isPosSale) totalCost else totalAmount,
            fundName = (fundAccount?.name ?: "Cash").take(40),
            note = combinedNote.ifEmpty { null },
            itemCount = totalUnits,
            occurredAtMillis = System.currentTimeMillis()
        )
        val now = System.currentTimeMillis()
        val updatedItems = cartItems.map { item ->
            val updatedStock = if (isPosSale && item.stockQuantity > 0L) {
                (item.stockQuantity - item.quantity).coerceAtLeast(0L)
            } else {
                item.stockQuantity
            }
            item.copy(
                inCart = false,
                purchased = !isPosSale,
                stockQuantity = updatedStock,
                updatedAtMillis = now
            )
        }
        val updatedFund = fundAccount?.let {
            val delta = if (isPosSale) totalAmount else -totalAmount
            it.copy(balance = it.balance + delta, updatedAtMillis = now)
        }
        dao.checkoutCartAtomic(tx, updatedItems, updatedFund)
    }

    suspend fun createSavingsGoal(
        profileId: Long,
        title: String,
        targetAmount: Double,
        initialSaved: Double,
        iconKey: GoalIconKey
    ): Result<Unit> = runSafe {
        val cleanTitle = title.trim()
        require(cleanTitle.length in 1..60) { "Goal title must be 1 to 60 characters." }
        require(targetAmount > 0.0 && initialSaved >= 0.0) { "Invalid amounts." }
        dao.insertSavingsGoal(
            SavingsGoal(
                profileId = profileId,
                title = cleanTitle,
                targetAmount = targetAmount,
                savedAmount = initialSaved,
                iconKey = iconKey.name
            )
        )
        Unit
    }

    suspend fun recordSavingsMovement(
        profileId: Long,
        goal: SavingsGoal,
        amount: Double,
        isDeposit: Boolean,
        fundAccount: FundAccount?,
        note: String?
    ): Result<Unit> = runSafe {
        require(amount > 0.0) { "Amount must be greater than 0." }
        val nextSaved = if (isDeposit) goal.savedAmount + amount
        else (goal.savedAmount - amount).coerceAtLeast(0.0)
        val updatedGoal = goal.copy(savedAmount = nextSaved)
        val txType = if (isDeposit) TransactionType.SAVING_DEPOSIT else TransactionType.SAVING_WITHDRAW
        val tx = LedgerTransaction(
            profileId = profileId,
            title = "${if (isDeposit) "Saved to" else "Withdrawn from"} ${goal.title}".take(80),
            type = txType.name,
            category = "Savings",
            amount = amount,
            costAmount = 0.0,
            fundName = (fundAccount?.name ?: "Cash").take(40),
            note = note?.trim()?.takeIf { it.isNotEmpty() }?.take(300),
            itemCount = 1L,
            occurredAtMillis = System.currentTimeMillis()
        )
        val updatedFund = fundAccount?.let {
            val delta = if (isDeposit) -amount else amount
            it.copy(balance = it.balance + delta, updatedAtMillis = System.currentTimeMillis())
        }
        dao.recordSavingsMovementAtomic(updatedGoal, tx, updatedFund)
    }

    suspend fun deleteSavingsGoal(goalId: Long): Result<Unit> = runSafe {
        dao.deleteSavingsGoalById(goalId)
    }

    suspend fun saveFundAccount(
        profileId: Long,
        existingFund: FundAccount?,
        name: String,
        fundType: FundType,
        balance: Double
    ): Result<Unit> = runSafe {
        val cleanName = name.trim()
        require(cleanName.length in 1..40) { "Account name must be 1 to 40 characters." }
        if (existingFund == null) {
            dao.insertFund(
                FundAccount(
                    profileId = profileId,
                    name = cleanName,
                    fundType = fundType.name,
                    balance = balance
                )
            )
        } else {
            dao.updateFund(
                existingFund.copy(
                    name = cleanName,
                    fundType = fundType.name,
                    balance = balance,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
        Unit
    }

    suspend fun deleteFundAccount(fundId: Long): Result<Unit> = runSafe {
        dao.deleteFundById(fundId)
    }

    suspend fun addDueRecord(
        profileId: Long,
        personName: String,
        phone: String?,
        dueType: DueType,
        amount: Double,
        note: String?
    ): Result<Unit> = runSafe {
        val cleanName = personName.trim()
        require(cleanName.length in 1..60) { "Name must be 1 to 60 characters." }
        require(amount > 0.0) { "Due amount must be greater than 0." }
        val cleanNote = note?.trim()?.takeIf { it.isNotEmpty() }?.take(200)
        val due = DueRecord(
            profileId = profileId,
            personName = cleanName,
            phone = phone?.trim()?.takeIf { it.isNotEmpty() }?.take(25),
            dueType = dueType.name,
            amount = amount,
            settled = false,
            note = cleanNote
        )
        val txType = if (dueType == DueType.RECEIVABLE) TransactionType.DUE_GIVEN else TransactionType.DUE_RECEIVED
        val tx = LedgerTransaction(
            profileId = profileId,
            title = "${if (dueType == DueType.RECEIVABLE) "Due to" else "Due from"} $cleanName".take(80),
            type = txType.name,
            category = "Dues",
            amount = amount,
            costAmount = 0.0,
            fundName = "Due Ledger",
            note = cleanNote,
            itemCount = 1L,
            occurredAtMillis = System.currentTimeMillis()
        )
        dao.addDueWithTransactionAtomic(due, tx)
    }

    suspend fun settleDueRecord(
        profileId: Long,
        due: DueRecord,
        fundAccount: FundAccount?
    ): Result<Unit> = runSafe {
        val now = System.currentTimeMillis()
        val updatedDue = due.copy(amount = 0.0, settled = true, updatedAtMillis = now)
        val isReceiving = due.dueTypeEnum == DueType.RECEIVABLE
        val txType = if (isReceiving) TransactionType.DUE_RECEIVED else TransactionType.DUE_GIVEN
        val tx = LedgerTransaction(
            profileId = profileId,
            title = "Settled Due: ${due.personName}".take(80),
            type = txType.name,
            category = "Dues",
            amount = due.amount,
            costAmount = 0.0,
            fundName = (fundAccount?.name ?: "Cash").take(40),
            note = due.note?.take(300),
            itemCount = 1L,
            occurredAtMillis = now
        )
        val updatedFund = fundAccount?.let {
            val delta = if (isReceiving) due.amount else -due.amount
            it.copy(balance = it.balance + delta, updatedAtMillis = now)
        }
        dao.settleDueAtomic(updatedDue, tx, updatedFund)
    }

    suspend fun deleteDueRecord(dueId: Long): Result<Unit> = runSafe {
        dao.deleteDueById(dueId)
    }

    suspend fun recordPayOther(
        profileId: Long,
        payeeName: String,
        category: String,
        amount: Double,
        fee: Double,
        fromFund: FundAccount?,
        note: String?
    ): Result<Unit> = runSafe {
        val cleanPayee = payeeName.trim()
        require(cleanPayee.length in 1..70) { "Payee name must be 1 to 70 characters." }
        require(amount > 0.0 && fee >= 0.0) { "Amount must be greater than 0." }
        val totalDebit = amount + fee
        val tx = LedgerTransaction(
            profileId = profileId,
            title = "Pay: $cleanPayee".take(80),
            type = TransactionType.PAY_OTHER.name,
            category = category.trim().ifEmpty { "Pay Other" }.take(40),
            amount = totalDebit,
            costAmount = fee,
            fundName = (fromFund?.name ?: "Cash").take(40),
            note = note?.trim()?.takeIf { it.isNotEmpty() }?.take(300),
            itemCount = 1L,
            occurredAtMillis = System.currentTimeMillis()
        )
        dao.transferBetweenFundsAtomic(
            tx = tx,
            fromFund = fromFund,
            fromDelta = -totalDebit,
            toFund = null,
            toDelta = 0.0
        )
    }

    suspend fun recordAgentCashOut(
        profileId: Long,
        agentName: String,
        amount: Double,
        fee: Double,
        sourceFund: FundAccount?,
        destinationCashFund: FundAccount?,
        note: String?
    ): Result<Unit> = runSafe {
        val cleanAgent = agentName.trim().ifEmpty { "Agent Cash Out" }
        require(amount > 0.0 && fee >= 0.0) { "Amount must be greater than 0." }
        val totalOut = amount + fee
        val fundLabel = if (destinationCashFund != null && sourceFund != null) {
            "${sourceFund.name} → ${destinationCashFund.name}"
        } else {
            sourceFund?.name ?: "Mobile Wallet"
        }.take(40)
        val detail = listOfNotNull(
            if (fee > 0.0) "Fee: $fee" else null,
            note?.trim()?.takeIf { it.isNotEmpty() }
        ).joinToString(" • ").ifEmpty { null }?.take(300)

        val tx = LedgerTransaction(
            profileId = profileId,
            title = "Cash Out: $cleanAgent".take(80),
            type = TransactionType.AGENT_CASH_OUT.name,
            category = "Cash Out",
            amount = if (destinationCashFund != null) fee else totalOut,
            costAmount = fee,
            fundName = fundLabel,
            note = detail ?: "Cash out $amount",
            itemCount = 1L,
            occurredAtMillis = System.currentTimeMillis()
        )
        dao.transferBetweenFundsAtomic(
            tx = tx,
            fromFund = sourceFund,
            fromDelta = -totalOut,
            toFund = destinationCashFund,
            toDelta = if (destinationCashFund != null) amount else 0.0
        )
    }

    suspend fun recordFundTransfer(
        profileId: Long,
        recipientLabel: String,
        amount: Double,
        fee: Double,
        fromFund: FundAccount?,
        toFund: FundAccount?,
        note: String?
    ): Result<Unit> = runSafe {
        require(amount > 0.0 && fee >= 0.0) { "Amount must be greater than 0." }
        val cleanLabel = recipientLabel.trim().ifEmpty {
            toFund?.name ?: "Transfer"
        }
        val fromName = fromFund?.name ?: "Wallet"
        val toName = toFund?.name ?: cleanLabel
        val totalDebit = amount + fee
        val tx = LedgerTransaction(
            profileId = profileId,
            title = "Transfer: $fromName → $toName".take(80),
            type = TransactionType.TRANSFER.name,
            category = "Transfer",
            amount = if (toFund != null) fee else totalDebit,
            costAmount = fee,
            fundName = "$fromName → $toName".take(40),
            note = listOfNotNull(
                "Transferred: $amount",
                if (fee > 0.0) "Fee: $fee" else null,
                note?.trim()?.takeIf { it.isNotEmpty() }
            ).joinToString(" • ").take(300),
            itemCount = 1L,
            occurredAtMillis = System.currentTimeMillis()
        )
        dao.transferBetweenFundsAtomic(
            tx = tx,
            fromFund = fromFund,
            fromDelta = -totalDebit,
            toFund = toFund,
            toDelta = if (toFund != null) amount else 0.0
        )
    }

    suspend fun exportBackupJson(): Result<String> = runSafe {
        val profiles = dao.getAllProfilesOnce()
        val txs = dao.getAllTransactionsOnce()
        val shops = dao.getAllShoppingItemsOnce()
        val goals = dao.getAllSavingsGoalsOnce()
        val funds = dao.getAllFundsOnce()
        val dues = dao.getAllDuesOnce()

        val root = JSONObject().apply {
            put("app", "Sapp")
            put("version", 1)
            put("exportedAtMillis", System.currentTimeMillis())
            put("profiles", JSONArray().apply {
                profiles.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("name", p.name)
                        put("category", p.category)
                        put("currencySymbol", p.currencySymbol)
                        put("pinHash", p.pinHash ?: JSONObject.NULL)
                        put("primaryProfile", p.primaryProfile)
                        put("createdAtMillis", p.createdAtMillis)
                    })
                }
            })
            put("funds", JSONArray().apply {
                funds.forEach { f ->
                    put(JSONObject().apply {
                        put("profileId", f.profileId)
                        put("name", f.name)
                        put("fundType", f.fundType)
                        put("balance", f.balance)
                        put("updatedAtMillis", f.updatedAtMillis)
                    })
                }
            })
            put("transactions", JSONArray().apply {
                txs.forEach { t ->
                    put(JSONObject().apply {
                        put("profileId", t.profileId)
                        put("title", t.title)
                        put("type", t.type)
                        put("category", t.category)
                        put("amount", t.amount)
                        put("costAmount", t.costAmount)
                        put("fundName", t.fundName)
                        put("note", t.note ?: JSONObject.NULL)
                        put("itemCount", t.itemCount)
                        put("occurredAtMillis", t.occurredAtMillis)
                    })
                }
            })
            put("shoppingItems", JSONArray().apply {
                shops.forEach { s ->
                    put(JSONObject().apply {
                        put("profileId", s.profileId)
                        put("name", s.name)
                        put("category", s.category)
                        put("unitPrice", s.unitPrice)
                        put("costPrice", s.costPrice)
                        put("quantity", s.quantity)
                        put("stockQuantity", s.stockQuantity)
                        put("inCart", s.inCart)
                        put("purchased", s.purchased)
                    })
                }
            })
            put("savingsGoals", JSONArray().apply {
                goals.forEach { g ->
                    put(JSONObject().apply {
                        put("profileId", g.profileId)
                        put("title", g.title)
                        put("targetAmount", g.targetAmount)
                        put("savedAmount", g.savedAmount)
                        put("iconKey", g.iconKey)
                    })
                }
            })
            put("dues", JSONArray().apply {
                dues.forEach { d ->
                    put(JSONObject().apply {
                        put("profileId", d.profileId)
                        put("personName", d.personName)
                        put("phone", d.phone ?: JSONObject.NULL)
                        put("dueType", d.dueType)
                        put("amount", d.amount)
                        put("settled", d.settled)
                        put("note", d.note ?: JSONObject.NULL)
                    })
                }
            })
        }
        root.toString(2)
    }

    suspend fun importBackupJson(jsonString: String): Result<Int> = runSafe {
        val root = JSONObject(jsonString)
        val profilesArr = root.optJSONArray("profiles") ?: JSONArray()
        require(profilesArr.length() > 0) { "Backup file contains no profiles." }

        val idMap = mutableMapOf<Long, Long>()
        var importedProfiles = 0
        for (i in 0 until profilesArr.length()) {
            val obj = profilesArr.getJSONObject(i)
            val oldId = obj.getLong("id")
            val pinHashRaw = if (obj.isNull("pinHash")) null else obj.optString("pinHash").takeIf { it.isNotBlank() }
            val newId = dao.insertProfile(
                AccountProfile(
                    name = obj.getString("name"),
                    category = obj.optString("category", ProfileCategory.PERSONAL.name),
                    currencySymbol = obj.optString("currencySymbol", "৳"),
                    pinHash = pinHashRaw,
                    primaryProfile = false,
                    createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                )
            )
            idMap[oldId] = newId
            importedProfiles++
        }

        val fundsArr = root.optJSONArray("funds") ?: JSONArray()
        for (i in 0 until fundsArr.length()) {
            val obj = fundsArr.getJSONObject(i)
            val targetProfile = idMap[obj.optLong("profileId")] ?: continue
            dao.insertFund(
                FundAccount(
                    profileId = targetProfile,
                    name = obj.getString("name"),
                    fundType = obj.optString("fundType", FundType.CASH.name),
                    balance = obj.optDouble("balance", 0.0),
                    updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
                )
            )
        }

        val txsArr = root.optJSONArray("transactions") ?: JSONArray()
        for (i in 0 until txsArr.length()) {
            val obj = txsArr.getJSONObject(i)
            val targetProfile = idMap[obj.optLong("profileId")] ?: continue
            dao.insertTransaction(
                LedgerTransaction(
                    profileId = targetProfile,
                    title = obj.getString("title"),
                    type = obj.optString("type", TransactionType.EXPENSE.name),
                    category = obj.optString("category", "General"),
                    amount = obj.optDouble("amount", 0.0),
                    costAmount = obj.optDouble("costAmount", 0.0),
                    fundName = obj.optString("fundName", "Cash"),
                    note = if (obj.isNull("note")) null else obj.optString("note"),
                    itemCount = obj.optLong("itemCount", 1L),
                    occurredAtMillis = obj.optLong("occurredAtMillis", System.currentTimeMillis())
                )
            )
        }

        val shopsArr = root.optJSONArray("shoppingItems") ?: JSONArray()
        for (i in 0 until shopsArr.length()) {
            val obj = shopsArr.getJSONObject(i)
            val targetProfile = idMap[obj.optLong("profileId")] ?: continue
            dao.insertShoppingItem(
                ShoppingProductItem(
                    profileId = targetProfile,
                    name = obj.getString("name"),
                    category = obj.optString("category", "General"),
                    unitPrice = obj.optDouble("unitPrice", 0.0),
                    costPrice = obj.optDouble("costPrice", 0.0),
                    quantity = obj.optLong("quantity", 1L),
                    stockQuantity = obj.optLong("stockQuantity", 0L),
                    inCart = obj.optBoolean("inCart", false),
                    purchased = obj.optBoolean("purchased", false)
                )
            )
        }

        val goalsArr = root.optJSONArray("savingsGoals") ?: JSONArray()
        for (i in 0 until goalsArr.length()) {
            val obj = goalsArr.getJSONObject(i)
            val targetProfile = idMap[obj.optLong("profileId")] ?: continue
            dao.insertSavingsGoal(
                SavingsGoal(
                    profileId = targetProfile,
                    title = obj.getString("title"),
                    targetAmount = obj.optDouble("targetAmount", 1000.0),
                    savedAmount = obj.optDouble("savedAmount", 0.0),
                    iconKey = obj.optString("iconKey", GoalIconKey.VAULT.name)
                )
            )
        }

        val duesArr = root.optJSONArray("dues") ?: JSONArray()
        for (i in 0 until duesArr.length()) {
            val obj = duesArr.getJSONObject(i)
            val targetProfile = idMap[obj.optLong("profileId")] ?: continue
            dao.insertDue(
                DueRecord(
                    profileId = targetProfile,
                    personName = obj.getString("personName"),
                    phone = if (obj.isNull("phone")) null else obj.optString("phone"),
                    dueType = obj.optString("dueType", DueType.RECEIVABLE.name),
                    amount = obj.optDouble("amount", 0.0),
                    settled = obj.optBoolean("settled", false),
                    note = if (obj.isNull("note")) null else obj.optString("note")
                )
            )
        }

        importedProfiles
    }

    private suspend inline fun <T> runSafe(crossinline block: suspend () -> T): Result<T> =
        withContext(Dispatchers.IO) {
            try {
                Result.success(block())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}
