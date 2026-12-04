package com.bilal.woodworks.data.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import com.bilal.woodworks.R
import com.bilal.woodworks.data.local.db.AppDatabase
import com.bilal.woodworks.data.local.db.OrderStatus
import java.util.concurrent.TimeUnit

class DeliveryReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val db = AppDatabase.build(applicationContext)
        val now = System.currentTimeMillis()
        val tomorrow = now + TimeUnit.HOURS.toMillis(36)
        val dueOrders = db.orderDao().getAllOnce().filter { order ->
            order.reminderEnabled &&
                order.status != OrderStatus.DELIVERED &&
                order.deliveryDateMillis != null &&
                order.deliveryDateMillis in (now - TimeUnit.HOURS.toMillis(12))..tomorrow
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
                dueOrders.forEachIndexed { idx, order ->
                    val notif = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
                        .setSmallIcon(R.mipmap.ic_launcher)
                        .setContentTitle(applicationContext.getString(R.string.delivery_reminder))
                        .setContentText("${order.title} — ${order.status.name}")
                        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                        .setAutoCancel(true)
                        .build()
                    NotificationManagerCompat.from(applicationContext).notify(2000 + idx, notif)
                }
            }
        }
        return Result.success()
    }

    companion object {
        private const val CHANNEL_ID = "delivery_reminders"
        private const val WORK_NAME = "woodcraft_delivery_reminder_work"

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
