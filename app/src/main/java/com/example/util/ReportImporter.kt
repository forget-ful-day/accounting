package com.example.util

import com.example.data.CurrencyOption
import com.example.data.CustomerEntity
import com.example.data.OrderStatus
import com.example.data.PrintRecordEntity
import com.example.data.RecyclingEntryEntity
import com.example.data.SpoolWeighInEntity
import com.example.data.WasteStatus
import com.example.data.WeightUnit
import java.text.SimpleDateFormat
import java.util.Locale

data class ImportedSettings(
    val pricePerKg: Double? = null,
    val overheadPerUnit: Double? = null,
    val otherExpensePerUnit: Double? = null,
    val spoolTareGrams: Double? = null,
    val wasteBinTareGrams: Double? = null,
    val recycledPricePerGram: Double? = null,
    val recycledWasteDiscountPercent: Double? = null,
    val roundPriceTo5: Boolean? = null,
    val currency: CurrencyOption? = null,
    val weightUnit: WeightUnit? = null,
) {
    val hasAnyValue: Boolean
        get() = pricePerKg != null ||
            overheadPerUnit != null ||
            otherExpensePerUnit != null ||
            spoolTareGrams != null ||
            wasteBinTareGrams != null ||
            recycledPricePerGram != null ||
            recycledWasteDiscountPercent != null ||
            roundPriceTo5 != null ||
            currency != null ||
            weightUnit != null
}

data class ImportPreview(
    val records: List<PrintRecordEntity>,
    val weighIns: List<SpoolWeighInEntity>,
    val customers: List<CustomerEntity> = emptyList(),
    val recyclingEntries: List<RecyclingEntryEntity> = emptyList(),
    val settings: ImportedSettings,
    val photoFileNames: Map<Int, String> = emptyMap(),
    val stagedPhotosCount: Int = 0,
    val isZipArchive: Boolean = false,
    val stageDirPath: String? = null,
    val sourceAppVersion: String? = null,
    val detectedFormatLabel: String = "",
) {
    val isEmpty: Boolean
        get() = records.isEmpty() &&
            weighIns.isEmpty() &&
            customers.isEmpty() &&
            recyclingEntries.isEmpty() &&
            !settings.hasAnyValue
}

object ReportImporter {

    private val ruLocale = Locale.forLanguageTag("ru-RU")

