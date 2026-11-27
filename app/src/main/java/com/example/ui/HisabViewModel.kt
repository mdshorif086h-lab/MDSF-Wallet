package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccountProfile
import com.example.data.DueRecord
import com.example.data.DueType
import com.example.data.FundAccount
import com.example.data.FundType
import com.example.data.GoalIconKey
import com.example.data.LedgerTransaction
import com.example.data.ProfileCategory
import com.example.data.SappRepository
import com.example.data.SavingsGoal
import com.example.data.SecurityUtils
import com.example.data.ShoppingProductItem
import com.example.data.TransactionType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class DashboardMetrics(
    val todayRevenue: Double = 0.0,
    val todaySpending: Double = 0.0,
    val todayProfit: Double = 0.0,
    val todayCount: Int = 0,
    val marginPercent: Int = 0,
    val totalFundsBalance: Double = 0.0,
    val totalSavings: Double = 0.0,
    val totalReceivable: Double = 0.0,
    val totalPayable: Double = 0.0,
    val cartItemCount: Int = 0
)

class HisabViewModel(
    private val repository: SappRepository
) : ViewModel() {

    private val _selectedProfileId = MutableStateFlow<Long?>(null)
    private val _unlockedProfileIds = MutableStateFlow<Set<Long>>(emptySet())
    val unlockedProfileIds: StateFlow<Set<Long>> = _unlockedProfileIds.asStateFlow()

    private val _hideAmounts = MutableStateFlow(false)
    val hideAmounts: StateFlow<Boolean> = _hideAmounts.asStateFlow()

    private val _showIncomeOnDashboard = MutableStateFlow(false)
    val showIncomeOnDashboard: StateFlow<Boolean> = _showIncomeOnDashboard.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    val profilesState: StateFlow<UiState<List<AccountProfile>>> =
        repository.observeProfiles()
            .map<List<AccountProfile>, UiState<List<AccountProfile>>> { list ->
                if (list.isNotEmpty()) {
                    val currentSelected = _selectedProfileId.value
                    if (currentSelected == null || list.none { it.id == currentSelected }) {
                        _selectedProfileId.value = list.first().id
                    }
                }
                UiState.Success(list)
            }
            .catchDbError("profiles")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val activeProfile: StateFlow<AccountProfile?> = combine(profilesState, _selectedProfileId) { state, selectedId ->
        val list = (state as? UiState.Success)?.data ?: return@combine null
        list.firstOrNull { it.id == selectedId } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun <T> observeActiveProfileStream(
        label: String,
        streamFactory: (Long) -> Flow<List<T>>
    ): StateFlow<UiState<List<T>>> =
        _selectedProfileId
            .filterNotNull()
            .flatMapLatest { profileId ->
                streamFactory(profileId)
                    .map<List<T>, UiState<List<T>>> { UiState.Success(it) }
                    .catchDbError(label)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val transactionsState: StateFlow<UiState<List<LedgerTransaction>>> =
        observeActiveProfileStream("transactions") { pid ->
            repository.observeTransactions(pid)
        }

    val shoppingItemsState: StateFlow<UiState<List<ShoppingProductItem>>> =
        observeActiveProfileStream("shoppingItems") { pid ->
            repository.observeShoppingItems(pid)
        }

    val savingsGoalsState: StateFlow<UiState<List<SavingsGoal>>> =
        observeActiveProfileStream("savingsGoals") { pid ->
            repository.observeSavingsGoals(pid)
        }

    val fundsState: StateFlow<UiState<List<FundAccount>>> =
        observeActiveProfileStream("funds") { pid ->
            repository.observeFunds(pid)
        }

    val duesState: StateFlow<UiState<List<DueRecord>>> =
        observeActiveProfileStream("dues") { pid ->
            repository.observeDues(pid)
        }

    val dashboardMetrics: StateFlow<DashboardMetrics> = combine(
        transactionsState,
        shoppingItemsState,
        savingsGoalsState,
        fundsState,
        duesState
    ) { txState, shopState, savState, fundState, dueState ->
        val txs = (txState as? UiState.Success)?.data.orEmpty()
        val shops = (shopState as? UiState.Success)?.data.orEmpty()
        val goals = (savState as? UiState.Success)?.data.orEmpty()
        val funds = (fundState as? UiState.Success)?.data.orEmpty()
        val dues = (dueState as? UiState.Success)?.data.orEmpty()

        val startOfToday = SecurityUtils.startOfTodayMillis()
        val todayTxs = txs.filter { it.occurredAtMillis >= startOfToday }

        val todayInflow = todayTxs.filter { it.typeEnum.isCredit }.sumOf { it.amount }
        val todaySpend = todayTxs.filter { !it.typeEnum.isCredit }.sumOf { it.amount }
        val todayCost = todayTxs.filter { it.typeEnum == TransactionType.INCOME }.sumOf { it.costAmount }
        val todayProfit = (todayInflow - todayCost - todaySpend).coerceAtLeast(0.0)
        val marginPct = if (todayInflow > 0.0) {
            ((todayProfit / todayInflow) * 100.0).toInt().coerceIn(0, 100)
        } else 0

        DashboardMetrics(
            todayRevenue = todayInflow,
            todaySpending = todaySpend + todayCost,
            todayProfit = todayProfit,
            todayCount = todayTxs.size,
            marginPercent = marginPct,
            totalFundsBalance = funds.sumOf { it.balance },
            totalSavings = goals.sumOf { it.savedAmount },
            totalReceivable = dues.filter { !it.settled && it.dueTypeEnum == DueType.RECEIVABLE }.sumOf { it.amount },
            totalPayable = dues.filter { !it.settled && it.dueTypeEnum == DueType.PAYABLE }.sumOf { it.amount },
            cartItemCount = shops.count { it.inCart }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), DashboardMetrics())

    init {
        viewModelScope.launch {
            val result = repository.ensureDefaultProfileSetup()
            result.onSuccess { firstId ->
                if (firstId != null && _selectedProfileId.value == null) {
                    _selectedProfileId.value = firstId
                }
            }
        }
    }

    fun toggleHideAmounts() {
        _hideAmounts.value = !_hideAmounts.value
    }

    fun setShowIncomeOnDashboard(show: Boolean) {
        _showIncomeOnDashboard.value = show
    }

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun showMessage(message: String) {
        _actionMessage.value = message
    }

    fun selectProfile(profileId: Long) {
        _selectedProfileId.value = profileId
    }

    fun unlockProfile(profile: AccountProfile, enteredPin: String): Boolean {
        val hash = profile.pinHash ?: return true
        val ok = SecurityUtils.sha256Hex(enteredPin.trim()) == hash
        if (ok) {
            _unlockedProfileIds.value = _unlockedProfileIds.value + profile.id
            _selectedProfileId.value = profile.id
        }
        return ok
    }

    fun lockProfile(profileId: Long) {
        _unlockedProfileIds.value = _unlockedProfileIds.value - profileId
    }

    fun createProfile(
        name: String,
        category: ProfileCategory,
        currencySymbol: String,
        pin: String?
    ) {
        launchMutation("Profile created") {
            repository.createProfile(name, category, currencySymbol, pin)
                .map { newId ->
                    if (!pin.isNullOrBlank()) {
                        _unlockedProfileIds.value = _unlockedProfileIds.value + newId
                    }
                    _selectedProfileId.value = newId
                }
        }
    }

    fun updateActiveProfileSecurity(name: String, currencySymbol: String, newPin: String?) {
        val profile = activeProfile.value ?: return
        launchMutation("Profile updated") {
            repository.updateProfileSecurityAndCurrency(
                profile = profile,
                name = name,
                currencySymbol = currencySymbol,
                newPin = newPin
            ).onSuccess {
                if (newPin != null && newPin.isNotEmpty()) {
                    _unlockedProfileIds.value = _unlockedProfileIds.value + profile.id
                }
            }
        }
    }

    fun deleteProfile(profile: AccountProfile) {
        if (profile.primaryProfile) {
            _actionMessage.value = "Primary profile cannot be deleted"
            return
        }
        launchMutation("Profile deleted") {
            repository.deleteProfile(profile.id).onSuccess {
                _unlockedProfileIds.value = _unlockedProfileIds.value - profile.id
            }
        }
    }

    fun addTransaction(
        title: String,
        type: TransactionType,
        category: String,
        amount: Double,
        costAmount: Double,
        fundAccount: FundAccount?,
        note: String?
    ) {
        val profile = activeProfile.value ?: return
        launchMutation("Transaction saved") {
            repository.addTransaction(
                profileId = profile.id,
                title = title,
                type = type,
                category = category,
                amount = amount,
                costAmount = costAmount,
                fundAccount = fundAccount,
                note = note
            )
        }
    }

    fun deleteTransaction(transactionId: Long) {
        launchMutation("Transaction removed") {
            repository.deleteTransaction(transactionId)
        }
    }

    fun addShoppingOrProductItem(
        name: String,
        category: String,
        unitPrice: Double,
        costPrice: Double,
        quantity: Long,
        stockQuantity: Long,
        inCart: Boolean
    ) {
        val profile = activeProfile.value ?: return
        launchMutation(if (inCart) "Added to shopping cart" else "Product saved") {
            repository.addShoppingItem(
                profileId = profile.id,
                name = name,
                category = category,
                unitPrice = unitPrice,
                costPrice = costPrice,
                quantity = quantity,
                stockQuantity = stockQuantity,
                inCart = inCart
            )
        }
    }

    fun updateShoppingItem(
        item: ShoppingProductItem,
        quantity: Long = item.quantity,
        stockQuantity: Long = item.stockQuantity,
        inCart: Boolean = item.inCart,
        purchased: Boolean = item.purchased
    ) {
        launchMutation(null) {
            repository.updateShoppingItem(item, quantity, stockQuantity, inCart, purchased)
        }
    }

    fun deleteShoppingItem(itemId: Long) {
        launchMutation("Item deleted") {
            repository.deleteShoppingItem(itemId)
        }
    }

    fun checkoutCart(
        cartItems: List<ShoppingProductItem>,
        isPosSale: Boolean,
        fundAccount: FundAccount?,
        note: String?
    ) {
        val profile = activeProfile.value ?: return
        launchMutation(if (isPosSale) "Sale recorded" else "Shopping checkout saved") {
            repository.checkoutCart(
                profileId = profile.id,
                cartItems = cartItems,
                isPosSale = isPosSale,
                fundAccount = fundAccount,
                note = note
            )
        }
    }

    fun createSavingsGoal(
        title: String,
        targetAmount: Double,
        initialSaved: Double,
        iconKey: GoalIconKey
    ) {
        val profile = activeProfile.value ?: return
        launchMutation("Savings goal created") {
            repository.createSavingsGoal(profile.id, title, targetAmount, initialSaved, iconKey)
        }
    }

    fun recordSavingsMovement(
        goal: SavingsGoal,
        amount: Double,
        isDeposit: Boolean,
        fundAccount: FundAccount?,
        note: String?
    ) {
        val profile = activeProfile.value ?: return
        launchMutation(if (isDeposit) "Added to savings" else "Withdrawn from savings") {
            repository.recordSavingsMovement(profile.id, goal, amount, isDeposit, fundAccount, note)
        }
    }

    fun deleteSavingsGoal(goalId: Long) {
        launchMutation("Savings goal deleted") {
            repository.deleteSavingsGoal(goalId)
        }
    }

    fun saveFundAccount(existingFund: FundAccount?, name: String, fundType: FundType, balance: Double) {
        val profile = activeProfile.value ?: return
        launchMutation("Fund account saved") {
            repository.saveFundAccount(profile.id, existingFund, name, fundType, balance)
        }
    }

    fun deleteFundAccount(fundId: Long) {
        launchMutation("Fund deleted") {
            repository.deleteFundAccount(fundId)
        }
    }

    fun addDueRecord(
        personName: String,
        phone: String?,
        dueType: DueType,
        amount: Double,
        note: String?
    ) {
        val profile = activeProfile.value ?: return
        launchMutation("Due entry recorded") {
            repository.addDueRecord(profile.id, personName, phone, dueType, amount, note)
        }
    }

    fun settleDueRecord(due: DueRecord, fundAccount: FundAccount?) {
        val profile = activeProfile.value ?: return
        launchMutation("Due marked settled") {
            repository.settleDueRecord(profile.id, due, fundAccount)
        }
    }

    fun deleteDueRecord(dueId: Long) {
        launchMutation("Due entry removed") {
            repository.deleteDueRecord(dueId)
        }
    }

    fun recordPayOther(
        payeeName: String,
        category: String,
        amount: Double,
        fee: Double,
        fromFund: FundAccount?,
        note: String?
    ) {
        val profile = activeProfile.value ?: return
        launchMutation("Payment recorded") {
            repository.recordPayOther(profile.id, payeeName, category, amount, fee, fromFund, note)
        }
    }

    fun recordAgentCashOut(
        agentName: String,
        amount: Double,
        fee: Double,
        sourceFund: FundAccount?,
        destinationCashFund: FundAccount?,
        note: String?
    ) {
        val profile = activeProfile.value ?: return
        launchMutation("Agent cash out recorded") {
            repository.recordAgentCashOut(
                profileId = profile.id,
                agentName = agentName,
                amount = amount,
                fee = fee,
                sourceFund = sourceFund,
                destinationCashFund = destinationCashFund,
                note = note
            )
        }
    }

    fun recordFundTransfer(
        recipientLabel: String,
        amount: Double,
        fee: Double,
        fromFund: FundAccount?,
        toFund: FundAccount?,
        note: String?
    ) {
        val profile = activeProfile.value ?: return
        launchMutation("Transfer completed") {
            repository.recordFundTransfer(
                profileId = profile.id,
                recipientLabel = recipientLabel,
                amount = amount,
                fee = fee,
                fromFund = fromFund,
                toFund = toFund,
                note = note
            )
        }
    }

    fun prepareBackupExport(onReady: (String) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.exportBackupJson()
            _isBusy.value = false
            result.onSuccess { json ->
                onReady(json)
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Backup export failed"
            }
        }
    }

    fun importBackupJson(jsonString: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.importBackupJson(jsonString)
            _isBusy.value = false
            result.onSuccess { count ->
                _actionMessage.value = "Restored $count profile(s) from backup"
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Invalid backup file"
            }
        }
    }

    private fun launchMutation(
        successMessage: String?,
        block: suspend () -> Result<Unit>
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = block()
            _isBusy.value = false
            result.onSuccess {
                if (successMessage != null) {
                    _actionMessage.value = successMessage
                }
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Operation failed"
            }
        }
    }

    private fun <T> Flow<UiState<T>>.catchDbError(tagLabel: String): Flow<UiState<T>> =
        catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing $tagLabel", error)
            emit(UiState.Error(error.message ?: "Failed to load $tagLabel"))
        }

    private companion object {
        const val TAG = "SappVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
