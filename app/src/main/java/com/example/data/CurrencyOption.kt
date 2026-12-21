package com.example.data

import androidx.annotation.StringRes
import com.example.R
import com.example.ui.theme.ThemeMode
import kotlin.math.roundToLong

enum class CurrencyOption(
    val code: String,
    val symbol: String,
    @param:StringRes val nameResId: Int,
) {
    RUB("RUB", "₽", R.string.currency_rub),
    USD("USD", "$", R.string.currency_usd),
    EUR("EUR", "€", R.string.currency_eur);

    companion object {
        fun fromCode(code: String?): CurrencyOption = when (code?.uppercase()) {
            "USD", "$" -> USD
            "EUR", "€" -> EUR
            else -> RUB
        }
    }
}

enum class WeightUnit(
    val code: String,
    val shortLabel: String,
) {
    GRAMS("G", "г"),
    KILOGRAMS("KG", "кг");

    companion object {
        fun fromCode(code: String?): WeightUnit = when (code?.uppercase()) {
            "KG", "КГ", "KILOGRAMS" -> KILOGRAMS
            else -> GRAMS
        }
    }
}

data class AppSettings(
    val pricePerKg: Double = DEFAULT_PRICE_PER_KG,
    val overheadPerUnit: Double = DEFAULT_OVERHEAD_PER_UNIT,
    val otherExpensePerUnit: Double = DEFAULT_OTHER_EXPENSE_PER_UNIT,
    val spoolTareGrams: Double = SPOOL_TARE_GRAMS,
    val wasteBinTareGrams: Double = WASTE_BIN_TARE_GRAMS,
    val recycledPricePerGram: Double = DEFAULT_RECYCLED_PRICE_PER_GRAM,
    val recycledWasteDiscountPercent: Double = DEFAULT_RECYCLED_WASTE_DISCOUNT_PERCENT,
    val roundPriceTo5: Boolean = false,
    val orderRemindersEnabled: Boolean = true,
    val currency: CurrencyOption = CurrencyOption.RUB,
    val weightUnit: WeightUnit = WeightUnit.GRAMS,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
) {
    val pricePerGram: Double
        get() = pricePerKg / 1000.0

    fun plasticCostForGrams(totalGrams: Double): Double = totalGrams.coerceAtLeast(0.0) * pricePerGram

    fun electricityCostForQuantity(quantity: Int): Double =
        quantity.coerceAtLeast(1) * overheadPerUnit

    fun otherExpenseForQuantity(quantity: Int): Double =
        quantity.coerceAtLeast(1) * otherExpensePerUnit

    fun batchCost(totalBatchGrams: Double, quantity: Int): Double =
        plasticCostForGrams(totalBatchGrams) +
            electricityCostForQuantity(quantity) +
            otherExpenseForQuantity(quantity)

    fun unitCostFromBatch(totalBatchGrams: Double, quantity: Int): Double =
        batchCost(totalBatchGrams, quantity) / quantity.coerceAtLeast(1)

    fun wasteCostForStatus(
        wasteBeforeGrams: Double,
        status: WasteStatus,
        wasteAfterRecycleGrams: Double = 0.0,
    ): Double {
        return if (status == WasteStatus.RECYCLING) {
            val effectiveGrams = if (wasteAfterRecycleGrams > 0.0) {
                wasteAfterRecycleGrams
            } else {
                wasteBeforeGrams
            }
            effectiveGrams.coerceAtLeast(0.0) * recycledPricePerGram.coerceAtLeast(0.0)
        } else {
            plasticCostForGrams(wasteBeforeGrams)
        }
    }

    fun recycledSecondaryValue(
        wasteAfterRecycleGrams: Double,
        fallbackBeforeGrams: Double = 0.0,
    ): Double {
        val effectiveGrams = if (wasteAfterRecycleGrams > 0.0) {
            wasteAfterRecycleGrams
        } else {
            fallbackBeforeGrams
        }
        return effectiveGrams.coerceAtLeast(0.0) * recycledPricePerGram.coerceAtLeast(0.0)
    }

    fun applyPriceRounding(price: Double): Double {
        if (!roundPriceTo5 || price <= 0.0) return price
        return ((price / 5.0).roundToLong() * 5.0)
    }

    companion object {
        const val DEFAULT_PRICE_PER_KG = 1365.0
        const val DEFAULT_OVERHEAD_PER_UNIT = 2.0
        const val DEFAULT_OTHER_EXPENSE_PER_UNIT = 0.0
        const val DEFAULT_RECYCLED_PRICE_PER_GRAM = 0.6
        const val DEFAULT_RECYCLED_WASTE_DISCOUNT_PERCENT = 50.0
        const val SPOOL_TARE_GRAMS = 180.0
        const val WASTE_BIN_TARE_GRAMS = 33.0
        const val SPOOL_COUNT = 4
        const val WEIGH_IN_INTERVAL_DAYS = 3
    }
}
