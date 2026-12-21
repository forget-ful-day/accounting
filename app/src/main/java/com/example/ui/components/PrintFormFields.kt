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
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppSettings
import com.example.data.CustomerEntity
import com.example.data.OrderStatus
import com.example.ui.PrintFormState
import com.example.ui.theme.MetricLargeStyle
import com.example.ui.theme.MetricNumberStyle
import com.example.ui.theme.SloyThemeExtras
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
    customers: List<CustomerEntity> = emptyList(),
    testTagPrefix: String = "add",
    secondaryAction: (@Composable () -> Unit)? = null,
) {
    val context = LocalContext.current
    var activeDatePicker by remember { mutableStateOf(ActiveDatePicker.NONE) }
    val workshopColors = SloyThemeExtras.colors

    val totalBatchGrams = Formatters.parseDecimalInput(form.gramsText)?.takeIf { it > 0.0 }
    val supportGrams = (Formatters.parseDecimalInput(form.supportGramsText) ?: 0.0)
        .coerceIn(0.0, totalBatchGrams ?: 0.0)
    val netModelGrams = totalBatchGrams?.let { (it - supportGrams).coerceAtLeast(0.0) }
    val safeQty = form.quantity.coerceAtLeast(1)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Wireframe top bar: 3 equal divided boxes — [☐ Заказ] | [☐ Себе] | [☐ Брак]
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.25.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("${testTagPrefix}_mode_selector_bar"),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ModeCheckboxCell(
                    checked = form.isOrder,
                    label = stringResource(R.string.label_order_short),
                    activeContainer = MaterialTheme.colorScheme.primaryContainer,
                    activeContent = MaterialTheme.colorScheme.onPrimaryContainer,
                    checkboxColor = MaterialTheme.colorScheme.primary,
                    onToggle = {
                        val next = !form.isOrder
                        onFormChange(
                            form.copy(
                                isOrder = next,
                                isPersonal = if (next) false else form.isPersonal,
                                isFailed = if (next) false else form.isFailed,
                                gramsErrorRes = null,
                                photoErrorRes = null,
                            )
                        )
                    },
                    cellTestTag = "${testTagPrefix}_order_cell",
                    checkboxTestTag = "${testTagPrefix}_order_switch",
                    modifier = Modifier.weight(1f),
                )
                VerticalDivider(
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                    thickness = 1.dp,
                )
                ModeCheckboxCell(
                    checked = form.isPersonal && !form.isOrder,
                    label = stringResource(R.string.label_for_self_short),
                    activeContainer = MaterialTheme.colorScheme.secondaryContainer,
                    activeContent = MaterialTheme.colorScheme.onSecondaryContainer,
                    checkboxColor = MaterialTheme.colorScheme.secondary,
                    onToggle = {
                        val next = !(form.isPersonal && !form.isOrder)
                        onFormChange(
                            form.copy(
                                isOrder = if (next) false else form.isOrder,
                                isPersonal = next,
                                isFailed = if (next) false else form.isFailed,
                            )
                        )
                    },
                    cellTestTag = "${testTagPrefix}_personal_checkbox_row",
                    checkboxTestTag = "${testTagPrefix}_personal_checkbox",
                    modifier = Modifier.weight(1f),
                )
                VerticalDivider(
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                    thickness = 1.dp,
                )
                ModeCheckboxCell(
                    checked = form.isFailed && !form.isOrder,
                    label = stringResource(R.string.label_failed_short),
                    activeContainer = workshopColors.warningContainer,
                    activeContent = workshopColors.onWarningContainer,
                    checkboxColor = workshopColors.warning,
                    checkmarkColor = workshopColors.onWarning,
                    onToggle = {
                        val next = !(form.isFailed && !form.isOrder)
                        onFormChange(
                            form.copy(
                                isOrder = if (next) false else form.isOrder,
                                isPersonal = if (next) false else form.isPersonal,
                                isFailed = next,
                            )
                        )
                    },
                    cellTestTag = "${testTagPrefix}_failed_checkbox_row",
                    checkboxTestTag = "${testTagPrefix}_failed_checkbox",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // 2. Wireframe full-width «Название модели» box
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
                imeAction = ImeAction.Next,
            ),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("${testTagPrefix}_name_input"),
        )

        // 3. Wireframe two-column row: [Вес / Предоплата] | [Количество: n + −]
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            if (form.isOrder) {
                OutlinedTextField(
                    value = form.prepaymentText,
                    onValueChange = { raw ->
                        val filtered = raw.filter { it.isDigit() || it == '.' || it == ',' }
                        onFormChange(form.copy(prepaymentText = filtered, prepaymentErrorRes = null))
                    },
                    label = { Text(stringResource(R.string.label_prepayment)) },
                    placeholder = { Text(stringResource(R.string.hint_prepayment)) },
                    suffix = { Text(settings.currency.symbol) },
                    singleLine = true,
                    textStyle = MetricNumberStyle.copy(fontSize = 19.sp, fontWeight = FontWeight.SemiBold),
                    isError = form.prepaymentErrorRes != null,
                    supportingText = form.prepaymentErrorRes?.let { errRes ->
                        { Text(stringResource(errRes)) }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Next,
                    ),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .weight(0.9f)
                        .heightIn(min = 76.dp)
                        .testTag("${testTagPrefix}_prepayment_input"),
                )
            } else {
                OutlinedTextField(
                    value = form.gramsText,
                    onValueChange = { value ->
                        val filtered = value.filter { it.isDigit() || it == '.' || it == ',' }
                        onFormChange(form.copy(gramsText = filtered, gramsErrorRes = null))
                    },
                    label = { Text(stringResource(R.string.label_weight_short)) },
                    placeholder = { Text("0") },
                    suffix = { Text("г") },
                    singleLine = true,
                    textStyle = MetricNumberStyle.copy(fontSize = 19.sp, fontWeight = FontWeight.SemiBold),
                    isError = form.gramsErrorRes != null,
                    supportingText = form.gramsErrorRes?.let { errRes ->
                        { Text(stringResource(errRes)) }
                    } ?: totalBatchGrams?.takeIf { safeQty > 1 }?.let { g ->
                        {
                            Text(
                                stringResource(
                                    R.string.calc_grams_per_unit_hint,
                                    Formatters.formatGrams(g / safeQty, settings.weightUnit),
                                )
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Next,
                    ),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .weight(0.9f)
                        .heightIn(min = 76.dp)
                        .testTag("${testTagPrefix}_grams_input"),
                )
            }

            InlineQuantityBox(
                label = stringResource(R.string.label_quantity_short),
                safeQty = safeQty,
                onQuantityChange = { onFormChange(form.copy(quantity = it)) },
                testTagPrefix = testTagPrefix,
                modifier = Modifier
                    .weight(1.1f)
                    .padding(top = 6.dp),
            )
        }

        // 4. Wireframe prominent full-width «Дата изготовления» / «До какого числа» box
        DateSelectorCard(
            label = stringResource(
                if (form.isOrder) R.string.label_due_date else R.string.label_print_date
            ),
            dateMillis = if (form.isOrder) form.dueDateMillis else form.printDateMillis,
            onClick = {
                activeDatePicker = if (form.isOrder) {
                    ActiveDatePicker.DUE_DATE
                } else {
                    ActiveDatePicker.PRINT_DATE
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag(
                    if (form.isOrder) "${testTagPrefix}_due_date_button" else "${testTagPrefix}_date_button"
                ),
        )

        // Subtle helper divider separating core wireframe fields from optional details
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant,
            modifier = Modifier.padding(top = 2.dp),
        )

        if (form.isOrder) {
            // Customer name + quick directory chips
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

            if (customers.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    customers.take(10).forEach { customer ->
                        FilterChip(
                            selected = form.customerName.trim().equals(customer.name.trim(), ignoreCase = true),
                            onClick = { onFormChange(form.copy(customerName = customer.name)) },
                            label = { Text(customer.name) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
            }

            // Order status chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    OrderStatus.QUEUED to R.string.order_status_queued,
                    OrderStatus.PRINTING to R.string.order_status_printing,
                    OrderStatus.READY to R.string.order_status_ready,
                    OrderStatus.COMPLETED to R.string.order_status_completed,
                ).forEach { (status, labelRes) ->
                    FilterChip(
                        selected = form.orderStatus == status,
                        onClick = { onFormChange(form.copy(orderStatus = status)) },
                        label = { Text(stringResource(labelRes)) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }

            // Optional agreed total order price -> shows live remaining debt
            val parsedAgreed = Formatters.parseDecimalInput(form.agreedPriceText)?.coerceAtLeast(0.0) ?: 0.0
            val parsedPrep = Formatters.parseDecimalInput(form.prepaymentText)?.coerceAtLeast(0.0) ?: 0.0
            val previewDebt = if (parsedAgreed > 0.0) (parsedAgreed - parsedPrep).coerceAtLeast(0.0) else null

            OutlinedTextField(
                value = form.agreedPriceText,
                onValueChange = { raw ->
                    val filtered = raw.filter { it.isDigit() || it == '.' || it == ',' }
                    onFormChange(form.copy(agreedPriceText = filtered))
                },
                label = { Text(stringResource(R.string.label_agreed_price)) },
                placeholder = { Text(stringResource(R.string.hint_agreed_price)) },
                suffix = { Text(settings.currency.symbol) },
                singleLine = true,
                supportingText = previewDebt?.let { debt ->
                    {
                        Text(
                            stringResource(
                                R.string.label_order_debt_chip,
                                Formatters.formatMoney(debt, settings.currency),
                            )
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next,
                ),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_agreed_price_input"),
            )

            OutlinedTextField(
                value = form.note,
                onValueChange = { onFormChange(form.copy(note = it)) },
                label = { Text(stringResource(R.string.label_note)) },
                placeholder = { Text(stringResource(R.string.hint_note)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Notes,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
                maxLines = 3,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_note_input"),
            )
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

            // Supports / Brim weight field (shown below core wireframe fields)
            OutlinedTextField(
                value = form.supportGramsText,
                onValueChange = { value ->
                    val filtered = value.filter { it.isDigit() || it == '.' || it == ',' }
                    onFormChange(form.copy(supportGramsText = filtered))
                },
                label = { Text(stringResource(R.string.label_support_grams)) },
                placeholder = { Text(stringResource(R.string.hint_support_grams)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Layers,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
                suffix = { Text("г") },
                singleLine = true,
                supportingText = if (totalBatchGrams != null && netModelGrams != null) {
                    {
                        Text(
                            stringResource(
                                R.string.weight_breakdown_line,
                                Formatters.formatGrams(totalBatchGrams, settings.weightUnit),
                                Formatters.formatGrams(supportGrams, settings.weightUnit),
                                Formatters.formatGrams(netModelGrams, settings.weightUnit),
                            )
                        )
                    }
                } else null,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next,
                ),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_support_grams_input"),
            )

            // Note / description
            OutlinedTextField(
                value = form.note,
                onValueChange = { onFormChange(form.copy(note = it)) },
                label = { Text(stringResource(R.string.label_note)) },
                placeholder = { Text(stringResource(R.string.hint_note)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Notes,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
                maxLines = 3,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_note_input"),
            )

            // Tags
            OutlinedTextField(
                value = form.tagsText,
                onValueChange = { onFormChange(form.copy(tagsText = it)) },
                label = { Text(stringResource(R.string.label_tags)) },
                placeholder = { Text(stringResource(R.string.hint_tags)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.LocalOffer,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_tags_input"),
            )

            // Cost summary: Cost = Plastic PLA + Electricity + Other expenses
            if (totalBatchGrams != null) {
                CostSummaryCard(
                    totalBatchGrams = totalBatchGrams,
                    supportGrams = supportGrams,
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
private fun ModeCheckboxCell(
    checked: Boolean,
    label: String,
    activeContainer: androidx.compose.ui.graphics.Color,
    activeContent: androidx.compose.ui.graphics.Color,
    checkboxColor: androidx.compose.ui.graphics.Color,
    checkmarkColor: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color.Unspecified,
    onToggle: () -> Unit,
    cellTestTag: String,
    checkboxTestTag: String,
    modifier: Modifier = Modifier,
) {
    val resolvedCheckmark = if (checkmarkColor == androidx.compose.ui.graphics.Color.Unspecified) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        checkmarkColor
    }
    Surface(
        onClick = onToggle,
        color = if (checked) activeContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = modifier
            .height(82.dp)
            .testTag(cellTestTag),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(
                    checkedColor = checkboxColor,
                    checkmarkColor = resolvedCheckmark,
                    uncheckedColor = MaterialTheme.colorScheme.outline,
                ),
                modifier = Modifier.testTag(checkboxTestTag),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = if (checked) activeContent else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun InlineQuantityBox(
    label: String,
    safeQty: Int,
    onQuantityChange: (Int) -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.heightIn(min = 76.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = safeQty.toString(),
                    style = MetricLargeStyle.copy(fontSize = 22.sp, lineHeight = 26.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${testTagPrefix}_qty_value"),
                )
                IconButton(
                    onClick = { onQuantityChange((safeQty + 1).coerceAtMost(999)) },
                    modifier = Modifier.testTag("${testTagPrefix}_qty_plus"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.cd_increase_qty),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(
                    onClick = { if (safeQty > 1) onQuantityChange(safeQty - 1) },
                    enabled = safeQty > 1,
                    modifier = Modifier.testTag("${testTagPrefix}_qty_minus"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = stringResource(R.string.cd_decrease_qty),
                        tint = if (safeQty > 1) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        },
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
        border = BorderStroke(1.25.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.heightIn(min = 66.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = stringResource(R.string.cd_open_date_picker),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = Formatters.formatDate(dateMillis),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    softWrap = false,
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
    supportGrams: Double,
    quantity: Int,
    settings: AppSettings,
    testTagPrefix: String,
) {
    val currency = settings.currency
    val plasticCost = settings.plasticCostForGrams(totalBatchGrams)
    val electricityCost = settings.electricityCostForQuantity(quantity)
    val otherCost = settings.otherExpenseForQuantity(quantity)
    val totalBatchCost = plasticCost + electricityCost + otherCost
    val unitCost = totalBatchCost / quantity.coerceAtLeast(1)
    val netGrams = (totalBatchGrams - supportGrams).coerceAtLeast(0.0)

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

            if (supportGrams > 0.0) {
                Text(
                    text = stringResource(
                        R.string.cost_weight_summary,
                        Formatters.formatGrams(totalBatchGrams, settings.weightUnit),
                        Formatters.formatGrams(supportGrams, settings.weightUnit),
                        Formatters.formatGrams(netGrams, settings.weightUnit),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }

            CostRow(
                label = stringResource(
                    R.string.cost_plastic_label,
                    Formatters.formatGrams(totalBatchGrams, settings.weightUnit),
                ),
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
            if (otherCost > 0.0) {
                CostRow(
                    label = if (quantity > 1) {
                        stringResource(
                            R.string.cost_other_label,
                            quantity,
                            Formatters.formatMoney(settings.otherExpensePerUnit, currency),
                        )
                    } else {
                        stringResource(R.string.cost_other_single)
                    },
                    value = "+${Formatters.formatMoney(otherCost, currency)}",
                    icon = Icons.Rounded.Science,
                )
            }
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
            modifier = Modifier.weight(1f),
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
        Spacer(Modifier.width(8.dp))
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
