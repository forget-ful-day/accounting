package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppSettings
import com.example.data.PrintRecordEntity
import com.example.ui.theme.MetricNumberStyle
import com.example.ui.theme.SloyThemeExtras
import com.example.util.Formatters
import kotlin.math.abs

@Composable
fun SellModelDialog(
    record: PrintRecordEntity,
    settings: AppSettings,
    onConfirmSale: (soldQuantity: Int, salePricePerUnit: Double) -> Unit,
    onReturnToStock: () -> Unit,
    onDismiss: () -> Unit,
) {
    val workshopColors = SloyThemeExtras.colors
    val currency = settings.currency
    val totalQty = record.safeQuantity
    val isUnprintedOrder = record.isOrder && record.totalGrams <= 0.0
    val unitCost = if (isUnprintedOrder) {
        0.0
    } else {
        settings.unitCostFromBatch(record.totalGrams, totalQty)
    }

    val initialSoldQty = if (record.safeSoldQuantity > 0) record.safeSoldQuantity else totalQty
    var selectedQty by remember(record.id) { mutableIntStateOf(initialSoldQty.coerceIn(1, totalQty)) }

    val initialTotalCost = unitCost * selectedQty
    val initialTotalPrice = when {
        record.salePrice != null && record.salePrice > 0.0 -> record.salePrice * selectedQty
        else -> settings.applyPriceRounding(initialTotalCost)
    }
    val initialProfit = initialTotalPrice - initialTotalCost

    var soldForText by remember(record.id) {
        mutableStateOf(
            if (record.salePrice != null || initialTotalPrice > 0.0) {
                Formatters.formatInputNumber(initialTotalPrice)
            } else ""
        )
    }
    var netProfitText by remember(record.id) {
        mutableStateOf(
            if (record.salePrice != null || initialTotalPrice > 0.0) {
                Formatters.formatInputNumber(initialProfit)
            } else ""
        )
    }
    var roundedFromProfit by remember(record.id) { mutableStateOf(false) }
    var priceError by remember(record.id) { mutableStateOf(false) }

    val selectedCost = unitCost * selectedQty
    val parsedSoldFor = Formatters.parseDecimalInput(soldForText)
    val parsedNetProfit = Formatters.parseDecimalInput(netProfitText)
    val liveUnitPrice = if (parsedSoldFor != null && selectedQty > 0) parsedSoldFor / selectedQty else 0.0
    val liveProfit = (parsedSoldFor ?: 0.0) - selectedCost
    val roundedCandidate = parsedSoldFor?.takeIf { it > 0.0 }?.let { settings.applyPriceRounding(it) }
    val showRoundUpSuggestion = settings.roundPriceTo5 &&
        roundedCandidate != null &&
        parsedSoldFor != null &&
        abs(roundedCandidate - parsedSoldFor) > 0.004

    val recalcForQty = { newQty: Int ->
        val clamped = newQty.coerceIn(1, totalQty)
        selectedQty = clamped
        val newCost = unitCost * clamped
        val currentPrice = Formatters.parseDecimalInput(soldForText)
        if (currentPrice != null && currentPrice >= 0.0) {
            netProfitText = Formatters.formatInputNumber(currentPrice - newCost)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ShoppingBag,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.sell_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = record.modelName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(
                            R.string.label_cost_per_unit,
                            Formatters.formatMoney(unitCost, currency),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (totalQty > 1) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.sell_dialog_qty_label),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { recalcForQty(selectedQty - 1) },
                                        enabled = selectedQty > 1,
                                        modifier = Modifier.testTag("sell_dialog_qty_minus"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Remove,
                                            contentDescription = stringResource(R.string.cd_decrease_qty),
                                        )
                                    }
                                    Text(
                                        text = "$selectedQty/$totalQty",
                                        style = MetricNumberStyle.copy(fontSize = 15.sp),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 4.dp),
                                    )
                                    IconButton(
                                        onClick = { recalcForQty(selectedQty + 1) },
                                        enabled = selectedQty < totalQty,
                                        modifier = Modifier.testTag("sell_dialog_qty_plus"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = stringResource(R.string.cd_increase_qty),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = stringResource(
                                    R.string.sell_dialog_cost_total,
                                    selectedQty,
                                    Formatters.formatMoney(selectedCost, currency),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Field 1: Sold For (total for selectedQty)
                OutlinedTextField(
                    value = soldForText,
                    onValueChange = { raw ->
                        val filtered = raw.filter { it.isDigit() || it == '.' || it == ',' }
                        soldForText = filtered
                        priceError = false
                        roundedFromProfit = false
                        val parsed = Formatters.parseDecimalInput(filtered)
                        if (parsed != null && parsed >= 0.0) {
                            netProfitText = Formatters.formatInputNumber(parsed - selectedCost)
                        } else if (filtered.isBlank()) {
                            netProfitText = ""
                        }
                    },
                    label = {
                        Text(
                            if (selectedQty > 1) {
                                stringResource(R.string.sell_dialog_sold_for_batch_label, selectedQty)
                            } else {
                                stringResource(R.string.sell_dialog_sold_for_label)
                            }
                        )
                    },
                    placeholder = { Text("0") },
                    suffix = { Text(currency.symbol) },
                    singleLine = true,
                    isError = priceError,
                    supportingText = when {
                        priceError -> {
                            { Text(stringResource(R.string.sell_dialog_error_price)) }
                        }
                        roundedFromProfit -> {
                            { Text(stringResource(R.string.calc_order_rounded_hint)) }
                        }
                        selectedQty > 1 && parsedSoldFor != null && parsedSoldFor >= 0.0 -> {
                            {
                                Text(
                                    stringResource(
                                        R.string.sell_dialog_unit_price_hint,
                                        Formatters.formatMoney(liveUnitPrice, currency),
                                    )
                                )
                            }
                        }
                        else -> null
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Next,
                    ),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sell_dialog_price_input"),
                )

                if (showRoundUpSuggestion && roundedCandidate != null) {
                    OutlinedButton(
                        onClick = {
                            soldForText = Formatters.formatInputNumber(roundedCandidate)
                            netProfitText = Formatters.formatInputNumber(roundedCandidate - selectedCost)
                            roundedFromProfit = true
                            priceError = false
                        },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("sell_dialog_round_up_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowUpward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(
                                R.string.sell_dialog_round_up_chip,
                                Formatters.formatMoney(roundedCandidate, currency),
                            ),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }

                // Field 2: Net Profit (two-way synced!)
                OutlinedTextField(
                    value = netProfitText,
                    onValueChange = { raw ->
                        val filtered = raw.filterIndexed { index, ch ->
                            ch.isDigit() || ch == '.' || ch == ',' || (ch == '-' && index == 0)
                        }
                        netProfitText = filtered
                        priceError = false
                        val parsed = Formatters.parseDecimalInput(filtered)
                        if (parsed != null) {
                            val rawTotal = (selectedCost + parsed).coerceAtLeast(0.0)
                            val finalTotal = if (settings.roundPriceTo5) {
                                settings.applyPriceRounding(rawTotal)
                            } else {
                                rawTotal
                            }
                            soldForText = Formatters.formatInputNumber(finalTotal)
                            roundedFromProfit = settings.roundPriceTo5 && abs(finalTotal - rawTotal) > 0.004
                        }
                    },
                    label = { Text(stringResource(R.string.sell_dialog_net_profit_label)) },
                    placeholder = { Text("0") },
                    suffix = { Text(currency.symbol) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done,
                    ),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sell_dialog_profit_input"),
                )

                // Live summary strip
                if (parsedSoldFor != null && parsedSoldFor >= 0.0) {
                    val isPositive = liveProfit >= -0.004
                    Surface(
                        color = if (isPositive) {
                            workshopColors.profitContainer
                        } else {
                            MaterialTheme.colorScheme.errorContainer
                        },
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(
                                    if (isPositive) R.string.label_profit else R.string.label_loss
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isPositive) {
                                    workshopColors.profitText
                                } else {
                                    MaterialTheme.colorScheme.onErrorContainer
                                },
                            )
                            Text(
                                text = Formatters.formatMoney(liveProfit, currency, showPlus = true),
                                style = MetricNumberStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                                color = if (isPositive) {
                                    workshopColors.profitText
                                } else {
                                    MaterialTheme.colorScheme.onErrorContainer
                                },
                            )
                        }
                    }
                }

                if (record.hasAnySold) {
                    TextButton(
                        onClick = {
                            onReturnToStock()
                            onDismiss()
                        },
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .heightIn(min = 48.dp)
                            .testTag("sell_dialog_return_to_stock"),
                    ) {
                        Text(
                            text = stringResource(R.string.action_return_to_stock),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val totalFromPrice = Formatters.parseDecimalInput(soldForText)
                    val resolvedTotal = when {
                        totalFromPrice != null && totalFromPrice >= 0.0 -> totalFromPrice
                        parsedNetProfit != null -> settings.applyPriceRounding((selectedCost + parsedNetProfit).coerceAtLeast(0.0))
                        else -> null
                    }
                    if (resolvedTotal == null || resolvedTotal < 0.0) {
                        priceError = true
                        return@Button
                    }
                    val perUnit = if (selectedQty > 0) resolvedTotal / selectedQty else 0.0
                    onConfirmSale(selectedQty, perUnit)
                    onDismiss()
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("sell_dialog_confirm_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.sell_dialog_save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("sell_dialog_cancel_button"),
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