    fun parseCsv(
        rawContent: String,
        defaultSpoolTare: Double,
        defaultWasteBinTare: Double,
    ): ImportPreview {
        val cleaned = rawContent.removePrefix("\uFEFF")
        val allRows = parseCsvLines(cleaned)
        if (allRows.isEmpty()) {
            return ImportPreview(emptyList(), emptyList(), emptyList(), emptyList(), ImportedSettings())
        }

        val headerIndex = allRows.indexOfFirst { row ->
            row.any { cell ->
                val n = normalizeHeader(cell)
                n.contains("название") || n.contains("дата") || n.contains("вес партии") || n.contains("количество")
            }
        }
        if (headerIndex < 0) {
            return ImportPreview(emptyList(), emptyList(), emptyList(), emptyList(), ImportedSettings())
        }

        val headerRow = allRows[headerIndex]
        val colMap = buildColumnMap(headerRow)

        val records = mutableListOf<PrintRecordEntity>()
        val photoFileNames = mutableMapOf<Int, String>()
        val weighIns = mutableListOf<SpoolWeighInEntity>()
        val customers = mutableListOf<CustomerEntity>()
        val recyclingEntries = mutableListOf<RecyclingEntryEntity>()
        var pricePerKg: Double? = null
        var overheadPerUnit: Double? = null
        var otherExpensePerUnit: Double? = null
        var spoolTareGrams: Double? = null
        var wasteBinTareGrams: Double? = null
        var recycledPricePerGram: Double? = null
        var recycledWasteDiscountPercent: Double? = null
        var roundPriceTo5: Boolean? = null
        var currency: CurrencyOption? = null
        var weightUnit: WeightUnit? = null
        var sourceAppVersion: String? = null
        var sourceFormatVersion: Int? = null

        var i = headerIndex + 1
        while (i < allRows.size) {
            val row = allRows[i]
            val firstCell = row.firstOrNull()?.trim().orEmpty()
            val firstNorm = normalizeHeader(firstCell)

            if (row.all { it.isBlank() }) {
                i++
                continue
            }
            if (firstNorm == "итого") {
                i++
                continue
            }
            if (firstNorm == "сводка") {
                i++
                while (i < allRows.size) {
                    val sumRow = allRows[i]
                    val sumFirst = sumRow.firstOrNull()?.trim().orEmpty()
                    val sumNorm = normalizeHeader(sumFirst)
                    if (sumRow.all { it.isBlank() }) {
                        i++
                        continue
                    }
                    if (sumNorm == "взвешивания" || sumNorm == "заказчики" || sumNorm == "переработка") {
                        break
                    }
                    val rawVal = sumRow.getOrNull(1)?.trim().orEmpty()
                    when {
                        sumNorm.contains("версия приложения") && rawVal.isNotBlank() -> {
                            sourceAppVersion = rawVal
                        }
                        sumNorm.contains("формат бэкапа") -> {
                            sourceFormatVersion = parseFlexibleDouble(rawVal)?.toInt()
                        }
                        sumNorm.contains("округление цены") -> {
                            roundPriceTo5 = rawVal.lowercase(ruLocale) in setOf("да", "true", "1", "yes", "д")
                        }
                        sumNorm == "валюта" && rawVal.isNotBlank() -> {
                            currency = CurrencyOption.fromCode(rawVal)
                        }
                        sumNorm.contains("единица веса") && rawVal.isNotBlank() -> {
                            weightUnit = WeightUnit.fromCode(rawVal)
                        }
                        else -> {
                            val sumVal = parseFlexibleDouble(rawVal)
                            if (sumVal != null) {
                                when {
                                    sumNorm.contains("тариф pla") -> if (sumVal >= 0.0) pricePerKg = sumVal
                                    sumNorm.contains("электричество") && sumNorm.contains("1 шт") -> if (sumVal >= 0.0) overheadPerUnit = sumVal
                                    sumNorm.contains("прочие расходы") && sumNorm.contains("1 шт") -> if (sumVal >= 0.0) otherExpensePerUnit = sumVal
                                    sumNorm.contains("тара пустой катушки") -> if (sumVal >= 0.0) spoolTareGrams = sumVal
                                    sumNorm.contains("тара банки отходов") -> if (sumVal >= 0.0) wasteBinTareGrams = sumVal
                                    sumNorm.contains("цена переработки") -> if (sumVal >= 0.0) recycledPricePerGram = sumVal
                                    sumNorm.contains("скидка переработки") -> recycledWasteDiscountPercent = sumVal.coerceIn(0.0, 100.0)
                                }
                            }
                        }
                    }
                    i++
                }
                continue
            }
            if (firstNorm == "взвешивания") {
                val wColMap = buildWeighInColumnMap(row)
                i++
                while (i < allRows.size) {
                    val wRow = allRows[i]
                    if (wRow.all { it.isBlank() }) {
                        i++
                        continue
                    }
                    val wFirstNorm = normalizeHeader(wRow.firstOrNull().orEmpty())
                    if (wFirstNorm == "сводка" || wFirstNorm == "итого" || wFirstNorm == "заказчики" || wFirstNorm == "переработка") {
                        break
                    }
                    parseWeighInRow(
                        row = wRow,
                        colMap = wColMap,
                        defaultSpoolTare = spoolTareGrams ?: defaultSpoolTare,
                        defaultWasteBinTare = wasteBinTareGrams ?: defaultWasteBinTare,
                    )?.let(weighIns::add)
                    i++
                }
                continue
            }
            if (firstNorm == "заказчики") {
                i++
                while (i < allRows.size) {
                    val cRow = allRows[i]
                    if (cRow.all { it.isBlank() }) {
                        i++
                        continue
                    }
                    val cFirst = cRow.firstOrNull()?.trim().orEmpty()
                    val cFirstNorm = normalizeHeader(cFirst)
                    if (cFirstNorm == "сводка" || cFirstNorm == "итого" || cFirstNorm == "взвешивания" || cFirstNorm == "переработка") {
                        break
                    }
                    if (cFirst.isNotBlank()) {
                        customers.add(
                            CustomerEntity(
                                name = cFirst,
                                contact = cRow.getOrNull(1)?.trim().orEmpty(),
                                note = cRow.getOrNull(2)?.trim().orEmpty(),
                            )
                        )
                    }
                    i++
                }
                continue
            }
            if (firstNorm == "переработка") {
                i++
                while (i < allRows.size) {
                    val rRow = allRows[i]
                    if (rRow.all { it.isBlank() }) {
                        i++
                        continue
                    }
                    val rFirst = rRow.firstOrNull()?.trim().orEmpty()
                    val rFirstNorm = normalizeHeader(rFirst)
                    if (rFirstNorm == "сводка" || rFirstNorm == "итого" || rFirstNorm == "взвешивания" || rFirstNorm == "заказчики") {
                        break
                    }
                    val dateMillis = parseFlexibleDate(rFirst)
                    val beforeGrams = rRow.getOrNull(1)?.let(::parseFlexibleDouble)
                    if (dateMillis != null && beforeGrams != null && beforeGrams > 0.0) {
                        val afterGrams = rRow.getOrNull(2)
                            ?.takeIf { it.isNotBlank() }
                            ?.let(::parseFlexibleDouble)
                            ?.coerceIn(0.0, beforeGrams)
                        val rate = rRow.getOrNull(4)?.let(::parseFlexibleDouble)?.coerceAtLeast(0.0)
                            ?: recycledPricePerGram
                            ?: com.example.data.AppSettings.DEFAULT_RECYCLED_PRICE_PER_GRAM
                        val note = rRow.getOrNull(6)?.trim().orEmpty()
                        recyclingEntries.add(
                            RecyclingEntryEntity(
                                dateMillis = dateMillis,
                                weightBeforeGrams = beforeGrams,
                                weightAfterGrams = afterGrams,
                                pricePerGram = rate,
                                note = note,
                                completedAt = if (afterGrams != null) dateMillis else null,
                            )
                        )
                    }
                    i++
                }
                continue
            }

            parseRecordRow(row, colMap)?.let { (entity, photoFileName) ->
                val idx = records.size
                records.add(entity)
                if (!photoFileName.isNullOrBlank()) {
                    photoFileNames[idx] = photoFileName
                }
            }
            i++
        }

        val settings = ImportedSettings(
            pricePerKg = pricePerKg,
            overheadPerUnit = overheadPerUnit,
            otherExpensePerUnit = otherExpensePerUnit,
            spoolTareGrams = spoolTareGrams,
            wasteBinTareGrams = wasteBinTareGrams,
            recycledPricePerGram = recycledPricePerGram,
            recycledWasteDiscountPercent = recycledWasteDiscountPercent,
            roundPriceTo5 = roundPriceTo5,
            currency = currency,
            weightUnit = weightUnit,
        )

        val detectedFormatLabel = when {
            sourceAppVersion != null -> "v$sourceAppVersion"
            sourceFormatVersion != null -> "формат v$sourceFormatVersion"
            colMap.containsKey("support_grams") || colMap.containsKey("tags") -> "v7.0"
            colMap.containsKey("photo_file") -> "v6.0+"
            colMap.containsKey("personal") -> "v6.0"
            colMap.containsKey("customer") -> "v5.0"
            else -> "v1–v4 (старая)"
        }

        return ImportPreview(
            records = records,
            weighIns = weighIns,
            customers = customers,
            recyclingEntries = recyclingEntries,
            settings = settings,
            photoFileNames = photoFileNames,
            sourceAppVersion = sourceAppVersion,
            detectedFormatLabel = detectedFormatLabel,
        )
    }

