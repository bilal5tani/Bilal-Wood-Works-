package com.bilal.woodworks.data.reminder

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
import androidx.work.*
import com.bilal.woodworks.MainActivity
import com.bilal.woodworks.R
import com.bilal.woodworks.WoodCraftApp
import com.bilal.woodworks.data.local.db.OrderStatus
import java.util.concurrent.TimeUnit

class DeliveryReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val db = (applicationContext as? WoodCraftApp)?.container?.database ?: return Result.success()
        val now = System.currentTimeMillis()
        val tomorrow = now + TimeUnit.HOURS.toMillis(36)
        val oneDayMillis = TimeUnit.DAYS.toMillis(1)
        val prefs = applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        val dueOrders = db.orderDao().getAllOnce().filter { order ->
            val lastNotified = prefs.getLong(prefKey(order.id), 0L)
            order.reminderEnabled &&
                order.status != OrderStatus.DELIVERED &&
                order.deliveryDateMillis != null &&
                order.deliveryDateMillis in (now - TimeUnit.HOURS.toMillis(12))..tomorrow &&
                (now - lastNotified) >= oneDayMillis
        }

        if (dueOrders.isNotEmpty()) {
            ensureChannel(applicationContext)
            val hasPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    applicationContext,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else true

            if (hasPerm) {
                val launchIntent = Intent(applicationContext, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val contentIntent = PendingIntent.getActivity(
                    applicationContext,
                    0,
                    launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val editor = prefs.edit()
                dueOrders.forEach { order ->
                    val statusLabel = localizedStatus(applicationContext, order.status)
                    val notifId = 2000 + (order.id.hashCode() and 0x7FFFFFFF) % 10000
                    val notif = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
                        .setSmallIcon(R.mipmap.ic_launcher)
                        .setContentTitle(applicationContext.getString(R.string.delivery_reminder))
                        .setContentText("${order.title} — $statusLabel")
                        .setContentIntent(contentIntent)
                        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                        .setAutoCancel(true)
                        .build()
                    NotificationManagerCompat.from(applicationContext).notify(notifId, notif)
                    editor.putLong(prefKey(order.id), now)
                }
                editor.apply()
            }
        }
        return Result.success()
    }

    private fun localizedStatus(context: Context, status: OrderStatus): String {
        val resId = when (status) {
            OrderStatus.QUOTATION -> R.string.order_status_quotation
            OrderStatus.APPROVED -> R.string.order_status_approved
            OrderStatus.IN_PROGRESS -> R.string.order_status_in_progress
            OrderStatus.READY -> R.string.order_status_ready
            OrderStatus.DELIVERED -> R.string.order_status_delivered
        }
        return context.getString(resId)
    }

    private fun prefKey(orderId: String): String = "last_notified_$orderId"

    companion object {
        private const val CHANNEL_ID = "delivery_reminders"
        private const val WORK_NAME = "woodcraft_delivery_reminder_work"
        private const val PREFS_NAME = "delivery_reminder_prefs"

        fun schedulePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<DeliveryReminderWorker>(12, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        private fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                    val ch = NotificationChannel(
                        CHANNEL_ID,
                        context.getString(R.string.delivery_reminder),
                        NotificationManager.IMPORTANCE_DEFAULT
                    )
                    nm.createNotificationChannel(ch)
                }
            }
        }
    }
}
