package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.AppDatabase
import com.example.data.AppSettings
import com.example.data.PhotoStorageManager
import com.example.data.PrintRecordEntity
import com.example.data.PrintRepository
import com.example.data.SettingsDataStore
import com.example.data.SpoolWeighInEntity
import com.example.data.StorageStats
import com.example.ui.theme.ThemeMode
import com.example.util.BackupArchiveManager
import com.example.util.Formatters
import com.example.util.ImportPreview
import com.example.util.ReportExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit

enum class AppDestination(val route: String) {
    LOG("print_log"),
    MODELS("models"),
    ORDERS("orders"),
    PLASTIC("plastic"),
    FINANCE("finance"),
    SETTINGS("settings"),
}

enum class ModelFilter {
    ALL,
    UNSOLD,
    SOLD,
}

data class PrintStats(
    val totalBatches: Int = 0,
    val totalUnits: Int = 0,
    val soldUnits: Int = 0,
    val remainingUnits: Int = 0,
    val totalGrams: Double = 0.0,
    val totalPlasticSpent: Double = 0.0,
    val totalElectricitySpent: Double = 0.0,
    val totalSpent: Double = 0.0,
    val totalEarned: Double = 0.0,
    val soldCostBasis: Double = 0.0,
    val profitOnSold: Double = 0.0,
    val stockValueCost: Double = 0.0,
    val latestSpoolsRemainingGrams: Double = 0.0,
    val latestSpoolsRemainingValue: Double = 0.0,
    val latestWasteGrams: Double = 0.0,
    val latestWasteCost: Double = 0.0,
) {
    val netBalance: Double get() = totalEarned - totalSpent
}

data class PrintFormState(
    val modelName: String = "",
    val gramsText: String = "", // вес модели (при 1 шт.) или вес всей партии (при >1 шт.)
    val quantity: Int = 1,
    val printDateMillis: Long = Formatters.todayLocalStartMillis(),
    val photoPath: String? = null,
    val isOrder: Boolean = false,
    val isPersonal: Boolean = false,
    val dueDateMillis: Long = Formatters.todayLocalStartMillis(),
    val customerName: String = "",
    val prepaymentText: String = "",
    val nameErrorRes: Int? = null,
    val gramsErrorRes: Int? = null,
    val prepaymentErrorRes: Int? = null,
    val photoErrorRes: Int? = null,
    val isSavingPhoto: Boolean = false,
)

data class MainUiState(
    val records: List<PrintRecordEntity> = emptyList(),
    val weighIns: List<SpoolWeighInEntity> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val modelFilter: ModelFilter = ModelFilter.ALL,
    val stats: PrintStats = PrintStats(),
    val storageStats: StorageStats = StorageStats(0, 0L),
    val daysSinceLastWeighIn: Int? = null,
    val isWeighInDue: Boolean = true,
) {
    val activeOrders: List<PrintRecordEntity>
        get() = records
            .filter { it.isOrder && !it.isFullySold }
            .sortedWith(
                compareBy<PrintRecordEntity> { it.dueDateMillis ?: Long.MAX_VALUE }
                    .thenBy { it.createdAt }
            )

    val modelRecords: List<PrintRecordEntity>
        get() = records.filter { !(it.isOrder && !it.isFullySold) }

    val filteredModels: List<PrintRecordEntity>
        get() = when (modelFilter) {
            ModelFilter.ALL -> modelRecords
            ModelFilter.UNSOLD -> modelRecords.filter { !it.isPersonal && it.remainingQuantity > 0 }
            ModelFilter.SOLD -> modelRecords.filter { !it.isPersonal && it.hasAnySold }
        }
}

sealed interface UiMessage {
    data class Text(@param:StringRes val resId: Int) : UiMessage
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val settingsDataStore = SettingsDataStore(application)
    private val photoStorageManager = PhotoStorageManager(application)
    private val repository = PrintRepository(
        dao = database.printRecordDao(),
        weighInDao = database.spoolWeighInDao(),
        settingsDataStore = settingsDataStore,
        photoStorageManager = photoStorageManager,
    )

    private val selectedFilter = MutableStateFlow(ModelFilter.ALL)
    private val storageStatsFlow = MutableStateFlow(StorageStats(0, 0L))

