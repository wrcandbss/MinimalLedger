package com.minimalledger.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class FixedAssetWithSubItems(
    @Embedded val asset: FixedAssetEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "assetId"
    )
    val subItems: List<AssetSubItemEntity>
)

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, id ASC")
    suspend fun getAll(): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun getById(id: Long): CategoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(category: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(categories: List<CategoryEntity>)

    @Update
    suspend fun update(category: CategoryEntity)

    @Update
    suspend fun updateAll(categories: List<CategoryEntity>)

    @Delete
    suspend fun delete(category: CategoryEntity)

    @Query("DELETE FROM categories WHERE isPreset = 1")
    suspend fun deleteAllPresets()

    @Query("DELETE FROM categories")
    suspend fun deleteAll()
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY timestampMillis DESC, id DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY timestampMillis DESC, id DESC")
    suspend fun getAll(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE timestampMillis BETWEEN :startMillis AND :endMillis ORDER BY timestampMillis DESC, id DESC")
    suspend fun getInRange(startMillis: Long, endMillis: Long): List<TransactionEntity>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE type = 'INCOME'")
    fun observeTotalIncome(): Flow<Double>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE type = 'EXPENSE'")
    fun observeTotalExpense(): Flow<Double>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE type = 'INCOME'")
    suspend fun getTotalIncome(): Double

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE type = 'EXPENSE'")
    suspend fun getTotalExpense(): Double

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE type = 'EXPENSE' AND timestampMillis BETWEEN :startMillis AND :endMillis")
    suspend fun getExpenseInRange(startMillis: Long, endMillis: Long): Double

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE type = 'INCOME' AND timestampMillis BETWEEN :startMillis AND :endMillis")
    suspend fun getIncomeInRange(startMillis: Long, endMillis: Long): Double

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(tx: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(txs: List<TransactionEntity>)

    @Update
    suspend fun update(tx: TransactionEntity)

    @Delete
    suspend fun delete(tx: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()

    @Query(
        """
        UPDATE transactions
        SET categoryNameSnapshot = :newName,
            categoryIconSnapshot = :newIcon,
            categoryColorSnapshot = :newColor,
            categoryId = :categoryId
        WHERE categoryId = :categoryId
           OR (categoryId IS NULL AND categoryNameSnapshot = :oldName)
        """
    )
    suspend fun syncCategoryMetadata(
        categoryId: Long,
        oldName: String,
        newName: String,
        newIcon: String,
        newColor: Long
    )
}

@Dao
interface RecurringBillDao {
    @Query("SELECT * FROM recurring_bills ORDER BY pendingConfirm DESC, nextTriggerEpochDay ASC, id DESC")
    fun observeAll(): Flow<List<RecurringBillEntity>>

    @Query("SELECT * FROM recurring_bills")
    suspend fun getAll(): List<RecurringBillEntity>

    @Query("SELECT * FROM recurring_bills WHERE id = :id")
    suspend fun getById(id: Long): RecurringBillEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bill: RecurringBillEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(bills: List<RecurringBillEntity>)

    @Update
    suspend fun update(bill: RecurringBillEntity)

    @Delete
    suspend fun delete(bill: RecurringBillEntity)

    @Query("DELETE FROM recurring_bills")
    suspend fun deleteAll()

    @Query(
        """
        UPDATE recurring_bills
        SET categoryName = :newName,
            categoryIcon = :newIcon,
            categoryColor = :newColor
        WHERE categoryId = :categoryId
        """
    )
    suspend fun syncCategoryMetadata(
        categoryId: Long,
        newName: String,
        newIcon: String,
        newColor: Long
    )
}

@Dao
interface FixedAssetDao {
    @Transaction
    @Query("SELECT * FROM fixed_assets ORDER BY sortOrder ASC, isRetired ASC, purchaseDateEpochDay DESC, id DESC")
    fun observeAllWithSubItems(): Flow<List<FixedAssetWithSubItems>>

    @Transaction
    @Query("SELECT * FROM fixed_assets")
    suspend fun getAllWithSubItems(): List<FixedAssetWithSubItems>

    @Query("SELECT MIN(sortOrder) FROM fixed_assets")
    suspend fun getMinSortOrder(): Int?

    @Update
    suspend fun updateAssets(assets: List<FixedAssetEntity>)

    @Query("SELECT * FROM fixed_assets")
    suspend fun getAllAssets(): List<FixedAssetEntity>

    @Query("SELECT * FROM asset_sub_items")
    suspend fun getAllSubItems(): List<AssetSubItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAsset(asset: FixedAssetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAssets(assets: List<FixedAssetEntity>)

    @Update
    suspend fun updateAsset(asset: FixedAssetEntity)

    @Delete
    suspend fun deleteAsset(asset: FixedAssetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubItem(subItem: AssetSubItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubItems(subItems: List<AssetSubItemEntity>)

    @Update
    suspend fun updateSubItem(subItem: AssetSubItemEntity)

    @Delete
    suspend fun deleteSubItem(subItem: AssetSubItemEntity)

    @Query("DELETE FROM asset_sub_items WHERE assetId = :assetId")
    suspend fun deleteSubItemsForAsset(assetId: Long)

    @Query("DELETE FROM asset_sub_items")
    suspend fun deleteAllSubItems()

    @Query("DELETE FROM fixed_assets")
    suspend fun deleteAllAssets()
}

@Dao
interface SavingsGoalDao {
    @Query("SELECT * FROM savings_goals ORDER BY createdAtMillis DESC, id DESC")
    fun observeAll(): Flow<List<SavingsGoalEntity>>

    @Query("SELECT * FROM savings_goals ORDER BY createdAtMillis DESC, id DESC")
    suspend fun getAll(): List<SavingsGoalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(goal: SavingsGoalEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(goals: List<SavingsGoalEntity>)

    @Update
    suspend fun update(goal: SavingsGoalEntity)

    @Delete
    suspend fun delete(goal: SavingsGoalEntity)

    @Query("DELETE FROM savings_goals")
    suspend fun deleteAll()
}
