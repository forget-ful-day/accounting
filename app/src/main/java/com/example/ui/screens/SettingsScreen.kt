package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PriceChange
import androidx.compose.material.icons.rounded.Recycling
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CurrencyOption
import com.example.data.WeightUnit
import com.example.ui.MainUiState
import com.example.ui.theme.SloyThemeExtras
import com.example.ui.theme.ThemeMode
import com.example.util.AppVersionInfo
import com.example.util.Formatters

@Composable
fun SettingsScreen(
    uiState: MainUiState,
    onOpenFinanceClick: () -> Unit,
    onOpenPlasticClick: () -> Unit,
    onOpenRecyclingClick: () -> Unit,
    onOpenCustomersClick: () -> Unit,
    onSaveCostSettings: (pricePerKg: Double, overheadPerUnit: Double, otherExpensePerUnit: Double) -> Unit,
    onSaveTareSettings: (spoolTareGrams: Double, wasteBinTareGrams: Double, recycledPricePerGram: Double) -> Unit,
    onRoundPriceChange: (Boolean) -> Unit,
    onRemindersChange: (Boolean) -> Unit,
    onSelectCurrency: (CurrencyOption) -> Unit,
    onSelectWeightUnit: (WeightUnit) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val settings = uiState.settings
    val workshopColors = SloyThemeExtras.colors

    var priceKgText by remember {
        mutableStateOf(Formatters.formatInputNumber(settings.pricePerKg))
    }
    var overheadText by remember {
        mutableStateOf(Formatters.formatInputNumber(settings.overheadPerUnit))
    }
    var otherExpenseText by remember {
        mutableStateOf(Formatters.formatInputNumber(settings.otherExpensePerUnit))
    }
    var spoolTareText by remember {
        mutableStateOf(Formatters.formatInputNumber(settings.spoolTareGrams))
    }
    var wasteTareText by remember {
        mutableStateOf(Formatters.formatInputNumber(settings.wasteBinTareGrams))
    }
    var recyclePriceText by remember {
        mutableStateOf(Formatters.formatInputNumber(settings.recycledPricePerGram))
    }

    var priceError by remember { mutableStateOf(false) }
    var overheadError by remember { mutableStateOf(false) }
    var otherExpenseError by remember { mutableStateOf(false) }
    var spoolTareError by remember { mutableStateOf(false) }
    var wasteTareError by remember { mutableStateOf(false) }
    var recyclePriceError by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
        onRemindersChange(true)
    }

    LaunchedEffect(settings.pricePerKg) {
        if (Formatters.parseDecimalInput(priceKgText) != settings.pricePerKg) {
            priceKgText = Formatters.formatInputNumber(settings.pricePerKg)
        }
    }
    LaunchedEffect(settings.overheadPerUnit) {
        if (Formatters.parseDecimalInput(overheadText) != settings.overheadPerUnit) {
            overheadText = Formatters.formatInputNumber(settings.overheadPerUnit)
        }
    }
    LaunchedEffect(settings.otherExpensePerUnit) {
        if (Formatters.parseDecimalInput(otherExpenseText) != settings.otherExpensePerUnit) {
            otherExpenseText = Formatters.formatInputNumber(settings.otherExpensePerUnit)
        }
    }
    LaunchedEffect(settings.spoolTareGrams) {
        if (Formatters.parseDecimalInput(spoolTareText) != settings.spoolTareGrams) {
            spoolTareText = Formatters.formatInputNumber(settings.spoolTareGrams)
        }
    }
    LaunchedEffect(settings.wasteBinTareGrams) {
        if (Formatters.parseDecimalInput(wasteTareText) != settings.wasteBinTareGrams) {
            wasteTareText = Formatters.formatInputNumber(settings.wasteBinTareGrams)
        }
    }
    LaunchedEffect(settings.recycledPricePerGram) {
        if (Formatters.parseDecimalInput(recyclePriceText) != settings.recycledPricePerGram) {
            recyclePriceText = Formatters.formatInputNumber(settings.recycledPricePerGram)
        }
    }

    val previewKg = Formatters.parseDecimalInput(priceKgText)?.takeIf { it >= 0.0 } ?: settings.pricePerKg
    val previewOverhead = Formatters.parseDecimalInput(overheadText)?.takeIf { it >= 0.0 } ?: settings.overheadPerUnit
    val previewOther = Formatters.parseDecimalInput(otherExpenseText)?.takeIf { it >= 0.0 } ?: settings.otherExpensePerUnit
    val previewPerGram = previewKg / 1000.0
    val preview100g = previewPerGram * 100.0 + previewOverhead + previewOther

    val saveCosts = {
        val parsedKg = Formatters.parseDecimalInput(priceKgText)
        val parsedOverhead = Formatters.parseDecimalInput(overheadText)
        val parsedOther = Formatters.parseDecimalInput(otherExpenseText)
        priceError = parsedKg == null || parsedKg < 0.0
        overheadError = parsedOverhead == null || parsedOverhead < 0.0
        otherExpenseError = parsedOther == null || parsedOther < 0.0
        if (!priceError && !overheadError && !otherExpenseError &&
            parsedKg != null && parsedOverhead != null && parsedOther != null
        ) {
            onSaveCostSettings(parsedKg, parsedOverhead, parsedOther)
            focusManager.clearFocus()
        }
    }

    val saveTare = {
        val parsedSpool = Formatters.parseDecimalInput(spoolTareText)
        val parsedWaste = Formatters.parseDecimalInput(wasteTareText)
        val parsedRecyclePrice = Formatters.parseDecimalInput(recyclePriceText)
        spoolTareError = parsedSpool == null || parsedSpool < 0.0
        wasteTareError = parsedWaste == null || parsedWaste < 0.0
        recyclePriceError = parsedRecyclePrice == null || parsedRecyclePrice < 0.0
        if (!spoolTareError && !wasteTareError && !recyclePriceError &&
            parsedSpool != null && parsedWaste != null && parsedRecyclePrice != null
        ) {
            onSaveTareSettings(parsedSpool, parsedWaste, parsedRecyclePrice)
            focusManager.clearFocus()
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("settings_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "header") {
                Column(modifier = Modifier.padding(top = 4.dp)) {
                    Text(
                        text = stringResource(R.string.screen_settings_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Navigation sections: Finance, Plastic, Customers
            item(key = "sections_nav") {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_sections_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )

                        SettingsNavRow(
                            icon = Icons.Rounded.AccountBalanceWallet,
                            title = stringResource(R.string.screen_finance_title),
                            subtitle = "${Formatters.formatMoney(uiState.stats.netBalance, settings.currency, showPlus = true)} • ${stringResource(R.string.settings_open_finance_desc)}",
                            onClick = onOpenFinanceClick,
                            testTag = "open_finance_button",
                        )

                        SettingsNavRow(
                            icon = Icons.Rounded.DonutLarge,
                            title = stringResource(R.string.screen_plastic_title),
                            subtitle = if (uiState.weighIns.isNotEmpty()) {
                                "${Formatters.formatGrams(uiState.stats.latestSpoolsRemainingGrams, settings.weightUnit)} • ${stringResource(R.string.settings_open_plastic_desc)}"
                            } else {
                                stringResource(R.string.settings_open_plastic_desc)
                            },
                            badgeText = if (uiState.isWeighInDue) stringResource(R.string.settings_plastic_due_badge) else null,
                            highlightBorder = uiState.isWeighInDue,
                            onClick = onOpenPlasticClick,
                            testTag = "open_plastic_button",
                        )

                        SettingsNavRow(
                            icon = Icons.Rounded.Recycling,
                            title = stringResource(R.string.screen_recycling_title),
                            subtitle = if (uiState.stats.recyclingEarned > 0.0) {
                                "${Formatters.formatGrams(uiState.stats.recycledGrams, settings.weightUnit)} • +${Formatters.formatMoney(uiState.stats.recyclingEarned, settings.currency)}"
                            } else {
                                stringResource(R.string.settings_open_recycling_desc)
                            },
                            badgeText = if (uiState.activeRecyclingEntries.isNotEmpty()) {
                                stringResource(
                                    R.string.settings_recycling_active_badge,
                                    uiState.activeRecyclingEntries.size,
                                )
                            } else null,
                            highlightBorder = uiState.activeRecyclingEntries.isNotEmpty(),
                            onClick = onOpenRecyclingClick,
                            testTag = "open_recycling_button",
                        )

                        SettingsNavRow(
                            icon = Icons.Rounded.Groups,
                            title = stringResource(R.string.screen_customers_title),
                            subtitle = "${uiState.customers.size} • ${stringResource(R.string.settings_open_customers_desc)}",
                            onClick = onOpenCustomersClick,
                            testTag = "open_customers_button",
                        )
                    }
                }
            }

            // PLA Cost, Electricity & Other Expense per unit
            item(key = "cost_card") {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PriceChange,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = stringResource(R.string.settings_cost_section),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }

                        OutlinedTextField(
                            value = priceKgText,
                            onValueChange = { raw ->
                                priceKgText = raw.filter { it.isDigit() || it == '.' || it == ',' }
                                priceError = false
                            },
                            label = { Text(stringResource(R.string.settings_price_per_kg)) },
                            suffix = { Text("${settings.currency.symbol} / кг") },
                            singleLine = true,
                            isError = priceError,
                            supportingText = if (priceError) {
                                { Text(stringResource(R.string.error_price_per_kg_invalid)) }
                            } else null,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Next,
                            ),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("price_per_kg_input"),
                        )

                        OutlinedTextField(
                            value = overheadText,
                            onValueChange = { raw ->
                                overheadText = raw.filter { it.isDigit() || it == '.' || it == ',' }
                                overheadError = false
                            },
                            label = { Text(stringResource(R.string.settings_electricity_per_unit)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Bolt,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            suffix = { Text("${settings.currency.symbol} / шт.") },
                            singleLine = true,
                            isError = overheadError,
                            supportingText = if (overheadError) {
                                { Text(stringResource(R.string.error_overhead_invalid)) }
                            } else null,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Next,
                            ),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("overhead_per_unit_input"),
                        )

                        OutlinedTextField(
                            value = otherExpenseText,
                            onValueChange = { raw ->
                                otherExpenseText = raw.filter { it.isDigit() || it == '.' || it == ',' }
                                otherExpenseError = false
                            },
                            label = { Text(stringResource(R.string.settings_other_expense_per_unit)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Science,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            suffix = { Text("${settings.currency.symbol} / шт.") },
                            singleLine = true,
                            isError = otherExpenseError,
                            supportingText = {
                                if (otherExpenseError) {
                                    Text(stringResource(R.string.error_overhead_invalid))
                                } else {
                                    Text(
                                        stringResource(
                                            R.string.settings_price_example,
                                            Formatters.formatMoney(previewPerGram, settings.currency),
                                            Formatters.formatMoney(preview100g, settings.currency),
                                        )
                                    )
                                }
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Done,
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { saveCosts() },
                            ),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("other_expense_per_unit_input"),
                        )

                        Button(
                            onClick = saveCosts,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("save_cost_settings_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.action_save))
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Rounding toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_round_price_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = stringResource(R.string.settings_round_price_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Switch(
                                checked = settings.roundPriceTo5,
                                onCheckedChange = onRoundPriceChange,
                                modifier = Modifier.testTag("settings_round_price_switch"),
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Local reminders toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = workshopColors.warning,
                                    modifier = Modifier.size(20.dp),
                                )
                                Column {
                                    Text(
                                        text = stringResource(R.string.settings_reminders_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_reminders_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Switch(
                                checked = settings.orderRemindersEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onRemindersChange(enabled)
                                    }
                                },
                                modifier = Modifier.testTag("settings_reminders_switch"),
                            )
                        }
                    }
                }
            }

            // Currency & Weight Units Card
            item(key = "units_card") {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Straighten,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = stringResource(R.string.settings_units_section),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }

                        Text(
                            text = stringResource(R.string.settings_currency_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            val currencies = CurrencyOption.entries
                            currencies.forEachIndexed { index, option ->
                                SegmentedButton(
                                    selected = settings.currency == option,
                                    onClick = { onSelectCurrency(option) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = currencies.size,
                                    ),
                                    icon = {},
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("currency_option_${option.code.lowercase()}"),
                                ) {
                                    Text(
                                        text = "${option.symbol} ${option.code}",
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }

                        Text(
                            text = stringResource(R.string.settings_weight_unit_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            val units = WeightUnit.entries
                            units.forEachIndexed { index, weightUnit ->
                                SegmentedButton(
                                    selected = settings.weightUnit == weightUnit,
                                    onClick = { onSelectWeightUnit(weightUnit) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = units.size,
                                    ),
                                    icon = {},
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("weight_unit_option_${weightUnit.code.lowercase()}"),
                                ) {
                                    Text(
                                        text = weightUnit.shortLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Tare weights & recycling discount card
            item(key = "tare_card") {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Scale,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = stringResource(R.string.settings_tare_section),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }

                        OutlinedTextField(
                            value = spoolTareText,
                            onValueChange = { raw ->
                                spoolTareText = raw.filter { it.isDigit() || it == '.' || it == ',' }
                                spoolTareError = false
                            },
                            label = { Text(stringResource(R.string.settings_spool_tare)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.DonutLarge,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            suffix = { Text("г") },
                            singleLine = true,
                            isError = spoolTareError,
                            supportingText = if (spoolTareError) {
                                { Text(stringResource(R.string.error_tare_invalid)) }
                            } else null,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Next,
                            ),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("spool_tare_input"),
                        )

                        OutlinedTextField(
                            value = wasteTareText,
                            onValueChange = { raw ->
                                wasteTareText = raw.filter { it.isDigit() || it == '.' || it == ',' }
                                wasteTareError = false
                            },
                            label = { Text(stringResource(R.string.settings_waste_bin_tare)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteSweep,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            suffix = { Text("г") },
                            singleLine = true,
                            isError = wasteTareError,
                            supportingText = if (wasteTareError) {
                                { Text(stringResource(R.string.error_tare_invalid)) }
                            } else null,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Next,
                            ),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("waste_bin_tare_input"),
                        )

                        OutlinedTextField(
                            value = recyclePriceText,
                            onValueChange = { raw ->
                                recyclePriceText = raw.filter { it.isDigit() || it == '.' || it == ',' }
                                recyclePriceError = false
                            },
                            label = { Text(stringResource(R.string.settings_recycle_price_per_gram)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Recycling,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            suffix = { Text("${settings.currency.symbol} / г") },
                            singleLine = true,
                            isError = recyclePriceError,
                            supportingText = {
                                Text(
                                    stringResource(
                                        if (recyclePriceError) R.string.settings_recycle_price_error
                                        else R.string.settings_tare_info
                                    )
                                )
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Done,
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { saveTare() },
                            ),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("recycle_price_per_gram_input"),
                        )

                        Button(
                            onClick = saveTare,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("save_tare_settings_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.action_save))
                        }
                    }
                }
            }

            // Theme selector
            item(key = "theme_card") {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = stringResource(R.string.settings_theme_section),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }

                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            val themeOptions = listOf(
                                Triple(ThemeMode.SYSTEM, R.string.theme_system, Icons.Rounded.BrightnessAuto),
                                Triple(ThemeMode.LIGHT, R.string.theme_light, Icons.Rounded.LightMode),
                                Triple(ThemeMode.DARK, R.string.theme_dark, Icons.Rounded.DarkMode),
                            )
                            themeOptions.forEachIndexed { index, (mode, labelRes, icon) ->
                                SegmentedButton(
                                    selected = settings.themeMode == mode,
                                    onClick = { onSelectThemeMode(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = themeOptions.size,
                                    ),
                                    icon = {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("theme_option_${mode.storageKey}"),
                                ) {
                                    Text(
                                        text = stringResource(labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Offline privacy & local storage card
            item(key = "storage_card") {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                            )
                            Text(
                                text = stringResource(R.string.settings_offline_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Text(
                            text = stringResource(R.string.settings_offline_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                        Text(
                            text = stringResource(
                                R.string.settings_storage_records,
                                uiState.stats.totalBatches,
                                uiState.stats.totalUnits,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(
                                R.string.settings_storage_photos,
                                uiState.storageStats.photoCount,
                                Formatters.formatStorageSize(uiState.storageStats.totalBytes),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(
                                R.string.settings_app_version,
                                AppVersionInfo.VERSION_NAME,
                                AppVersionInfo.VERSION_CODE,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("settings_app_version_text"),
                        )
                        Text(
                            text = stringResource(
                                R.string.settings_backup_format,
                                AppVersionInfo.BACKUP_FORMAT_VERSION,
                                AppVersionInfo.SUPPORTED_FORMATS_LABEL,
                                AppVersionInfo.DATABASE_VERSION,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("settings_backup_format_text"),
                        )
                    }
                }
            }

            item(key = "bottom_spacer") {
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SettingsNavRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
    badgeText: String? = null,
    highlightBorder: Boolean = false,
) {
    val workshopColors = SloyThemeExtras.colors
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (highlightBorder) workshopColors.warning.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (badgeText != null) {
                        Surface(
                            color = workshopColors.warningContainer,
                            shape = MaterialTheme.shapes.small,
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = workshopColors.onWarningContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
