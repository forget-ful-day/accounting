package com.example.util

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AppDatabase
import com.example.data.PrintRecordEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.concurrent.TimeUnit

object OrderNotificationHelper {
    const val CHANNEL_ID = "sloy_order_reminders"
    const val EXTRA_ORDER_ID = "extra_order_id"
    const val EXTRA_ORDER_NAME = "extra_order_name"
    const val EXTRA_ORDER_CUSTOMER = "extra_order_customer"
    private const val NOTIFICATION_BASE_ID = 4200
    private const val ALARM_BASE_REQUEST = 9100

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notification_channel_orders),
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = context.getString(R.string.notification_channel_orders_desc)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun syncOrderReminders(
        context: Context,
        orders: List<PrintRecordEntity>,
        enabled: Boolean,
    ) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val nowMillis = System.currentTimeMillis()
        val todayStart = Formatters.todayLocalStartMillis()

        orders.forEach { order ->
            val requestCode = ALARM_BASE_REQUEST + (order.id % 10000L).toInt()
            val intent = Intent(context, OrderReminderReceiver::class.java).apply {
                putExtra(EXTRA_ORDER_ID, order.id)
                putExtra(EXTRA_ORDER_NAME, order.modelName)
                putExtra(EXTRA_ORDER_CUSTOMER, order.customerName)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val dueMillis = order.dueDateMillis
            if (!enabled || !order.isActiveOrder || dueMillis == null) {
                alarmManager.cancel(pendingIntent)
                return@forEach
            }

            // Trigger at 09:00 local time on the day BEFORE the due date
            val triggerCal = Calendar.getInstance().apply {
                timeInMillis = dueMillis
                add(Calendar.DAY_OF_YEAR, -1)
                set(Calendar.HOUR_OF_DAY, 9)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val triggerAt = triggerCal.timeInMillis

            val daysDiff = TimeUnit.MILLISECONDS.toDays(
                Formatters.startOfDayMillis(dueMillis) - todayStart
            ).toInt()

            when {
                triggerAt > nowMillis -> {
                    alarmManager.cancel(pendingIntent)
                    runCatching {
                        alarmManager.setAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            triggerAt,
                            pendingIntent,
                        )
                    }
                }
                daysDiff == 1 -> {
                    // Already on the day before due date — show notification once gently if allowed
                    if (hasNotificationPermission(context)) {
                        showDueTomorrowNotification(
                            context = context,
                            orderId = order.id,
                            orderName = order.modelName,
                            customerName = order.customerName,
                        )
                    }
                }
                else -> {
                    alarmManager.cancel(pendingIntent)
                }
            }
        }
    }

    fun showDueTomorrowNotification(
        context: Context,
        orderId: Long,
        orderName: String,
        customerName: String,
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_BASE_ID + (orderId % 1000L).toInt(),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val bodyText = if (customerName.isNotBlank()) {
            context.getString(R.string.notification_order_tomorrow_body_customer, orderName, customerName)
        } else {
            context.getString(R.string.notification_order_tomorrow_body, orderName)
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_widget_layer)
            .setContentTitle(context.getString(R.string.notification_order_tomorrow_title))
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(
                NOTIFICATION_BASE_ID + (orderId % 1000L).toInt(),
                notification,
            )
        }
    }
}

class OrderReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val orderId = intent.getLongExtra(OrderNotificationHelper.EXTRA_ORDER_ID, -1L)
        if (orderId <= 0L) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getInstance(context)
                val order = db.printRecordDao().getById(orderId)
                if (order != null && order.isActiveOrder) {
                    OrderNotificationHelper.showDueTomorrowNotification(
                        context = context,
                        orderId = order.id,
                        orderName = order.modelName,
                        customerName = order.customerName,
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
