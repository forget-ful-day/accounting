package com.example.data

import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow

class PrintRepository(
    private val dao: PrintRecordDao,
    private val weighInDao: SpoolWeighInDao,
    private val settingsDataStore: SettingsDataStore,
    val photoStorageManager: PhotoStorageManager,
) {
    val allRecords: Flow<List<PrintRecordEntity>> = dao.observeAll()
    val allWeighIns: Flow<List<SpoolWeighInEntity>> = weighInDao.observeAll()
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
                updatedAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun completeOrder(
        record: PrintRecordEntity,
        photoPath: String?,
        totalBatchGrams: Double,
        salePricePerUnit: Double,
        completionDateMillis: Long,
    ) {
        val qty = record.safeQuantity
        dao.update(
            record.copy(
                photoPath = photoPath ?: record.photoPath,
                gramsUsed = totalBatchGrams,
                printDateMillis = completionDateMillis,
                soldQuantity = qty,
                isSold = true,
                salePrice = salePricePerUnit,
                updatedAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun addWeighIn(entry: SpoolWeighInEntity): Long = weighInDao.insert(entry)

    suspend fun deleteWeighIn(entry: SpoolWeighInEntity) = weighInDao.delete(entry)

    suspend fun insertRecords(records: List<PrintRecordEntity>) {
        if (records.isNotEmpty()) dao.insertAll(records)
    }

    suspend fun insertWeighIns(entries: List<SpoolWeighInEntity>) {
        if (entries.isNotEmpty()) weighInDao.insertAll(entries)
    }

    suspend fun replaceAllData(
        records: List<PrintRecordEntity>,
        weighIns: List<SpoolWeighInEntity>,
    ) {
        dao.deleteAll()
        if (records.isNotEmpty()) dao.insertAll(records)
        if (weighIns.isNotEmpty()) {
            weighInDao.deleteAll()
            weighInDao.insertAll(weighIns)
        }
    }

    suspend fun updatePricePerKg(pricePerKg: Double) =
        settingsDataStore.updatePricePerKg(pricePerKg)

    suspend fun updateOverheadPerUnit(overhead: Double) =
        settingsDataStore.updateOverheadPerUnit(overhead)

    suspend fun updateSpoolTareGrams(tareGrams: Double) =
        settingsDataStore.updateSpoolTareGrams(tareGrams)

    suspend fun updateWasteBinTareGrams(tareGrams: Double) =
        settingsDataStore.updateWasteBinTareGrams(tareGrams)

    suspend fun updateThemeMode(themeMode: ThemeMode) =
        settingsDataStore.updateThemeMode(themeMode)

    suspend fun getPhotoStorageStats(): StorageStats = photoStorageManager.getStorageStats()
}
