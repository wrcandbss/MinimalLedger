package com.minimalledger.app.data.repository

import android.content.Context
import android.net.Uri
import com.minimalledger.app.data.db.AppDatabase
import com.minimalledger.app.data.db.AssetSubItemEntity
import com.minimalledger.app.data.db.CategoryEntity
import com.minimalledger.app.data.db.FixedAssetEntity
import com.minimalledger.app.data.db.FixedAssetWithSubItems
import com.minimalledger.app.data.db.RecurringBillEntity
import com.minimalledger.app.data.db.SavingsGoalEntity
import com.minimalledger.app.data.db.TransactionEntity
import com.minimalledger.app.domain.FinanceCalculator
import com.minimalledger.app.widget.QuickBookWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID

class LedgerRepository(
    private val context: Context,
    private val db: AppDatabase
) {
    val categoriesFlow: Flow<List<CategoryEntity>> = db.categoryDao().observeAll()
    val transactionsFlow: Flow<List<TransactionEntity>> = db.transactionDao().observeAll()
    val totalIncomeFlow: Flow<Double> = db.transactionDao().observeTotalIncome()
    val totalExpenseFlow: Flow<Double> = db.transactionDao().observeTotalExpense()
    val recurringBillsFlow: Flow<List<RecurringBillEntity>> = db.recurringBillDao().observeAll()
    val assetsFlow: Flow<List<FixedAssetWithSubItems>> = db.fixedAssetDao().observeAllWithSubItems()
    val savingsGoalsFlow: Flow<List<SavingsGoalEntity>> = db.savingsGoalDao().observeAll()

    // --- Categories ---
    suspend fun saveCategory(category: CategoryEntity): Long {
        return if (category.id == 0L) {
            db.categoryDao().insert(category)
        } else {
            val oldName = db.categoryDao().getById(category.id)?.name ?: category.name
            db.categoryDao().update(category)
            // Cascade update all matching historical transactions & recurring bills
            db.transactionDao().syncCategoryMetadata(
                categoryId = category.id,
                oldName = oldName,
                newName = category.name,
                newIcon = category.iconKey,
                newColor = category.colorHex
            )
            db.recurringBillDao().syncCategoryMetadata(
                categoryId = category.id,
                newName = category.name,
                newIcon = category.iconKey,
                newColor = category.colorHex
            )
            QuickBookWidgetProvider.triggerRefresh(context)
            category.id
        }
    }

    suspend fun deleteCategory(category: CategoryEntity) {
        db.categoryDao().delete(category)
    }

    suspend fun saveCategoryOrder(orderedCategories: List<CategoryEntity>) {
        val updated = orderedCategories.mapIndexed { index, entity ->
            entity.copy(sortOrder = index + 1)
        }
        db.categoryDao().updateAll(updated)
        QuickBookWidgetProvider.triggerRefresh(context)
    }

    suspend fun clearAllPresetCategories() {
        db.categoryDao().deleteAllPresets()
    }

    suspend fun clearAllCategories() {
        db.categoryDao().deleteAll()
    }

    suspend fun restoreDefaultPresets() {
        db.categoryDao().insertAll(AppDatabase.defaultPresetCategories())
    }

    // --- Transactions ---
    suspend fun saveTransaction(tx: TransactionEntity): Long {
        val id = if (tx.id == 0L) {
            db.transactionDao().insert(tx)
        } else {
            db.transactionDao().update(tx)
            tx.id
        }
        QuickBookWidgetProvider.triggerRefresh(context)
        return id
    }

    suspend fun deleteTransaction(tx: TransactionEntity) {
        db.transactionDao().delete(tx)
        QuickBookWidgetProvider.triggerRefresh(context)
    }

    // --- Recurring Bills ---
    suspend fun saveRecurringBill(bill: RecurringBillEntity): Long {
        return if (bill.id == 0L) {
            db.recurringBillDao().insert(bill)
        } else {
            db.recurringBillDao().update(bill)
            bill.id
        }
    }

    suspend fun deleteRecurringBill(bill: RecurringBillEntity) {
        db.recurringBillDao().delete(bill)
    }

    /**
     * Checks all active recurring bills against today's date.
     * - autoPost == true: posts transaction immediately and advances nextTriggerEpochDay.
     * - autoPost == false: marks pendingConfirm = true and returns those needing notification.
     */
    suspend fun processDueRecurringBills(todayEpochDay: Long = LocalDate.now().toEpochDay()): List<RecurringBillEntity> {
        val allBills = db.recurringBillDao().getAll()
        val billsToNotify = mutableListOf<RecurringBillEntity>()
        val zone = ZoneId.systemDefault()

        for (bill in allBills) {
            if (!bill.isActive) continue
            if (bill.nextTriggerEpochDay <= todayEpochDay) {
                if (bill.autoPost) {
                    var cursorDay = bill.nextTriggerEpochDay
                    var safety = 0
                    while (cursorDay <= todayEpochDay && safety < 24) {
                        val triggerDate = LocalDate.ofEpochDay(cursorDay)
                        val triggerMillis = triggerDate
                            .atTime(LocalTime.of(bill.hour.coerceIn(0, 23), bill.minute.coerceIn(0, 59)))
                            .atZone(zone)
                            .toInstant()
                            .toEpochMilli()
                        db.transactionDao().insert(
                            TransactionEntity(
                                type = bill.type,
                                amount = bill.amount,
                                categoryId = bill.categoryId,
                                categoryNameSnapshot = bill.categoryName,
                                categoryIconSnapshot = bill.categoryIcon,
                                categoryColorSnapshot = bill.categoryColor,
                                timestampMillis = triggerMillis,
                                note = if (bill.note.isNotBlank()) "${bill.title} · ${bill.note}" else "${bill.title} (周期自动入账)",
                                recurringBillId = bill.id
                            )
                        )
                        cursorDay = FinanceCalculator.calculateNextOccurrence(
                            fromEpochDay = cursorDay,
                            frequency = bill.frequency,
                            dayOfWeek = bill.dayOfWeek,
                            dayOfMonth = bill.dayOfMonth,
                            monthOfYear = bill.monthOfYear
                        )
                        safety++
                    }
                    db.recurringBillDao().update(
                        bill.copy(nextTriggerEpochDay = cursorDay, pendingConfirm = false)
                    )
                    QuickBookWidgetProvider.triggerRefresh(context)
                } else {
                    if (!bill.pendingConfirm) {
                        val updated = bill.copy(pendingConfirm = true)
                        db.recurringBillDao().update(updated)
                        billsToNotify.add(updated)
                    } else {
                        billsToNotify.add(bill)
                    }
                }
            }
        }
        return billsToNotify
    }

    suspend fun confirmRecurringBill(billId: Long): Boolean {
        val bill = db.recurringBillDao().getById(billId) ?: return false
        val zone = ZoneId.systemDefault()
        val triggerDate = LocalDate.ofEpochDay(bill.nextTriggerEpochDay)
        val triggerMillis = triggerDate
            .atTime(LocalTime.of(bill.hour.coerceIn(0, 23), bill.minute.coerceIn(0, 59)))
            .atZone(zone)
            .toInstant()
            .toEpochMilli()

        db.transactionDao().insert(
            TransactionEntity(
                type = bill.type,
                amount = bill.amount,
                categoryId = bill.categoryId,
                categoryNameSnapshot = bill.categoryName,
                categoryIconSnapshot = bill.categoryIcon,
                categoryColorSnapshot = bill.categoryColor,
                timestampMillis = triggerMillis,
                note = if (bill.note.isNotBlank()) "${bill.title} · ${bill.note}" else "${bill.title} (周期确认入账)",
                recurringBillId = bill.id
            )
        )

        var nextDay = FinanceCalculator.calculateNextOccurrence(
            fromEpochDay = bill.nextTriggerEpochDay,
            frequency = bill.frequency,
            dayOfWeek = bill.dayOfWeek,
            dayOfMonth = bill.dayOfMonth,
            monthOfYear = bill.monthOfYear
        )
        val today = LocalDate.now().toEpochDay()
        if (nextDay <= today) {
            nextDay = FinanceCalculator.calculateNextOccurrence(
                fromEpochDay = today,
                frequency = bill.frequency,
                dayOfWeek = bill.dayOfWeek,
                dayOfMonth = bill.dayOfMonth,
                monthOfYear = bill.monthOfYear
            )
        }
        db.recurringBillDao().update(
            bill.copy(nextTriggerEpochDay = nextDay, pendingConfirm = false)
        )
        QuickBookWidgetProvider.triggerRefresh(context)
        return true
    }

    suspend fun skipRecurringBillOccurrence(bill: RecurringBillEntity) {
        val today = LocalDate.now().toEpochDay()
        val baseDay = maxOf(bill.nextTriggerEpochDay, today)
        val nextDay = FinanceCalculator.calculateNextOccurrence(
            fromEpochDay = baseDay,
            frequency = bill.frequency,
            dayOfWeek = bill.dayOfWeek,
            dayOfMonth = bill.dayOfMonth,
            monthOfYear = bill.monthOfYear
        )
        db.recurringBillDao().update(
            bill.copy(nextTriggerEpochDay = nextDay, pendingConfirm = false)
        )
    }

    // --- Fixed Assets & Sub-items ---
    suspend fun saveFixedAssetWithSubItems(
        asset: FixedAssetEntity,
        subItems: List<AssetSubItemEntity>
    ): Long {
        val assetId = if (asset.id == 0L) {
            val minOrder = db.fixedAssetDao().getMinSortOrder() ?: 0
            db.fixedAssetDao().insertAsset(asset.copy(sortOrder = minOrder - 1))
        } else {
            db.fixedAssetDao().updateAsset(asset)
            db.fixedAssetDao().deleteSubItemsForAsset(asset.id)
            asset.id
        }
        if (subItems.isNotEmpty()) {
            db.fixedAssetDao().insertSubItems(
                subItems.map { it.copy(id = 0, assetId = assetId) }
            )
        }
        return assetId
    }

    suspend fun saveAssetCustomOrder(orderedAssets: List<FixedAssetEntity>) {
        val updated = orderedAssets.mapIndexed { index, entity ->
            entity.copy(sortOrder = index)
        }
        db.fixedAssetDao().updateAssets(updated)
    }

    suspend fun deleteFixedAsset(asset: FixedAssetEntity) {
        deleteLocalImage(asset.imagePath)
        db.fixedAssetDao().deleteAsset(asset)
    }

    suspend fun updateFixedAsset(asset: FixedAssetEntity) {
        db.fixedAssetDao().updateAsset(asset)
    }

    suspend fun updateSubItem(subItem: AssetSubItemEntity) {
        db.fixedAssetDao().updateSubItem(subItem)
    }

    // --- Savings Goals ---
    suspend fun saveSavingsGoal(goal: SavingsGoalEntity): Long {
        return if (goal.id == 0L) {
            db.savingsGoalDao().insert(goal)
        } else {
            db.savingsGoalDao().update(goal)
            goal.id
        }
    }

    suspend fun deleteSavingsGoal(goal: SavingsGoalEntity) {
        deleteLocalImage(goal.coverImagePath)
        db.savingsGoalDao().delete(goal)
    }

    // --- Private Directory Image Storage ---
    suspend fun copyImageToPrivateStorage(uri: Uri, folderName: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, folderName)
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, "img_${UUID.randomUUID()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                file.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            file.absolutePath
        }.getOrNull()
    }

    fun deleteLocalImage(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val f = File(path)
            if (f.exists() && f.absolutePath.startsWith(context.filesDir.absolutePath)) {
                f.delete()
            }
        }
    }
}
