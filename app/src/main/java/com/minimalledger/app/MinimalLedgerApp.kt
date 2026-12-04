package com.minimalledger.app

import android.app.Application
import com.minimalledger.app.data.backup.BackupManager
import com.minimalledger.app.data.db.AppDatabase
import com.minimalledger.app.data.prefs.SettingsDataStore
import com.minimalledger.app.data.repository.LedgerRepository
import com.minimalledger.app.worker.NotificationHelper
import com.minimalledger.app.worker.ReminderWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MinimalLedgerApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val repository: LedgerRepository by lazy { LedgerRepository(this, database) }
    val settingsStore: SettingsDataStore by lazy { SettingsDataStore(this) }
    val backupManager: BackupManager by lazy { BackupManager(this, database) }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannels(this)
        ReminderWorker.schedulePeriodic(this)
        CoroutineScope(Dispatchers.IO).launch {
            ReminderWorker.runChecks(this@MinimalLedgerApp)
        }
    }
}
