package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class OrderStatus(val storageKey: String) {
    QUEUED("QUEUED"),
    PRINTING("PRINTING"),
    READY("READY"),
    COMPLETED("COMPLETED");

    fun next(): OrderStatus = when (this) {
        QUEUED -> PRINTING
        PRINTING -> READY
        READY -> COMPLETED
        COMPLETED -> COMPLETED
    }

    companion object {
        fun fromKey(key: String?): OrderStatus = when (key?.uppercase()) {
            "PRINTING", "В ПЕЧАТИ" -> PRINTING
            "READY", "ГОТОВ" -> READY
            "COMPLETED", "ОПЛАЧЕН", "ВЫДАН", "ОПЛАЧЕН/ВЫДАН" -> COMPLETED
            else -> QUEUED
        }
    }
}

@Entity(tableName = "print_records")
data class PrintRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val modelName: String,
    val photoPath: String? = null,
    val gramsUsed: Double, // общий вес ВСЕЙ партии в граммах (для заказа может быть 0)
    val supportGrams: Double = 0.0, // вес поддержек/юбки в граммах (вычитается из чистого веса)
    val isFailed: Boolean = false, // брак / неудачная печать
    val filamentType: String = "PLA",
    val filamentColorHex: String? = null,
    val printDateMillis: Long,
    val note: String = "",
    val tags: String = "", // теги через запятую
    val isSold: Boolean = false,
    val salePrice: Double? = null, // цена продажи за 1 шт.
    val quantity: Int = 1,
    val soldQuantity: Int = 0,
    val readyQuantity: Int = 0, // для заказов: сколько шт. уже готово
    val isOrder: Boolean = false,
    val orderStatus: String = OrderStatus.QUEUED.storageKey,
    val dueDateMillis: Long? = null,
    val customerName: String = "",
    val prepayment: Double = 0.0,
    val agreedPrice: Double = 0.0, // согласованная полная сумма заказа (0 если не задана)
    val isPersonal: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val safeQuantity: Int get() = quantity.coerceAtLeast(1)
    val safeSoldQuantity: Int get() = soldQuantity.coerceIn(0, safeQuantity)
    val safeReadyQuantity: Int
        get() = if (isFullySold || parsedOrderStatus == OrderStatus.COMPLETED) {
            safeQuantity
        } else {
            readyQuantity.coerceIn(0, safeQuantity)
        }
    val remainingQuantity: Int get() = (safeQuantity - safeSoldQuantity).coerceAtLeast(0)
    val totalGrams: Double get() = gramsUsed.coerceAtLeast(0.0)
    val safeSupportGrams: Double get() = supportGrams.coerceIn(0.0, totalGrams)
    val netGrams: Double get() = (totalGrams - safeSupportGrams).coerceAtLeast(0.0)
    val gramsPerUnit: Double get() = totalGrams / safeQuantity
    val netGramsPerUnit: Double get() = netGrams / safeQuantity
    val isFullySold: Boolean get() = safeSoldQuantity >= safeQuantity
    val hasAnySold: Boolean get() = safeSoldQuantity > 0
    val parsedOrderStatus: OrderStatus
        get() = if (isOrder && isFullySold) {
            OrderStatus.COMPLETED
        } else {
            OrderStatus.fromKey(orderStatus)
        }
    val isActiveOrder: Boolean
        get() = isOrder && !isFullySold && parsedOrderStatus != OrderStatus.COMPLETED

    val effectiveOrderTotal: Double
        get() = when {
            agreedPrice > 0.0 -> agreedPrice
            salePrice != null && salePrice > 0.0 -> salePrice * safeQuantity
            else -> 0.0
        }

    val orderDebt: Double
        get() = if (effectiveOrderTotal > 0.0) {
            (effectiveOrderTotal - prepayment).coerceAtLeast(0.0)
        } else {
            0.0
        }

    val parsedTags: List<String>
        get() = tags
            .split(',', ';')
            .map { it.trim().removePrefix("#") }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
}