    private fun parseRecordRow(
        row: List<String>,
        colMap: Map<String, Int>,
    ): Pair<PrintRecordEntity, String?>? {
        fun cell(key: String): String = colMap[key]?.let { row.getOrNull(it)?.trim() }.orEmpty()

        val name = cell("name")
        if (name.isBlank()) return null

        val typeNorm = cell("type").lowercase(ruLocale)
        val personalNorm = cell("personal").lowercase(ruLocale)
        val failedNorm = cell("failed").lowercase(ruLocale)

        val isOrder = typeNorm.contains("заказ")
        val isFailed = !isOrder && (
            typeNorm.contains("брак") ||
                failedNorm in setOf("да", "true", "1", "yes", "д", "✓")
            )
        val isPersonal = !isOrder && !isFailed && (
            typeNorm.contains("для себя") ||
                typeNorm.contains("личн") ||
                personalNorm in setOf("да", "true", "1", "yes", "д", "✓")
            )

        val printDateMillis = parseFlexibleDate(cell("date")) ?: Formatters.todayLocalStartMillis()
        val dueDateMillis = cell("due_date").takeIf { it.isNotBlank() }?.let(::parseFlexibleDate)
        val customerName = cell("customer")
        val prepayment = parseFlexibleDouble(cell("prepayment"))?.coerceAtLeast(0.0) ?: 0.0
        val agreedPrice = parseFlexibleDouble(cell("agreed_price"))?.coerceAtLeast(0.0) ?: 0.0

        val qty = parseFlexibleDouble(cell("qty"))?.toInt()?.coerceIn(1, 999) ?: 1
        val rawBatchGrams = parseFlexibleDouble(cell("batch_grams"))
        val rawUnitGrams = parseFlexibleDouble(cell("unit_grams"))
        val batchGrams = when {
            rawBatchGrams != null && rawBatchGrams > 0.0 -> rawBatchGrams
            rawUnitGrams != null && rawUnitGrams > 0.0 -> rawUnitGrams * qty
            else -> 0.0
        }
        val supportGrams = parseFlexibleDouble(cell("support_grams"))?.coerceIn(0.0, batchGrams) ?: 0.0

        val isExcludedFromSales = isPersonal || isFailed
        val parsedSold = parseFlexibleDouble(cell("sold_qty"))?.toInt() ?: 0
        val soldQty = if (isExcludedFromSales) 0 else parsedSold.coerceIn(0, qty)
        val rawSalePrice = parseFlexibleDouble(cell("sale_price"))?.takeIf { it >= 0.0 }
        val salePrice = if (isExcludedFromSales) null else rawSalePrice

        val parsedReady = parseFlexibleDouble(cell("ready_qty"))?.toInt()
        val rawStatus = cell("order_status")
        val orderStatus = when {
            !isOrder -> OrderStatus.QUEUED
            rawStatus.isNotBlank() -> OrderStatus.fromKey(rawStatus)
            soldQty >= qty -> OrderStatus.COMPLETED
            else -> OrderStatus.QUEUED
        }
        val readyQty = when {
            !isOrder -> 0
            orderStatus == OrderStatus.COMPLETED || soldQty >= qty -> qty
            parsedReady != null -> parsedReady.coerceIn(0, qty)
            else -> 0
        }

        val note = cell("note")
        val tags = cell("tags")

        val photoFileName = cell("photo_file")
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .trim()
            .takeIf { it.isNotBlank() }

        val now = System.currentTimeMillis()
        val entity = PrintRecordEntity(
            id = 0L,
            modelName = name,
            photoPath = null,
            gramsUsed = batchGrams,
            supportGrams = supportGrams,
            isFailed = isFailed,
            filamentType = Formatters.DEFAULT_MATERIAL,
            filamentColorHex = null,
            printDateMillis = printDateMillis,
            note = note,
            tags = tags,
            isSold = !isExcludedFromSales && soldQty >= qty,
            salePrice = salePrice,
            quantity = qty,
            soldQuantity = soldQty,
            readyQuantity = readyQty,
            isOrder = isOrder,
            orderStatus = orderStatus.storageKey,
            dueDateMillis = if (isOrder) dueDateMillis ?: printDateMillis else dueDateMillis,
            customerName = customerName,
            prepayment = prepayment,
            agreedPrice = agreedPrice,
            isPersonal = isPersonal,
            createdAt = now,
            updatedAt = now,
        )
        return entity to photoFileName
    }

