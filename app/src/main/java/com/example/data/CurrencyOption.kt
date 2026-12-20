package com.example.data

import androidx.annotation.StringRes
import com.example.R
import com.example.ui.theme.ThemeMode

enum class CurrencyOption(
    val code: String,
    val symbol: String,
    @param:StringRes val nameResId: Int,
) {
    RUB("RUB", "₽", R.string.currency_rub);

    companion object {
        fun fromCode(@Suppress("UNUSED_PARAMETER") code: String?): CurrencyOption = RUB
    }
}

data class AppSettings(
    val pricePerKg: Double = DEFAULT_PRICE_PER_KG,
    val overheadPerUnit: Double = DEFAULT_OVERHEAD_PER_UNIT,
    val spoolTareGrams: Double = SPOOL_TARE_GRAMS,
    val wasteBinTareGrams: Double = WASTE_BIN_TARE_GRAMS,
    val currency: CurrencyOption = CurrencyOption.RUB,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
) {
    val pricePerGram: Double
        get() = pricePerKg / 1000.0

    fun plasticCostForGrams(totalGrams: Double): Double = totalGrams * pricePerGram

    fun electricityCostForQuantity(quantity: Int): Double =
        quantity.coerceAtLeast(1) * overheadPerUnit

    fun batchCost(totalBatchGrams: Double, quantity: Int): Double =
        plasticCostForGrams(totalBatchGrams) + electricityCostForQuantity(quantity)

    fun unitCostFromBatch(totalBatchGrams: Double, quantity: Int): Double =
        batchCost(totalBatchGrams, quantity) / quantity.coerceAtLeast(1)

    companion object {
        const val DEFAULT_PRICE_PER_KG = 1365.0
        const val DEFAULT_OVERHEAD_PER_UNIT = 2.0
        const val SPOOL_TARE_GRAMS = 180.0
        const val WASTE_BIN_TARE_GRAMS = 33.0
        const val SPOOL_COUNT = 4
        const val WEIGH_IN_INTERVAL_DAYS = 3
    }
}