    private val _messages = MutableSharedFlow<UiMessage>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    val uiState: StateFlow<MainUiState> = combine(
        repository.allRecords,
        repository.allWeighIns,
        repository.settings,
        selectedFilter,
        storageStatsFlow,
    ) { records, weighIns, settings, filter, storageStats ->
        val stats = computeStats(records, weighIns, settings)
        val latestDate = weighIns.firstOrNull()?.dateMillis
        val daysSince = latestDate?.let { dateMillis ->
            val diffMillis = (Formatters.todayLocalStartMillis() - dateMillis).coerceAtLeast(0L)
            TimeUnit.MILLISECONDS.toDays(diffMillis).toInt()
        }
        val isDue = daysSince == null || daysSince >= AppSettings.WEIGH_IN_INTERVAL_DAYS
        MainUiState(
            records = records,
            weighIns = weighIns,
            settings = settings,
            modelFilter = filter,
            stats = stats,
            storageStats = storageStats,
            daysSinceLastWeighIn = daysSince,
            isWeighInDue = isDue,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState(),
    )

    init {
        refreshStorageStats()
    }

    private fun computeStats(
        records: List<PrintRecordEntity>,
        weighIns: List<SpoolWeighInEntity>,
        settings: AppSettings,
    ): PrintStats {
        val printedRecords = records.filter { !(it.isOrder && !it.isFullySold) && !(it.isOrder && it.totalGrams <= 0.0) }
        val sellableRecords = printedRecords.filter { !it.isPersonal }
        val totalUnits = printedRecords.sumOf { it.safeQuantity }
        val soldUnits = sellableRecords.sumOf { it.safeSoldQuantity }
        val remainingUnits = sellableRecords.sumOf { it.remainingQuantity }
        val totalGrams = printedRecords.sumOf { it.totalGrams }
        val totalPlasticSpent = settings.plasticCostForGrams(totalGrams)
        val totalElectricitySpent = printedRecords.sumOf { settings.electricityCostForQuantity(it.safeQuantity) }

        val latestWeighIn = weighIns.firstOrNull()
        val latestSpoolsGrams = latestWeighIn?.totalSpoolsNetWithTare(settings.spoolTareGrams) ?: 0.0
        val latestWasteGrams = latestWeighIn?.wasteNetWithTare(settings.wasteBinTareGrams) ?: 0.0
        val latestWasteCost = settings.plasticCostForGrams(latestWasteGrams)

        val totalSpent = totalPlasticSpent + totalElectricitySpent + latestWasteCost

        val totalEarned = sellableRecords.sumOf { record ->
            record.safeSoldQuantity * (record.salePrice ?: 0.0)
        }
        val soldCostBasis = sellableRecords.sumOf { record ->
            record.safeSoldQuantity * settings.unitCostFromBatch(record.totalGrams, record.safeQuantity)
        }
        val profitOnSold = totalEarned - soldCostBasis
        val stockValueCost = sellableRecords.sumOf { record ->
            record.remainingQuantity * settings.unitCostFromBatch(record.totalGrams, record.safeQuantity)
        }

        return PrintStats(
            totalBatches = records.size,
            totalUnits = totalUnits,
            soldUnits = soldUnits,
            remainingUnits = remainingUnits,
            totalGrams = totalGrams,
            totalPlasticSpent = totalPlasticSpent,
            totalElectricitySpent = totalElectricitySpent,
            totalSpent = totalSpent,
            totalEarned = totalEarned,
            soldCostBasis = soldCostBasis,
            profitOnSold = profitOnSold,
            stockValueCost = stockValueCost,
            latestSpoolsRemainingGrams = latestSpoolsGrams,
            latestSpoolsRemainingValue = settings.plasticCostForGrams(latestSpoolsGrams),
            latestWasteGrams = latestWasteGrams,
            latestWasteCost = latestWasteCost,
        )
    }

    fun setModelFilter(filter: ModelFilter) {
        selectedFilter.value = filter
    }

    fun createDirectPhotoFile(): File = photoStorageManager.createDirectPhotoFile()

    fun loadBitmapForCropping(uri: Uri, onLoaded: (Bitmap?) -> Unit) {
        viewModelScope.launch {
            val bitmap = photoStorageManager.loadBitmapForCropping(uri)
            if (bitmap == null) {
                _messages.tryEmit(UiMessage.Text(R.string.error_photo_save_failed))
            }
            onLoaded(bitmap)
        }
    }

    fun saveCroppedBitmap(bitmap: Bitmap, onSaved: (String?) -> Unit) {
        viewModelScope.launch {
            val savedPath = photoStorageManager.saveBitmapToPrivateFile(bitmap)
            if (savedPath == null) {
                _messages.tryEmit(UiMessage.Text(R.string.error_photo_save_failed))
            }
            onSaved(savedPath)
        }
    }

    fun deleteUnsavedPhoto(photoPath: String?) {
        if (photoPath.isNullOrBlank()) return
        viewModelScope.launch {
            photoStorageManager.deletePhoto(photoPath)
        }
    }

    fun addRecord(form: PrintFormState, onSuccess: () -> Unit) {
        val name = form.modelName.trim()
        val qty = form.quantity.coerceAtLeast(1)
        if (name.isEmpty()) return

        if (form.isOrder) {
            val prepayment = if (form.prepaymentText.isBlank()) {
                0.0
            } else {
                Formatters.parseDecimalInput(form.prepaymentText)?.coerceAtLeast(0.0) ?: return
            }
            viewModelScope.launch {
                repository.addRecord(
                    PrintRecordEntity(
                        modelName = name,
                        photoPath = null,
                        gramsUsed = 0.0,
                        filamentType = Formatters.DEFAULT_MATERIAL,
                        filamentColorHex = null,
                        printDateMillis = Formatters.todayLocalStartMillis(),
                        note = "",
                        quantity = qty,
                        soldQuantity = 0,
                        isSold = false,
                        salePrice = null,
                        isOrder = true,
                        dueDateMillis = form.dueDateMillis,
                        customerName = form.customerName.trim(),
                        prepayment = prepayment,
                    )
                )
                _messages.tryEmit(UiMessage.Text(R.string.msg_order_saved))
                onSuccess()
            }
            return
        }

        val totalBatchGrams = Formatters.parseDecimalInput(form.gramsText)
        if (totalBatchGrams == null || totalBatchGrams <= 0.0) return

        viewModelScope.launch {
            repository.addRecord(
                PrintRecordEntity(
                    modelName = name,
                    photoPath = form.photoPath,
                    gramsUsed = totalBatchGrams,
                    filamentType = Formatters.DEFAULT_MATERIAL,
                    filamentColorHex = null,
                    printDateMillis = form.printDateMillis,
                    note = "",
                    quantity = qty,
                    soldQuantity = 0,
                    isSold = false,
                    salePrice = null,
                    isOrder = false,
                    dueDateMillis = null,
                    isPersonal = form.isPersonal,
                )
            )
            refreshStorageStats()
            _messages.tryEmit(UiMessage.Text(R.string.msg_record_saved))
            onSuccess()
        }
    }

    fun updateRecord(
        original: PrintRecordEntity,
        form: PrintFormState,
        onSuccess: () -> Unit,
    ) {
        val name = form.modelName.trim()
        val qty = form.quantity.coerceAtLeast(1)
        if (name.isEmpty()) return

        val clampedSold = if (form.isPersonal && !form.isOrder) 0 else original.safeSoldQuantity.coerceIn(0, qty)

        if (form.isOrder) {
            val prepayment = if (form.prepaymentText.isBlank()) {
                0.0
            } else {
                Formatters.parseDecimalInput(form.prepaymentText)?.coerceAtLeast(0.0) ?: return
            }
            viewModelScope.launch {
                val updated = original.copy(
                    modelName = name,
                    photoPath = if (original.isFullySold) form.photoPath else null,
                    gramsUsed = if (original.isFullySold) {
                        Formatters.parseDecimalInput(form.gramsText) ?: original.gramsUsed
                    } else {
                        0.0
                    },
                    filamentType = Formatters.DEFAULT_MATERIAL,
                    filamentColorHex = null,
                    note = "",
                    quantity = qty,
                    soldQuantity = clampedSold,
                    isSold = clampedSold >= qty,
                    isOrder = true,
                    dueDateMillis = form.dueDateMillis,
                    customerName = form.customerName.trim(),
                    prepayment = prepayment,
                    isPersonal = false,
                )
                repository.updateRecord(updated, previousPhotoPath = original.photoPath)
                refreshStorageStats()
                _messages.tryEmit(UiMessage.Text(R.string.msg_record_updated))
                onSuccess()
            }
            return
        }

        val totalBatchGrams = Formatters.parseDecimalInput(form.gramsText)
        if (totalBatchGrams == null || totalBatchGrams <= 0.0) return

        viewModelScope.launch {
            val updated = original.copy(
                modelName = name,
                photoPath = form.photoPath,
                gramsUsed = totalBatchGrams,
                filamentType = Formatters.DEFAULT_MATERIAL,
                filamentColorHex = null,
                printDateMillis = form.printDateMillis,
                note = "",
                quantity = qty,
                soldQuantity = clampedSold,
                isSold = !form.isPersonal && clampedSold >= qty,
                salePrice = if (form.isPersonal) null else original.salePrice,
                isOrder = false,
                dueDateMillis = null,
                isPersonal = form.isPersonal,
            )
            repository.updateRecord(updated, previousPhotoPath = original.photoPath)
            refreshStorageStats()
            _messages.tryEmit(UiMessage.Text(R.string.msg_record_updated))
            onSuccess()
        }
    }

    fun deleteRecord(record: PrintRecordEntity, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteRecord(record)
            refreshStorageStats()
            _messages.tryEmit(UiMessage.Text(R.string.msg_record_deleted))
            onSuccess()
        }
    }