    private fun parseWeighInRow(
        row: List<String>,
        colMap: Map<String, Int>,
        defaultSpoolTare: Double,
        defaultWasteBinTare: Double,
    ): SpoolWeighInEntity? {
        fun num(key: String, fallback: Double = 0.0): Double =
            colMap[key]?.let { row.getOrNull(it) }?.let(::parseFlexibleDouble)?.coerceAtLeast(0.0) ?: fallback

        val dateStr = colMap["date"]?.let { row.getOrNull(it) }.orEmpty()
        val dateMillis = parseFlexibleDate(dateStr) ?: return null

        val s1 = num("spool1")
        val s2 = num("spool2")
        val s3 = num("spool3")
        val s4 = num("spool4")
        val waste = num("waste")
        if (s1 <= 0.0 && s2 <= 0.0 && s3 <= 0.0 && s4 <= 0.0 && waste <= 0.0) {
            return null
        }

        val wasteAfterRecycle = num("waste_after_recycle")
        val spoolTare = num("spool_tare", defaultSpoolTare)
        val wasteTare = num("waste_tare", defaultWasteBinTare)
        val rawStatus = colMap["waste_status"]?.let { row.getOrNull(it) }.orEmpty()
        val wasteStatus = WasteStatus.fromKey(rawStatus)

        return SpoolWeighInEntity(
            id = 0L,
            dateMillis = dateMillis,
            spool1GrossGrams = s1,
            spool2GrossGrams = s2,
            spool3GrossGrams = s3,
            spool4GrossGrams = s4,
            wasteGrossGrams = waste,
            wasteAfterRecycleGrossGrams = wasteAfterRecycle,
            wasteStatus = wasteStatus.storageKey,
            spoolTareGrams = spoolTare,
            wasteTareGrams = wasteTare,
            createdAt = System.currentTimeMillis(),
        )
    }

