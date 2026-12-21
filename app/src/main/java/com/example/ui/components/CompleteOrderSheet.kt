package com.example.ui.components

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppSettings
import com.example.data.PrintRecordEntity
import com.example.ui.theme.MetricNumberStyle
import com.example.ui.theme.SloyThemeExtras
import com.example.util.Formatters
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompleteOrderSheet(
    order: PrintRecordEntity,
    settings: AppSettings,
    createDirectPhotoFile: () -> File,
    onLoadBitmapForCrop: (Uri, (Bitmap?) -> Unit) -> Unit,
    onSaveCroppedBitmap: (Bitmap, (String?) -> Unit) -> Unit,
    onDeleteUnsavedPhoto: (String?) -> Unit,
    onComplete: (
        photoPath: String?,
        totalBatchGrams: Double,
        supportGrams: Double,
        desiredNetProfit: Double,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val currency = settings.currency
    val qty = order.safeQuantity

    var photoPath by remember(order.id) { mutableStateOf(order.photoPath) }
    var isSavingPhoto by remember(order.id) { mutableStateOf(false) }
    var photoErrorRes by remember(order.id) { mutableStateOf<Int?>(null) }
    var gramsText by remember(order.id) { mutableStateOf("") }
    var supportGramsText by remember(order.id) { mutableStateOf("") }
    var gramsErrorRes by remember(order.id) { mutableStateOf<Int?>(null) }
    var desiredProfitText by remember(order.id) { mutableStateOf("") }
    var profitErrorRes by remember(order.id) { mutableStateOf<Int?>(null) }
    var completedSubmitted by remember(order.id) { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            if (!completedSubmitted && photoPath != null && photoPath != order.photoPath) {
                onDeleteUnsavedPhoto(photoPath)
            }
        }
    }

    val photoActions = rememberPhotoCaptureActions(
        createDirectPhotoFile = createDirectPhotoFile,
        onLoadBitmapForCrop = { uri, cb ->
            isSavingPhoto = true
            photoErrorRes = null
            onLoadBitmapForCrop(uri) { bmp ->
                isSavingPhoto = false
                cb(bmp)
            }
        },
        onSaveCroppedBitmap = { bitmap, cb ->
            isSavingPhoto = true
            photoErrorRes = null
            onSaveCroppedBitmap(bitmap, cb)
        },
        onPhotoReady = { savedPath ->
            if (savedPath != null) {
                val previous = photoPath
                if (previous != null && previous != order.photoPath) {
                    onDeleteUnsavedPhoto(previous)
                }
                photoPath = savedPath
                isSavingPhoto = false
                photoErrorRes = null
            } else {
                isSavingPhoto = false
                photoErrorRes = R.string.error_photo_save_failed
            }
        },
        onCameraError = { errRes ->
            isSavingPhoto = false
            photoErrorRes = errRes
        },
    )

    val totalBatchGrams = Formatters.parseDecimalInput(gramsText)?.takeIf { it > 0.0 }
    val supportGrams = (Formatters.parseDecimalInput(supportGramsText) ?: 0.0)
        .coerceIn(0.0, totalBatchGrams ?: 0.0)
    val desiredProfit = if (desiredProfitText.isBlank()) {
        0.0
    } else {
        Formatters.parseDecimalInput(desiredProfitText)?.takeIf { it >= 0.0 }
    }

    val plasticCost = totalBatchGrams?.let(settings::plasticCostForGrams) ?: 0.0
    val electricityCost = settings.electricityCostForQuantity(qty)
    val otherCost = settings.otherExpenseForQuantity(qty)
    val productionCost = plasticCost + electricityCost + otherCost
    val rawOrderPrice = if (totalBatchGrams != null && desiredProfit != null) {
        productionCost + desiredProfit
    } else null
    val totalOrderPrice = rawOrderPrice?.let(settings::applyPriceRounding)
    val wasRounded = rawOrderPrice != null && totalOrderPrice != null && kotlin.math.abs(rawOrderPrice - totalOrderPrice) >= 0.01
    val remainingToPay = totalOrderPrice?.let { it - order.prepayment }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Sheet header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.sheet_complete_order_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${order.modelName} • ${Formatters.formatUnitCount(qty)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_complete_order_sheet"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_sheet),
                    )
                }
            }

            // Customer + Prepayment badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (order.customerName.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = order.customerName,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
                if (order.prepayment > 0.0) {
                    Surface(
                        color = SloyThemeExtras.colors.profitContainer,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Payments,
                                contentDescription = null,
                                tint = SloyThemeExtras.colors.profitText,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = stringResource(
                                    R.string.label_order_prepayment_chip,
                                    Formatters.formatMoney(order.prepayment, currency),
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = SloyThemeExtras.colors.profitText,
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Photo section
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.sheet_complete_order_photo_hint),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                val existingPhoto = remember(photoPath) {
                    photoPath?.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.exists() }
                }

                if (existingPhoto != null || isSavingPhoto) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(172.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant,
                                MaterialTheme.shapes.medium,
                            ),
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
                        if (isSavingPhoto) {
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
                        if (existingPhoto != null && !isSavingPhoto) {
                            Surface(
                                onClick = {
                                    val prev = photoPath
                                    if (prev != null && prev != order.photoPath) {
                                        onDeleteUnsavedPhoto(prev)
                                    }
                                    photoPath = null
                                },
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("complete_order_remove_photo"),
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
                                    )
                                    Text(
                                        text = stringResource(R.string.action_clear_photo),
                                        style = MaterialTheme.typography.labelMedium,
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
                            photoErrorRes = null
                            photoActions.launchCamera()
                        },
                        enabled = !isSavingPhoto,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("complete_order_camera_button"),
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
                            photoErrorRes = null
                            photoActions.launchGallery()
                        },
                        enabled = !isSavingPhoto,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("complete_order_gallery_button"),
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

                photoErrorRes?.let { errRes ->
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
            }

            // Weight input
            OutlinedTextField(
                value = gramsText,
                onValueChange = { raw ->
                    gramsText = raw.filter { it.isDigit() || it == '.' || it == ',' }
                    gramsErrorRes = null
                },
                label = {
                    Text(
                        stringResource(
                            if (qty > 1) R.string.label_grams_batch else R.string.label_grams_single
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
                isError = gramsErrorRes != null,
                supportingText = gramsErrorRes?.let { errRes ->
                    { Text(stringResource(errRes)) }
                } ?: totalBatchGrams?.takeIf { qty > 1 }?.let { g ->
                    {
                        Text(
                            stringResource(
                                R.string.calc_grams_per_unit_hint,
                                Formatters.formatGrams(g / qty, settings.weightUnit),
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
                    .testTag("complete_order_grams_input"),
            )

            // Support weight input
            OutlinedTextField(
                value = supportGramsText,
                onValueChange = { raw ->
                    supportGramsText = raw.filter { it.isDigit() || it == '.' || it == ',' }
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
                supportingText = totalBatchGrams?.let { gross ->
                    {
                        Text(
                            stringResource(
                                R.string.weight_breakdown_line,
                                Formatters.formatGrams(gross, settings.weightUnit),
                                Formatters.formatGrams(supportGrams, settings.weightUnit),
                                Formatters.formatGrams((gross - supportGrams).coerceAtLeast(0.0), settings.weightUnit),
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
                    .testTag("complete_order_support_grams_input"),
            )

            // Desired net profit input
            OutlinedTextField(
                value = desiredProfitText,
                onValueChange = { raw ->
                    desiredProfitText = raw.filter { it.isDigit() || it == '.' || it == ',' }
                    profitErrorRes = null
                },
                label = { Text(stringResource(R.string.label_desired_net_profit)) },
                placeholder = { Text(stringResource(R.string.hint_desired_net_profit)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Payments,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
                suffix = { Text(currency.symbol) },
                singleLine = true,
                isError = profitErrorRes != null,
                supportingText = profitErrorRes?.let { errRes ->
                    { Text(stringResource(errRes)) }
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done,
                ),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("complete_order_profit_input"),
            )

            // Live calculation card
            if (totalBatchGrams != null && desiredProfit != null && totalOrderPrice != null && remainingToPay != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("complete_order_calc_card"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CalcLineRow(
                            label = stringResource(
                                R.string.cost_plastic_label,
                                Formatters.formatGrams(totalBatchGrams, settings.weightUnit),
                            ),
                            value = Formatters.formatMoney(plasticCost, currency),
                        )
                        CalcLineRow(
                            label = if (qty > 1) {
                                stringResource(
                                    R.string.cost_electricity_label,
                                    qty,
                                    Formatters.formatMoney(settings.overheadPerUnit, currency),
                                )
                            } else {
                                stringResource(R.string.cost_electricity_single)
                            },
                            value = "+${Formatters.formatMoney(electricityCost, currency)}",
                            icon = Icons.Rounded.Bolt,
                        )
                        if (otherCost > 0.0) {
                            CalcLineRow(
                                label = if (qty > 1) {
                                    stringResource(
                                        R.string.cost_other_label,
                                        qty,
                                        Formatters.formatMoney(settings.otherExpensePerUnit, currency),
                                    )
                                } else {
                                    stringResource(R.string.cost_other_single)
                                },
                                value = "+${Formatters.formatMoney(otherCost, currency)}",
                                icon = Icons.Rounded.Science,
                            )
                        }
                        CalcLineRow(
                            label = stringResource(R.string.calc_order_cost_total),
                            value = Formatters.formatMoney(productionCost, currency),
                            emphasized = true,
                        )
                        CalcLineRow(
                            label = stringResource(R.string.calc_order_net_profit),
                            value = "+${Formatters.formatMoney(desiredProfit, currency)}",
                            emphasized = true,
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        CalcLineRow(
                            label = stringResource(R.string.calc_order_total_price),
                            value = Formatters.formatMoney(totalOrderPrice, currency),
                            emphasized = true,
                        )
                        if (wasRounded) {
                            Text(
                                text = stringResource(R.string.calc_order_rounded_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        if (qty > 1) {
                            Text(
                                text = stringResource(
                                    R.string.calc_order_unit_price,
                                    Formatters.formatMoney(totalOrderPrice / qty, currency),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (order.prepayment > 0.0) {
                            CalcLineRow(
                                label = stringResource(R.string.calc_order_prepayment),
                                value = "−${Formatters.formatMoney(order.prepayment, currency)}",
                            )
                        }

                        // Highlighted remaining to pay box
                        val isOverpaid = remainingToPay < -0.004
                        val isPaidExact = !isOverpaid && remainingToPay < 0.005
                        val highlightBg = when {
                            isPaidExact || isOverpaid -> SloyThemeExtras.colors.profitContainer
                            else -> MaterialTheme.colorScheme.primaryContainer
                        }
                        val highlightFg = when {
                            isPaidExact || isOverpaid -> SloyThemeExtras.colors.profitText
                            else -> MaterialTheme.colorScheme.onPrimaryContainer
                        }
                        Surface(
                            color = highlightBg,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("complete_order_due_box"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = when {
                                        isOverpaid -> stringResource(R.string.calc_order_overpaid)
                                        isPaidExact -> stringResource(R.string.calc_order_paid_full)
                                        else -> stringResource(R.string.calc_order_due_from_customer)
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = highlightFg,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = Formatters.formatMoney(
                                        if (isOverpaid) -remainingToPay else if (isPaidExact) 0.0 else remainingToPay,
                                        currency,
                                    ),
                                    style = MetricNumberStyle.copy(
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = highlightFg,
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val parsedGrams = Formatters.parseDecimalInput(gramsText)
                    val parsedSupport = (Formatters.parseDecimalInput(supportGramsText) ?: 0.0).coerceAtLeast(0.0)
                    val parsedProfit = if (desiredProfitText.isBlank()) {
                        0.0
                    } else {
                        Formatters.parseDecimalInput(desiredProfitText)
                    }
                    gramsErrorRes = if (parsedGrams == null || parsedGrams <= 0.0) {
                        R.string.error_grams_invalid
                    } else null
                    profitErrorRes = if (parsedProfit == null || parsedProfit < 0.0) {
                        R.string.error_desired_profit_invalid
                    } else null

                    if (gramsErrorRes != null || profitErrorRes != null || parsedGrams == null || parsedProfit == null) {
                        return@Button
                    }

                    completedSubmitted = true
                    onComplete(photoPath, parsedGrams, parsedSupport.coerceAtMost(parsedGrams), parsedProfit)
                },
                enabled = !isSavingPhoto,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("complete_order_confirm_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.action_complete_order_to_sold))
            }
        }
    }
}

@Composable
private fun CalcLineRow(
    label: String,
    value: String,
    emphasized: Boolean = false,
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
        Text(
            text = value,
            style = if (emphasized) {
                MetricNumberStyle.copy(fontWeight = FontWeight.SemiBold)
            } else {
                MaterialTheme.typography.labelMedium
            },
            color = if (emphasized) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}
