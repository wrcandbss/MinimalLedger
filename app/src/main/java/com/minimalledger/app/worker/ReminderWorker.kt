package com.minimalledger.app.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.minimalledger.app.data.db.AppDatabase
import com.minimalledger.app.data.repository.LedgerRepository
import com.minimalledger.app.domain.FinanceCalculator
import java.time.LocalDate
import java.util.concurrent.TimeUnit

class ReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        runChecks(applicationContext)
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "minimal_ledger_daily_reminders"

        fun schedulePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<ReminderWorker>(6, TimeUnit.HOURS).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        suspend fun runChecks(context: Context): Int {
            val db = AppDatabase.getInstance(context)
            val repo = LedgerRepository(context, db)
            val todayEpochDay = LocalDate.now().toEpochDay()
            var triggeredCount = 0

            // 1. Recurring bills
            val billsToNotify = repo.processDueRecurringBills(todayEpochDay)
            for (bill in billsToNotify) {
                NotificationHelper.notifyRecurringBillConfirm(context, bill)
                triggeredCount++
            }

            // 2. Fixed Asset main warranties & sub-items
            val assets = db.fixedAssetDao().getAllWithSubItems()
            for (item in assets) {
                val asset = item.asset
                if (asset.isRetired) continue

                val warrantyEnd = asset.warrantyEndEpochDay
                if (warrantyEnd != null && asset.reminderDaysBefore > 0 && asset.lastNotifiedEpochDay != todayEpochDay) {
                    val remaining = FinanceCalculator.daysRemaining(warrantyEnd, todayEpochDay)
                    if (remaining in 0..asset.reminderDaysBefore.toLong()) {
                        val remainText = if (remaining == 0L) "今天到期" else "还有 $remaining 天过保"
                        NotificationHelper.notifyWarrantyExpiring(
                            context = context,
                            notificationId = 5000 + asset.id.toInt(),
                            title = "资产质保提醒：${asset.name}",
                            content = "${asset.name} 主保修$remainText（截止 ${LocalDate.ofEpochDay(warrantyEnd)}）"
                        )
                        repo.updateFixedAsset(asset.copy(lastNotifiedEpochDay = todayEpochDay))
                        triggeredCount++
                    }
                }

                for (sub in item.subItems) {
                    if (sub.reminderDaysBefore > 0 && sub.lastNotifiedEpochDay != todayEpochDay) {
                        val remaining = FinanceCalculator.daysRemaining(sub.expiryEpochDay, todayEpochDay)
                        if (remaining in 0..sub.reminderDaysBefore.toLong()) {
                            val remainText = if (remaining == 0L) "今天到期" else "还有 $remaining 天到期"
                            NotificationHelper.notifyWarrantyExpiring(
                                context = context,
                                notificationId = 7000 + sub.id.toInt(),
                                title = "附属权益到期提醒：${asset.name}",
                                content = "「${sub.name}」$remainText（截止 ${LocalDate.ofEpochDay(sub.expiryEpochDay)}）"
                            )
                            repo.updateSubItem(sub.copy(lastNotifiedEpochDay = todayEpochDay))
                            triggeredCount++
                        }
                    }
                }
            }
            return triggeredCount
        }
    }
}