    private fun buildColumnMap(headers: List<String>): Map<String, Int> {
        val map = mutableMapOf<String, Int>()
        headers.forEachIndexed { idx, raw ->
            val h = normalizeHeader(raw)
            when {
                h == "дата" || h.startsWith("дата ") -> map.putIfAbsent("date", idx)
                h == "тип" -> map.putIfAbsent("type", idx)
                h.contains("название") || h == "модель" -> map.putIfAbsent("name", idx)
                h.contains("заказчик") || h.contains("клиент") -> map.putIfAbsent("customer", idx)
                h.contains("срок") -> map.putIfAbsent("due_date", idx)
                h.contains("предоплат") -> map.putIfAbsent("prepayment", idx)
                h.contains("согласован") -> map.putIfAbsent("agreed_price", idx)
                h.contains("статус заказа") -> map.putIfAbsent("order_status", idx)
                h == "готово" || h.startsWith("готово ") -> map.putIfAbsent("ready_qty", idx)
                h.contains("для себя") || h.contains("личн") -> map.putIfAbsent("personal", idx)
                h == "брак" || h.contains("неудач") -> map.putIfAbsent("failed", idx)
                h.contains("количеств") || h == "кол-во" -> map.putIfAbsent("qty", idx)
                h.contains("поддерж") || h.contains("юбк") -> map.putIfAbsent("support_grams", idx)
                h.contains("вес партии") || (h == "вес") -> map.putIfAbsent("batch_grams", idx)
                h.contains("вес 1 шт") -> map.putIfAbsent("unit_grams", idx)
                h.contains("продано") -> map.putIfAbsent("sold_qty", idx)
                h.contains("цена продажи") -> map.putIfAbsent("sale_price", idx)
                h.contains("заметк") || h.contains("описан") -> map.putIfAbsent("note", idx)
                h.contains("тег") -> map.putIfAbsent("tags", idx)
                h.contains("файл фото") || h == "фото" -> map.putIfAbsent("photo_file", idx)
            }
        }
        return map
    }