    fun updateSoldQuantity(record: PrintRecordEntity, soldQuantity: Int) {
        viewModelScope.launch {
            val clamped = soldQuantity.coerceIn(0, record.safeQuantity)
            val defaultPrice = if (clamped > 0 && record.salePrice == null) {
                if (record.isOrder && record.totalGrams <= 0.0) {
                    0.0
                } else {
                    uiState.value.settings.unitCostFromBatch(record.totalGrams, record.safeQuantity)
                }
            } else {
                record.salePrice
            }
            repository.updateBatchSale(
                record = record,
                soldQuantity = clamped,
                salePricePerUnit = defaultPrice,
            )
        }
    }

    fun updateSalePrice(record: PrintRecordEntity, pricePerUnit: Double?) {
        viewModelScope.launch {
            repository.updateBatchSale(
                record = record,
                soldQuantity = record.safeSoldQuantity,
                salePricePerUnit = pricePerUnit,
            )
        }
    }

    fun updateOrderQuantity(order: PrintRecordEntity, newQuantity: Int) {
        viewModelScope.launch {
            repository.updateOrderQuantity(order, newQuantity)
        }
    }

    fun completeOrder(
        order: PrintRecordEntity,
        photoPath: String?,
        totalBatchGrams: Double,
        desiredNetProfit: Double,
        onSuccess: () -> Unit,
    ) {
        val currentSettings = uiState.value.settings
        val qty = order.safeQuantity
        val batchCost = currentSettings.plasticCostForGrams(totalBatchGrams) +
            currentSettings.electricityCostForQuantity(qty)
        val totalOrderPrice = batchCost + desiredNetProfit.coerceAtLeast(0.0)
        val salePricePerUnit = totalOrderPrice / qty

        viewModelScope.launch {
            repository.completeOrder(
                record = order,
                photoPath = photoPath,
                totalBatchGrams = totalBatchGrams,
                salePricePerUnit = salePricePerUnit,
                completionDateMillis = Formatters.todayLocalStartMillis(),
            )
            refreshStorageStats()
            _messages.tryEmit(UiMessage.Text(R.string.msg_order_completed))
            onSuccess()
        }
    }

