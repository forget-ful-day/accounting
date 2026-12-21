package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.PrintRecordEntity
import com.example.ui.AppDestination
import com.example.ui.MainViewModel
import com.example.ui.UiMessage
import com.example.ui.components.CompleteOrderSheet
import com.example.ui.components.EditPrintSheet
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.FinanceScreen
import com.example.ui.screens.ModelsScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.PlasticScreen
import com.example.ui.screens.PrintLogScreen
import com.example.ui.screens.RecyclingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.SloyTheme
import com.example.ui.theme.ThemeMode
import com.example.util.AppVersionInfo

private data class NavItem(
    val destination: AppDestination,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val mainNavItems = listOf(
    NavItem(
        destination = AppDestination.LOG,
        labelRes = R.string.nav_print_log,
        selectedIcon = Icons.Rounded.Print,
        unselectedIcon = Icons.Outlined.Print,
        testTag = "nav_log_tab",
    ),
    NavItem(
        destination = AppDestination.MODELS,
        labelRes = R.string.nav_models,
        selectedIcon = Icons.Rounded.Inventory2,
        unselectedIcon = Icons.Outlined.Inventory2,
        testTag = "nav_models_tab",
    ),
    NavItem(
        destination = AppDestination.ORDERS,
        labelRes = R.string.nav_orders,
        selectedIcon = Icons.Rounded.EventNote,
        unselectedIcon = Icons.Outlined.EventNote,
        testTag = "nav_orders_tab",
    ),
)

private fun isSecondaryDestination(destination: AppDestination): Boolean =
    destination == AppDestination.SETTINGS ||
        destination == AppDestination.FINANCE ||
        destination == AppDestination.PLASTIC ||
        destination == AppDestination.RECYCLING ||
        destination == AppDestination.CUSTOMERS

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            val isDark = when (uiState.settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            DisposableEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.Transparent.toArgb())
                    } else {
                        SystemBarStyle.light(
                            Color.Transparent.toArgb(),
                            Color.Transparent.toArgb(),
                        )
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.Transparent.toArgb())
                    } else {
                        SystemBarStyle.light(
                            Color.Transparent.toArgb(),
                            Color.Transparent.toArgb(),
                        )
                    },
                )
                onDispose {}
            }

            SloyTheme(themeMode = uiState.settings.themeMode) {
                SloyApp(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SloyApp(viewModel: MainViewModel) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var currentDestination by rememberSaveable { mutableStateOf(AppDestination.LOG) }
    var lastMainTab by rememberSaveable { mutableStateOf(AppDestination.LOG) }
    var customersReturnTo by rememberSaveable { mutableStateOf(AppDestination.SETTINGS) }
    var openLogInOrderMode by rememberSaveable { mutableStateOf(false) }
    var editingRecord by remember { mutableStateOf<PrintRecordEntity?>(null) }
    var completingOrder by remember { mutableStateOf<PrintRecordEntity?>(null) }

    val activeOrdersCount = uiState.activeOrders.size
    val isSecondary = isSecondaryDestination(currentDestination)

    val navigateBack = {
        currentDestination = when (currentDestination) {
            AppDestination.FINANCE, AppDestination.PLASTIC, AppDestination.RECYCLING -> AppDestination.SETTINGS
            AppDestination.CUSTOMERS -> customersReturnTo
            AppDestination.SETTINGS -> lastMainTab
            else -> AppDestination.LOG
        }
    }

    BackHandler(enabled = currentDestination != AppDestination.LOG) {
        navigateBack()
    }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            val text = when (message) {
                is UiMessage.Text -> context.getString(message.resId)
            }
            snackbarHostState.showSnackbar(text)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 720.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                if (isSecondary) {
                    TopAppBar(
                        title = {
                            Text(
                                text = when (currentDestination) {
                                    AppDestination.SETTINGS -> stringResource(R.string.screen_settings_title)
                                    AppDestination.FINANCE -> stringResource(R.string.screen_finance_title)
                                    AppDestination.PLASTIC -> stringResource(R.string.screen_plastic_title)
                                    AppDestination.RECYCLING -> stringResource(R.string.screen_recycling_title)
                                    AppDestination.CUSTOMERS -> stringResource(R.string.screen_customers_title)
                                    else -> stringResource(R.string.app_name)
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = navigateBack,
                                modifier = Modifier.testTag("top_bar_back_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.cd_back),
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                    )
                } else {
                    CenterAlignedTopAppBar(
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.testTag("app_version_badge"),
                                ) {
                                    Text(
                                        text = AppVersionInfo.shortTag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = {
                                    lastMainTab = currentDestination
                                    currentDestination = AppDestination.SETTINGS
                                },
                                modifier = Modifier.testTag("top_bar_settings_button"),
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (uiState.isWeighInDue) {
                                            Badge()
                                        }
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Settings,
                                        contentDescription = stringResource(R.string.cd_open_settings),
                                    )
                                }
                            }
                        },
                        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                    )
                }
            },
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.imePadding(),
                )
            },
            bottomBar = {
                if (!useNavigationRail && !isSecondary) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        tonalElevation = 2.dp,
                    ) {
                        mainNavItems.forEach { item ->
                            val selected = currentDestination == item.destination
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    lastMainTab = item.destination
                                    currentDestination = item.destination
                                },
                                icon = {
                                    NavTabIcon(
                                        item = item,
                                        selected = selected,
                                        activeOrdersCount = activeOrdersCount,
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                modifier = Modifier.testTag(item.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavigationRail && !isSecondary) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                            .navigationBarsPadding(),
                    ) {
                        Spacer(Modifier.weight(1f))
                        mainNavItems.forEach { item ->
                            val selected = currentDestination == item.destination
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    lastMainTab = item.destination
                                    currentDestination = item.destination
                                },
                                icon = {
                                    NavTabIcon(
                                        item = item,
                                        selected = selected,
                                        activeOrdersCount = activeOrdersCount,
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag(item.testTag),
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                }

                Crossfade(
                    targetState = currentDestination,
                    label = "screen_transition",
                    modifier = Modifier.weight(1f),
                ) { destination ->
                    when (destination) {
                        AppDestination.LOG -> PrintLogScreen(
                            uiState = uiState,
                            initialOrderMode = openLogInOrderMode,
                            onConsumeInitialOrderMode = { openLogInOrderMode = false },
                            createDirectPhotoFile = viewModel::createDirectPhotoFile,
                            onLoadBitmapForCrop = viewModel::loadBitmapForCropping,
                            onSaveCroppedBitmap = viewModel::saveCroppedBitmap,
                            onDeleteUnsavedPhoto = viewModel::deleteUnsavedPhoto,
                            onAddRecord = viewModel::addRecord,
                            onOpenPlasticClick = {
                                lastMainTab = AppDestination.LOG
                                currentDestination = AppDestination.PLASTIC
                            },
                        )

                        AppDestination.MODELS -> ModelsScreen(
                            uiState = uiState,
                            onFilterChange = viewModel::setModelFilter,
                            onSortChange = viewModel::setModelSort,
                            onTagClick = viewModel::setSelectedTag,
                            onTimePeriodChange = viewModel::setTimePeriod,
                            onUpdateSoldQuantity = viewModel::updateSoldQuantity,
                            onUpdateSalePrice = viewModel::updateSalePrice,
                            onEditRecordClick = { record -> editingRecord = record },
                            onAddPrintClick = {
                                openLogInOrderMode = false
                                lastMainTab = AppDestination.LOG
                                currentDestination = AppDestination.LOG
                            },
                        )

                        AppDestination.ORDERS -> OrdersScreen(
                            uiState = uiState,
                            onFilterChange = viewModel::setOrderFilter,
                            onUpdateOrderQuantity = viewModel::updateOrderQuantity,
                            onUpdateReadyQuantity = viewModel::updateOrderReadyQuantity,
                            onUpdateOrderStatus = viewModel::updateOrderStatus,
                            onCompleteOrderClick = { order -> completingOrder = order },
                            onEditOrderClick = { order -> editingRecord = order },
                            onOpenCustomersClick = {
                                customersReturnTo = AppDestination.ORDERS
                                currentDestination = AppDestination.CUSTOMERS
                            },
                            onAddOrderClick = {
                                openLogInOrderMode = true
                                lastMainTab = AppDestination.LOG
                                currentDestination = AppDestination.LOG
                            },
                        )

                        AppDestination.PLASTIC -> PlasticScreen(
                            uiState = uiState,
                            onSaveWeighIn = viewModel::saveWeighIn,
                            onUpdateWasteStatus = viewModel::updateWeighInWasteStatus,
                            onDeleteWeighIn = viewModel::deleteWeighIn,
                        )

                        AppDestination.RECYCLING -> RecyclingScreen(
                            uiState = uiState,
                            onAddRecyclingEntry = viewModel::addRecyclingEntry,
                            onCompleteRecyclingEntry = viewModel::completeRecyclingEntry,
                            onDeleteRecyclingEntry = viewModel::deleteRecyclingEntry,
                        )

                        AppDestination.FINANCE -> FinanceScreen(
                            uiState = uiState,
                            onTimePeriodChange = viewModel::setTimePeriod,
                            onExportPdfReport = viewModel::exportPdfReport,
                            onExportCsvReport = viewModel::exportCsvReport,
                            onExportZipBackup = viewModel::exportZipBackup,
                            onParseCsvImport = viewModel::parseCsvImport,
                            onApplyCsvImport = viewModel::applyCsvImport,
                            onCancelCsvImport = viewModel::cancelCsvImport,
                            onEditRecordClick = { record -> editingRecord = record },
                        )

                        AppDestination.CUSTOMERS -> CustomersScreen(
                            uiState = uiState,
                            onSaveCustomer = viewModel::saveCustomer,
                            onDeleteCustomer = viewModel::deleteCustomer,
                        )

                        AppDestination.SETTINGS -> SettingsScreen(
                            uiState = uiState,
                            onOpenFinanceClick = { currentDestination = AppDestination.FINANCE },
                            onOpenPlasticClick = { currentDestination = AppDestination.PLASTIC },
                            onOpenRecyclingClick = { currentDestination = AppDestination.RECYCLING },
                            onOpenCustomersClick = {
                                customersReturnTo = AppDestination.SETTINGS
                                currentDestination = AppDestination.CUSTOMERS
                            },
                            onSaveCostSettings = viewModel::updateCostSettings,
                            onSaveTareSettings = viewModel::updateTareSettings,
                            onRoundPriceChange = viewModel::updateRoundPriceTo5,
                            onRemindersChange = viewModel::updateOrderRemindersEnabled,
                            onSelectCurrency = viewModel::updateCurrency,
                            onSelectWeightUnit = viewModel::updateWeightUnit,
                            onSelectThemeMode = viewModel::updateThemeMode,
                        )
                    }
                }
            }
        }
    }

    completingOrder?.let { order ->
        CompleteOrderSheet(
            order = order,
            settings = uiState.settings,
            createDirectPhotoFile = viewModel::createDirectPhotoFile,
            onLoadBitmapForCrop = viewModel::loadBitmapForCropping,
            onSaveCroppedBitmap = viewModel::saveCroppedBitmap,
            onDeleteUnsavedPhoto = viewModel::deleteUnsavedPhoto,
            onComplete = { photoPath, totalBatchGrams, supportGrams, desiredNetProfit ->
                viewModel.completeOrder(
                    order = order,
                    photoPath = photoPath,
                    totalBatchGrams = totalBatchGrams,
                    supportGrams = supportGrams,
                    desiredNetProfit = desiredNetProfit,
                    onSuccess = { completingOrder = null },
                )
            },
            onDismiss = { completingOrder = null },
        )
    }

    editingRecord?.let { record ->
        EditPrintSheet(
            record = record,
            settings = uiState.settings,
            customers = uiState.customers,
            createDirectPhotoFile = viewModel::createDirectPhotoFile,
            onLoadBitmapForCrop = viewModel::loadBitmapForCropping,
            onSaveCroppedBitmap = viewModel::saveCroppedBitmap,
            onDeleteUnsavedPhoto = viewModel::deleteUnsavedPhoto,
            onSave = { updatedForm ->
                viewModel.updateRecord(
                    original = record,
                    form = updatedForm,
                    onSuccess = { editingRecord = null },
                )
            },
            onDelete = {
                viewModel.deleteRecord(
                    record = record,
                    onSuccess = { editingRecord = null },
                )
            },
            onDismiss = { editingRecord = null },
        )
    }
}

@Composable
private fun NavTabIcon(
    item: NavItem,
    selected: Boolean,
    activeOrdersCount: Int,
) {
    val icon = if (selected) item.selectedIcon else item.unselectedIcon
    if (item.destination == AppDestination.ORDERS && activeOrdersCount > 0) {
        BadgedBox(
            badge = {
                Badge {
                    Text(if (activeOrdersCount > 99) "99+" else activeOrdersCount.toString())
                }
            },
        ) {
            Icon(
                imageVector = icon,
                contentDescription = stringResource(item.labelRes),
            )
        }
    } else {
        Icon(
            imageVector = icon,
            contentDescription = stringResource(item.labelRes),
        )
    }
}
