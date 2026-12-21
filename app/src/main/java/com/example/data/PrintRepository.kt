package com.example.data

import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow

class PrintRepository(
    private val dao: PrintRecordDao,
    private val weighInDao: SpoolWeighInDao,
    private val customerDao: CustomerDao,
    private val recyclingDao: RecyclingEntryDao,
    private val settingsDataStore: SettingsDataStore,
    val photoStorageManager: PhotoStorageManager,
) {
    val allRecords: Flow<List<PrintRecordEntity>> = dao.observeAll()
    val allWeighIns: Flow<List<SpoolWeighInEntity>> = weighInDao.observeAll()
    val allCustomers: Flow<List<CustomerEntity>> = customerDao.observeAll()
    val allRecyclingEntries: Flow<List<RecyclingEntryEntity>> = recyclingDao.observeAll()
    val settings: Flow<AppSettings> = settingsDataStore.settings

    suspend fun addRecord(record: PrintRecordEntity): Long = dao.insert(record)

    suspend fun updateRecord(record: PrintRecordEntity, previousPhotoPath: String?) {
        dao.update(record.copy(updatedAt = System.currentTimeMillis()))
        if (!previousPhotoPath.isNullOrBlank() && previousPhotoPath != record.photoPath) {
            photoStorageManager.deletePhoto(previousPhotoPath)
        }
    }

    suspend fun deleteRecord(record: PrintRecordEntity) {
        dao.delete(record)
        photoStorageManager.deletePhoto(record.photoPath)
    }

    suspend fun updateBatchSale(
        record: PrintRecordEntity,
        soldQuantity: Int,
        salePricePerUnit: Double?,
    ) {
        val clampedSold = soldQuantity.coerceIn(0, record.safeQuantity)
        val updated = record.copy(
            soldQuantity = clampedSold,
            isSold = clampedSold >= record.safeQuantity,
            salePrice = if (clampedSold > 0) salePricePerUnit else record.salePrice,
            updatedAt = System.currentTimeMillis(),
        )
        dao.update(updated)
    }

    suspend fun updateOrderQuantity(
        record: PrintRecordEntity,
        newQuantity: Int,
    ) {
        val clampedQty = newQuantity.coerceIn(1, 999)
        dao.update(
            record.copy(
                quantity = clampedQty,
                readyQuantity = record.readyQuantity.coerceIn(0, clampedQty),
                updatedAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun updateOrderReadyQuantity(
        record: PrintRecordEntity,
        readyQty: Int,
    ) {
        val clampedReady = readyQty.coerceIn(0, record.safeQuantity)
        val nextStatus = when {
            clampedReady >= record.safeQuantity && record.parsedOrderStatus != OrderStatus.COMPLETED -> OrderStatus.READY
            clampedReady > 0 && record.parsedOrderStatus == OrderStatus.QUEUED -> OrderStatus.PRINTING
            else -> record.parsedOrderStatus
        }
        dao.update(
            record.copy(
                readyQuantity = clampedReady,
                orderStatus = nextStatus.storageKey,
                updatedAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun updateOrderStatus(
        record: PrintRecordEntity,
        newStatus: OrderStatus,
    ) {
        val updatedReady = when (newStatus) {
            OrderStatus.READY, OrderStatus.COMPLETED -> record.safeQuantity
            else -> record.readyQuantity.coerceIn(0, record.safeQuantity)
        }
        val updatedSold = if (newStatus == OrderStatus.COMPLETED) record.safeQuantity else record.soldQuantity
        dao.update(
            record.copy(
                orderStatus = newStatus.storageKey,
                readyQuantity = updatedReady,
                soldQuantity = updatedSold,
                isSold = newStatus == OrderStatus.COMPLETED,
                updatedAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun completeOrder(
        record: PrintRecordEntity,
        photoPath: String?,
        totalBatchGrams: Double,
        supportGrams: Double,
        salePricePerUnit: Double,
        completionDateMillis: Long,
    ) {
        val qty = record.safeQuantity
        val totalOrderPrice = salePricePerUnit * qty
        dao.update(
            record.copy(
                photoPath = photoPath ?: record.photoPath,
                gramsUsed = totalBatchGrams,
                supportGrams = supportGrams.coerceIn(0.0, totalBatchGrams),
                printDateMillis = completionDateMillis,
                soldQuantity = qty,
                readyQuantity = qty,
                isSold = true,
                orderStatus = OrderStatus.COMPLETED.storageKey,
                salePrice = salePricePerUnit,
                agreedPrice = totalOrderPrice,
                prepayment = maxOf(record.prepayment, totalOrderPrice),
                updatedAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun addWeighIn(entry: SpoolWeighInEntity): Long = weighInDao.insert(entry)

    suspend fun updateWeighInWasteStatus(
        entry: SpoolWeighInEntity,
        status: WasteStatus,
        wasteAfterRecycleGrossGrams: Double = entry.wasteAfterRecycleGrossGrams,
    ) {
        weighInDao.insert(
            entry.copy(
                wasteStatus = status.storageKey,
                wasteAfterRecycleGrossGrams = wasteAfterRecycleGrossGrams.coerceAtLeast(0.0),
            )
        )
    }

    suspend fun deleteWeighIn(entry: SpoolWeighInEntity) = weighInDao.delete(entry)

    suspend fun addCustomer(customer: CustomerEntity): Long = customerDao.insert(customer)

    suspend fun updateCustomer(customer: CustomerEntity) = customerDao.update(customer)

    suspend fun deleteCustomer(customer: CustomerEntity) = customerDao.delete(customer)

    suspend fun addRecyclingEntry(entry: RecyclingEntryEntity): Long = recyclingDao.insert(entry)

    suspend fun updateRecyclingEntry(entry: RecyclingEntryEntity) = recyclingDao.update(entry)

    suspend fun deleteRecyclingEntry(entry: RecyclingEntryEntity) = recyclingDao.delete(entry)

    suspend fun insertRecords(records: List<PrintRecordEntity>) {
        if (records.isNotEmpty()) dao.insertAll(records)
    }

    suspend fun insertWeighIns(entries: List<SpoolWeighInEntity>) {
        if (entries.isNotEmpty()) weighInDao.insertAll(entries)
    }

    suspend fun insertCustomers(customers: List<CustomerEntity>) {
        if (customers.isNotEmpty()) customerDao.insertAll(customers)
    }

    suspend fun insertRecyclingEntries(entries: List<RecyclingEntryEntity>) {
        if (entries.isNotEmpty()) recyclingDao.insertAll(entries)
    }

    suspend fun replaceAllData(
        records: List<PrintRecordEntity>,
        weighIns: List<SpoolWeighInEntity>,
        customers: List<CustomerEntity> = emptyList(),
        recyclingEntries: List<RecyclingEntryEntity> = emptyList(),
    ) {
        dao.deleteAll()
        if (records.isNotEmpty()) dao.insertAll(records)
        if (weighIns.isNotEmpty()) {
            weighInDao.deleteAll()
            weighInDao.insertAll(weighIns)
        }
        if (customers.isNotEmpty()) {
            customerDao.deleteAll()
            customerDao.insertAll(customers)
        }
        if (recyclingEntries.isNotEmpty()) {
            recyclingDao.deleteAll()
            recyclingDao.insertAll(recyclingEntries)
        }
    }

    suspend fun updatePricePerKg(pricePerKg: Double) =
        settingsDataStore.updatePricePerKg(pricePerKg)

    suspend fun updateOverheadPerUnit(overhead: Double) =
        settingsDataStore.updateOverheadPerUnit(overhead)

    suspend fun updateOtherExpensePerUnit(other: Double) =
        settingsDataStore.updateOtherExpensePerUnit(other)

    suspend fun updateSpoolTareGrams(tareGrams: Double) =
        settingsDataStore.updateSpoolTareGrams(tareGrams)

    suspend fun updateWasteBinTareGrams(tareGrams: Double) =
        settingsDataStore.updateWasteBinTareGrams(tareGrams)

    suspend fun updateRecycledPricePerGram(pricePerGram: Double) =
        settingsDataStore.updateRecycledPricePerGram(pricePerGram)

    suspend fun updateRecycledWasteDiscountPercent(percent: Double) =
        settingsDataStore.updateRecycledWasteDiscountPercent(percent)

    suspend fun updateRoundPriceTo5(enabled: Boolean) =
        settingsDataStore.updateRoundPriceTo5(enabled)

    suspend fun updateOrderRemindersEnabled(enabled: Boolean) =
        settingsDataStore.updateOrderRemindersEnabled(enabled)

    suspend fun updateCurrency(currency: CurrencyOption) =
        settingsDataStore.updateCurrency(currency)

    suspend fun updateWeightUnit(unit: WeightUnit) =
        settingsDataStore.updateWeightUnit(unit)

    suspend fun updateThemeMode(themeMode: ThemeMode) =
        settingsDataStore.updateThemeMode(themeMode)

    suspend fun getPhotoStorageStats(): StorageStats = photoStorageManager.getStorageStats()
}
