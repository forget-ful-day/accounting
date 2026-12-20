package com.example.util

import com.example.data.CurrencyOption
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object Formatters {
    private val ruLocale = Locale.forLanguageTag("ru-RU")

    private val symbols = DecimalFormatSymbols(ruLocale).apply {
        decimalSeparator = ','
        groupingSeparator = ' '
    }

    const val DEFAULT_MATERIAL = "PLA"

    fun parseDecimalInput(raw: String): Double? {
        val cleaned = raw.trim().replace(" ", "").replace(',', '.')
        if (cleaned.isEmpty()) return null
        return cleaned.toDoubleOrNull()?.takeIf { it.isFinite() }
    }

    fun formatInputNumber(value: Double): String {
        val fmt = DecimalFormat("0.##", DecimalFormatSymbols(Locale.US))
        return fmt.format(value)
    }

    fun formatGrams(grams: Double): String {
        val pattern = if (grams % 1.0 == 0.0) "#,##0" else "#,##0.##"
        return "${DecimalFormat(pattern, symbols).format(grams)} г"
    }

    fun formatMoney(amount: Double, currency: CurrencyOption, showPlus: Boolean = false): String {
        val isWhole = abs(amount % 1.0) < 0.005
        val pattern = if (isWhole) "#,##0" else "#,##0.00"
        val formattedAbs = DecimalFormat(pattern, symbols).format(abs(amount))
        val sign = when {
            amount < -0.004 -> "−"
            showPlus && amount > 0.004 -> "+"
            else -> ""
        }
        return "$sign$formattedAbs ${currency.symbol}"
    }

    fun formatCsvNumber(value: Double): String {
        val fmt = DecimalFormat("0.##", DecimalFormatSymbols(ruLocale).apply {
            decimalSeparator = ','
            groupingSeparator = '\u0000'
        })
        fmt.isGroupingUsed = false
        return fmt.format(value)
    }

    fun formatDate(millis: Long): String {
        val sdf = SimpleDateFormat("d MMM yyyy", ruLocale)
        return sdf.format(Date(millis))
    }

    fun formatShortDate(millis: Long): String {
        val sdf = SimpleDateFormat("dd.MM.yyyy", ruLocale)
        return sdf.format(Date(millis))
    }

    fun formatFileDate(millis: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date(millis))
    }

    fun formatStorageSize(bytes: Long): String {
        return when {
            bytes < 1024L -> "$bytes Б"
            bytes < 1024L * 1024L -> "${DecimalFormat("0.#", symbols).format(bytes / 1024.0)} КБ"
            else -> "${DecimalFormat("0.##", symbols).format(bytes / (1024.0 * 1024.0))} МБ"
        }
    }

    fun todayLocalStartMillis(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun formatUnitCount(count: Int): String = "$count шт."
}