    fun saveWeighIn(
        spool1Gross: Double,
        spool2Gross: Double,
        spool3Gross: Double,
        spool4Gross: Double,
        wasteGross: Double,
        dateMillis: Long,
        onSuccess: () -> Unit,
    ) {
        val currentSettings = uiState.value.settings
        viewModelScope.launch {
            repository.addWeighIn(
                SpoolWeighInEntity(
                    dateMillis = dateMillis,
                    spool1GrossGrams = spool1Gross.coerceAtLeast(0.0),
                    spool2GrossGrams = spool2Gross.coerceAtLeast(0.0),
                    spool3GrossGrams = spool3Gross.coerceAtLeast(0.0),
                    spool4GrossGrams = spool4Gross.coerceAtLeast(0.0),
                    wasteGrossGrams = wasteGross.coerceAtLeast(0.0),
                    spoolTareGrams = currentSettings.spoolTareGrams,
                    wasteTareGrams = currentSettings.wasteBinTareGrams,
                )
            )
            _messages.tryEmit(UiMessage.Text(R.string.msg_weigh_in_saved))
            onSuccess()
        }
    }

    fun deleteWeighIn(entry: SpoolWeighInEntity) {
        viewModelScope.launch {
            repository.deleteWeighIn(entry)
            _messages.tryEmit(UiMessage.Text(R.string.msg_weigh_in_deleted))
        }
    }

