package com.minimalledger.app.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.minimalledger.app.MainActivity
import com.minimalledger.app.R
import com.minimalledger.app.data.db.RecurringBillEntity

object NotificationHelper {
    const val CHANNEL_RECURRING = "recurring_bills"
    const val CHANNEL_WARRANTY = "warranty_alerts"

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val recurringChannel = NotificationChannel(
            CHANNEL_RECURRING,
            "周期账单提醒",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "周期性账单到期入账提醒与快捷确认"
        }
        val warrantyChannel = NotificationChannel(
            CHANNEL_WARRANTY,
            "资产质保到期提醒",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "固定资产主保修与碎屏险/延保等附属权益到期前提醒"
        }
        manager.createNotificationChannel(recurringChannel)
        manager.createNotificationChannel(warrantyChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun notifyRecurringBillConfirm(context: Context, bill: RecurringBillEntity) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val openAppIntent = PendingIntent.getActivity(
            context,
            bill.id.toInt(),
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val confirmIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_CONFIRM_RECURRING
            putExtra(NotificationActionReceiver.EXTRA_BILL_ID, bill.id)
            putExtra(NotificationActionReceiver.EXTRA_NOTIF_ID, 2000 + bill.id.toInt())
        }
        val confirmPending = PendingIntent.getBroadcast(
            context,
            3000 + bill.id.toInt(),
            confirmIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val typeLabel = if (bill.type == "EXPENSE") "支出" else "收入"
        val notification = NotificationCompat.Builder(context, CHANNEL_RECURRING)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("周期账单待确认：${bill.title}")
            .setContentText("$typeLabel ¥${String.format("%.2f", bill.amount)} · 分类「${bill.categoryName}」")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)
            .addAction(0, "确认入账", confirmPending)
            .build()

        NotificationManagerCompat.from(context).notify(2000 + bill.id.toInt(), notification)
    }

    fun notifyWarrantyExpiring(
        context: Context,
        notificationId: Int,
        title: String,
        content: String
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val openAppIntent = PendingIntent.getActivity(
            context,
            notificationId,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_WARRANTY)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(content)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }
}
