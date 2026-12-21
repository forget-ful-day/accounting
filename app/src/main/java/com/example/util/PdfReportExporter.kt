package com.example.util

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.AppSettings
import com.example.data.PrintRecordEntity
import com.example.ui.PrintStats
import java.io.OutputStream

object PdfReportExporter {

    private const val PAGE_WIDTH = 595 // A4 @ 72dpi
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 36f
    private const val MARGIN_TOP = 36f
    private const val MARGIN_BOTTOM = 44f

    fun writePdfReport(
        outputStream: OutputStream,
        periodLabel: String,
        records: List<PrintRecordEntity>,
        settings: AppSettings,
        stats: PrintStats,
    ) {
        val doc = PdfDocument()
        val cur = settings.currency
        val unit = settings.weightUnit

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(209, 240, 221)
            textSize = 11f
        }
        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(20, 28, 23)
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(34, 44, 38)
            textSize = 9.5f
        }
        val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(20, 28, 23)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(92, 107, 98)
            textSize = 8.5f
        }
        val headerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(27, 122, 74)
        }
        val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(241, 246, 242)
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(208, 219, 211)
            strokeWidth = 0.8f
        }
        val rowAltPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(248, 251, 249)
        }

        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas
        var y = MARGIN_TOP

        fun startNewPage() {
            drawFooter(canvas, pageNumber, mutedPaint)
            doc.finishPage(page)
            pageNumber++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            canvas = page.canvas
            y = MARGIN_TOP
        }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > PAGE_HEIGHT - MARGIN_BOTTOM) {
                startNewPage()
            }
        }

        // Hero Banner
        val bannerRect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 72f)
        canvas.drawRoundRect(bannerRect, 10f, 10f, headerBgPaint)
        canvas.drawText("Слой — Отчёт 3D-печати (${AppVersionInfo.shortTag})", MARGIN_X + 18f, y + 32f, titlePaint)
        canvas.drawText(
            "Период: $periodLabel • Сформировано: ${Formatters.formatDate(System.currentTimeMillis())}",
            MARGIN_X + 18f,
            y + 52f,
            subtitlePaint,
        )
        y += 88f

        // Summary box
        val summaryRect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 92f)
        canvas.drawRoundRect(summaryRect, 8f, 8f, cardBgPaint)
        canvas.drawText("Сводка за период", MARGIN_X + 14f, y + 20f, headingPaint)

        val col1X = MARGIN_X + 14f
        val col2X = MARGIN_X + 195f
        val col3X = MARGIN_X + 370f

        canvas.drawText("Заработано (выручка):", col1X, y + 40f, mutedPaint)
        canvas.drawText(Formatters.formatMoney(stats.totalEarned, cur), col1X, y + 54f, bodyBoldPaint)

        canvas.drawText("Потрачено всего:", col2X, y + 40f, mutedPaint)
        canvas.drawText(Formatters.formatMoney(stats.totalSpent, cur), col2X, y + 54f, bodyBoldPaint)

        canvas.drawText("Баланс:", col3X, y + 40f, mutedPaint)
        canvas.drawText(Formatters.formatMoney(stats.netBalance, cur, showPlus = true), col3X, y + 54f, bodyBoldPaint)

        canvas.drawText("Пластик PLA: ${Formatters.formatGrams(stats.totalGrams, unit)}", col1X, y + 76f, bodyPaint)
        canvas.drawText("Электричество: ${Formatters.formatMoney(stats.totalElectricitySpent, cur)}", col2X, y + 76f, bodyPaint)
        canvas.drawText("Отходы: ${Formatters.formatMoney(stats.latestWasteCost, cur)}", col3X, y + 76f, bodyPaint)

        y += 108f

        val extraSummaryParts = mutableListOf<String>()
        if (stats.totalOtherSpent > 0.0) {
            extraSummaryParts.add("Прочие расходы: ${Formatters.formatMoney(stats.totalOtherSpent, cur)}")
        }
        if (stats.recyclingEarned > 0.0) {
            extraSummaryParts.add("Доход от переработки: +${Formatters.formatMoney(stats.recyclingEarned, cur)} (${Formatters.formatGrams(stats.recycledGrams, unit)})")
        }
        extraSummaryParts.add("Прибыль с проданного: ${Formatters.formatMoney(stats.profitOnSold, cur, showPlus = true)}")
        if (stats.latestSpoolsRemainingGrams > 0.0) {
            extraSummaryParts.add("Остаток на катушках: ${Formatters.formatGrams(stats.latestSpoolsRemainingGrams, unit)}")
        }
        canvas.drawText(
            extraSummaryParts.joinToString(" • "),
            MARGIN_X,
            y,
            mutedPaint,
        )
        y += 18f

        // Table Header
        canvas.drawText("Записи за период (${records.size})", MARGIN_X, y + 4f, headingPaint)
        y += 16f

        fun drawTableHeader() {
            val hRect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 20f)
            canvas.drawRect(hRect, cardBgPaint)
            canvas.drawText("Дата", MARGIN_X + 6f, y + 13f, bodyBoldPaint)
            canvas.drawText("Модель / Заказ", MARGIN_X + 68f, y + 13f, bodyBoldPaint)
            canvas.drawText("Шт.", MARGIN_X + 250f, y + 13f, bodyBoldPaint)
            canvas.drawText("Вес", MARGIN_X + 286f, y + 13f, bodyBoldPaint)
            canvas.drawText("Себест.", MARGIN_X + 356f, y + 13f, bodyBoldPaint)
            canvas.drawText("Выручка", MARGIN_X + 432f, y + 13f, bodyBoldPaint)
            y += 22f
            canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, linePaint)
        }

        drawTableHeader()

        val sorted = records.sortedWith(
            compareByDescending<PrintRecordEntity> { it.printDateMillis }
                .thenByDescending { it.createdAt }
        )

        sorted.forEachIndexed { idx, record ->
            ensureSpace(22f)
            if (y == MARGIN_TOP) {
                drawTableHeader()
            }
            if (idx % 2 == 1) {
                canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 18f, rowAltPaint)
            }
            val dateStr = Formatters.formatShortDate(record.printDateMillis)
            val prefix = when {
                record.isFailed -> "[БРАК] "
                record.isOrder -> "[ЗАКАЗ] "
                record.isPersonal -> "[ЛИЧН.] "
                else -> ""
            }
            val name = trimText("$prefix${record.modelName}", 32)
            val qtyStr = record.safeQuantity.toString()
            val weightStr = Formatters.formatGrams(record.totalGrams, unit)
            val cost = if (record.isOrder && record.totalGrams <= 0.0) {
                0.0
            } else {
                settings.batchCost(record.totalGrams, record.safeQuantity)
            }
            val earned = if (record.isPersonal || record.isFailed) {
                0.0
            } else {
                record.safeSoldQuantity * (record.salePrice ?: 0.0)
            }

            canvas.drawText(dateStr, MARGIN_X + 6f, y + 12f, bodyPaint)
            canvas.drawText(name, MARGIN_X + 68f, y + 12f, bodyPaint)
            canvas.drawText(qtyStr, MARGIN_X + 250f, y + 12f, bodyPaint)
            canvas.drawText(weightStr, MARGIN_X + 286f, y + 12f, bodyPaint)
            canvas.drawText(Formatters.formatMoney(cost, cur), MARGIN_X + 356f, y + 12f, bodyPaint)
            canvas.drawText(Formatters.formatMoney(earned, cur), MARGIN_X + 432f, y + 12f, bodyPaint)
            y += 18f
            canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, linePaint)
        }

        // Totals footer row
        ensureSpace(28f)
        y += 4f
        canvas.drawText("ИТОГО:", MARGIN_X + 6f, y + 13f, bodyBoldPaint)
        canvas.drawText(stats.totalUnits.toString(), MARGIN_X + 250f, y + 13f, bodyBoldPaint)
        canvas.drawText(Formatters.formatGrams(stats.totalGrams, unit), MARGIN_X + 286f, y + 13f, bodyBoldPaint)
        canvas.drawText(Formatters.formatMoney(stats.totalSpent, cur), MARGIN_X + 356f, y + 13f, bodyBoldPaint)
        canvas.drawText(Formatters.formatMoney(stats.totalEarned, cur), MARGIN_X + 432f, y + 13f, bodyBoldPaint)

        drawFooter(canvas, pageNumber, mutedPaint)
        doc.finishPage(page)

        outputStream.use { out ->
            doc.writeTo(out)
            out.flush()
        }
        doc.close()
    }

    private fun drawFooter(canvas: Canvas, pageNumber: Int, paint: Paint) {
        canvas.drawText(
            "Слой — локальный оффлайн-отчёт • Стр. $pageNumber",
            MARGIN_X,
            PAGE_HEIGHT - 20f,
            paint,
        )
    }

    private fun trimText(text: String, maxChars: Int): String =
        if (text.length <= maxChars) text else text.take(maxChars - 1) + "…"
}
