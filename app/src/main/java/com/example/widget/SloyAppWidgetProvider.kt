package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.AppDatabase
import com.example.data.AppSettings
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
        val balanceText: String,
        val balancePositive: Boolean,
        val remainingPlasticText: String,
        val plasticMetaText: String,
        val plasticMetaWarning: Boolean,
        val stockText: String,
        val incomeText: String,
        val ordersBadgeText: String,
        val ordersBadgeIsDebt: Boolean,
        val orderTitle: String,
        val orderMeta: String,
        val orderMetaUrgent: Boolean,
    )

    private suspend fun loadSnapshot(context: Context): WidgetSnapshot {
        val db = AppDatabase.getInstance(context)
        val settings = SettingsDataStore(context).settings.first()
        val weighIns = db.spoolWeighInDao().observeAll().first()
        val records = db.printRecordDao().observeAll().first()
        val recyclingEntries = db.recyclingEntryDao().observeAll().first()
        val cur = settings.currency
        val todayStart = Formatters.todayLocalStartMillis()

        // Plastic & waste status
        val latestWeighIn = weighIns.firstOrNull()
        val remainingGrams = latestWeighIn?.totalSpoolsNetWithTare(settings.spoolTareGrams) ?: 0.0
        val latestWasteGrams = latestWeighIn?.wasteNetWithTare(settings.wasteBinTareGrams) ?: 0.0
        val latestWasteAfter = latestWeighIn?.wasteAfterRecycleNetWithTare(settings.wasteBinTareGrams) ?: 0.0
        val latestWasteStatus = latestWeighIn?.parsedWasteStatus ?: com.example.data.WasteStatus.TRASH
        val latestWasteCost = settings.wasteCostForStatus(latestWasteGrams, latestWasteStatus, latestWasteAfter)

        val daysSinceWeighIn = latestWeighIn?.dateMillis?.let { dateMillis ->
            val diff = (todayStart - dateMillis).coerceAtLeast(0L)
            TimeUnit.MILLISECONDS.toDays(diff).toInt()
        }
        val isWeighInDue = daysSinceWeighIn == null || daysSinceWeighIn >= AppSettings.WEIGH_IN_INTERVAL_DAYS
        val plasticText = if (latestWeighIn != null) {
            Formatters.formatGrams(remainingGrams, settings.weightUnit)
        } else {
            context.getString(R.string.widget_no_weigh_in)
        }
        val plasticMeta = when {
            latestWeighIn == null -> context.getString(R.string.widget_plastic_due)
            isWeighInDue -> context.getString(R.string.widget_plastic_due)
            else -> Formatters.formatMoney(settings.plasticCostForGrams(remainingGrams), cur)
        }

        // Financials & stock
        val printedRecords = records.filter { !it.isActiveOrder && !(it.isOrder && it.totalGrams <= 0.0) }
        val sellableRecords = printedRecords.filter { !it.isPersonal && !it.isFailed }
        val inStockUnits = sellableRecords.sumOf { it.remainingQuantity }
        val totalGrams = printedRecords.sumOf { it.totalGrams }
        val totalUnits = printedRecords.sumOf { it.safeQuantity }
        val totalSpent = settings.plasticCostForGrams(totalGrams) +
            printedRecords.sumOf { settings.electricityCostForQuantity(it.safeQuantity) } +
            printedRecords.sumOf { settings.otherExpenseForQuantity(it.safeQuantity) } +
            latestWasteCost
        val salesEarned = sellableRecords.sumOf { it.safeSoldQuantity * (it.salePrice ?: 0.0) }
        val recyclingEarned = recyclingEntries.filter { it.isCompleted }.sumOf { it.incomeAmount }
        val totalEarned = salesEarned + recyclingEarned
        val netBalance = totalEarned - totalSpent

        // Orders
        val activeOrders = records
            .filter { it.isActiveOrder }
            .sortedWith(
                compareBy<com.example.data.PrintRecordEntity> { it.dueDateMillis ?: Long.MAX_VALUE }
                    .thenBy { it.createdAt }
            )
        val totalDebt = activeOrders.sumOf { it.orderDebt }
        val totalOrderUnits = activeOrders.sumOf { it.safeQuantity }

        val ordersBadge = when {
            activeOrders.isEmpty() -> ""
            totalDebt > 0.0 -> context.getString(
                R.string.widget_orders_summary_debt,
                activeOrders.size,
                Formatters.formatMoney(totalDebt, cur),
            )
            else -> context.getString(
                R.string.widget_orders_summary,
                activeOrders.size,
                totalOrderUnits,
            )
        }

        val nextOrder = activeOrders.firstOrNull()
        if (nextOrder == null) {
            return WidgetSnapshot(
                balanceText = Formatters.formatMoney(netBalance, cur, showPlus = true),
                balancePositive = netBalance >= -0.004,
                remainingPlasticText = plasticText,
                plasticMetaText = plasticMeta,
                plasticMetaWarning = isWeighInDue,
                stockText = context.getString(R.string.widget_stock_value, inStockUnits),
                incomeText = context.getString(R.string.widget_income_value, Formatters.formatMoney(totalEarned, cur)),
                ordersBadgeText = "",
                ordersBadgeIsDebt = false,
                orderTitle = context.getString(R.string.widget_no_active_orders),
                orderMeta = context.getString(R.string.widget_open_app_hint),
                orderMetaUrgent = false,
            )
        }

        var isUrgent = false
        val dueText = nextOrder.dueDateMillis?.let { dueMillis ->
            val diff = TimeUnit.MILLISECONDS.toDays(
                Formatters.startOfDayMillis(dueMillis) - todayStart
            ).toInt()
            val shortDate = Formatters.formatShortDate(dueMillis)
            when {
                diff < 0 -> {
                    isUrgent = true
                    context.getString(R.string.label_overdue, shortDate)
                }
                diff == 0 -> {
                    isUrgent = true
                    context.getString(R.string.label_due_today, shortDate)
                }
                diff == 1 -> {
                    isUrgent = true
                    context.getString(R.string.label_due_tomorrow, shortDate)
                }
                else -> context.getString(R.string.label_due_date_short, shortDate)
            }
        } ?: ""

        val title = if (nextOrder.customerName.isNotBlank()) {
            "${nextOrder.modelName} • ${nextOrder.customerName}"
        } else {
            nextOrder.modelName
        }

        val progress = "${nextOrder.safeReadyQuantity}/${nextOrder.safeQuantity} шт."
        val debtPart = if (nextOrder.orderDebt > 0.0) {
            "долг ${Formatters.formatMoney(nextOrder.orderDebt, cur)}"
        } else ""
        val meta = listOf(dueText, progress, debtPart)
            .filter { it.isNotBlank() }
            .joinToString(" • ")

        return WidgetSnapshot(
            balanceText = Formatters.formatMoney(netBalance, cur, showPlus = true),
            balancePositive = netBalance >= -0.004,
            remainingPlasticText = plasticText,
            plasticMetaText = plasticMeta,
            plasticMetaWarning = isWeighInDue,
            stockText = context.getString(R.string.widget_stock_value, inStockUnits),
            incomeText = context.getString(R.string.widget_income_value, Formatters.formatMoney(totalEarned, cur)),
            ordersBadgeText = ordersBadge,
            ordersBadgeIsDebt = totalDebt > 0.0,
            orderTitle = title,
            orderMeta = meta,
            orderMetaUrgent = isUrgent,
        )
    }

    private fun updateWidget(
        context: Context,
        manager: AppWidgetManager,
        widgetId: Int,
        snapshot: WidgetSnapshot,
    ) {
        val views = RemoteViews(context.packageName, R.layout.widget_sloy)
        views.setTextViewText(R.id.widget_balance_value, snapshot.balanceText)
        views.setTextColor(
            R.id.widget_balance_value,
            Color.parseColor(if (snapshot.balancePositive) "#7BE8AB" else "#FFB4AB"),
        )
        views.setTextViewText(R.id.widget_plastic_value, snapshot.remainingPlasticText)
        views.setTextViewText(R.id.widget_plastic_meta, snapshot.plasticMetaText)
        views.setTextColor(
            R.id.widget_plastic_meta,
            Color.parseColor(if (snapshot.plasticMetaWarning) "#FFC58A" else "#C8D4CC"),
        )
        views.setTextViewText(R.id.widget_stock_value, snapshot.stockText)
        views.setTextViewText(R.id.widget_income_value, snapshot.incomeText)

        if (snapshot.ordersBadgeText.isNotBlank()) {
            views.setViewVisibility(R.id.widget_orders_badge, View.VISIBLE)
            views.setTextViewText(R.id.widget_orders_badge, snapshot.ordersBadgeText)
            views.setTextColor(
                R.id.widget_orders_badge,
                Color.parseColor(if (snapshot.ordersBadgeIsDebt) "#FFC58A" else "#7BE8AB"),
            )
        } else {
            views.setViewVisibility(R.id.widget_orders_badge, View.GONE)
        }

        views.setTextViewText(R.id.widget_order_title, snapshot.orderTitle)
        views.setTextViewText(R.id.widget_order_meta, snapshot.orderMeta)
        views.setTextColor(
            R.id.widget_order_meta,
            Color.parseColor(if (snapshot.orderMetaUrgent) "#FFC58A" else "#7BE8AB"),
        )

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
