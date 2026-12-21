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
import com.example.data.CurrencyOption
import com.example.data.CustomerEntity
import com.example.data.OrderStatus
import com.example.data.PhotoStorageManager
import com.example.data.PrintRecordEntity
import com.example.data.PrintRepository
import com.example.data.RecyclingEntryEntity
import com.example.data.SettingsDataStore
import com.example.data.SpoolWeighInEntity
import com.example.data.StorageStats
import com.example.data.WasteStatus
import com.example.data.WeightUnit
import com.example.ui.components.normalizeTagsText
import com.example.ui.theme.ThemeMode
import com.example.util.BackupArchiveManager
import com.example.util.Formatters
import com.example.util.ImportPreview
import com.example.util.OrderNotificationHelper
import com.example.util.PdfReportExporter
import com.example.util.ReportExporter
import com.example.widget.SloyAppWidgetProvider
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
    RECYCLING("recycling"),
    FINANCE("finance"),
    CUSTOMERS("customers"),
    SETTINGS("settings"),
}

enum class ModelFilter {
    ALL,
    UNSOLD,
    SOLD,
}

enum class ModelSort {
    DATE_DESC,
    WEIGHT_DESC,
    COST_DESC,
    QTY_DESC,
}

enum class OrderFilter {
    ACTIVE,
    QUEUED,
    PRINTING,
    READY,
    COMPLETED,
}

enum class TimePeriod(@param:StringRes val labelRes: Int) {
    DAY(R.string.period_day),
    WEEK(R.string.period_week),
    MONTH(R.string.period_month),
    ALL(R.string.period_all);

    fun cutoffMillis(todayStart: Long = Formatters.todayLocalStartMillis()): Long? = when (this) {
        DAY -> todayStart
        WEEK -> todayStart - TimeUnit.DAYS.toMillis(6)
        MONTH -> todayStart - TimeUnit.DAYS.toMillis(29)
        ALL -> null
    }
}

data class WarehouseItem(
    val modelName: String,
    val totalAdded: Int,
    val totalSold: Int,
    val inStock: Int,
)

data class PrintStats(
    val totalBatches: Int = 0,
    val totalUnits: Int = 0,
    val soldUnits: Int = 0,
    val remainingUnits: Int = 0,
    val totalGrams: Double = 0.0,
    val totalPlasticSpent: Double = 0.0,
    val totalElectricitySpent: Double = 0.0,
    val totalOtherSpent: Double = 0.0,
    val totalSpent: Double = 0.0,
    val salesEarned: Double = 0.0,
    val recyclingEarned: Double = 0.0,
    val recycledGrams: Double = 0.0,
    val recyclingCount: Int = 0,
    val totalEarned: Double = 0.0,
    val soldCostBasis: Double = 0.0,
    val profitOnSold: Double = 0.0,
    val stockValueCost: Double = 0.0,
    val latestSpoolsRemainingGrams: Double = 0.0,
    val latestSpoolsRemainingValue: Double = 0.0,
    val latestWasteGrams: Double = 0.0,
    val latestWasteAfterRecycleGrams: Double = 0.0,
    val latestWasteCost: Double = 0.0,
    val latestWasteStatus: WasteStatus = WasteStatus.TRASH,
    val latestRecycledValue: Double = 0.0,
) {
    val netBalance: Double get() = totalEarned - totalSpent
}

data class PrintFormState(
    val modelName: String = "",
    val gramsText: String = "", // общий вес модели (при 1 шт.) или всей партии (при >1 шт.)
    val supportGramsText: String = "", // вес поддержек/юбки (вычитается из чистого веса)
    val isFailed: Boolean = false,
    val quantity: Int = 1,
    val printDateMillis: Long = Formatters.todayLocalStartMillis(),
    val photoPath: String? = null,
    val note: String = "",
    val tagsText: String = "",
    val isOrder: Boolean = false,
    val isPersonal: Boolean = false,
    val orderStatus: OrderStatus = OrderStatus.QUEUED,
    val dueDateMillis: Long = Formatters.todayLocalStartMillis(),
    val customerName: String = "",
    val prepaymentText: String = "",
    val agreedPriceText: String = "",
    val nameErrorRes: Int? = null,
    val gramsErrorRes: Int? = null,
    val prepaymentErrorRes: Int? = null,
    val photoErrorRes: Int? = null,
    val isSavingPhoto: Boolean = false,
)

private data class FilterSelection(
    val modelFilter: ModelFilter = ModelFilter.ALL,
    val modelSort: ModelSort = ModelSort.DATE_DESC,
    val selectedTag: String? = null,
    val orderFilter: OrderFilter = OrderFilter.ACTIVE,
    val timePeriod: TimePeriod = TimePeriod.ALL,
)

