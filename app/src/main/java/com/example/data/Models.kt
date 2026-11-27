package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class ProfileCategory(val label: String) {
    PERSONAL("Personal"),
    BUSINESS("Business"),
    SHOP("Shop"),
    FAMILY("Family"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String?): ProfileCategory =
            entries.firstOrNull { it.name == raw } ?: PERSONAL
    }
}

enum class TransactionType(val label: String, val isCredit: Boolean) {
    INCOME("Income / Sale", true),
    EXPENSE("Expense", false),
    SHOPPING("Shopping", false),
    SAVING_DEPOSIT("Saving Deposit", false),
    SAVING_WITHDRAW("Saving Withdraw", true),
    DUE_GIVEN("Due Given", false),
    DUE_RECEIVED("Due Received", true),
    PAY_OTHER("Pay Other", false),
    AGENT_CASH_OUT("Agent Cash Out", false),
    TRANSFER("Transfer", false);

    companion object {
        fun fromRaw(raw: String?): TransactionType =
            entries.firstOrNull { it.name == raw } ?: EXPENSE
    }
}

enum class FundType(val label: String) {
    CASH("Cash"),
    MOBILE_BANKING("Mobile Wallet"),
    BANK("Bank"),
    CARD("Card");

    companion object {
        fun fromRaw(raw: String?): FundType =
            entries.firstOrNull { it.name == raw } ?: CASH
    }
}

enum class GoalIconKey(val label: String) {
    VAULT("Vault"),
    EMERGENCY("Emergency"),
    TRAVEL("Travel"),
    GADGET("Gadget"),
    HOME("Home"),
    EDUCATION("Education");

    companion object {
        fun fromRaw(raw: String?): GoalIconKey =
            entries.firstOrNull { it.name == raw } ?: VAULT
    }
}

enum class DueType(val label: String) {
    RECEIVABLE("Receivable (Will Get)"),
    PAYABLE("Payable (Will Pay)");

    companion object {
        fun fromRaw(raw: String?): DueType =
            entries.firstOrNull { it.name == raw } ?: RECEIVABLE
    }
}

@Entity(tableName = "profiles")
data class AccountProfile(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val category: String = ProfileCategory.PERSONAL.name,
    val currencySymbol: String = "৳",
    val pinHash: String? = null,
    val primaryProfile: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val categoryEnum: ProfileCategory
        get() = ProfileCategory.fromRaw(category)

    val hasPinLock: Boolean
        get() = !pinHash.isNullOrBlank()
}

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = AccountProfile::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("profileId"), Index("occurredAtMillis")]
)
data class LedgerTransaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val profileId: Long,
    val title: String,
    val type: String = TransactionType.EXPENSE.name,
    val category: String = "General",
    val amount: Double = 0.0,
    val costAmount: Double = 0.0,
    val fundName: String = "Cash",
    val note: String? = null,
    val itemCount: Long = 1L,
    val occurredAtMillis: Long = System.currentTimeMillis()
) {
    val typeEnum: TransactionType
        get() = TransactionType.fromRaw(type)
}

@Entity(
    tableName = "shopping_items",
    foreignKeys = [
        ForeignKey(
            entity = AccountProfile::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("profileId")]
)
data class ShoppingProductItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val profileId: Long,
    val name: String,
    val category: String = "General",
    val unitPrice: Double = 0.0,
    val costPrice: Double = 0.0,
    val quantity: Long = 1L,
    val stockQuantity: Long = 0L,
    val inCart: Boolean = true,
    val purchased: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "savings_goals",
    foreignKeys = [
        ForeignKey(
            entity = AccountProfile::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("profileId")]
)
data class SavingsGoal(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val profileId: Long,
    val title: String,
    val targetAmount: Double = 1000.0,
    val savedAmount: Double = 0.0,
    val iconKey: String = GoalIconKey.VAULT.name,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val iconEnum: GoalIconKey
        get() = GoalIconKey.fromRaw(iconKey)

    val progressFraction: Float
        get() = if (targetAmount <= 0.0) 0f else (savedAmount / targetAmount).toFloat().coerceIn(0f, 1f)
}

@Entity(
    tableName = "funds",
    foreignKeys = [
        ForeignKey(
            entity = AccountProfile::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("profileId")]
)
data class FundAccount(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val profileId: Long,
    val name: String,
    val fundType: String = FundType.CASH.name,
    val balance: Double = 0.0,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val fundTypeEnum: FundType
        get() = FundType.fromRaw(fundType)
}

@Entity(
    tableName = "dues",
    foreignKeys = [
        ForeignKey(
            entity = AccountProfile::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("profileId")]
)
data class DueRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val profileId: Long,
    val personName: String,
    val phone: String? = null,
    val dueType: String = DueType.RECEIVABLE.name,
    val amount: Double = 0.0,
    val settled: Boolean = false,
    val note: String? = null,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val dueTypeEnum: DueType
        get() = DueType.fromRaw(dueType)
}
