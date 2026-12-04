package com.minimalledger.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        CategoryEntity::class,
        TransactionEntity::class,
        RecurringBillEntity::class,
        FixedAssetEntity::class,
        AssetSubItemEntity::class,
        SavingsGoalEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun recurringBillDao(): RecurringBillDao
    abstract fun fixedAssetDao(): FixedAssetDao
    abstract fun savingsGoalDao(): SavingsGoalDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE fixed_assets ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "minimal_ledger.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                getInstance(context).categoryDao().insertAll(defaultPresetCategories())
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }

        fun defaultPresetCategories(): List<CategoryEntity> = listOf(
            CategoryEntity(name = "餐饮", type = TransactionType.EXPENSE, iconKey = "restaurant", colorHex = 0xFFEF4444, sortOrder = 1, isPreset = true),
            CategoryEntity(name = "交通", type = TransactionType.EXPENSE, iconKey = "directions_car", colorHex = 0xFF3B82F6, sortOrder = 2, isPreset = true),
            CategoryEntity(name = "购物", type = TransactionType.EXPENSE, iconKey = "shopping_bag", colorHex = 0xFFF59E0B, sortOrder = 3, isPreset = true),
            CategoryEntity(name = "居家", type = TransactionType.EXPENSE, iconKey = "home", colorHex = 0xFF10B981, sortOrder = 4, isPreset = true),
            CategoryEntity(name = "数码", type = TransactionType.EXPENSE, iconKey = "devices", colorHex = 0xFF6366F1, sortOrder = 5, isPreset = true),
            CategoryEntity(name = "娱乐", type = TransactionType.EXPENSE, iconKey = "movie", colorHex = 0xFFEC4899, sortOrder = 6, isPreset = true),
            CategoryEntity(name = "医疗", type = TransactionType.EXPENSE, iconKey = "local_hospital", colorHex = 0xFF14B8A6, sortOrder = 7, isPreset = true),
            CategoryEntity(name = "宠物", type = TransactionType.EXPENSE, iconKey = "pets", colorHex = 0xFFF97316, sortOrder = 8, isPreset = true),
            CategoryEntity(name = "工资", type = TransactionType.INCOME, iconKey = "payments", colorHex = 0xFF16A34A, sortOrder = 9, isPreset = true),
            CategoryEntity(name = "副业", type = TransactionType.INCOME, iconKey = "work", colorHex = 0xFF0EA5E9, sortOrder = 10, isPreset = true),
            CategoryEntity(name = "理财", type = TransactionType.INCOME, iconKey = "trending_up", colorHex = 0xFF8B5CF6, sortOrder = 11, isPreset = true),
            CategoryEntity(name = "红包", type = TransactionType.INCOME, iconKey = "card_giftcard", colorHex = 0xFFE11D48, sortOrder = 12, isPreset = true)
        )
    }
}
