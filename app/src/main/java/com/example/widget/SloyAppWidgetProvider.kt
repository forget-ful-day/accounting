package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.AppDatabase
import com.example.data.SettingsDataStore
import com.example.util.Formatters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class SloyAppWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val snapshot = loadSnapshot(context)
                appWidgetIds.forEach { widgetId ->
                    updateWidget(context, appWidgetManager, widgetId, snapshot)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private data class WidgetSnapshot(
        val remainingPlasticText: String,
        val orderTitle: String,
        val orderMeta: String,
    )

    private suspend fun loadSnapshot(context: Context): WidgetSnapshot {
        val db = AppDatabase.getInstance(context)
        val settings = SettingsDataStore(context).settings.first()
        val weighIns = db.spoolWeighInDao().observeAll().first()
        val records = db.printRecordDao().observeAll().first()

        val latestWeighIn = weighIns.firstOrNull()
        val remainingGrams = latestWeighIn?.totalSpoolsNetWithTare(settings.spoolTareGrams) ?: 0.0
        val plasticText = if (latestWeighIn != null) {
            Formatters.formatGrams(remainingGrams, settings.weightUnit)
        } else {
            context.getString(R.string.widget_no_weigh_in)
        }

        val nextOrder = records
            .filter { it.isActiveOrder }
            .sortedWith(
                compareBy<com.example.data.PrintRecordEntity> { it.dueDateMillis ?: Long.MAX_VALUE }
                    .thenBy { it.createdAt }
            )
            .firstOrNull()

        if (nextOrder == null) {
            return WidgetSnapshot(
                remainingPlasticText = plasticText,
                orderTitle = context.getString(R.string.widget_no_active_orders),
                orderMeta = context.getString(R.string.widget_open_app_hint),
            )
        }

        val todayStart = Formatters.todayLocalStartMillis()
        val dueText = nextOrder.dueDateMillis?.let { dueMillis ->
            val diff = TimeUnit.MILLISECONDS.toDays(
                Formatters.startOfDayMillis(dueMillis) - todayStart
            ).toInt()
            val shortDate = Formatters.formatShortDate(dueMillis)
            when {
                diff < 0 -> context.getString(R.string.label_overdue, shortDate)
                diff == 0 -> context.getString(R.string.label_due_today, shortDate)
                diff == 1 -> context.getString(R.string.label_due_tomorrow, shortDate)
                else -> context.getString(R.string.label_due_date_short, shortDate)
            }
        } ?: ""

        val progress = "${nextOrder.safeReadyQuantity}/${nextOrder.safeQuantity} шт."
        val meta = listOf(dueText, progress).filter { it.isNotBlank() }.joinToString(" • ")

        return WidgetSnapshot(
            remainingPlasticText = plasticText,
            orderTitle = nextOrder.modelName,
            orderMeta = meta,
        )
    }

    private fun updateWidget(
        context: Context,
        manager: AppWidgetManager,
        widgetId: Int,
        snapshot: WidgetSnapshot,
    ) {
        val views = RemoteViews(context.packageName, R.layout.widget_sloy)
        views.setTextViewText(R.id.widget_plastic_value, snapshot.remainingPlasticText)
        views.setTextViewText(R.id.widget_order_title, snapshot.orderTitle)
        views.setTextViewText(R.id.widget_order_meta, snapshot.orderMeta)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

        manager.updateAppWidget(widgetId, views)
    }

    companion object {
        fun requestUpdate(context: Context) {
            runCatching {
                val manager = AppWidgetManager.getInstance(context)
                val component = ComponentName(context, SloyAppWidgetProvider::class.java)
                val ids = manager.getAppWidgetIds(component)
                if (ids.isEmpty()) return
                val intent = Intent(context, SloyAppWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(intent)
            }
        }
    }
}
