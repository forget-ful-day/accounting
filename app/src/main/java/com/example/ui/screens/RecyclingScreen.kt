package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Recycling
import androidx.compose.material.icons.rounded.Scale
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
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppSettings
import com.example.data.RecyclingEntryEntity
import com.example.ui.MainUiState
import com.example.ui.components.localToUtcMillis
import com.example.ui.components.utcToLocalMillis
import com.example.ui.theme.MetricLargeStyle
import com.example.ui.theme.MetricNumberStyle
import com.example.ui.theme.SloyThemeExtras
import com.example.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecyclingScreen(
    uiState: MainUiState,
    onAddRecyclingEntry: (
        dateMillis: Long,
        weightBeforeGrams: Double,
        weightAfterGrams: Double?,
        note: String,
        onSuccess: () -> Unit,
    ) -> Unit,
    onCompleteRecyclingEntry: (entry: RecyclingEntryEntity, weightAfterGrams: Double) -> Unit,
    onDeleteRecyclingEntry: (entry: RecyclingEntryEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val settings = uiState.settings
    val currency = settings.currency
    val unit = settings.weightUnit
    val activeEntries = uiState.activeRecyclingEntries
    val completedEntries = uiState.completedRecyclingEntries

    var dateMillis by remember { mutableLongStateOf(Formatters.todayLocalStartMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var beforeText by remember { mutableStateOf("") }
    var afterText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    var beforeError by remember { mutableStateOf(false) }
    var afterErrorRes by remember { mutableStateOf<Int?>(null) }
    var entryToDelete by remember { mutableStateOf<RecyclingEntryEntity?>(null) }

    val parsedBefore = Formatters.parseDecimalInput(beforeText)
    val parsedAfter = if (afterText.isBlank()) null else Formatters.parseDecimalInput(afterText)
    val hasValidPreview = parsedBefore != null && parsedBefore > 0.0 &&
        parsedAfter != null && parsedAfter >= 0.0 && parsedAfter <= parsedBefore
    val previewDiffGrams = if (hasValidPreview && parsedBefore != null && parsedAfter != null) {
        (parsedBefore - parsedAfter).coerceAtLeast(0.0)
    } else 0.0
    val previewIncome = previewDiffGrams * settings.recycledPricePerGram.coerceAtLeast(0.0)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("recycling_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header") {
                Text(
                    text = stringResource(R.string.screen_recycling_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }

            item(key = "hero") {
                RecyclingHeroCard(
                    totalIncome = uiState.stats.recyclingEarned,
                    totalGrams = uiState.stats.recycledGrams,
                    completedCount = uiState.stats.recyclingCount,
                    activeCount = activeEntries.size,
                    settings = settings,
                )
            }

            if (activeEntries.isNotEmpty()) {
                item(key = "active_header") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 4.dp, start = 2.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.HourglassTop,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(R.string.recycling_active_section),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }

                items(
                    items = activeEntries,
                    key = { "active_${it.id}" },
                ) { entry ->
                    ActiveRecyclingCard(
                        entry = entry,
                        settings = settings,
                        onComplete = { afterGrams ->
                            focusManager.clearFocus()
                            onCompleteRecyclingEntry(entry, afterGrams)
                        },
                        onDeleteClick = { entryToDelete = entry },
                    )
                }
            }

            item(key = "new_form") {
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
                                imageVector = Icons.Rounded.Recycling,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = stringResource(R.string.recycling_new_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }

                        Text(
                            text = stringResource(R.string.recycling_new_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        OutlinedButton(
                            onClick = { showDatePicker = true },
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("recycling_date_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = stringResource(R.string.cd_open_date_picker),
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(Formatters.formatDate(dateMillis))
                        }

                        OutlinedTextField(
                            value = beforeText,
                            onValueChange = { raw ->
                                beforeText = raw.filter { it.isDigit() || it == '.' || it == ',' }
                                beforeError = false
                                afterErrorRes = null
                            },
                            label = { Text(stringResource(R.string.recycling_before_label)) },
                            placeholder = { Text("0") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Scale,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            suffix = { Text("г") },
                            singleLine = true,
                            isError = beforeError,
                            supportingText = if (beforeError) {
                                { Text(stringResource(R.string.recycling_error_before)) }
                            } else null,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Next,
                            ),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("recycling_before_input"),
                        )

                        OutlinedTextField(
                            value = afterText,
                            onValueChange = { raw ->
                                afterText = raw.filter { it.isDigit() || it == '.' || it == ',' }
                                afterErrorRes = null
                            },
                            label = { Text(stringResource(R.string.recycling_after_label)) },
                            placeholder = { Text("0") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Recycling,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            suffix = { Text("г") },
                            singleLine = true,
                            isError = afterErrorRes != null,
                            supportingText = {
                                val errRes = afterErrorRes
                                when {
                                    errRes == R.string.recycling_error_after_greater && parsedBefore != null -> {
                                        Text(
                                            stringResource(
                                                errRes,
                                                Formatters.formatGrams(parsedBefore, unit),
                                            )
                                        )
                                    }
                                    errRes != null -> Text(stringResource(errRes))
                                    else -> Text(stringResource(R.string.recycling_after_optional_hint))
                                }
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Next,
                            ),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("recycling_after_input"),
                        )

                        if (hasValidPreview) {
                            val workshopColors = SloyThemeExtras.colors
                            Surface(
                                color = workshopColors.profitContainer,
                                shape = MaterialTheme.shapes.medium,
                                border = BorderStroke(1.dp, workshopColors.profitText.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = stringResource(
                                            R.string.recycling_preview_diff,
                                            Formatters.formatGrams(previewDiffGrams, unit),
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.recycling_preview_income,
                                            Formatters.formatMoney(previewIncome, currency),
                                            Formatters.formatGrams(previewDiffGrams, unit),
                                            Formatters.formatMoney(settings.recycledPricePerGram, currency),
                                        ),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = workshopColors.profitText,
                                        modifier = Modifier.testTag("recycling_preview_income"),
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = noteText,
                            onValueChange = { noteText = it },
                            label = { Text(stringResource(R.string.recycling_note_label)) },
                            placeholder = { Text(stringResource(R.string.recycling_note_hint)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("recycling_note_input"),
                        )

                        val isCompletingNow = afterText.isNotBlank()
                        Button(
                            onClick = {
                                val before = Formatters.parseDecimalInput(beforeText)
                                if (before == null || before <= 0.0) {
                                    beforeError = true
                                    return@Button
                                }
                                beforeError = false
                                val after: Double? = if (afterText.isBlank()) {
                                    null
                                } else {
                                    val parsed = Formatters.parseDecimalInput(afterText)
                                    when {
                                        parsed == null || parsed < 0.0 -> {
                                            afterErrorRes = R.string.recycling_error_after_invalid
                                            return@Button
                                        }
                                        parsed > before -> {
                                            afterErrorRes = R.string.recycling_error_after_greater
                                            return@Button
                                        }
                                        else -> parsed
                                    }
                                }
                                afterErrorRes = null
                                focusManager.clearFocus()
                                onAddRecyclingEntry(dateMillis, before, after, noteText) {
                                    beforeText = ""
                                    afterText = ""
                                    noteText = ""
                                    dateMillis = Formatters.todayLocalStartMillis()
                                }
                            },
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("recycling_save_button"),
                        ) {
                            Icon(
                                imageVector = if (isCompletingNow) Icons.Rounded.Check else Icons.Rounded.HourglassTop,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                stringResource(
                                    if (isCompletingNow) {
                                        R.string.recycling_complete_button
                                    } else {
                                        R.string.recycling_start_button
                                    }
                                )
                            )
                        }
                    }
                }
            }

            item(key = "history_header") {
                Text(
                    text = stringResource(R.string.recycling_history_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp, start = 2.dp),
                )
            }

            if (completedEntries.isEmpty()) {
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
                                    imageVector = Icons.Rounded.Recycling,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                            Text(
                                text = stringResource(R.string.recycling_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = stringResource(R.string.recycling_empty_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            } else {
                items(
                    items = completedEntries,
                    key = { "done_${it.id}" },
                ) { entry ->
                    CompletedRecyclingCard(
                        entry = entry,
                        settings = settings,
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
            title = { Text(stringResource(R.string.recycling_dialog_delete_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.recycling_dialog_delete_message,
                        Formatters.formatDate(entry.dateMillis),
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteRecyclingEntry(entry)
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
private fun RecyclingHeroCard(
    totalIncome: Double,
    totalGrams: Double,
    completedCount: Int,
    activeCount: Int,
    settings: AppSettings,
) {
    val workshopColors = SloyThemeExtras.colors
    val gradient = Brush.linearGradient(
        colors = listOf(workshopColors.heroStart, workshopColors.heroEnd),
    )
    val heroText = Color(0xFFF7F5F2)
    val heroMuted = Color(0xFFC8D4CC)
    val accentColor = workshopColors.heroAccent

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(gradient)
            .drawBehind {
                drawRect(
                    color = accentColor,
                    size = Size(5.dp.toPx(), size.height),
                )
            }
            .testTag("recycling_hero_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 16.dp, top = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.recycling_hero_income),
                        style = MaterialTheme.typography.labelMedium,
                        color = heroMuted,
                    )
                    Text(
                        text = Formatters.formatMoney(totalIncome, settings.currency, showPlus = totalIncome > 0.0),
                        style = MetricLargeStyle.copy(fontSize = 26.sp, lineHeight = 30.sp),
                        color = Color(0xFF7BE8AB),
                        modifier = Modifier.testTag("recycling_hero_income_value"),
                    )
                }

                if (activeCount > 0) {
                    Surface(
                        color = Color(0xFF5A310B),
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            text = stringResource(R.string.recycling_hero_active_badge, activeCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFFC58A),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.14f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1.2f)) {
                    Text(
                        text = stringResource(R.string.recycling_hero_weight),
                        style = MaterialTheme.typography.labelSmall,
                        color = heroMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = Formatters.formatGrams(totalGrams, settings.weightUnit),
                        style = MetricNumberStyle.copy(fontSize = 16.sp),
                        color = heroText,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.recycling_hero_rate),
                        style = MaterialTheme.typography.labelSmall,
                        color = heroMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${Formatters.formatMoney(settings.recycledPricePerGram, settings.currency)}/г",
                        style = MetricNumberStyle.copy(fontSize = 16.sp),
                        color = workshopColors.heroAccent,
                    )
                }
                Column(
                    modifier = Modifier.weight(0.8f),
                    horizontalAlignment = Alignment.End,
                ) {
                    Text(
                        text = stringResource(R.string.recycling_hero_count),
                        style = MaterialTheme.typography.labelSmall,
                        color = heroMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = completedCount.toString(),
                        style = MetricNumberStyle.copy(fontSize = 16.sp),
                        color = heroText,
                    )
                }
            }

            Text(
                text = stringResource(
                    R.string.recycling_rate_hint,
                    Formatters.formatMoney(settings.recycledPricePerGram, settings.currency),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = heroMuted,
            )
        }
    }
}

@Composable
private fun ActiveRecyclingCard(
    entry: RecyclingEntryEntity,
    settings: AppSettings,
    onComplete: (Double) -> Unit,
    onDeleteClick: () -> Unit,
) {
    val workshopColors = SloyThemeExtras.colors
    var afterText by remember(entry.id) { mutableStateOf("") }
    var errorRes by remember(entry.id) { mutableStateOf<Int?>(null) }

    val parsedAfter = Formatters.parseDecimalInput(afterText)
    val isValid = parsedAfter != null && parsedAfter >= 0.0 && parsedAfter <= entry.weightBeforeGrams
    val diffGrams = if (isValid && parsedAfter != null) {
        (entry.weightBeforeGrams - parsedAfter).coerceAtLeast(0.0)
    } else 0.0
    val rate = if (entry.pricePerGram > 0.0) entry.pricePerGram else settings.recycledPricePerGram
    val previewIncome = diffGrams * rate

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("active_recycling_card_${entry.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = Formatters.formatDate(entry.dateMillis),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(
                            R.string.recycling_active_before,
                            Formatters.formatGrams(entry.weightBeforeGrams, settings.weightUnit),
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (entry.note.isNotBlank()) {
                        Text(
                            text = entry.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.testTag("delete_recycling_${entry.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_record),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }

            Text(
                text = stringResource(R.string.recycling_active_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedTextField(
                value = afterText,
                onValueChange = { raw ->
                    afterText = raw.filter { it.isDigit() || it == '.' || it == ',' }
                    errorRes = null
                },
                label = { Text(stringResource(R.string.recycling_after_label)) },
                placeholder = { Text("0") },
                suffix = { Text("г") },
                singleLine = true,
                isError = errorRes != null,
                supportingText = errorRes?.let { res ->
                    {
                        Text(
                            if (res == R.string.recycling_error_after_greater) {
                                stringResource(
                                    res,
                                    Formatters.formatGrams(entry.weightBeforeGrams, settings.weightUnit),
                                )
                            } else {
                                stringResource(res)
                            }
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
                    .testTag("active_recycling_after_input_${entry.id}"),
            )

            if (isValid) {
                Surface(
                    color = workshopColors.profitContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(
                                R.string.recycling_preview_diff,
                                Formatters.formatGrams(diffGrams, settings.weightUnit),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(
                                R.string.recycling_preview_income,
                                Formatters.formatMoney(previewIncome, settings.currency),
                                Formatters.formatGrams(diffGrams, settings.weightUnit),
                                Formatters.formatMoney(rate, settings.currency),
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = workshopColors.profitText,
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val parsed = Formatters.parseDecimalInput(afterText)
                    when {
                        parsed == null || parsed < 0.0 -> {
                            errorRes = R.string.recycling_error_after_invalid
                        }
                        parsed > entry.weightBeforeGrams -> {
                            errorRes = R.string.recycling_error_after_greater
                        }
                        else -> onComplete(parsed)
                    }
                },
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("complete_recycling_button_${entry.id}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.recycling_complete_button))
            }
        }
    }
}

@Composable
private fun CompletedRecyclingCard(
    entry: RecyclingEntryEntity,
    settings: AppSettings,
    onDeleteClick: () -> Unit,
) {
    val workshopColors = SloyThemeExtras.colors
    val after = entry.weightAfterGrams ?: entry.weightBeforeGrams

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("completed_recycling_card_${entry.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(workshopColors.profitContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Recycling,
                    contentDescription = null,
                    tint = workshopColors.profitText,
                    modifier = Modifier.size(20.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = Formatters.formatDate(entry.dateMillis),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = Formatters.formatMoney(entry.incomeAmount, settings.currency, showPlus = true),
                        style = MetricNumberStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                        color = workshopColors.profitText,
                    )
                }
                Text(
                    text = stringResource(
                        R.string.recycling_card_weights,
                        Formatters.formatGrams(entry.weightBeforeGrams, settings.weightUnit),
                        Formatters.formatGrams(after, settings.weightUnit),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(
                        R.string.recycling_card_result,
                        Formatters.formatGrams(entry.recycledGrams, settings.weightUnit),
                        Formatters.formatMoney(entry.pricePerGram, settings.currency),
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = workshopColors.profitText,
                )
                if (entry.note.isNotBlank()) {
                    Text(
                        text = entry.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier.testTag("delete_recycling_${entry.id}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete_record),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