    fun updateCostSettings(pricePerKg: Double, overheadPerUnit: Double) {
        viewModelScope.launch {
            repository.updatePricePerKg(pricePerKg)
            repository.updateOverheadPerUnit(overheadPerUnit)
            _messages.tryEmit(UiMessage.Text(R.string.msg_settings_saved))
        }
    }

    fun updateTareSettings(spoolTareGrams: Double, wasteBinTareGrams: Double) {
        viewModelScope.launch {
            repository.updateSpoolTareGrams(spoolTareGrams)
            repository.updateWasteBinTareGrams(wasteBinTareGrams)
            _messages.tryEmit(UiMessage.Text(R.string.msg_settings_saved))
        }
    }

    fun updateThemeMode(themeMode: ThemeMode) {
        viewModelScope.launch {
            repository.updateThemeMode(themeMode)
        }
    }

    fun exportCsvReport(uri: Uri) {
        viewModelScope.launch {
            val snapshot = uiState.value
            val success = withContext(Dispatchers.IO) {
                runCatching {
                    val csvContent = ReportExporter.buildCsvReport(
                        records = snapshot.records,
                        weighIns = snapshot.weighIns,
                        settings = snapshot.settings,
                        stats = snapshot.stats,
                    )
                    getApplication<Application>().contentResolver
                        .openOutputStream(uri)
                        ?.use { output ->
                            output.write(csvContent.toByteArray(Charsets.UTF_8))
                            output.flush()
                        } ?: throw IllegalStateException("Cannot open output stream")
                    true
                }.getOrDefault(false)
            }
            if (success) {
                _messages.tryEmit(UiMessage.Text(R.string.msg_export_success))
            } else {
                _messages.tryEmit(UiMessage.Text(R.string.error_export_failed))
            }
        }
    }

    fun exportZipBackup(uri: Uri) {
        viewModelScope.launch {
            val snapshot = uiState.value
            val success = withContext(Dispatchers.IO) {
                runCatching {
                    val csvContent = ReportExporter.buildCsvReport(
                        records = snapshot.records,
                        weighIns = snapshot.weighIns,
                        settings = snapshot.settings,
                        stats = snapshot.stats,
                    )
                    getApplication<Application>().contentResolver
                        .openOutputStream(uri)
                        ?.use { output ->
                            BackupArchiveManager.writeBackupZip(
                                outputStream = output,
                                csvContent = csvContent,
                                records = snapshot.records,
                                photoStorageManager = photoStorageManager,
                            )
                        } ?: throw IllegalStateException("Cannot open output stream")
                    true
                }.getOrDefault(false)
            }
            if (success) {
                _messages.tryEmit(UiMessage.Text(R.string.msg_export_zip_success))
            } else {
                _messages.tryEmit(UiMessage.Text(R.string.error_export_failed))
            }
        }
    }

