package com.minimalledger.app.worker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.minimalledger.app.data.db.AppDatabase
import com.minimalledger.app.data.repository.LedgerRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_CONFIRM_RECURRING) {
            val billId = intent.getLongExtra(EXTRA_BILL_ID, -1L)
            val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, -1)
            if (billId <= 0L) return

            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val db = AppDatabase.getInstance(context)
                    val repo = LedgerRepository(context, db)
                    repo.confirmRecurringBill(billId)
                    if (notifId > 0) {
                        NotificationManagerCompat.from(context).cancel(notifId)
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    companion object {
        const val ACTION_CONFIRM_RECURRING = "com.minimalledger.app.ACTION_CONFIRM_RECURRING"
        const val EXTRA_BILL_ID = "extra_bill_id"
        const val EXTRA_NOTIF_ID = "extra_notif_id"
    }
}
