package com.minimalledger.app.data.backup

import android.content.Context
import android.net.Uri
import com.minimalledger.app.data.db.AppDatabase
import com.minimalledger.app.data.db.AssetSubItemEntity
import com.minimalledger.app.data.db.CategoryEntity
import com.minimalledger.app.data.db.FixedAssetEntity
import com.minimalledger.app.data.db.RecurringBillEntity
import com.minimalledger.app.data.db.SavingsGoalEntity
import com.minimalledger.app.data.db.TransactionEntity
import com.minimalledger.app.widget.QuickBookWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Serializable
data class LedgerBackupPayload(
    val version: Int = 1,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val categories: List<CategoryEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val recurringBills: List<RecurringBillEntity> = emptyList(),
    val fixedAssets: List<FixedAssetEntity> = emptyList(),
    val assetSubItems: List<AssetSubItemEntity> = emptyList(),
    val savingsGoals: List<SavingsGoalEntity> = emptyList()
)

class BackupManager(
    private val context: Context,
    private val db: AppDatabase
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun exportJsonToUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = LedgerBackupPayload(
                categories = db.categoryDao().getAll(),
                transactions = db.transactionDao().getAll(),
                recurringBills = db.recurringBillDao().getAll(),
                fixedAssets = db.fixedAssetDao().getAllAssets(),
                assetSubItems = db.fixedAssetDao().getAllSubItems(),
                savingsGoals = db.savingsGoalDao().getAll()
            )
            val content = json.encodeToString(payload)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
            } ?: error("无法打开导出文件流")
            "已导出 ${payload.transactions.size} 条账单、${payload.fixedAssets.size} 项资产、${payload.savingsGoals.size} 个目标"
        }
    }

    suspend fun importJsonFromUri(uri: Uri, replaceExisting: Boolean): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: error("无法读取备份文件")

            val payload = json.decodeFromString<LedgerBackupPayload>(raw)

            if (replaceExisting) {
                db.transactionDao().deleteAll()
                db.recurringBillDao().deleteAll()
                db.fixedAssetDao().deleteAllSubItems()
                db.fixedAssetDao().deleteAllAssets()
                db.savingsGoalDao().deleteAll()
                db.categoryDao().deleteAll()

                if (payload.categories.isNotEmpty()) db.categoryDao().insertAll(payload.categories)
                if (payload.savingsGoals.isNotEmpty()) db.savingsGoalDao().insertAll(payload.savingsGoals)
                if (payload.fixedAssets.isNotEmpty()) db.fixedAssetDao().insertAssets(payload.fixedAssets)
                if (payload.assetSubItems.isNotEmpty()) db.fixedAssetDao().insertSubItems(payload.assetSubItems)
                if (payload.recurringBills.isNotEmpty()) db.recurringBillDao().insertAll(payload.recurringBills)
                if (payload.transactions.isNotEmpty()) db.transactionDao().insertAll(payload.transactions)
            } else {
                // Merge without overwriting local IDs
                val oldGoalIdToNew = mutableMapOf<Long, Long>()
                payload.savingsGoals.forEach { goal ->
                    val newId = db.savingsGoalDao().insert(goal.copy(id = 0))
                    oldGoalIdToNew[goal.id] = newId
                }
                val oldCatIdToNew = mutableMapOf<Long, Long>()
                payload.categories.forEach { cat ->
                    val newId = db.categoryDao().insert(cat.copy(id = 0))
                    oldCatIdToNew[cat.id] = newId
                }
                val oldAssetIdToNew = mutableMapOf<Long, Long>()
                payload.fixedAssets.forEach { asset ->
                    val newId = db.fixedAssetDao().insertAsset(asset.copy(id = 0))
                    oldAssetIdToNew[asset.id] = newId
                }
                payload.assetSubItems.forEach { sub ->
                    val mappedAssetId = oldAssetIdToNew[sub.assetId] ?: return@forEach
                    db.fixedAssetDao().insertSubItem(sub.copy(id = 0, assetId = mappedAssetId))
                }
                payload.recurringBills.forEach { bill ->
                    db.recurringBillDao().insert(
                        bill.copy(
                            id = 0,
                            categoryId = bill.categoryId?.let { oldCatIdToNew[it] ?: it }
                        )
                    )
                }
                payload.transactions.forEach { tx ->
                    db.transactionDao().insert(
                        tx.copy(
                            id = 0,
                            categoryId = tx.categoryId?.let { oldCatIdToNew[it] ?: it },
                            linkedGoalId = tx.linkedGoalId?.let { oldGoalIdToNew[it] ?: it }
                        )
                    )
                }
            }
            QuickBookWidgetProvider.triggerRefresh(context)
            "成功导入 ${payload.transactions.size} 条账单、${payload.fixedAssets.size} 项资产、${payload.savingsGoals.size} 个目标"
        }
    }

    suspend fun exportCsvToUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val txs = db.transactionDao().getAll()
            val assets = db.fixedAssetDao().getAllWithSubItems()
            val goals = db.savingsGoalDao().getAll()
            val goalMap = goals.associateBy { it.id }

            val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
            val zone = ZoneId.systemDefault()
            val sb = StringBuilder()
            // UTF-8 BOM for Excel compatibility
            sb.append('\uFEFF')
            sb.appendLine("=== 收支流水明细 ===")
            sb.appendLine("ID,类型,金额,分类,时间,备注,关联攒钱目标")
            for (tx in txs) {
                val timeStr = Instant.ofEpochMilli(tx.timestampMillis).atZone(zone).format(dateFormatter)
                val typeLabel = if (tx.type == "EXPENSE") "支出" else "收入"
                val goalName = tx.linkedGoalId?.let { goalMap[it]?.name } ?: ""
                sb.appendLine(
                    listOf(
                        tx.id.toString(),
                        csvEscape(typeLabel),
                        String.format("%.2f", tx.amount),
                        csvEscape(tx.categoryNameSnapshot),
                        csvEscape(timeStr),
                        csvEscape(tx.note),
                        csvEscape(goalName)
                    ).joinToString(",")
                )
            }

            if (assets.isNotEmpty()) {
                sb.appendLine()
                sb.appendLine("=== 固定资产档案 ===")
                sb.appendLine("ID,名称,购入价格,购入日期,主保修截止,状态,备注,附属权益")
                for (item in assets) {
                    val a = item.asset
                    val subSummary = item.subItems.joinToString(" | ") { sub ->
                        "${sub.name}(到期:${LocalDate.ofEpochDay(sub.expiryEpochDay)})"
                    }
                    sb.appendLine(
                        listOf(
                            a.id.toString(),
                            csvEscape(a.name),
                            String.format("%.2f", a.purchasePrice),
                            LocalDate.ofEpochDay(a.purchaseDateEpochDay).toString(),
                            a.warrantyEndEpochDay?.let { LocalDate.ofEpochDay(it).toString() } ?: "",
                            if (a.isRetired) "已退役" else "使用中",
                            csvEscape(a.note),
                            csvEscape(subSummary)
                        ).joinToString(",")
                    )
                }
            }

            if (goals.isNotEmpty()) {
                sb.appendLine()
                sb.appendLine("=== 攒钱目标 ===")
                sb.appendLine("ID,目标名称,目标金额,目标日期,备注")
                for (g in goals) {
                    sb.appendLine(
                        listOf(
                            g.id.toString(),
                            csvEscape(g.name),
                            String.format("%.2f", g.targetAmount),
                            g.targetDateEpochDay?.let { LocalDate.ofEpochDay(it).toString() } ?: "",
                            csvEscape(g.note)
                        ).joinToString(",")
                    )
                }
            }

            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(sb.toString().toByteArray(Charsets.UTF_8))
            } ?: error("无法写入 CSV 文件")
            "已导出 CSV（含 ${txs.size} 条流水，${assets.size} 项资产，${goals.size} 个目标）"
        }
    }

    private fun csvEscape(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