    private fun buildWeighInColumnMap(headers: List<String>): Map<String, Int> {
        val map = mutableMapOf<String, Int>()
        headers.forEachIndexed { idx, raw ->
            val h = normalizeHeader(raw)
            when {
                idx == 0 || h.contains("дата") || h.contains("взвешиван") -> map.putIfAbsent("date", idx)
                h.contains("катушка 1") || h == "к1" -> map.putIfAbsent("spool1", idx)
                h.contains("катушка 2") || h == "к2" -> map.putIfAbsent("spool2", idx)
                h.contains("катушка 3") || h == "к3" -> map.putIfAbsent("spool3", idx)
                h.contains("катушка 4") || h == "к4" -> map.putIfAbsent("spool4", idx)
                h.contains("статус отход") -> map.putIfAbsent("waste_status", idx)
                h.contains("отход") && h.contains("после") -> map.putIfAbsent("waste_after_recycle", idx)
                h.contains("отход") -> map.putIfAbsent("waste", idx)
                h.contains("тара катушки") -> map.putIfAbsent("spool_tare", idx)
                h.contains("тара банки") -> map.putIfAbsent("waste_tare", idx)
            }
        }
        if (!map.containsKey("spool1") && headers.size >= 6) {
            map["date"] = 0
            map["spool1"] = 1
            map["spool2"] = 2
            map["spool3"] = 3
            map["spool4"] = 4
            map["waste"] = 5
            if (headers.size >= 7) map["spool_tare"] = 6
            if (headers.size >= 8) map["waste_tare"] = 7
            if (headers.size >= 9) map["waste_status"] = 8
            if (headers.size >= 10) map["waste_after_recycle"] = 9
        }
        return map
    }

    private fun normalizeHeader(raw: String): String {
        return raw
            .lowercase(ruLocale)
            .replace('\u00A0', ' ')
            .replace(Regex("\\([^)]*\\)"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun parseFlexibleDouble(raw: String): Double? {
        val cleaned = raw
            .replace("\u00A0", "")
            .replace(" ", "")
            .replace("₽", "")
            .replace("$", "")
            .replace("€", "")
            .replace("г", "", ignoreCase = true)
            .replace("−", "-")
            .replace(",", ".")
            .replace("%", "")
            .trim()
        if (cleaned.isEmpty()) return null
        return cleaned.toDoubleOrNull()?.takeIf { it.isFinite() }
    }

    private fun parseFlexibleDate(raw: String): Long? {
        val value = raw.trim()
        if (value.isEmpty()) return null
        val patterns = listOf(
            "dd.MM.yyyy",
            "d.M.yyyy",
            "yyyy-MM-dd",
            "d MMM yyyy",
            "dd/MM/yyyy",
        )
        for (pattern in patterns) {
            val parsed = runCatching {
                val sdf = SimpleDateFormat(pattern, ruLocale).apply {
                    isLenient = false
                }
                sdf.parse(value)?.time
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return null
    }

    private fun parseCsvLines(content: String): List<List<String>> {
        val normalized = content.replace("\r\n", "\n").replace("\r", "\n")
        val firstNonEmpty = normalized.lineSequence().firstOrNull { it.isNotBlank() } ?: return emptyList()
        val delimiter = when {
            firstNonEmpty.count { it == ';' } >= firstNonEmpty.count { it == ',' } &&
                firstNonEmpty.contains(';') -> ';'
            firstNonEmpty.contains('\t') && !firstNonEmpty.contains(',') -> '\t'
            else -> ','
        }

        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var idx = 0
        while (idx < normalized.length) {
            val ch = normalized[idx]
            when {
                inQuotes -> {
                    if (ch == '"') {
                        if (idx + 1 < normalized.length && normalized[idx + 1] == '"') {
                            field.append('"')
                            idx++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        field.append(ch)
                    }
                }
                ch == '"' -> inQuotes = true
                ch == delimiter -> {
                    currentRow.add(field.toString())
                    field.setLength(0)
                }
                ch == '\n' -> {
                    currentRow.add(field.toString())
                    field.setLength(0)
                    rows.add(currentRow.toList())
                    currentRow.clear()
                }
                else -> field.append(ch)
            }
            idx++
        }
        if (field.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(field.toString())
            rows.add(currentRow.toList())
        }
        return rows
    }
}