data class MainUiState(
    val records: List<PrintRecordEntity> = emptyList(),
    val weighIns: List<SpoolWeighInEntity> = emptyList(),
    val customers: List<CustomerEntity> = emptyList(),
    val recyclingEntries: List<RecyclingEntryEntity> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val modelFilter: ModelFilter = ModelFilter.ALL,
    val modelSort: ModelSort = ModelSort.DATE_DESC,
    val selectedTag: String? = null,
    val orderFilter: OrderFilter = OrderFilter.ACTIVE,
    val timePeriod: TimePeriod = TimePeriod.ALL,
    val stats: PrintStats = PrintStats(),
    val periodStats: PrintStats = PrintStats(),
    val storageStats: StorageStats = StorageStats(0, 0L),
    val daysSinceLastWeighIn: Int? = null,
    val isWeighInDue: Boolean = true,
) {
    val activeRecyclingEntries: List<RecyclingEntryEntity>
        get() = recyclingEntries.filter { !it.isCompleted }

    val completedRecyclingEntries: List<RecyclingEntryEntity>
        get() = recyclingEntries
            .filter { it.isCompleted }
            .sortedWith(
                compareByDescending<RecyclingEntryEntity> { it.dateMillis }
                    .thenByDescending { it.completedAt ?: it.createdAt }
            )

    val periodCompletedRecyclingEntries: List<RecyclingEntryEntity>
        get() {
            val cutoff = periodCutoffMillis ?: return completedRecyclingEntries
            return completedRecyclingEntries.filter { (it.completedAt ?: it.dateMillis) >= cutoff }
        }
    val activeOrders: List<PrintRecordEntity>
        get() = records
            .filter { it.isActiveOrder }
            .sortedWith(
                compareBy<PrintRecordEntity> { it.dueDateMillis ?: Long.MAX_VALUE }
                    .thenBy { it.createdAt }
            )

    val allOrders: List<PrintRecordEntity>
        get() = records
            .filter { it.isOrder }
            .sortedWith(
                compareBy<PrintRecordEntity> { it.parsedOrderStatus == OrderStatus.COMPLETED }
                    .thenBy { it.dueDateMillis ?: Long.MAX_VALUE }
                    .thenBy { it.createdAt }
            )

    val filteredOrders: List<PrintRecordEntity>
        get() = when (orderFilter) {
            OrderFilter.ACTIVE -> allOrders.filter { it.isActiveOrder }
            OrderFilter.QUEUED -> allOrders.filter { it.parsedOrderStatus == OrderStatus.QUEUED && it.isActiveOrder }
            OrderFilter.PRINTING -> allOrders.filter { it.parsedOrderStatus == OrderStatus.PRINTING && it.isActiveOrder }
            OrderFilter.READY -> allOrders.filter { it.parsedOrderStatus == OrderStatus.READY && it.isActiveOrder }
            OrderFilter.COMPLETED -> allOrders.filter { it.parsedOrderStatus == OrderStatus.COMPLETED || it.isFullySold }
        }

    val periodCutoffMillis: Long?
        get() = timePeriod.cutoffMillis()

    val periodRecords: List<PrintRecordEntity>
        get() {
            val cutoff = periodCutoffMillis ?: return records
            return records.filter { it.printDateMillis >= cutoff }
        }

    val periodWeighIns: List<SpoolWeighInEntity>
        get() {
            val cutoff = periodCutoffMillis ?: return weighIns
            return weighIns.filter { it.dateMillis >= cutoff }
        }

    val modelRecords: List<PrintRecordEntity>
        get() = periodRecords.filter { !it.isActiveOrder }

    val availableTags: List<String>
        get() = records
            .filter { !it.isActiveOrder }
            .flatMap { it.parsedTags }
            .distinctBy { it.lowercase() }
            .sortedBy { it.lowercase() }

    val allExistingTags: List<String>
        get() = records
            .flatMap { it.parsedTags }
            .distinctBy { it.lowercase() }
            .sortedBy { it.lowercase() }

    val warehouseItems: List<WarehouseItem>
        get() = records
            .filter { !it.isActiveOrder && !it.isPersonal && !it.isFailed }
            .groupBy { it.modelName.trim().lowercase() }
            .map { (_, items) ->
                val displayName = items.first().modelName.trim()
                val added = items.sumOf { it.safeQuantity }
                val sold = items.sumOf { it.safeSoldQuantity }
                WarehouseItem(
                    modelName = displayName,
                    totalAdded = added,
                    totalSold = sold,
                    inStock = (added - sold).coerceAtLeast(0),
                )
            }
            .sortedWith(compareByDescending<WarehouseItem> { it.inStock }.thenBy { it.modelName.lowercase() })

    val filteredModels: List<PrintRecordEntity>
        get() {
            val base = when (modelFilter) {
                ModelFilter.ALL -> modelRecords
                ModelFilter.UNSOLD -> modelRecords.filter { !it.isPersonal && !it.isFailed && it.remainingQuantity > 0 }
                ModelFilter.SOLD -> modelRecords.filter { !it.isPersonal && !it.isFailed && it.hasAnySold }
            }
            val tagged = if (!selectedTag.isNullOrBlank()) {
                base.filter { record ->
                    record.parsedTags.any { it.equals(selectedTag, ignoreCase = true) }
                }
            } else {
                base
            }
            return when (modelSort) {
                ModelSort.DATE_DESC -> tagged.sortedWith(
                    compareByDescending<PrintRecordEntity> { it.printDateMillis }
                        .thenByDescending { it.createdAt }
                )
                ModelSort.WEIGHT_DESC -> tagged.sortedByDescending { it.totalGrams }
                ModelSort.COST_DESC -> tagged.sortedByDescending {
                    if (it.isOrder && it.totalGrams <= 0.0) 0.0 else settings.batchCost(it.totalGrams, it.safeQuantity)
                }
                ModelSort.QTY_DESC -> tagged.sortedByDescending { it.safeQuantity }
            }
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
        customerDao = database.customerDao(),
        recyclingDao = database.recyclingEntryDao(),
        settingsDataStore = settingsDataStore,
        photoStorageManager = photoStorageManager,
    )

    private val filtersFlow = MutableStateFlow(FilterSelection())
    private val storageStatsFlow = MutableStateFlow(StorageStats(0, 0L))

    private val _messages = MutableSharedFlow<UiMessage>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    private data class DatabaseBundle(
        val records: List<PrintRecordEntity>,
        val weighIns: List<SpoolWeighInEntity>,
        val customers: List<CustomerEntity>,
        val recyclingEntries: List<RecyclingEntryEntity>,
    )

    val uiState: StateFlow<MainUiState> = combine(
        combine(
            repository.allRecords,
            repository.allWeighIns,
            repository.allCustomers,
            repository.allRecyclingEntries,
        ) { records, weighIns, customers, recyclingEntries ->
            DatabaseBundle(records, weighIns, customers, recyclingEntries)
        },
        repository.settings,
        filtersFlow,
        storageStatsFlow,
    ) { bundle, settings, filters, storageStats ->
        val records = bundle.records
        val weighIns = bundle.weighIns
        val customers = bundle.customers
        val recyclingEntries = bundle.recyclingEntries

        val allTimeStats = computeStats(records, weighIns, recyclingEntries, settings)
        val cutoff = filters.timePeriod.cutoffMillis()
        val periodRecords = if (cutoff == null) records else records.filter { it.printDateMillis >= cutoff }
        val periodWeighIns = if (cutoff == null) weighIns else weighIns.filter { it.dateMillis >= cutoff }
        val periodRecycling = if (cutoff == null) {
            recyclingEntries
        } else {
            recyclingEntries.filter { (it.completedAt ?: it.dateMillis) >= cutoff }
        }
        val periodStats = computeStats(
            records = periodRecords,
            weighIns = periodWeighIns,
            recyclingEntries = periodRecycling,
            settings = settings,
            fallbackLatestWeighIn = weighIns.firstOrNull(),
        )

        val latestDate = weighIns.firstOrNull()?.dateMillis
        val daysSince = latestDate?.let { dateMillis ->
            val diffMillis = (Formatters.todayLocalStartMillis() - dateMillis).coerceAtLeast(0L)
            TimeUnit.MILLISECONDS.toDays(diffMillis).toInt()
        }
        val isDue = daysSince == null || daysSince >= AppSettings.WEIGH_IN_INTERVAL_DAYS

        val validTag = filters.selectedTag?.takeIf { tag ->
            records.any { !it.isActiveOrder && it.parsedTags.any { t -> t.equals(tag, ignoreCase = true) } }
        }

        MainUiState(
            records = records,
            weighIns = weighIns,
            customers = customers,
            recyclingEntries = recyclingEntries,
            settings = settings,
            modelFilter = filters.modelFilter,
            modelSort = filters.modelSort,
            selectedTag = validTag,
            orderFilter = filters.orderFilter,
            timePeriod = filters.timePeriod,
            stats = allTimeStats,
            periodStats = periodStats,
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
        viewModelScope.launch {
            combine(repository.allRecords, repository.settings) { records, settings ->
                records to settings
            }.collect { (records, settings) ->
                OrderNotificationHelper.syncOrderReminders(
                    context = getApplication(),
                    orders = records.filter { it.isOrder },
                    enabled = settings.orderRemindersEnabled,
                )
                SloyAppWidgetProvider.requestUpdate(getApplication())
            }
        }
        viewModelScope.launch {
            repository.allWeighIns.collect {
                SloyAppWidgetProvider.requestUpdate(getApplication())
            }
        }
        viewModelScope.launch {
            repository.allRecyclingEntries.collect {
                SloyAppWidgetProvider.requestUpdate(getApplication())
            }
        }
    }

    private fun computeStats(
        records: List<PrintRecordEntity>,
        weighIns: List<SpoolWeighInEntity>,
        recyclingEntries: List<RecyclingEntryEntity>,
        settings: AppSettings,
        fallbackLatestWeighIn: SpoolWeighInEntity? = null,
    ): PrintStats {
        val printedRecords = records.filter { !it.isActiveOrder && !(it.isOrder && it.totalGrams <= 0.0) }
        val sellableRecords = printedRecords.filter { !it.isPersonal && !it.isFailed }
        val totalUnits = printedRecords.sumOf { it.safeQuantity }
        val soldUnits = sellableRecords.sumOf { it.safeSoldQuantity }
        val remainingUnits = sellableRecords.sumOf { it.remainingQuantity }
        val totalGrams = printedRecords.sumOf { it.totalGrams }
        val totalPlasticSpent = settings.plasticCostForGrams(totalGrams)
        val totalElectricitySpent = printedRecords.sumOf { settings.electricityCostForQuantity(it.safeQuantity) }
        val totalOtherSpent = printedRecords.sumOf { settings.otherExpenseForQuantity(it.safeQuantity) }

        val latestWeighIn = weighIns.firstOrNull() ?: fallbackLatestWeighIn
        val periodWeighInForWaste = weighIns.firstOrNull()
        val latestSpoolsGrams = latestWeighIn?.totalSpoolsNetWithTare(settings.spoolTareGrams) ?: 0.0
        val latestWasteGrams = periodWeighInForWaste?.wasteNetWithTare(settings.wasteBinTareGrams) ?: 0.0
        val latestWasteAfterGrams = periodWeighInForWaste?.wasteAfterRecycleNetWithTare(settings.wasteBinTareGrams) ?: 0.0
        val latestWasteStatus = periodWeighInForWaste?.parsedWasteStatus ?: WasteStatus.TRASH
        val latestWasteCost = settings.wasteCostForStatus(latestWasteGrams, latestWasteStatus, latestWasteAfterGrams)
        val latestRecycledValue = if (latestWasteStatus == WasteStatus.RECYCLING) {
            settings.recycledSecondaryValue(latestWasteAfterGrams, latestWasteGrams)
        } else 0.0

        val totalSpent = totalPlasticSpent + totalElectricitySpent + totalOtherSpent + latestWasteCost

        val completedRecycling = recyclingEntries.filter { it.isCompleted }
        val recycledGrams = completedRecycling.sumOf { it.recycledGrams }
        val recyclingEarned = completedRecycling.sumOf { it.incomeAmount }

        val salesEarned = sellableRecords.sumOf { record ->
            record.safeSoldQuantity * (record.salePrice ?: 0.0)
        }
        val totalEarned = salesEarned + recyclingEarned
        val soldCostBasis = sellableRecords.sumOf { record ->
            record.safeSoldQuantity * settings.unitCostFromBatch(record.totalGrams, record.safeQuantity)
        }
        val profitOnSold = salesEarned - soldCostBasis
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
            totalOtherSpent = totalOtherSpent,
            totalSpent = totalSpent,
            salesEarned = salesEarned,
            recyclingEarned = recyclingEarned,
            recycledGrams = recycledGrams,
            recyclingCount = completedRecycling.size,
            totalEarned = totalEarned,
            soldCostBasis = soldCostBasis,
            profitOnSold = profitOnSold,
            stockValueCost = stockValueCost,
            latestSpoolsRemainingGrams = latestSpoolsGrams,
            latestSpoolsRemainingValue = settings.plasticCostForGrams(latestSpoolsGrams),
            latestWasteGrams = latestWasteGrams,
            latestWasteAfterRecycleGrams = latestWasteAfterGrams,
            latestWasteCost = latestWasteCost,
            latestWasteStatus = latestWasteStatus,
            latestRecycledValue = latestRecycledValue,
        )
    }

    fun setModelFilter(filter: ModelFilter) {
        filtersFlow.value = filtersFlow.value.copy(modelFilter = filter)
    }

    fun setModelSort(sort: ModelSort) {
        filtersFlow.value = filtersFlow.value.copy(modelSort = sort)
    }

    fun setSelectedTag(tag: String?) {
        filtersFlow.value = filtersFlow.value.copy(
            selectedTag = if (filters.selectedTagEquals(tag)) null else tag
        )
    }

    private val filters get() = filtersFlow.value
    private fun FilterSelection.selectedTagEquals(tag: String?): Boolean =
        selectedTag != null && tag != null && selectedTag.equals(tag, ignoreCase = true)

    fun setOrderFilter(filter: OrderFilter) {
        filtersFlow.value = filtersFlow.value.copy(orderFilter = filter)
    }

    fun setTimePeriod(period: TimePeriod) {
        filtersFlow.value = filtersFlow.value.copy(timePeriod = period)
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
            val agreedPrice = if (form.agreedPriceText.isBlank()) {
                0.0
            } else {
                Formatters.parseDecimalInput(form.agreedPriceText)?.coerceAtLeast(0.0) ?: 0.0
            }
            viewModelScope.launch {
                val customerClean = form.customerName.trim()
                repository.addRecord(
                    PrintRecordEntity(
                        modelName = name,
                        photoPath = null,
                        gramsUsed = 0.0,
                        supportGrams = 0.0,
                        isFailed = false,
                        filamentType = Formatters.DEFAULT_MATERIAL,
                        filamentColorHex = null,
                        printDateMillis = Formatters.todayLocalStartMillis(),
                        note = form.note.trim(),
                        tags = normalizeTagsText(form.tagsText),
                        quantity = qty,
                        soldQuantity = 0,
                        readyQuantity = if (form.orderStatus == OrderStatus.READY || form.orderStatus == OrderStatus.COMPLETED) qty else 0,
                        isSold = form.orderStatus == OrderStatus.COMPLETED,
                        salePrice = null,
                        isOrder = true,
                        orderStatus = form.orderStatus.storageKey,
                        dueDateMillis = form.dueDateMillis,
                        customerName = customerClean,
                        prepayment = prepayment,
                        agreedPrice = agreedPrice,
                    )
                )
                autoEnsureCustomer(customerClean)
                _messages.tryEmit(UiMessage.Text(R.string.msg_order_saved))
                onSuccess()
            }
            return
        }

        val totalBatchGrams = Formatters.parseDecimalInput(form.gramsText)
        if (totalBatchGrams == null || totalBatchGrams <= 0.0) return
        val supportGrams = (Formatters.parseDecimalInput(form.supportGramsText) ?: 0.0)
            .coerceIn(0.0, totalBatchGrams)

        viewModelScope.launch {
            repository.addRecord(
                PrintRecordEntity(
                    modelName = name,
                    photoPath = form.photoPath,
                    gramsUsed = totalBatchGrams,
                    supportGrams = supportGrams,
                    isFailed = form.isFailed,
                    filamentType = Formatters.DEFAULT_MATERIAL,
                    filamentColorHex = null,
                    printDateMillis = form.printDateMillis,
                    note = form.note.trim(),
                    tags = normalizeTagsText(form.tagsText),
                    quantity = qty,
                    soldQuantity = 0,
                    isSold = false,
                    salePrice = null,
                    isOrder = false,
                    dueDateMillis = null,
                    isPersonal = form.isPersonal && !form.isFailed,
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

        val isExcluded = (form.isPersonal || form.isFailed) && !form.isOrder
        val clampedSold = if (isExcluded) 0 else original.safeSoldQuantity.coerceIn(0, qty)

        if (form.isOrder) {
            val prepayment = if (form.prepaymentText.isBlank()) {
                0.0
            } else {
                Formatters.parseDecimalInput(form.prepaymentText)?.coerceAtLeast(0.0) ?: return
            }
            val agreedPrice = if (form.agreedPriceText.isBlank()) {
                0.0
            } else {
                Formatters.parseDecimalInput(form.agreedPriceText)?.coerceAtLeast(0.0) ?: 0.0
            }
            val totalGrams = if (original.isFullySold) {
                Formatters.parseDecimalInput(form.gramsText) ?: original.gramsUsed
            } else {
                0.0
            }
            val supportGrams = if (original.isFullySold) {
                (Formatters.parseDecimalInput(form.supportGramsText) ?: original.supportGrams)
                    .coerceIn(0.0, totalGrams)
            } else {
                0.0
            }
            val effectiveStatus = if (clampedSold >= qty && original.isFullySold) OrderStatus.COMPLETED else form.orderStatus
            viewModelScope.launch {
                val customerClean = form.customerName.trim()
                val updated = original.copy(
                    modelName = name,
                    photoPath = if (original.isFullySold) form.photoPath else null,
                    gramsUsed = totalGrams,
                    supportGrams = supportGrams,
                    isFailed = false,
                    filamentType = Formatters.DEFAULT_MATERIAL,
                    filamentColorHex = null,
                    note = form.note.trim(),
                    tags = normalizeTagsText(form.tagsText),
                    quantity = qty,
                    soldQuantity = clampedSold,
                    readyQuantity = original.readyQuantity.coerceIn(0, qty),
                    isSold = effectiveStatus == OrderStatus.COMPLETED || clampedSold >= qty,
                    isOrder = true,
                    orderStatus = effectiveStatus.storageKey,
                    dueDateMillis = form.dueDateMillis,
                    customerName = customerClean,
                    prepayment = prepayment,
                    agreedPrice = agreedPrice,
                    isPersonal = false,
                )
                repository.updateRecord(updated, previousPhotoPath = original.photoPath)
                autoEnsureCustomer(customerClean)
                refreshStorageStats()
                _messages.tryEmit(UiMessage.Text(R.string.msg_record_updated))
                onSuccess()
            }
            return
        }

        val totalBatchGrams = Formatters.parseDecimalInput(form.gramsText)
        if (totalBatchGrams == null || totalBatchGrams <= 0.0) return
        val supportGrams = (Formatters.parseDecimalInput(form.supportGramsText) ?: 0.0)
            .coerceIn(0.0, totalBatchGrams)

        viewModelScope.launch {
            val updated = original.copy(
                modelName = name,
                photoPath = form.photoPath,
                gramsUsed = totalBatchGrams,
                supportGrams = supportGrams,
                isFailed = form.isFailed,
                filamentType = Formatters.DEFAULT_MATERIAL,
                filamentColorHex = null,
                printDateMillis = form.printDateMillis,
                note = form.note.trim(),
                tags = normalizeTagsText(form.tagsText),
                quantity = qty,
                soldQuantity = clampedSold,
                isSold = !isExcluded && clampedSold >= qty,
                salePrice = if (isExcluded) null else original.salePrice,
                isOrder = false,
                dueDateMillis = null,
                isPersonal = form.isPersonal && !form.isFailed,
            )
            repository.updateRecord(updated, previousPhotoPath = original.photoPath)
            refreshStorageStats()
            _messages.tryEmit(UiMessage.Text(R.string.msg_record_updated))
            onSuccess()
        }
    }

    private suspend fun autoEnsureCustomer(name: String) {
        if (name.isBlank()) return
        val exists = uiState.value.customers.any { it.name.trim().equals(name, ignoreCase = true) }
        if (!exists) {
            repository.addCustomer(CustomerEntity(name = name))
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
            val currentSettings = uiState.value.settings
            val defaultPrice = if (clamped > 0 && record.salePrice == null) {
                if (record.isOrder && record.totalGrams <= 0.0) {
                    0.0
                } else {
                    currentSettings.applyPriceRounding(
                        currentSettings.unitCostFromBatch(record.totalGrams, record.safeQuantity)
                    )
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
            SloyAppWidgetProvider.requestUpdate(getApplication())
        }
    }

    fun recordModelSale(
        record: PrintRecordEntity,
        soldQuantity: Int,
        salePricePerUnit: Double?,
    ) {
        viewModelScope.launch {
            val clamped = soldQuantity.coerceIn(0, record.safeQuantity)
            repository.updateBatchSale(
                record = record,
                soldQuantity = clamped,
                salePricePerUnit = if (clamped > 0) salePricePerUnit else null,
            )
            SloyAppWidgetProvider.requestUpdate(getApplication())
        }
    }

    fun updateOrderQuantity(order: PrintRecordEntity, newQuantity: Int) {
        viewModelScope.launch {
            repository.updateOrderQuantity(order, newQuantity)
        }
    }

    fun updateOrderReadyQuantity(order: PrintRecordEntity, readyQty: Int) {
        viewModelScope.launch {
            repository.updateOrderReadyQuantity(order, readyQty)
        }
    }

    fun updateOrderStatus(order: PrintRecordEntity, status: OrderStatus) {
        viewModelScope.launch {
            repository.updateOrderStatus(order, status)
        }
    }

    fun completeOrder(
        order: PrintRecordEntity,
        photoPath: String?,
        totalBatchGrams: Double,
        supportGrams: Double,
        desiredNetProfit: Double,
        onSuccess: () -> Unit,
    ) {
        val currentSettings = uiState.value.settings
        val qty = order.safeQuantity
        val batchCost = currentSettings.batchCost(totalBatchGrams, qty)
        val rawTotal = batchCost + desiredNetProfit.coerceAtLeast(0.0)
        val totalOrderPrice = currentSettings.applyPriceRounding(rawTotal)
        val salePricePerUnit = totalOrderPrice / qty

        viewModelScope.launch {
            repository.completeOrder(
                record = order,
                photoPath = photoPath,
                totalBatchGrams = totalBatchGrams,
                supportGrams = supportGrams,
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
        wasteAfterRecycleGross: Double,
        wasteStatus: WasteStatus,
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
                    wasteAfterRecycleGrossGrams = if (wasteStatus == WasteStatus.RECYCLING) {
                        wasteAfterRecycleGross.coerceAtLeast(0.0)
                    } else 0.0,
                    wasteStatus = wasteStatus.storageKey,
                    spoolTareGrams = currentSettings.spoolTareGrams,
                    wasteTareGrams = currentSettings.wasteBinTareGrams,
                )
            )
            _messages.tryEmit(UiMessage.Text(R.string.msg_weigh_in_saved))
            onSuccess()
        }
    }

    fun updateWeighInWasteStatus(
        entry: SpoolWeighInEntity,
        status: WasteStatus,
        wasteAfterRecycleGross: Double = entry.wasteAfterRecycleGrossGrams,
    ) {
        viewModelScope.launch {
            repository.updateWeighInWasteStatus(entry, status, wasteAfterRecycleGross)
        }
    }

    fun deleteWeighIn(entry: SpoolWeighInEntity) {
        viewModelScope.launch {
            repository.deleteWeighIn(entry)
            _messages.tryEmit(UiMessage.Text(R.string.msg_weigh_in_deleted))
        }
    }

    fun addRecyclingEntry(
        dateMillis: Long,
        weightBeforeGrams: Double,
        weightAfterGrams: Double?,
        note: String,
        onSuccess: () -> Unit = {},
    ) {
        val currentRate = uiState.value.settings.recycledPricePerGram.coerceAtLeast(0.0)
        val completedNow = weightAfterGrams != null
        viewModelScope.launch {
            repository.addRecyclingEntry(
                RecyclingEntryEntity(
                    dateMillis = dateMillis,
                    weightBeforeGrams = weightBeforeGrams.coerceAtLeast(0.0),
                    weightAfterGrams = weightAfterGrams?.coerceIn(0.0, weightBeforeGrams.coerceAtLeast(0.0)),
                    pricePerGram = currentRate,
                    note = note.trim(),
                    completedAt = if (completedNow) System.currentTimeMillis() else null,
                )
            )
            _messages.tryEmit(
                UiMessage.Text(
                    if (completedNow) R.string.msg_recycling_completed else R.string.msg_recycling_started
                )
            )
            onSuccess()
        }
    }

    fun completeRecyclingEntry(
        entry: RecyclingEntryEntity,
        weightAfterGrams: Double,
    ) {
        val currentRate = if (entry.pricePerGram > 0.0) {
            entry.pricePerGram
        } else {
            uiState.value.settings.recycledPricePerGram.coerceAtLeast(0.0)
        }
        viewModelScope.launch {
            repository.updateRecyclingEntry(
                entry.copy(
                    weightAfterGrams = weightAfterGrams.coerceIn(0.0, entry.weightBeforeGrams.coerceAtLeast(0.0)),
                    pricePerGram = currentRate,
                    completedAt = System.currentTimeMillis(),
                )
            )
            _messages.tryEmit(UiMessage.Text(R.string.msg_recycling_completed))
        }
    }

    fun deleteRecyclingEntry(entry: RecyclingEntryEntity) {
        viewModelScope.launch {
            repository.deleteRecyclingEntry(entry)
            _messages.tryEmit(UiMessage.Text(R.string.msg_recycling_deleted))
        }
    }

    fun saveCustomer(
        id: Long = 0L,
        name: String,
        contact: String,
        note: String,
        onSuccess: () -> Unit = {},
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        viewModelScope.launch {
            if (id > 0L) {
                repository.updateCustomer(
                    CustomerEntity(
                        id = id,
                        name = cleanName,
                        contact = contact.trim(),
                        note = note.trim(),
                    )
                )
            } else {
                repository.addCustomer(
                    CustomerEntity(
                        name = cleanName,
                        contact = contact.trim(),
                        note = note.trim(),
                    )
                )
            }
            _messages.tryEmit(UiMessage.Text(R.string.msg_customer_saved))
            onSuccess()
        }
    }

    fun deleteCustomer(customer: CustomerEntity) {
        viewModelScope.launch {
            repository.deleteCustomer(customer)
            _messages.tryEmit(UiMessage.Text(R.string.msg_customer_deleted))
        }
    }

    fun updateCostSettings(
        pricePerKg: Double,
        overheadPerUnit: Double,
        otherExpensePerUnit: Double,
    ) {
        viewModelScope.launch {
            repository.updatePricePerKg(pricePerKg)
            repository.updateOverheadPerUnit(overheadPerUnit)
            repository.updateOtherExpensePerUnit(otherExpensePerUnit)
            _messages.tryEmit(UiMessage.Text(R.string.msg_settings_saved))
        }
    }

    fun updateTareSettings(
        spoolTareGrams: Double,
        wasteBinTareGrams: Double,
        recycledPricePerGram: Double,
    ) {
        viewModelScope.launch {
            repository.updateSpoolTareGrams(spoolTareGrams)
            repository.updateWasteBinTareGrams(wasteBinTareGrams)
            repository.updateRecycledPricePerGram(recycledPricePerGram)
            _messages.tryEmit(UiMessage.Text(R.string.msg_settings_saved))
        }
    }

    fun updateRoundPriceTo5(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateRoundPriceTo5(enabled)
        }
    }

    fun updateOrderRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateOrderRemindersEnabled(enabled)
        }
    }

    fun updateCurrency(currency: CurrencyOption) {
        viewModelScope.launch {
            repository.updateCurrency(currency)
        }
    }

    fun updateWeightUnit(unit: WeightUnit) {
        viewModelScope.launch {
            repository.updateWeightUnit(unit)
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
                        customers = snapshot.customers,
                        recyclingEntries = snapshot.recyclingEntries,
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

    fun exportPdfReport(uri: Uri) {
        viewModelScope.launch {
            val snapshot = uiState.value
            val periodLabel = getApplication<Application>().getString(snapshot.timePeriod.labelRes)
            val success = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver
                        .openOutputStream(uri)
                        ?.use { output ->
                            PdfReportExporter.writePdfReport(
                                outputStream = output,
                                periodLabel = periodLabel,
                                records = snapshot.periodRecords,
                                settings = snapshot.settings,
                                stats = snapshot.periodStats,
                            )
                        } ?: throw IllegalStateException("Cannot open output stream")
                    true
                }.getOrDefault(false)
            }
            if (success) {
                _messages.tryEmit(UiMessage.Text(R.string.msg_export_pdf_success))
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
                        customers = snapshot.customers,
                        recyclingEntries = snapshot.recyclingEntries,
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
                        customers = preview.customers,
                        recyclingEntries = preview.recyclingEntries,
                    )
                } else {
                    val existingWeighKeys = snapshot.weighIns.mapTo(mutableSetOf()) { it.dedupKey() }
                    val newWeighIns = preview.weighIns.filter { existingWeighKeys.add(it.dedupKey()) }
                    val existingCustomerNames = snapshot.customers.mapTo(mutableSetOf()) { it.name.trim().lowercase() }
                    val newCustomers = preview.customers.filter { existingCustomerNames.add(it.name.trim().lowercase()) }
                    val existingRecyclingKeys = snapshot.recyclingEntries.mapTo(mutableSetOf()) { it.dedupKey() }
                    val newRecycling = preview.recyclingEntries.filter { existingRecyclingKeys.add(it.dedupKey()) }
                    repository.insertRecords(recordsWithPhotos)
                    repository.insertWeighIns(newWeighIns)
                    repository.insertCustomers(newCustomers)
                    repository.insertRecyclingEntries(newRecycling)
                }

                preview.settings.pricePerKg?.let { repository.updatePricePerKg(it) }
                preview.settings.overheadPerUnit?.let { repository.updateOverheadPerUnit(it) }
                preview.settings.otherExpensePerUnit?.let { repository.updateOtherExpensePerUnit(it) }
                preview.settings.spoolTareGrams?.let { repository.updateSpoolTareGrams(it) }
                preview.settings.wasteBinTareGrams?.let { repository.updateWasteBinTareGrams(it) }
                preview.settings.recycledPricePerGram?.let { repository.updateRecycledPricePerGram(it) }
                preview.settings.recycledWasteDiscountPercent?.let { repository.updateRecycledWasteDiscountPercent(it) }
                preview.settings.roundPriceTo5?.let { repository.updateRoundPriceTo5(it) }
                preview.settings.currency?.let { repository.updateCurrency(it) }
                preview.settings.weightUnit?.let { repository.updateWeightUnit(it) }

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
        "${modelName.trim().lowercase()}|$printDateMillis|${Math.round(gramsUsed * 10)}|$safeQuantity|$isOrder|$isPersonal|$isFailed|${customerName.trim().lowercase()}"

    private fun SpoolWeighInEntity.dedupKey(): String =
        "$dateMillis|${Math.round(spool1GrossGrams * 10)}|${Math.round(spool2GrossGrams * 10)}|${Math.round(spool3GrossGrams * 10)}|${Math.round(spool4GrossGrams * 10)}|${Math.round(wasteGrossGrams * 10)}"

    private fun RecyclingEntryEntity.dedupKey(): String =
        "$dateMillis|${Math.round(weightBeforeGrams * 10)}|${weightAfterGrams?.let { Math.round(it * 10) } ?: -1}"

    fun refreshStorageStats() {
        viewModelScope.launch {
            storageStatsFlow.value = repository.getPhotoStorageStats()
        }
    }
}