    fun parseCsvImport(uri: Uri, onResult: (ImportPreview?) -> Unit) {
        val currentSettings = uiState.value.settings
        viewModelScope.launch {
            val preview = BackupArchiveManager.parseUriForImport(
                context = getApplication<Application>(),
                uri = uri,
                defaultSpoolTare = currentSettings.spoolTareGrams,
                defaultWasteBinTare = currentSettings.wasteBinTareGrams,
            )
            when {
                preview == null -> {
                    _messages.tryEmit(UiMessage.Text(R.string.error_import_failed))
                    onResult(null)
                }
                preview.isEmpty -> {
                    BackupArchiveManager.cleanupStage(preview.stageDirPath)
                    _messages.tryEmit(UiMessage.Text(R.string.error_import_empty))
                    onResult(null)
                }
                else -> onResult(preview)
            }
        }
    }

    fun cancelCsvImport(preview: ImportPreview?) {
        if (preview == null) return
        viewModelScope.launch(Dispatchers.IO) {
            BackupArchiveManager.cleanupStage(preview.stageDirPath)
        }
    }

    fun applyCsvImport(preview: ImportPreview, replaceExisting: Boolean) {
        viewModelScope.launch {
            try {
                val snapshot = uiState.value
                val indexedToInsert = if (replaceExisting) {
                    preview.records.mapIndexed { idx, record -> idx to record }
                } else {
                    val existingRecordKeys = snapshot.records.mapTo(mutableSetOf()) { it.dedupKey() }
                    preview.records
                        .mapIndexed { idx, record -> idx to record }
                        .filter { (_, record) -> existingRecordKeys.add(record.dedupKey()) }
                }

                val neededPhotoNames = indexedToInsert
                    .mapNotNull { (idx, _) -> preview.photoFileNames[idx] }
                    .toSet()

                val restoredPhotosMap = if (preview.isZipArchive) {
                    BackupArchiveManager.commitStagedPhotos(
                        preview = preview,
                        photoStorageManager = photoStorageManager,
                        replaceExisting = replaceExisting,
                        neededFileNames = if (replaceExisting) null else neededPhotoNames,
                    )
                } else {
                    emptyMap()
                }

                val recordsWithPhotos = indexedToInsert.map { (idx, record) ->
                    val fileName = preview.photoFileNames[idx]
                    val restoredPath = fileName?.let { restoredPhotosMap[it] }
                    if (restoredPath != null) record.copy(photoPath = restoredPath) else record
                }

                if (replaceExisting) {
                    repository.replaceAllData(
                        records = recordsWithPhotos,
                        weighIns = preview.weighIns,
                    )
                } else {
                    val existingWeighKeys = snapshot.weighIns.mapTo(mutableSetOf()) { it.dedupKey() }
                    val newWeighIns = preview.weighIns.filter { existingWeighKeys.add(it.dedupKey()) }
                    repository.insertRecords(recordsWithPhotos)
                    repository.insertWeighIns(newWeighIns)
                }

                preview.settings.pricePerKg?.let { repository.updatePricePerKg(it) }
                preview.settings.overheadPerUnit?.let { repository.updateOverheadPerUnit(it) }
                preview.settings.spoolTareGrams?.let { repository.updateSpoolTareGrams(it) }
                preview.settings.wasteBinTareGrams?.let { repository.updateWasteBinTareGrams(it) }

                refreshStorageStats()
                _messages.tryEmit(UiMessage.Text(R.string.msg_import_success))
            } finally {
                withContext(Dispatchers.IO) {
                    BackupArchiveManager.cleanupStage(preview.stageDirPath)
                }
            }
        }
    }

    private fun PrintRecordEntity.dedupKey(): String =
        "${modelName.trim().lowercase()}|$printDateMillis|${Math.round(gramsUsed * 10)}|$safeQuantity|$isOrder|$isPersonal|${customerName.trim().lowercase()}"

    private fun SpoolWeighInEntity.dedupKey(): String =
        "$dateMillis|${Math.round(spool1GrossGrams * 10)}|${Math.round(spool2GrossGrams * 10)}|${Math.round(spool3GrossGrams * 10)}|${Math.round(spool4GrossGrams * 10)}|${Math.round(wasteGrossGrams * 10)}"

    fun refreshStorageStats() {
        viewModelScope.launch {
            storageStatsFlow.value = repository.getPhotoStorageStats()
        }
    }
}
