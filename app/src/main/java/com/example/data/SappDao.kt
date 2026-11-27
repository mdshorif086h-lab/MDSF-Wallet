package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SappDao {
    // Profiles
    @Query("SELECT * FROM profiles ORDER BY primaryProfile DESC, name COLLATE NOCASE ASC")
    fun observeProfiles(): Flow<List<AccountProfile>>

    @Query("SELECT COUNT(*) FROM profiles")
    suspend fun getProfileCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: AccountProfile): Long

    @Update
    suspend fun updateProfile(profile: AccountProfile)

    @Query("DELETE FROM profiles WHERE id = :profileId")
    suspend fun deleteProfileById(profileId: Long)

    // Transactions
    @Query("SELECT * FROM transactions WHERE profileId = :profileId ORDER BY occurredAtMillis DESC, id DESC")
    fun observeTransactions(profileId: Long): Flow<List<LedgerTransaction>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(tx: LedgerTransaction): Long

    @Query("DELETE FROM transactions WHERE id = :txId")
    suspend fun deleteTransactionById(txId: Long)

    // Shopping & Products
    @Query("SELECT * FROM shopping_items WHERE profileId = :profileId ORDER BY inCart DESC, purchased ASC, name COLLATE NOCASE ASC")
    fun observeShoppingItems(profileId: Long): Flow<List<ShoppingProductItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShoppingItem(item: ShoppingProductItem): Long

    @Update
    suspend fun updateShoppingItem(item: ShoppingProductItem)

    @Query("DELETE FROM shopping_items WHERE id = :itemId")
    suspend fun deleteShoppingItemById(itemId: Long)

    // Savings Goals
    @Query("SELECT * FROM savings_goals WHERE profileId = :profileId ORDER BY title COLLATE NOCASE ASC")
    fun observeSavingsGoals(profileId: Long): Flow<List<SavingsGoal>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavingsGoal(goal: SavingsGoal): Long

    @Update
    suspend fun updateSavingsGoal(goal: SavingsGoal)

    @Query("DELETE FROM savings_goals WHERE id = :goalId")
    suspend fun deleteSavingsGoalById(goalId: Long)

    // Funds
    @Query("SELECT * FROM funds WHERE profileId = :profileId ORDER BY name COLLATE NOCASE ASC")
    fun observeFunds(profileId: Long): Flow<List<FundAccount>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFund(fund: FundAccount): Long

    @Update
    suspend fun updateFund(fund: FundAccount)

    @Query("DELETE FROM funds WHERE id = :fundId")
    suspend fun deleteFundById(fundId: Long)

    // Dues
    @Query("SELECT * FROM dues WHERE profileId = :profileId ORDER BY settled ASC, amount DESC")
    fun observeDues(profileId: Long): Flow<List<DueRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDue(due: DueRecord): Long

    @Update
    suspend fun updateDue(due: DueRecord)

    @Query("DELETE FROM dues WHERE id = :dueId")
    suspend fun deleteDueById(dueId: Long)

    // Snapshot queries for JSON Backup Export
    @Query("SELECT * FROM profiles")
    suspend fun getAllProfilesOnce(): List<AccountProfile>

    @Query("SELECT * FROM transactions")
    suspend fun getAllTransactionsOnce(): List<LedgerTransaction>

    @Query("SELECT * FROM shopping_items")
    suspend fun getAllShoppingItemsOnce(): List<ShoppingProductItem>

    @Query("SELECT * FROM savings_goals")
    suspend fun getAllSavingsGoalsOnce(): List<SavingsGoal>

    @Query("SELECT * FROM funds")
    suspend fun getAllFundsOnce(): List<FundAccount>

    @Query("SELECT * FROM dues")
    suspend fun getAllDuesOnce(): List<DueRecord>

    @Transaction
    suspend fun createProfileWithDefaultFunds(profile: AccountProfile): Long {
        val profileId = insertProfile(profile)
        insertFund(
            FundAccount(
                profileId = profileId,
                name = "Cash Wallet",
                fundType = FundType.CASH.name,
                balance = 0.0
            )
        )
        insertFund(
            FundAccount(
                profileId = profileId,
                name = "bKash / Mobile",
                fundType = FundType.MOBILE_BANKING.name,
                balance = 0.0
            )
        )
        return profileId
    }

    @Transaction
    suspend fun insertTransactionAndAdjustFund(
        tx: LedgerTransaction,
        fundAccount: FundAccount?
    ) {
        insertTransaction(tx)
        if (fundAccount != null) {
            val delta = if (tx.typeEnum.isCredit) tx.amount else -tx.amount
            updateFund(
                fundAccount.copy(
                    balance = fundAccount.balance + delta,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    @Transaction
    suspend fun checkoutCartAtomic(
        tx: LedgerTransaction,
        updatedItems: List<ShoppingProductItem>,
        updatedFund: FundAccount?
    ) {
        insertTransaction(tx)
        updatedItems.forEach { updateShoppingItem(it) }
        if (updatedFund != null) {
            updateFund(updatedFund)
        }
    }

    @Transaction
    suspend fun recordSavingsMovementAtomic(
        updatedGoal: SavingsGoal,
        tx: LedgerTransaction,
        updatedFund: FundAccount?
    ) {
        updateSavingsGoal(updatedGoal)
        insertTransaction(tx)
        if (updatedFund != null) {
            updateFund(updatedFund)
        }
    }

    @Transaction
    suspend fun addDueWithTransactionAtomic(
        due: DueRecord,
        tx: LedgerTransaction
    ) {
        insertDue(due)
        insertTransaction(tx)
    }

    @Transaction
    suspend fun settleDueAtomic(
        updatedDue: DueRecord,
        tx: LedgerTransaction,
        updatedFund: FundAccount?
    ) {
        updateDue(updatedDue)
        insertTransaction(tx)
        if (updatedFund != null) {
            updateFund(updatedFund)
        }
    }

    @Transaction
    suspend fun transferBetweenFundsAtomic(
        tx: LedgerTransaction,
        fromFund: FundAccount?,
        fromDelta: Double,
        toFund: FundAccount?,
        toDelta: Double
    ) {
        insertTransaction(tx)
        val now = System.currentTimeMillis()
        if (fromFund != null && toFund != null && fromFund.id == toFund.id) {
            updateFund(
                fromFund.copy(
                    balance = fromFund.balance + fromDelta + toDelta,
                    updatedAtMillis = now
                )
            )
        } else {
            if (fromFund != null) {
                updateFund(
                    fromFund.copy(
                        balance = fromFund.balance + fromDelta,
                        updatedAtMillis = now
                    )
                )
            }
            if (toFund != null) {
                updateFund(
                    toFund.copy(
                        balance = toFund.balance + toDelta,
                        updatedAtMillis = now
                    )
                )
            }
        }
    }
}
