package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "sloy_settings"
)

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val PRICE_PER_KG = doublePreferencesKey("price_per_kg")
        val OVERHEAD_PER_UNIT = doublePreferencesKey("overhead_per_unit")
        val OTHER_EXPENSE_PER_UNIT = doublePreferencesKey("other_expense_per_unit")
        val SPOOL_TARE_GRAMS = doublePreferencesKey("spool_tare_grams")
        val WASTE_BIN_TARE_GRAMS = doublePreferencesKey("waste_bin_tare_grams")
        val RECYCLED_PRICE_PER_GRAM = doublePreferencesKey("recycled_price_per_gram")
        val RECYCLED_WASTE_DISCOUNT = doublePreferencesKey("recycled_waste_discount_pct")
        val ROUND_PRICE_TO_5 = booleanPreferencesKey("round_price_to_5")
        val ORDER_REMINDERS_ENABLED = booleanPreferencesKey("order_reminders_enabled")
        val CURRENCY_CODE = stringPreferencesKey("currency_code")
        val WEIGHT_UNIT = stringPreferencesKey("weight_unit")
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val settings: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            pricePerKg = (prefs[Keys.PRICE_PER_KG] ?: AppSettings.DEFAULT_PRICE_PER_KG)
                .coerceAtLeast(0.0),
            overheadPerUnit = (prefs[Keys.OVERHEAD_PER_UNIT] ?: AppSettings.DEFAULT_OVERHEAD_PER_UNIT)
                .coerceAtLeast(0.0),
            otherExpensePerUnit = (prefs[Keys.OTHER_EXPENSE_PER_UNIT] ?: AppSettings.DEFAULT_OTHER_EXPENSE_PER_UNIT)
                .coerceAtLeast(0.0),
            spoolTareGrams = (prefs[Keys.SPOOL_TARE_GRAMS] ?: AppSettings.SPOOL_TARE_GRAMS)
                .coerceAtLeast(0.0),
            wasteBinTareGrams = (prefs[Keys.WASTE_BIN_TARE_GRAMS] ?: AppSettings.WASTE_BIN_TARE_GRAMS)
                .coerceAtLeast(0.0),
            recycledPricePerGram = (
                prefs[Keys.RECYCLED_PRICE_PER_GRAM] ?: AppSettings.DEFAULT_RECYCLED_PRICE_PER_GRAM
                ).coerceAtLeast(0.0),
            recycledWasteDiscountPercent = (
                prefs[Keys.RECYCLED_WASTE_DISCOUNT] ?: AppSettings.DEFAULT_RECYCLED_WASTE_DISCOUNT_PERCENT
                ).coerceIn(0.0, 100.0),
            roundPriceTo5 = prefs[Keys.ROUND_PRICE_TO_5] ?: false,
            orderRemindersEnabled = prefs[Keys.ORDER_REMINDERS_ENABLED] ?: true,
            currency = CurrencyOption.fromCode(prefs[Keys.CURRENCY_CODE]),
            weightUnit = WeightUnit.fromCode(prefs[Keys.WEIGHT_UNIT]),
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
        )
    }

    suspend fun updatePricePerKg(pricePerKg: Double) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.PRICE_PER_KG] = pricePerKg.coerceAtLeast(0.0)
        }
    }

    suspend fun updateOverheadPerUnit(overhead: Double) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.OVERHEAD_PER_UNIT] = overhead.coerceAtLeast(0.0)
        }
    }

    suspend fun updateOtherExpensePerUnit(other: Double) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.OTHER_EXPENSE_PER_UNIT] = other.coerceAtLeast(0.0)
        }
    }

    suspend fun updateSpoolTareGrams(tareGrams: Double) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SPOOL_TARE_GRAMS] = tareGrams.coerceAtLeast(0.0)
        }
    }

    suspend fun updateWasteBinTareGrams(tareGrams: Double) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.WASTE_BIN_TARE_GRAMS] = tareGrams.coerceAtLeast(0.0)
        }
    }

    suspend fun updateRecycledPricePerGram(pricePerGram: Double) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.RECYCLED_PRICE_PER_GRAM] = pricePerGram.coerceAtLeast(0.0)
        }
    }

    suspend fun updateRecycledWasteDiscountPercent(percent: Double) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.RECYCLED_WASTE_DISCOUNT] = percent.coerceIn(0.0, 100.0)
        }
    }

    suspend fun updateRoundPriceTo5(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.ROUND_PRICE_TO_5] = enabled
        }
    }

    suspend fun updateOrderRemindersEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.ORDER_REMINDERS_ENABLED] = enabled
        }
    }

    suspend fun updateCurrency(currency: CurrencyOption) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.CURRENCY_CODE] = currency.code
        }
    }

    suspend fun updateWeightUnit(unit: WeightUnit) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.WEIGHT_UNIT] = unit.code
        }
    }

    suspend fun updateThemeMode(themeMode: ThemeMode) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = themeMode.storageKey
        }
    }
}
