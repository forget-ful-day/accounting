package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recycling_entries")
data class RecyclingEntryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val dateMillis: Long,
    val weightBeforeGrams: Double,
    val weightAfterGrams: Double? = null,
    val pricePerGram: Double = AppSettings.DEFAULT_RECYCLED_PRICE_PER_GRAM,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
) {
    val isCompleted: Boolean
        get() = weightAfterGrams != null

    val recycledGrams: Double
        get() = weightAfterGrams?.let { after ->
            (weightBeforeGrams - after).coerceAtLeast(0.0)
        } ?: 0.0

    val incomeAmount: Double
        get() = if (isCompleted) recycledGrams * pricePerGram.coerceAtLeast(0.0) else 0.0
}
