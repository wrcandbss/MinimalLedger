package com.minimalledger.app.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

object TransactionType {
    const val EXPENSE = "EXPENSE"
    const val INCOME = "INCOME"
    const val BOTH = "BOTH"
}

object RecurringFrequency {
    const val DAILY = "DAILY"
    const val WEEKLY = "WEEKLY"
    const val MONTHLY = "MONTHLY"
    const val YEARLY = "YEARLY"
}

@Serializable
@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String = TransactionType.EXPENSE, // EXPENSE, INCOME, BOTH
    val iconKey: String,
    val colorHex: Long,
    val sortOrder: Int = 0,
    val isPreset: Boolean = false
)

@Serializable
@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["timestampMillis"]),
        Index(value = ["categoryId"]),
        Index(value = ["linkedGoalId"])
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // EXPENSE or INCOME
    val amount: Double,
    val categoryId: Long? = null,
    val categoryNameSnapshot: String,
    val categoryIconSnapshot: String,
    val categoryColorSnapshot: Long,
    val timestampMillis: Long,
    val note: String = "",
    val linkedGoalId: Long? = null,
    val recurringBillId: Long? = null
)

@Serializable
@Entity(tableName = "recurring_bills")
data class RecurringBillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val type: String = TransactionType.EXPENSE,
    val amount: Double,
    val categoryId: Long? = null,
    val categoryName: String,
    val categoryIcon: String,
    val categoryColor: Long,
    val frequency: String = RecurringFrequency.MONTHLY,
    val dayOfWeek: Int = 1, // 1..7 (Monday..Sunday)
    val dayOfMonth: Int = 1, // 1..31
    val monthOfYear: Int = 1, // 1..12
    val hour: Int = 9,
    val minute: Int = 0,
    val autoPost: Boolean = true,
    val nextTriggerEpochDay: Long,
    val pendingConfirm: Boolean = false,
    val isActive: Boolean = true,
    val note: String = ""
)

@Serializable
@Entity(tableName = "fixed_assets")
data class FixedAssetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val purchasePrice: Double,
    val purchaseDateEpochDay: Long,
    val warrantyEndEpochDay: Long? = null,
    val reminderDaysBefore: Int = 7, // 0 = off, e.g. 7 or 30
    val imagePath: String? = null,
    val note: String = "",
    val isRetired: Boolean = false,
    val retiredEpochDay: Long? = null,
    val lastNotifiedEpochDay: Long? = null,
    val sortOrder: Int = 0
)

@Serializable
@Entity(
    tableName = "asset_sub_items",
    foreignKeys = [
        ForeignKey(
            entity = FixedAssetEntity::class,
            parentColumns = ["id"],
            childColumns = ["assetId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["assetId"])]
)
data class AssetSubItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val assetId: Long,
    val name: String, // e.g., 碎屏险, 延保服务
    val expiryEpochDay: Long,
    val cost: Double = 0.0,
    val reminderDaysBefore: Int = 7,
    val note: String = "",
    val lastNotifiedEpochDay: Long? = null
)

@Serializable
@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val targetAmount: Double,
    val targetDateEpochDay: Long? = null,
    val coverImagePath: String? = null,
    val iconKey: String = "savings",
    val colorHex: Long = 0xFF0EA5E9,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val note: String = ""
)
