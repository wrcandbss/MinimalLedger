package com.minimalledger.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.minimalledger.app.MainActivity
import com.minimalledger.app.R
import com.minimalledger.app.data.db.AppDatabase
import com.minimalledger.app.data.prefs.SettingsDataStore
import com.minimalledger.app.domain.FinanceCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

class QuickBookWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action
        if (action == ACTION_WIDGET_TOGGLE_PRIVACY) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val currentHidden = prefs.getBoolean(KEY_HIDE_AMOUNTS, false)
            prefs.edit().putBoolean(KEY_HIDE_AMOUNTS, !currentHidden).apply()
            refreshAll(context)
        } else if (action == ACTION_WIDGET_REFRESH) {
            refreshAll(context)
        }
    }

    private fun refreshAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, QuickBookWidgetProvider::class.java))
        if (ids.isNotEmpty()) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    updateWidgets(context, manager, ids)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    private suspend fun updateWidgets(
        context: Context,
        manager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val db = AppDatabase.getInstance(context)
        val settings = SettingsDataStore(context).settingsFlow.first()
        val showDecimals = settings.showDecimals
        val hideAmounts = context
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_HIDE_AMOUNTS, false)

        val zone = ZoneId.systemDefault()
        val today = LocalDate.now()
        val startMillis = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val endMillis = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1L

        val todayExpense = db.transactionDao().getExpenseInRange(startMillis, endMillis)
        val todayIncome = db.transactionDao().getIncomeInRange(startMillis, endMillis)

        val expenseText = if (hideAmounts) "****" else FinanceCalculator.formatMoney(todayExpense, showDecimals)
        val incomeText = if (hideAmounts) "****" else FinanceCalculator.formatMoney(todayIncome, showDecimals)

        // Tap anywhere else -> open MainActivity home
        val openHomeIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openHomePending = PendingIntent.getActivity(
            context,
            100,
            openHomeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Tap warm-orange '+' button -> open MainActivity and immediately show bottom QuickEntry sheet
        val quickEntryIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_OPEN_QUICK_ENTRY, true)
        }
        val quickEntryPending = PendingIntent.getActivity(
            context,
            101,
            quickEntryIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Tap eye icon -> toggle amount visibility
        val togglePrivacyIntent = Intent(context, QuickBookWidgetProvider::class.java).apply {
            action = ACTION_WIDGET_TOGGLE_PRIVACY
        }
        val togglePrivacyPending = PendingIntent.getBroadcast(
            context,
            102,
            togglePrivacyIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        for (widgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_quick_book).apply {
                setTextViewText(R.id.widget_today_expense, expenseText)
                setTextViewText(R.id.widget_today_income, incomeText)
                setImageViewResource(
                    R.id.widget_eye_btn,
                    if (hideAmounts) R.drawable.ic_eye_closed else R.drawable.ic_eye_open
                )
                setOnClickPendingIntent(R.id.widget_root, openHomePending)
                setOnClickPendingIntent(R.id.widget_quick_add_btn, quickEntryPending)
                setOnClickPendingIntent(R.id.widget_eye_btn, togglePrivacyPending)
            }
            manager.updateAppWidget(widgetId, views)
        }
    }

    companion object {
        const val ACTION_WIDGET_REFRESH = "com.minimalledger.app.ACTION_WIDGET_REFRESH"
        const val ACTION_WIDGET_TOGGLE_PRIVACY = "com.minimalledger.app.ACTION_WIDGET_TOGGLE_PRIVACY"
        private const val PREFS_NAME = "widget_prefs"
        private const val KEY_HIDE_AMOUNTS = "widget_hide_amounts"

        fun triggerRefresh(context: Context) {
            val intent = Intent(context, QuickBookWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_REFRESH
            }
            context.sendBroadcast(intent)
        }
    }
}
