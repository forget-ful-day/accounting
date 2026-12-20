package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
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
        val SPOOL_TARE_GRAMS = doublePreferencesKey("spool_tare_grams")
        val WASTE_BIN_TARE_GRAMS = doublePreferencesKey("waste_bin_tare_grams")
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val settings: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            pricePerKg = (prefs[Keys.PRICE_PER_KG] ?: AppSettings.DEFAULT_PRICE_PER_KG)
                .coerceAtLeast(0.0),
            overheadPerUnit = (prefs[Keys.OVERHEAD_PER_UNIT] ?: AppSettings.DEFAULT_OVERHEAD_PER_UNIT)
                .coerceAtLeast(0.0),
            spoolTareGrams = (prefs[Keys.SPOOL_TARE_GRAMS] ?: AppSettings.SPOOL_TARE_GRAMS)
                .coerceAtLeast(0.0),
            wasteBinTareGrams = (prefs[Keys.WASTE_BIN_TARE_GRAMS] ?: AppSettings.WASTE_BIN_TARE_GRAMS)
                .coerceAtLeast(0.0),
            currency = CurrencyOption.RUB,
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

    suspend fun updateThemeMode(themeMode: ThemeMode) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = themeMode.storageKey
        }
    }
}
