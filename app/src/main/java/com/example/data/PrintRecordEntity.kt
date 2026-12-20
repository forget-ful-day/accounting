package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "print_records")
data class PrintRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val modelName: String,
    val photoPath: String? = null,
    val gramsUsed: Double, // общий вес ВСЕЙ партии в граммах (для заказа может быть 0)
    val filamentType: String = "PLA",
    val filamentColorHex: String? = null,
    val printDateMillis: Long,
    val note: String = "",
    val isSold: Boolean = false,
    val salePrice: Double? = null, // цена продажи за 1 шт.
    val quantity: Int = 1,
    val soldQuantity: Int = 0,
    val isOrder: Boolean = false,
    val dueDateMillis: Long? = null,
    val customerName: String = "",
    val prepayment: Double = 0.0,
    val isPersonal: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val safeQuantity: Int get() = quantity.coerceAtLeast(1)
    val safeSoldQuantity: Int get() = soldQuantity.coerceIn(0, safeQuantity)
    val remainingQuantity: Int get() = (safeQuantity - safeSoldQuantity).coerceAtLeast(0)
    val totalGrams: Double get() = gramsUsed
    val gramsPerUnit: Double get() = gramsUsed / safeQuantity
    val isFullySold: Boolean get() = safeSoldQuantity >= safeQuantity
    val hasAnySold: Boolean get() = safeSoldQuantity > 0
}
