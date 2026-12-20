package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppSettings
import com.example.data.SpoolWeighInEntity
import com.example.ui.MainUiState
import com.example.ui.components.localToUtcMillis
import com.example.ui.components.utcToLocalMillis
import com.example.ui.theme.MetricLargeStyle
import com.example.ui.theme.MetricNumberStyle
import com.example.ui.theme.SloyThemeExtras
import com.example.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlasticScreen(
    uiState: MainUiState,
    onSaveWeighIn: (
        spool1Gross: Double,
        spool2Gross: Double,
        spool3Gross: Double,
        spool4Gross: Double,
        wasteGross: Double,
        dateMillis: Long,
        onSuccess: () -> Unit,
    ) -> Unit,
    onDeleteWeighIn: (SpoolWeighInEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val settings = uiState.settings
    val stats = uiState.stats

    var spool1Text by remember { mutableStateOf("") }
    var spool2Text by remember { mutableStateOf("") }
    var spool3Text by remember { mutableStateOf("") }
    var spool4Text by remember { mutableStateOf("") }
    var wasteText by remember { mutableStateOf("") }
    var dateMillis by remember { mutableLongStateOf(Formatters.todayLocalStartMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showInputError by remember { mutableStateOf(false) }
    var entryToDelete by remember { mutableStateOf<SpoolWeighInEntity?>(null) }

    val parseGross: (String) -> Double = { raw ->
        Formatters.parseDecimalInput(raw)?.coerceAtLeast(0.0) ?: 0.0
    }
    val spoolNet: (Double) -> Double = { gross ->
        if (gross <= 0.0) 0.0 else (gross - settings.spoolTareGrams).coerceAtLeast(0.0)
    }
    val wasteNetCalc: (Double) -> Double = { gross ->
        if (gross <= 0.0) 0.0 else (gross - settings.wasteBinTareGrams).coerceAtLeast(0.0)
    }

    val g1 = parseGross(spool1Text)
    val g2 = parseGross(spool2Text)
    val g3 = parseGross(spool3Text)
    val g4 = parseGross(spool4Text)
    val gWaste = parseGross(wasteText)

    val net1 = spoolNet(g1)
    val net2 = spoolNet(g2)
    val net3 = spoolNet(g3)
    val net4 = spoolNet(g4)
    val totalNetPreview = net1 + net2 + net3 + net4
    val wasteNetPreview = wasteNetCalc(gWaste)
    val hasAnyInput = g1 > 0.0 || g2 > 0.0 || g3 > 0.0 || g4 > 0.0 || gWaste > 0.0

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("plastic_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header") {
                Column(modifier = Modifier.padding(top = 2.dp)) {
                    Text(
                        text = stringResource(
                            R.string.screen_plastic_subtitle,
                            Formatters.formatGrams(settings.spoolTareGrams),
                            Formatters.formatGrams(settings.wasteBinTareGrams),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Hero summary card
            item(key = "plastic_hero") {
                PlasticHeroCard(
                    remainingGrams = stats.latestSpoolsRemainingGrams,
                    remainingValue = stats.latestSpoolsRemainingValue,
                    wasteGrams = stats.latestWasteGrams,
                    wasteValue = stats.latestWasteCost,
                    isDue = uiState.isWeighInDue,
                    daysSinceLastWeighIn = uiState.daysSinceLastWeighIn,
                    settings = settings,
                )
            }

            // Weigh-in form card
            item(key = "weigh_in_form") {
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
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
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
                                    text = stringResource(R.string.plastic_form_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Surface(
                                onClick = { showDatePicker = true },
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant,
                                        MaterialTheme.shapes.small,
                                    )
                                    .testTag("plastic_date_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarMonth,
                                        contentDescription = stringResource(R.string.cd_open_date_picker),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = Formatters.formatShortDate(dateMillis),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }

                        Text(
                            text = stringResource(R.string.plastic_form_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        // 4 Spools inputs (configurable tare each)
                        SpoolWeightField(
                            spoolNumber = 1,
                            value = spool1Text,
                            netGrams = net1,
                            tareGrams = settings.spoolTareGrams,
                            onValueChange = {
                                spool1Text = it.filter { c -> c.isDigit() || c == '.' || c == ',' }
                                showInputError = false
                            },
                            imeAction = ImeAction.Next,
                        )
                        SpoolWeightField(
                            spoolNumber = 2,
                            value = spool2Text,
                            netGrams = net2,
                            tareGrams = settings.spoolTareGrams,
                            onValueChange = {
                                spool2Text = it.filter { c -> c.isDigit() || c == '.' || c == ',' }
                                showInputError = false
                            },
                            imeAction = ImeAction.Next,
                        )
                        SpoolWeightField(
                            spoolNumber = 3,
                            value = spool3Text,
                            netGrams = net3,
                            tareGrams = settings.spoolTareGrams,
                            onValueChange = {
                                spool3Text = it.filter { c -> c.isDigit() || c == '.' || c == ',' }
                                showInputError = false
                            },
                            imeAction = ImeAction.Next,
                        )
                        SpoolWeightField(
                            spoolNumber = 4,
                            value = spool4Text,
                            netGrams = net4,
                            tareGrams = settings.spoolTareGrams,
                            onValueChange = {
                                spool4Text = it.filter { c -> c.isDigit() || c == '.' || c == ',' }
                                showInputError = false
                            },
                            imeAction = ImeAction.Next,
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Waste bin input (-33g bin tare)
                        OutlinedTextField(
                            value = wasteText,
                            onValueChange = {
                                wasteText = it.filter { c -> c.isDigit() || c == '.' || c == ',' }
                                showInputError = false
                            },
                            label = { Text(stringResource(R.string.plastic_waste_label)) },
                            placeholder = { Text("0") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteSweep,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            suffix = { Text("г") },
                            singleLine = true,
                            supportingText = {
                                if (gWaste > 0.0) {
                                    Text(
                                        stringResource(
                                            R.string.plastic_waste_net,
                                            Formatters.formatGrams(wasteNetPreview),
                                            Formatters.formatGrams(settings.wasteBinTareGrams),
                                        )
                                    )
                                }
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Done,
                            ),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("plastic_waste_input"),
                        )

                        if (hasAnyInput) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.plastic_total_preview,
                                        Formatters.formatGrams(totalNetPreview),
                                        Formatters.formatGrams(wasteNetPreview),
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                )
                            }
                        }

                        if (showInputError) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.error_spool_weight_invalid),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                if (!hasAnyInput) {
                                    showInputError = true
                                    return@Button
                                }
                                showInputError = false
                                focusManager.clearFocus()
                                onSaveWeighIn(g1, g2, g3, g4, gWaste, dateMillis) {
                                    spool1Text = ""
                                    spool2Text = ""
                                    spool3Text = ""
                                    spool4Text = ""
                                    wasteText = ""
                                    dateMillis = Formatters.todayLocalStartMillis()
                                }
                            },
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("plastic_save_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.plastic_save_button))
                        }
                    }
                }
            }

            // History header
            item(key = "history_header") {
                Text(
                    text = stringResource(R.string.plastic_history_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp, start = 2.dp),
                )
            }

            if (uiState.weighIns.isEmpty()) {
                item(key = "empty_history") {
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
                                .padding(horizontal = 24.dp, vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DonutLarge,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                            Text(
                                text = stringResource(R.string.empty_plastic_history_title),
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = stringResource(
                                    R.string.empty_plastic_history_subtitle,
                                    Formatters.formatGrams(settings.spoolTareGrams),
                                    Formatters.formatGrams(settings.wasteBinTareGrams),
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            } else {
                items(
                    items = uiState.weighIns,
                    key = { it.id },
                ) { entry ->
                    WeighInHistoryCard(
                        entry = entry,
                        spoolTareGrams = settings.spoolTareGrams,
                        wasteBinTareGrams = settings.wasteBinTareGrams,
                        onDeleteClick = { entryToDelete = entry },
                    )
                }
            }

            item(key = "bottom_spacer") {
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = localToUtcMillis(dateMillis),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { selectedUtc ->
                            dateMillis = utcToLocalMillis(selectedUtc)
                        }
                        showDatePicker = false
                    },
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    entryToDelete?.let { entry ->
        AlertDialog(
            onDismissRequest = { entryToDelete = null },
            title = { Text(stringResource(R.string.dialog_delete_weigh_in_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.dialog_delete_weigh_in_message,
                        Formatters.formatDate(entry.dateMillis),
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteWeighIn(entry)
                        entryToDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { entryToDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun PlasticHeroCard(
    remainingGrams: Double,
    remainingValue: Double,
    wasteGrams: Double,
    wasteValue: Double,
    isDue: Boolean,
    daysSinceLastWeighIn: Int?,
    settings: AppSettings,
) {
    val workshopColors = SloyThemeExtras.colors
    val gradient = Brush.linearGradient(
        colors = listOf(workshopColors.heroStart, workshopColors.heroEnd),
    )
    val heroText = Color(0xFFF7F5F2)
    val heroMuted = Color(0xFFB8BFC7)
    val statusBg = if (isDue) Color(0xFF5C3A16) else Color(0xFF1F4E37)
    val statusFg = if (isDue) Color(0xFFFFCF8B) else Color(0xFF7BE8AB)
    val daysRemaining = if (daysSinceLastWeighIn != null) {
        (AppSettings.WEIGH_IN_INTERVAL_DAYS - daysSinceLastWeighIn).coerceAtLeast(1)
    } else 0

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(gradient)
            .testTag("plastic_hero_card"),
    ) {
        Box(
            modifier = Modifier
                .width(5.dp)
                .matchParentSize()
                .background(workshopColors.heroAccent)
                .align(Alignment.CenterStart),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 16.dp, top = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                color = statusBg,
                shape = RoundedCornerShape(50),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = if (isDue) {
                            Icons.Rounded.NotificationsActive
                        } else {
                            Icons.Rounded.Schedule
                        },
                        contentDescription = null,
                        tint = statusFg,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = if (isDue) {
                            stringResource(R.string.plastic_status_due)
                        } else {
                            stringResource(R.string.plastic_status_next, daysRemaining)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = statusFg,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1.2f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.plastic_total_remaining),
                        style = MaterialTheme.typography.labelSmall,
                        color = heroMuted,
                    )
                    Text(
                        text = Formatters.formatGrams(remainingGrams),
                        style = MetricLargeStyle.copy(fontSize = 24.sp, lineHeight = 28.sp),
                        color = heroText,
                        modifier = Modifier.testTag("plastic_remaining_value"),
                    )
                    Text(
                        text = stringResource(
                            R.string.plastic_value_hint,
                            Formatters.formatMoney(remainingValue, settings.currency),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = workshopColors.heroAccent,
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.plastic_latest_waste),
                        style = MaterialTheme.typography.labelSmall,
                        color = heroMuted,
                    )
                    Text(
                        text = Formatters.formatGrams(wasteGrams),
                        style = MetricLargeStyle.copy(fontSize = 22.sp, lineHeight = 26.sp),
                        color = Color(0xFFFFB4AB),
                        modifier = Modifier.testTag("plastic_waste_value"),
                    )
                    Text(
                        text = stringResource(
                            R.string.plastic_waste_value_hint,
                            Formatters.formatMoney(wasteValue, settings.currency),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = heroMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun SpoolWeightField(
    spoolNumber: Int,
    value: String,
    netGrams: Double,
    tareGrams: Double,
    onValueChange: (String) -> Unit,
    imeAction: ImeAction,
) {
    val hasInput = (Formatters.parseDecimalInput(value) ?: 0.0) > 0.0
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(R.string.plastic_spool_label, spoolNumber)) },
        placeholder = { Text("0") },
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.DonutLarge,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
        },
        suffix = { Text("г") },
        singleLine = true,
        supportingText = if (hasInput) {
            {
                Text(
                    stringResource(
                        R.string.plastic_spool_net,
                        Formatters.formatGrams(netGrams),
                        Formatters.formatGrams(tareGrams),
                    )
                )
            }
        } else null,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Decimal,
            imeAction = imeAction,
        ),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("plastic_spool_${spoolNumber}_input"),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WeighInHistoryCard(
    entry: SpoolWeighInEntity,
    spoolTareGrams: Double,
    wasteBinTareGrams: Double,
    onDeleteClick: () -> Unit,
) {
    val totalNet = entry.totalSpoolsNetWithTare(spoolTareGrams)
    val wasteNet = entry.wasteNetWithTare(wasteBinTareGrams)
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("weigh_in_card_${entry.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = Formatters.formatDate(entry.dateMillis),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = Formatters.formatGrams(totalNet),
                        style = MetricNumberStyle.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.testTag("delete_weigh_in_${entry.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_record),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(
                    1 to entry.netSpool(entry.spool1GrossGrams, spoolTareGrams),
                    2 to entry.netSpool(entry.spool2GrossGrams, spoolTareGrams),
                    3 to entry.netSpool(entry.spool3GrossGrams, spoolTareGrams),
                    4 to entry.netSpool(entry.spool4GrossGrams, spoolTareGrams),
                ).forEach { (num, net) ->
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = stringResource(
                                R.string.plastic_spool_chip,
                                num,
                                Formatters.formatGrams(net),
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
                if (entry.wasteGrossGrams > 0.0) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = stringResource(
                                R.string.plastic_waste_chip,
                                Formatters.formatGrams(wasteNet),
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}
