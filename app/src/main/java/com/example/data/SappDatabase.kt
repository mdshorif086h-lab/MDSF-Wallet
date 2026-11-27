package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        AccountProfile::class,
        LedgerTransaction::class,
        ShoppingProductItem::class,
        SavingsGoal::class,
        FundAccount::class,
        DueRecord::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SappDatabase : RoomDatabase() {
    abstract fun sappDao(): SappDao

    companion object {
        @Volatile
        private var INSTANCE: SappDatabase? = null

        fun getInstance(context: Context): SappDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SappDatabase::class.java,
                    "sapp_hisab_vault.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
