package com.example.util

import com.example.data.AppSettings
import com.example.data.CustomerEntity
import com.example.data.PrintRecordEntity
import com.example.data.RecyclingEntryEntity
import com.example.data.SpoolWeighInEntity
import com.example.data.WasteStatus
import com.example.ui.PrintStats

object ReportExporter {

    fun buildCsvReport(
        records: List<PrintRecordEntity>,
        weighIns: List<SpoolWeighInEntity>,
        customers: List<CustomerEntity> = emptyList(),
        recyclingEntries: List<RecyclingEntryEntity> = emptyList(),
        settings: AppSettings,
        stats: PrintStats,
    ): String {
        val cur = settings.currency.symbol
        val sb = StringBuilder()
        // UTF-8 BOM so Microsoft Excel opens Russian Cyrillic columns cleanly
        sb.append('\uFEFF')

        val headers = listOf(
            "Дата",
            "Тип",
            "Название модели",
            "Заказчик",
            "Срок заказа",
            "Предоплата ($cur)",
            "Согласованная цена ($cur)",
            "Статус заказа",
            "Готово (шт.)",
            "Для себя",
            "Брак",
            "Количество (шт.)",
            "Вес партии (г)",
            "Поддержки/юбка (г)",
            "Чистый вес (г)",
            "Вес 1 шт. (г)",
            "Пластик ($cur)",
            "Электричество ($cur)",
            "Прочие расходы ($cur)",
            "Себестоимость партии ($cur)",
            "Себестоимость 1 шт. ($cur)",
            "Продано (шт.)",
            "В наличии (шт.)",
            "Цена продажи 1 шт. ($cur)",
            "Выручка ($cur)",
            "Прибыль с проданного ($cur)",
            "Заметка",
            "Теги",
            "Файл фото",
        )
        sb.appendLine(headers.joinToString(";") { escapeCsv(it) })

        val sorted = records.sortedWith(
            compareByDescending<PrintRecordEntity> { it.printDateMillis }
                .thenByDescending { it.createdAt }
        )

        sorted.forEach { record ->
            val qty = record.safeQuantity
            val isExcludedFromSales = record.isPersonal || record.isFailed
            val soldQty = if (isExcludedFromSales) 0 else record.safeSoldQuantity
            val remaining = if (isExcludedFromSales) 0 else record.remainingQuantity
            val batchGrams = record.totalGrams
            val supportGrams = record.safeSupportGrams
            val netGrams = record.netGrams
            val unitGrams = record.gramsPerUnit
            val isUnprinted = record.isOrder && batchGrams <= 0.0
            val plasticCost = if (isUnprinted) 0.0 else settings.plasticCostForGrams(batchGrams)
            val electricityCost = if (isUnprinted) 0.0 else settings.electricityCostForQuantity(qty)
            val otherCost = if (isUnprinted) 0.0 else settings.otherExpenseForQuantity(qty)
            val batchCost = plasticCost + electricityCost + otherCost
            val unitCost = if (qty > 0) batchCost / qty else 0.0
            val salePrice = if (isExcludedFromSales) 0.0 else (record.salePrice ?: 0.0)
            val revenue = soldQty * salePrice
            val profit = soldQty * (salePrice - unitCost)
            val typeLabel = when {
                record.isOrder -> "Заказ"
                record.isFailed -> "Брак"
                record.isPersonal -> "Для себя"
                else -> "Печать"
            }
            val photoFileName = record.photoPath
                ?.takeIf { it.isNotBlank() }
                ?.let { java.io.File(it).name }
                .orEmpty()

            val row = listOf(
                Formatters.formatShortDate(record.printDateMillis),
                typeLabel,
                record.modelName,
                record.customerName,
                record.dueDateMillis?.let(Formatters::formatShortDate) ?: "",
                if (record.prepayment > 0.0) Formatters.formatCsvNumber(record.prepayment) else "",
                if (record.agreedPrice > 0.0) Formatters.formatCsvNumber(record.agreedPrice) else "",
                if (record.isOrder) record.parsedOrderStatus.storageKey else "",
                if (record.isOrder) record.safeReadyQuantity.toString() else "",
                if (record.isPersonal) "Да" else "Нет",
                if (record.isFailed) "Да" else "Нет",
                qty.toString(),
                Formatters.formatCsvNumber(batchGrams),
                Formatters.formatCsvNumber(supportGrams),
                Formatters.formatCsvNumber(netGrams),
                Formatters.formatCsvNumber(unitGrams),
                Formatters.formatCsvNumber(plasticCost),
                Formatters.formatCsvNumber(electricityCost),
                Formatters.formatCsvNumber(otherCost),
                Formatters.formatCsvNumber(batchCost),
                Formatters.formatCsvNumber(unitCost),
                soldQty.toString(),
                remaining.toString(),
                if (!isExcludedFromSales && (soldQty > 0 || record.salePrice != null)) Formatters.formatCsvNumber(salePrice) else "",
                Formatters.formatCsvNumber(revenue),
                Formatters.formatCsvNumber(profit),
                record.note,
                record.tags,
                photoFileName,
            )
            sb.appendLine(row.joinToString(";") { escapeCsv(it) })
        }

        sb.appendLine()

        val totalsRow = listOf(
            "ИТОГО",
            "Записей: ${stats.totalBatches}",
            "",
            "",
            "",
            "",
            "",
            "",
            "",
            "",
            "",
            stats.totalUnits.toString(),
            Formatters.formatCsvNumber(stats.totalGrams),
            "",
            "",
            "",
            Formatters.formatCsvNumber(stats.totalPlasticSpent),
            Formatters.formatCsvNumber(stats.totalElectricitySpent),
            Formatters.formatCsvNumber(stats.totalOtherSpent),
            Formatters.formatCsvNumber(stats.totalSpent),
            "",
            stats.soldUnits.toString(),
            stats.remainingUnits.toString(),
            "",
            Formatters.formatCsvNumber(stats.totalEarned),
            Formatters.formatCsvNumber(stats.profitOnSold),
            "",
            "",
            "",
        )
        sb.appendLine(totalsRow.joinToString(";") { escapeCsv(it) })

        val latestWeighIn = weighIns.firstOrNull()
        sb.appendLine()
        sb.appendLine(listOf("СВОДКА", "Значение").joinToString(";") { escapeCsv(it) })
        sb.appendLine(
            listOf("Всего заработано (выручка + переработка), $cur", Formatters.formatCsvNumber(stats.totalEarned))
                .joinToString(";") { escapeCsv(it) }
        )
        sb.appendLine(
            listOf("Доход от переработки, $cur", Formatters.formatCsvNumber(stats.recyclingEarned))
                .joinToString(";") { escapeCsv(it) }
        )
        sb.appendLine(
            listOf("Всего потрачено (пластик + электричество + прочие + отходы), $cur", Formatters.formatCsvNumber(stats.totalSpent))
                .joinToString(";") { escapeCsv(it) }
        )
        sb.appendLine(
            listOf("Общий баланс (заработано - потрачено), $cur", Formatters.formatCsvNumber(stats.netBalance))
                .joinToString(";") { escapeCsv(it) }
        )
        sb.appendLine(
            listOf("Прибыль с проданных моделей, $cur", Formatters.formatCsvNumber(stats.profitOnSold))
                .joinToString(";") { escapeCsv(it) }
        )
        sb.appendLine(
            listOf("Остаток в наличии (по себестоимости), $cur", Formatters.formatCsvNumber(stats.stockValueCost))
                .joinToString(";") { escapeCsv(it) }
        )
        if (latestWeighIn != null) {
            sb.appendLine(
                listOf(
                    "Остаток пластика на 4 катушках (${Formatters.formatShortDate(latestWeighIn.dateMillis)}), г",
                    Formatters.formatCsvNumber(latestWeighIn.totalSpoolsNetWithTare(settings.spoolTareGrams)),
                ).joinToString(";") { escapeCsv(it) }
            )
            sb.appendLine(
                listOf(
                    "Отходы (без банки ${Formatters.formatCsvNumber(settings.wasteBinTareGrams)} г, последний замер), г",
                    Formatters.formatCsvNumber(latestWeighIn.wasteNetWithTare(settings.wasteBinTareGrams)),
                ).joinToString(";") { escapeCsv(it) }
            )
            sb.appendLine(
                listOf(
                    "Стоимость отходов (включено в расходы), $cur",
                    Formatters.formatCsvNumber(stats.latestWasteCost),
                ).joinToString(";") { escapeCsv(it) }
            )
        }
        sb.appendLine(
            listOf("Тариф PLA (за 1 кг), $cur", Formatters.formatCsvNumber(settings.pricePerKg))
                .joinToString(";") { escapeCsv(it) }
        )
        sb.appendLine(
            listOf("Электричество (за 1 шт.), $cur", Formatters.formatCsvNumber(settings.overheadPerUnit))
                .joinToString(";") { escapeCsv(it) }
        )
        sb.appendLine(
            listOf("Прочие расходы (за 1 шт.), $cur", Formatters.formatCsvNumber(settings.otherExpensePerUnit))
                .joinToString(";") { escapeCsv(it) }
        )
        sb.appendLine(
            listOf("Тара пустой катушки, г", Formatters.formatCsvNumber(settings.spoolTareGrams))
                .joinToString(";") { escapeCsv(it) }
        )
        sb.appendLine(
            listOf("Тара банки отходов, г", Formatters.formatCsvNumber(settings.wasteBinTareGrams))
                .joinToString(";") { escapeCsv(it) }
        )
        sb.appendLine(
            listOf("Цена переработки (за 1 г), $cur", Formatters.formatCsvNumber(settings.recycledPricePerGram))
                .joinToString(";") { escapeCsv(it) }
        )
        sb.appendLine(
            listOf("Округление цены до 0/5", if (settings.roundPriceTo5) "Да" else "Нет")
                .joinToString(";") { escapeCsv(it) }
        )
        sb.appendLine(
            listOf("Валюта", settings.currency.code)
                .joinToString(";") { escapeCsv(it) }
        )
        sb.appendLine(
            listOf("Единица веса", settings.weightUnit.code)
                .joinToString(";") { escapeCsv(it) }
        )
        sb.appendLine(
            listOf("Версия приложения", AppVersionInfo.VERSION_NAME)
                .joinToString(";") { escapeCsv(it) }
        )
        sb.appendLine(
            listOf("Формат бэкапа", AppVersionInfo.BACKUP_FORMAT_VERSION.toString())
                .joinToString(";") { escapeCsv(it) }
        )

        if (weighIns.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine(
                listOf(
                    "ВЗВЕШИВАНИЯ",
                    "Катушка 1 (г)",
                    "Катушка 2 (г)",
                    "Катушка 3 (г)",
                    "Катушка 4 (г)",
                    "Отходы (г)",
                    "Тара катушки (г)",
                    "Тара банки (г)",
                    "Статус отходов",
                    "Отходы после переработки (г)",
                ).joinToString(";") { escapeCsv(it) }
            )
            weighIns.sortedByDescending { it.dateMillis }.forEach { entry ->
                sb.appendLine(
                    listOf(
                        Formatters.formatShortDate(entry.dateMillis),
                        Formatters.formatCsvNumber(entry.spool1GrossGrams),
                        Formatters.formatCsvNumber(entry.spool2GrossGrams),
                        Formatters.formatCsvNumber(entry.spool3GrossGrams),
                        Formatters.formatCsvNumber(entry.spool4GrossGrams),
                        Formatters.formatCsvNumber(entry.wasteGrossGrams),
                        Formatters.formatCsvNumber(entry.spoolTareGrams),
                        Formatters.formatCsvNumber(entry.wasteTareGrams),
                        if (entry.parsedWasteStatus == WasteStatus.RECYCLING) "ПЕРЕРАБОТКА" else "МУСОР",
                        if (entry.wasteAfterRecycleGrossGrams > 0.0) Formatters.formatCsvNumber(entry.wasteAfterRecycleGrossGrams) else "",
                    ).joinToString(";") { escapeCsv(it) }
                )
            }
        }

        if (customers.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine(
                listOf(
                    "ЗАКАЗЧИКИ",
                    "Контакт",
                    "Заметка",
                ).joinToString(";") { escapeCsv(it) }
            )
            customers.sortedBy { it.name.lowercase() }.forEach { customer ->
                sb.appendLine(
                    listOf(
                        customer.name,
                        customer.contact,
                        customer.note,
                    ).joinToString(";") { escapeCsv(it) }
                )
            }
        }

        if (recyclingEntries.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine(
                listOf(
                    "ПЕРЕРАБОТКА",
                    "Вес до (г)",
                    "Вес после (г)",
                    "Переработано (г)",
                    "Ставка ($cur/г)",
                    "Доход ($cur)",
                    "Заметка",
                ).joinToString(";") { escapeCsv(it) }
            )
            recyclingEntries.sortedByDescending { it.dateMillis }.forEach { entry ->
                sb.appendLine(
                    listOf(
                        Formatters.formatShortDate(entry.dateMillis),
                        Formatters.formatCsvNumber(entry.weightBeforeGrams),
                        entry.weightAfterGrams?.let(Formatters::formatCsvNumber).orEmpty(),
                        if (entry.isCompleted) Formatters.formatCsvNumber(entry.recycledGrams) else "",
                        Formatters.formatCsvNumber(entry.pricePerGram),
                        if (entry.isCompleted) Formatters.formatCsvNumber(entry.incomeAmount) else "",
                        entry.note,
                    ).joinToString(";") { escapeCsv(it) }
                )
            }
        }

        return sb.toString()
    }

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(';') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuotes) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }
}
