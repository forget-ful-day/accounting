package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class WasteStatus(val storageKey: String) {
    TRASH("TRASH"),
    RECYCLING("RECYCLING");

    companion object {
        fun fromKey(key: String?): WasteStatus = when (key?.uppercase()) {
            "RECYCLING", "ПЕРЕРАБОТКА", "В ПЕРЕРАБОТКУ" -> RECYCLING
            else -> TRASH
        }
    }
}

@Entity(tableName = "spool_weigh_ins")
data class SpoolWeighInEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val dateMillis: Long,
    val spool1GrossGrams: Double = 0.0,
    val spool2GrossGrams: Double = 0.0,
    val spool3GrossGrams: Double = 0.0,
    val spool4GrossGrams: Double = 0.0,
    val wasteGrossGrams: Double = 0.0,
    val wasteAfterRecycleGrossGrams: Double = 0.0,
    val wasteStatus: String = WasteStatus.TRASH.storageKey,
    val spoolTareGrams: Double = AppSettings.SPOOL_TARE_GRAMS,
    val wasteTareGrams: Double = AppSettings.WASTE_BIN_TARE_GRAMS,
    val createdAt: Long = System.currentTimeMillis(),
) {
    val parsedWasteStatus: WasteStatus
        get() = WasteStatus.fromKey(wasteStatus)

    fun netSpool(gross: Double, tare: Double = spoolTareGrams): Double =
        if (gross <= 0.0) 0.0 else (gross - tare).coerceAtLeast(0.0)

    val spool1Net: Double get() = netSpool(spool1GrossGrams)
    val spool2Net: Double get() = netSpool(spool2GrossGrams)
    val spool3Net: Double get() = netSpool(spool3GrossGrams)
    val spool4Net: Double get() = netSpool(spool4GrossGrams)
    val totalSpoolsNet: Double get() = spool1Net + spool2Net + spool3Net + spool4Net
    val wasteNet: Double
        get() = if (wasteGrossGrams <= 0.0) 0.0 else (wasteGrossGrams - wasteTareGrams).coerceAtLeast(0.0)
    val wasteAfterRecycleNet: Double
        get() = if (wasteAfterRecycleGrossGrams <= 0.0) 0.0 else (wasteAfterRecycleGrossGrams - wasteTareGrams).coerceAtLeast(0.0)

    fun totalSpoolsNetWithTare(tare: Double): Double =
        netSpool(spool1GrossGrams, tare) +
            netSpool(spool2GrossGrams, tare) +
            netSpool(spool3GrossGrams, tare) +
            netSpool(spool4GrossGrams, tare)

    fun wasteNetWithTare(tare: Double): Double =
        if (wasteGrossGrams <= 0.0) 0.0 else (wasteGrossGrams - tare).coerceAtLeast(0.0)

    fun wasteAfterRecycleNetWithTare(tare: Double): Double =
        if (wasteAfterRecycleGrossGrams <= 0.0) 0.0 else (wasteAfterRecycleGrossGrams - tare).coerceAtLeast(0.0)
}
