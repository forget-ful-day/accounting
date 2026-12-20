package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppSettings
import com.example.ui.PrintFormState
import com.example.ui.theme.MetricNumberStyle
import com.example.util.Formatters
import java.io.File
import java.util.Calendar
import java.util.TimeZone

private val QuickQuantities = listOf(1, 2, 3, 5, 10)

private enum class ActiveDatePicker {
    NONE,
    PRINT_DATE,
    DUE_DATE,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrintFormFields(
    form: PrintFormState,
    settings: AppSettings,
    onFormChange: (PrintFormState) -> Unit,
    onTakePhotoClick: () -> Unit,
    onPickGalleryClick: () -> Unit,
    onRemovePhotoClick: () -> Unit,
    onSaveClick: () -> Unit,
    saveButtonText: String,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "add",
    secondaryAction: (@Composable () -> Unit)? = null,
) {
    val context = LocalContext.current
    var activeDatePicker by remember { mutableStateOf(ActiveDatePicker.NONE) }

    val totalBatchGrams = Formatters.parseDecimalInput(form.gramsText)?.takeIf { it > 0.0 }
    val safeQty = form.quantity.coerceAtLeast(1)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // «На заказ» mode toggle
        Surface(
            color = if (form.isOrder) {
                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(
                width = 1.dp,
                color = if (form.isOrder) {
                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EventNote,
                        contentDescription = null,
                        tint = if (form.isOrder) {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.toggle_on_order),
                            style = MaterialTheme.typography.titleSmall,
                            color = if (form.isOrder) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                        Text(
                            text = stringResource(R.string.toggle_on_order_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (form.isOrder) {
                                MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
                Switch(
                    checked = form.isOrder,
                    onCheckedChange = { checked ->
                        onFormChange(
                            form.copy(
                                isOrder = checked,
                                gramsErrorRes = null,
                                photoErrorRes = null,
                            )
                        )
                    },
                    modifier = Modifier.testTag("${testTagPrefix}_order_switch"),
                )
            }
        }

        if (!form.isOrder) {
            // Always PLA indicator badge
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                shape = RoundedCornerShape(50),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Layers,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = "${stringResource(R.string.label_filament_always_pla)} • ${Formatters.formatMoney(settings.pricePerKg, settings.currency)}/кг",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }

            // «Для себя» checkbox row
            Surface(
                onClick = { onFormChange(form.copy(isPersonal = !form.isPersonal)) },
                color = if (form.isPersonal) {
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (form.isPersonal) {
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_personal_checkbox_row"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = form.isPersonal,
                        onCheckedChange = { checked ->
                            onFormChange(form.copy(isPersonal = checked))
                        },
                        modifier = Modifier.testTag("${testTagPrefix}_personal_checkbox"),
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.label_for_self),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.label_for_self_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Name (always visible)
        OutlinedTextField(
            value = form.modelName,
            onValueChange = { value ->
                onFormChange(form.copy(modelName = value, nameErrorRes = null))
            },
            label = {
                Text(
                    stringResource(
                        if (form.isOrder) R.string.label_order_name else R.string.label_model_name
                    )
                )
            },
            placeholder = { Text(stringResource(R.string.hint_model_name)) },
            singleLine = true,
            isError = form.nameErrorRes != null,
            supportingText = form.nameErrorRes?.let { errRes ->
                { Text(stringResource(errRes)) }
            },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = if (form.isOrder) ImeAction.Done else ImeAction.Next,
            ),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("${testTagPrefix}_name_input"),
        )

        if (form.isOrder) {
            // Order mode: name, customer, quantity, deadline date, prepayment
            OutlinedTextField(
                value = form.customerName,
                onValueChange = { value ->
                    onFormChange(form.copy(customerName = value))
                },
                label = { Text(stringResource(R.string.label_customer_name)) },
                placeholder = { Text(stringResource(R.string.hint_customer_name)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next,
                ),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_customer_input"),
            )

            BatchQuantityCard(
                label = stringResource(R.string.label_quantity_order),
                safeQty = safeQty,
                onQuantityChange = { onFormChange(form.copy(quantity = it)) },
                testTagPrefix = testTagPrefix,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                OutlinedTextField(
                    value = form.prepaymentText,
                    onValueChange = { raw ->
                        val filtered = raw.filter { it.isDigit() || it == '.' || it == ',' }
                        onFormChange(form.copy(prepaymentText = filtered, prepaymentErrorRes = null))
                    },
                    label = { Text(stringResource(R.string.label_prepayment)) },
                    placeholder = { Text(stringResource(R.string.hint_prepayment)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Payments,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    suffix = { Text(settings.currency.symbol) },
                    singleLine = true,
                    isError = form.prepaymentErrorRes != null,
                    supportingText = form.prepaymentErrorRes?.let { errRes ->
                        { Text(stringResource(errRes)) }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done,
                    ),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${testTagPrefix}_prepayment_input"),
                )

                DateSelectorCard(
                    label = stringResource(R.string.label_due_date),
                    dateMillis = form.dueDateMillis,
                    onClick = { activeDatePicker = ActiveDatePicker.DUE_DATE },
                    modifier = Modifier
                        .weight(0.9f)
                        .padding(top = 8.dp)
                        .testTag("${testTagPrefix}_due_date_button"),
                )
            }
        } else {
            // Photo block
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.label_photo),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                val existingPhoto = remember(form.photoPath) {
                    form.photoPath?.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.exists() }
                }

                if (existingPhoto != null || form.isSavingPhoto) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(172.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (existingPhoto != null) {
                            AsyncImage(
                                model = existingPhoto,
                                contentDescription = stringResource(R.string.photo_preview_desc),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.matchParentSize(),
                            )
                        }
                        if (form.isSavingPhoto) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                shape = CircleShape,
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier
                                        .padding(12.dp)
                                        .size(28.dp),
                                    strokeWidth = 3.dp,
                                )
                            }
                        }
                        if (existingPhoto != null && !form.isSavingPhoto) {
                            Surface(
                                onClick = onRemovePhotoClick,
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("${testTagPrefix}_remove_photo_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.cd_remove_photo),
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = stringResource(R.string.action_clear_photo),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            onFormChange(form.copy(photoErrorRes = null))
                            onTakePhotoClick()
                        },
                        enabled = !form.isSavingPhoto,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("${testTagPrefix}_camera_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.action_take_photo))
                    }
                    OutlinedButton(
                        onClick = {
                            onFormChange(form.copy(photoErrorRes = null))
                            onPickGalleryClick()
                        },
                        enabled = !form.isSavingPhoto,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("${testTagPrefix}_gallery_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.action_pick_gallery))
                    }
                }

                form.photoErrorRes?.let { errRes ->
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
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
                                    text = stringResource(errRes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }
                            if (errRes == R.string.error_camera_permission_denied) {
                                TextButton(
                                    onClick = {
                                        runCatching {
                                            val intent = Intent(
                                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                Uri.fromParts("package", context.packageName, null),
                                            )
                                            context.startActivity(intent)
                                        }
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.open_app_settings),
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                    )
                                }
                            }
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.photo_saved_locally),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Batch quantity selector
            BatchQuantityCard(
                label = stringResource(R.string.label_quantity),
                safeQty = safeQty,
                onQuantityChange = { onFormChange(form.copy(quantity = it)) },
                testTagPrefix = testTagPrefix,
            )

            // Grams (single model or whole batch when qty > 1) + Date row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                OutlinedTextField(
                    value = form.gramsText,
                    onValueChange = { value ->
                        val filtered = value.filter { it.isDigit() || it == '.' || it == ',' }
                        onFormChange(form.copy(gramsText = filtered, gramsErrorRes = null))
                    },
                    label = {
                        Text(
                            stringResource(
                                if (safeQty > 1) R.string.label_grams_batch else R.string.label_grams_single
                            )
                        )
                    },
                    placeholder = { Text(stringResource(R.string.hint_grams_used)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Scale,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    suffix = { Text("г") },
                    singleLine = true,
                    isError = form.gramsErrorRes != null,
                    supportingText = form.gramsErrorRes?.let { errRes ->
                        { Text(stringResource(errRes)) }
                    } ?: totalBatchGrams?.takeIf { safeQty > 1 }?.let { g ->
                        {
                            Text(
                                stringResource(
                                    R.string.calc_grams_per_unit_hint,
                                    Formatters.formatGrams(g / safeQty),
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
                        .weight(1f)
                        .testTag("${testTagPrefix}_grams_input"),
                )

                DateSelectorCard(
                    label = stringResource(R.string.label_print_date),
                    dateMillis = form.printDateMillis,
                    onClick = { activeDatePicker = ActiveDatePicker.PRINT_DATE },
                    modifier = Modifier
                        .weight(0.9f)
                        .padding(top = 8.dp)
                        .testTag("${testTagPrefix}_date_button"),
                )
            }

            // Cost summary: Cost = Plastic PLA + Electricity
            if (totalBatchGrams != null) {
                CostSummaryCard(
                    totalBatchGrams = totalBatchGrams,
                    quantity = safeQty,
                    settings = settings,
                    testTagPrefix = testTagPrefix,
                )
            }
        }

        // Action buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (secondaryAction != null) {
                secondaryAction()
            }
            Button(
                onClick = onSaveClick,
                enabled = !form.isSavingPhoto,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .testTag("${testTagPrefix}_save_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = saveButtonText,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }

    if (activeDatePicker != ActiveDatePicker.NONE) {
        val initialLocal = if (activeDatePicker == ActiveDatePicker.DUE_DATE) {
            form.dueDateMillis
        } else {
            form.printDateMillis
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = localToUtcMillis(initialLocal),
        )
        DatePickerDialog(
            onDismissRequest = { activeDatePicker = ActiveDatePicker.NONE },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { selectedUtc ->
                            val localMillis = utcToLocalMillis(selectedUtc)
                            if (activeDatePicker == ActiveDatePicker.DUE_DATE) {
                                onFormChange(form.copy(dueDateMillis = localMillis))
                            } else {
                                onFormChange(form.copy(printDateMillis = localMillis))
                            }
                        }
                        activeDatePicker = ActiveDatePicker.NONE
                    },
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { activeDatePicker = ActiveDatePicker.NONE }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun BatchQuantityCard(
    label: String,
    safeQty: Int,
    onQuantityChange: (Int) -> Unit,
    testTagPrefix: String,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IconButton(
                        onClick = {
                            if (safeQty > 1) onQuantityChange(safeQty - 1)
                        },
                        enabled = safeQty > 1,
                        modifier = Modifier.testTag("${testTagPrefix}_qty_minus"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = stringResource(R.string.cd_decrease_qty),
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(
                            text = Formatters.formatUnitCount(safeQty),
                            style = MetricNumberStyle,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                                .testTag("${testTagPrefix}_qty_value"),
                        )
                    }
                    IconButton(
                        onClick = {
                            onQuantityChange((safeQty + 1).coerceAtMost(999))
                        },
                        modifier = Modifier.testTag("${testTagPrefix}_qty_plus"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.cd_increase_qty),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QuickQuantities.forEach { qty ->
                    FilterChip(
                        selected = safeQty == qty,
                        onClick = { onQuantityChange(qty) },
                        label = { Text("$qty шт.") },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun DateSelectorCard(
    label: String,
    dateMillis: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
            .heightIn(min = 56.dp)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline,
                shape = MaterialTheme.shapes.medium,
            ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = stringResource(R.string.cd_open_date_picker),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = Formatters.formatShortDate(dateMillis),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

internal fun localToUtcMillis(localMillis: Long): Long {
    val localCal = Calendar.getInstance().apply { timeInMillis = localMillis }
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(
            localCal.get(Calendar.YEAR),
            localCal.get(Calendar.MONTH),
            localCal.get(Calendar.DAY_OF_MONTH),
        )
    }.timeInMillis
}

internal fun utcToLocalMillis(utcMillis: Long): Long {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = utcMillis
    }
    return Calendar.getInstance().apply {
        clear()
        set(
            utcCal.get(Calendar.YEAR),
            utcCal.get(Calendar.MONTH),
            utcCal.get(Calendar.DAY_OF_MONTH),
        )
    }.timeInMillis
}

@Composable
private fun CostSummaryCard(
    totalBatchGrams: Double,
    quantity: Int,
    settings: AppSettings,
    testTagPrefix: String,
) {
    val currency = settings.currency
    val plasticCost = settings.plasticCostForGrams(totalBatchGrams)
    val electricityCost = settings.electricityCostForQuantity(quantity)
    val totalBatchCost = plasticCost + electricityCost
    val unitCost = totalBatchCost / quantity.coerceAtLeast(1)

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_cost_summary"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.cost_section_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            CostRow(
                label = stringResource(R.string.cost_plastic_label, Formatters.formatGrams(totalBatchGrams)),
                value = Formatters.formatMoney(plasticCost, currency),
            )
            CostRow(
                label = if (quantity > 1) {
                    stringResource(
                        R.string.cost_electricity_label,
                        quantity,
                        Formatters.formatMoney(settings.overheadPerUnit, currency),
                    )
                } else {
                    stringResource(R.string.cost_electricity_single)
                },
                value = "+${Formatters.formatMoney(electricityCost, currency)}",
                icon = Icons.Rounded.Bolt,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            if (quantity > 1) {
                CostRow(
                    label = stringResource(R.string.cost_batch_total, quantity),
                    value = Formatters.formatMoney(totalBatchCost, currency),
                    emphasized = true,
                    accent = true,
                )
                CostRow(
                    label = stringResource(R.string.cost_unit_total),
                    value = Formatters.formatMoney(unitCost, currency),
                    emphasized = true,
                )
            } else {
                CostRow(
                    label = stringResource(R.string.cost_unit_total),
                    value = Formatters.formatMoney(totalBatchCost, currency),
                    emphasized = true,
                    accent = true,
                )
            }
            Text(
                text = stringResource(R.string.cost_formula_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CostRow(
    label: String,
    value: String,
    emphasized: Boolean = false,
    accent: Boolean = false,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = label,
                style = if (emphasized) {
                    MaterialTheme.typography.labelLarge
                } else {
                    MaterialTheme.typography.bodySmall
                },
                color = if (emphasized) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
        Text(
            text = value,
            style = if (emphasized) {
                MetricNumberStyle.copy(fontWeight = FontWeight.Bold)
            } else {
                MaterialTheme.typography.labelMedium
            },
            color = when {
                accent -> MaterialTheme.colorScheme.primary
                emphasized -> MaterialTheme.colorScheme.onSurface
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}
