package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppSettings
import com.example.data.PrintRecordEntity
import com.example.ui.MainUiState
import com.example.ui.components.PhotoThumbnail
import com.example.ui.theme.MetricLargeStyle
import com.example.ui.theme.MetricNumberStyle
import com.example.ui.theme.SloyThemeExtras
import com.example.util.Formatters
import com.example.util.ImportPreview
import kotlin.math.max

@Composable
fun FinanceScreen(
    uiState: MainUiState,
    onExportCsvReport: (Uri) -> Unit,
    onExportZipBackup: (Uri) -> Unit,
    onParseCsvImport: (Uri, (ImportPreview?) -> Unit) -> Unit,
    onApplyCsvImport: (ImportPreview, Boolean) -> Unit,
    onCancelCsvImport: (ImportPreview?) -> Unit,
    onEditRecordClick: (PrintRecordEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val stats = uiState.stats
    val settings = uiState.settings
    val currency = settings.currency
    var pendingImport by remember { mutableStateOf<ImportPreview?>(null) }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) {
            onExportCsvReport(uri)
        }
    }

    val createZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri ->
        if (uri != null) {
            onExportZipBackup(uri)
        }
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            onParseCsvImport(uri) { preview ->
                pendingImport = preview
            }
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
                .testTag("finance_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header") {
                Column(modifier = Modifier.padding(top = 2.dp)) {
                    Text(
                        text = stringResource(R.string.screen_finance_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Balance Hero Card (Earned - Spent)
            item(key = "balance_hero") {
                val workshopColors = SloyThemeExtras.colors
                val heroGradient = Brush.linearGradient(
                    colors = listOf(workshopColors.heroStart, workshopColors.heroEnd),
                )
                val isPositive = stats.netBalance >= -0.004
                val balanceColor = if (isPositive) Color(0xFF7BE8AB) else Color(0xFFFFB4AB)
                val heroText = Color(0xFFF7F5F2)
                val heroMuted = Color(0xFFB8BFC7)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .background(heroGradient)
                        .testTag("finance_balance_card"),
                ) {
                    Box(
                        modifier = Modifier
                            .width(5.dp)
                            .matchParentSize()
                            .background(if (isPositive) Color(0xFF5AD18E) else workshopColors.heroAccent)
                            .align(Alignment.CenterStart),
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 16.dp, top = 16.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = stringResource(R.string.finance_balance_label),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = heroMuted,
                                )
                                Text(
                                    text = Formatters.formatMoney(
                                        stats.netBalance,
                                        currency,
                                        showPlus = true,
                                    ),
                                    style = MetricLargeStyle.copy(fontSize = 28.sp, lineHeight = 32.sp),
                                    color = balanceColor,
                                    modifier = Modifier.testTag("finance_balance_value"),
                                )
                            }
                            Surface(
                                color = Color.White.copy(alpha = 0.09f),
                                shape = CircleShape,
                            ) {
                                Icon(
                                    imageVector = if (isPositive) {
                                        Icons.Rounded.TrendingUp
                                    } else {
                                        Icons.Rounded.TrendingDown
                                    },
                                    contentDescription = null,
                                    tint = balanceColor,
                                    modifier = Modifier
                                        .padding(10.dp)
                                        .size(22.dp),
                                )
                            }
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.finance_earned_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = heroMuted,
                                )
                                Text(
                                    text = Formatters.formatMoney(stats.totalEarned, currency),
                                    style = MetricNumberStyle.copy(fontSize = 18.sp),
                                    color = Color(0xFF7BE8AB),
                                    modifier = Modifier.testTag("finance_earned_value"),
                                )
                                Text(
                                    text = stringResource(R.string.finance_earned_sub, stats.soldUnits),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = heroMuted,
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.finance_spent_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = heroMuted,
                                )
                                Text(
                                    text = Formatters.formatMoney(stats.totalSpent, currency),
                                    style = MetricNumberStyle.copy(fontSize = 18.sp),
                                    color = heroText,
                                    modifier = Modifier.testTag("finance_spent_value"),
                                )
                                Text(
                                    text = stringResource(R.string.finance_spent_sub, stats.totalUnits),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = heroMuted,
                                )
                            }
                        }
                    }
                }
            }

            // Export CSV Report Card
            item(key = "export_card") {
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TableChart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = stringResource(R.string.finance_export_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Text(
                            text = stringResource(R.string.finance_export_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = {
                                val fileName = "sloy_backup_${Formatters.formatFileDate(System.currentTimeMillis())}.zip"
                                createZipLauncher.launch(fileName)
                            },
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("export_zip_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderZip,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.finance_export_zip_button))
                        }

                        OutlinedButton(
                            onClick = {
                                val fileName = "sloy_otchet_${Formatters.formatFileDate(System.currentTimeMillis())}.csv"
                                createDocumentLauncher.launch(fileName)
                            },
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("export_csv_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.finance_export_button))
                        }

                        OutlinedButton(
                            onClick = {
                                openDocumentLauncher.launch(
                                    arrayOf(
                                        "application/zip",
                                        "application/x-zip-compressed",
                                        "text/csv",
                                        "text/comma-separated-values",
                                        "application/csv",
                                        "text/plain",
                                        "application/vnd.ms-excel",
                                        "*/*",
                                    )
                                )
                            },
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("import_csv_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.UploadFile,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.finance_import_button))
                        }
                    }
                }
            }

            // Visual Comparison Bar Chart Card
            item(key = "comparison_chart") {
                EarnedVsSpentChartCard(
                    earned = stats.totalEarned,
                    spent = stats.totalSpent,
                    settings = settings,
                )
            }

            // Expense & Profit Breakdown Card
            item(key = "breakdown") {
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
                            text = stringResource(R.string.finance_expenses_breakdown),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        FinanceLineRow(
                            icon = Icons.Rounded.Layers,
                            label = stringResource(
                                R.string.finance_plastic_spent,
                                Formatters.formatGrams(stats.totalGrams),
                            ),
                            value = Formatters.formatMoney(stats.totalPlasticSpent, currency),
                        )
                        FinanceLineRow(
                            icon = Icons.Rounded.Bolt,
                            label = stringResource(
                                R.string.finance_electricity_spent,
                                stats.totalUnits,
                                Formatters.formatMoney(settings.overheadPerUnit, currency),
                            ),
                            value = Formatters.formatMoney(stats.totalElectricitySpent, currency),
                        )
                        FinanceLineRow(
                            icon = Icons.Rounded.DeleteSweep,
                            label = stringResource(
                                R.string.finance_waste_latest,
                                Formatters.formatGrams(stats.latestWasteGrams),
                                Formatters.formatGrams(settings.wasteBinTareGrams),
                            ),
                            value = Formatters.formatMoney(stats.latestWasteCost, currency),
                            valueColor = if (stats.latestWasteCost > 0.0) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                        FinanceLineRow(
                            icon = Icons.Rounded.TrendingDown,
                            label = stringResource(R.string.finance_total_spent_row),
                            value = Formatters.formatMoney(stats.totalSpent, currency),
                            valueColor = MaterialTheme.colorScheme.onSurface,
                            emphasized = true,
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        FinanceLineRow(
                            icon = Icons.Rounded.AccountBalanceWallet,
                            label = stringResource(R.string.finance_sold_cost),
                            value = Formatters.formatMoney(stats.soldCostBasis, currency),
                        )
                        FinanceLineRow(
                            icon = Icons.Rounded.TrendingUp,
                            label = stringResource(R.string.finance_sold_profit),
                            value = Formatters.formatMoney(
                                stats.profitOnSold,
                                currency,
                                showPlus = true,
                            ),
                            valueColor = if (stats.profitOnSold >= -0.004) {
                                SloyThemeExtras.colors.profitText
                            } else {
                                MaterialTheme.colorScheme.error
                            },
                            emphasized = true,
                        )
                        FinanceLineRow(
                            icon = Icons.Rounded.Inventory2,
                            label = stringResource(R.string.finance_stock_value),
                            value = Formatters.formatMoney(stats.stockValueCost, currency),
                        )
                    }
                }
            }

            // Operations list by model batch
            item(key = "ops_header") {
                Text(
                    text = stringResource(R.string.finance_operations_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp, start = 2.dp),
                )
            }

            if (uiState.records.isEmpty()) {
                item(key = "empty_ops") {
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
                            Text(
                                text = stringResource(R.string.empty_finance_title),
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = stringResource(R.string.empty_finance_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            } else {
                items(
                    items = uiState.records,
                    key = { it.id },
                ) { record ->
                    FinanceBatchRowCard(
                        record = record,
                        settings = settings,
                        onClick = { onEditRecordClick(record) },
                    )
                }
            }

            item(key = "bottom_spacer") {
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    pendingImport?.let { preview ->
        AlertDialog(
            onDismissRequest = {
                onCancelCsvImport(preview)
                pendingImport = null
            },
            title = { Text(stringResource(R.string.dialog_import_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (preview.detectedFormatLabel.isNotBlank()) {
                        Text(
                            text = stringResource(
                                R.string.dialog_import_version,
                                preview.detectedFormatLabel,
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("import_version_label"),
                        )
                    }
                    Text(
                        text = stringResource(R.string.dialog_import_records, preview.records.size),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (preview.stagedPhotosCount > 0) {
                        Text(
                            text = stringResource(R.string.dialog_import_photos, preview.stagedPhotosCount),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.dialog_import_no_photos_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                    if (preview.weighIns.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.dialog_import_weigh_ins, preview.weighIns.size),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    if (preview.settings.hasAnyValue) {
                        Text(
                            text = stringResource(R.string.dialog_import_settings),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    Text(
                        text = stringResource(R.string.dialog_import_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            onApplyCsvImport(preview, true)
                            pendingImport = null
                        },
                        modifier = Modifier.testTag("import_replace_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.action_import_replace),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    Button(
                        onClick = {
                            onApplyCsvImport(preview, false)
                            pendingImport = null
                        },
                        modifier = Modifier.testTag("import_append_button"),
                    ) {
                        Text(stringResource(R.string.action_import_append))
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        onCancelCsvImport(preview)
                        pendingImport = null
                    },
                    modifier = Modifier.testTag("import_cancel_button"),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun EarnedVsSpentChartCard(
    earned: Double,
    spent: Double,
    settings: AppSettings,
) {
    val maxVal = max(max(earned, spent), 1.0)
    val earnedFraction = (earned / maxVal).toFloat().coerceIn(0f, 1f)
    val spentFraction = (spent / maxVal).toFloat().coerceIn(0f, 1f)
    val profitColor = SloyThemeExtras.colors.profitText
    val spentColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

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
            Text(
                text = stringResource(R.string.finance_comparison_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            ChartBarRow(
                label = stringResource(R.string.finance_earned_label),
                valueText = Formatters.formatMoney(earned, settings.currency),
                fraction = earnedFraction,
                barColor = profitColor,
                trackColor = trackColor,
            )
            ChartBarRow(
                label = stringResource(R.string.finance_spent_label),
                valueText = Formatters.formatMoney(spent, settings.currency),
                fraction = spentFraction,
                barColor = spentColor,
                trackColor = trackColor,
            )
        }
    }
}

@Composable
private fun ChartBarRow(
    label: String,
    valueText: String,
    fraction: Float,
    barColor: Color,
    trackColor: Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = valueText,
                style = MetricNumberStyle.copy(fontSize = 14.sp),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp),
        ) {
            val radius = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(
                color = trackColor,
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = radius,
            )
            if (fraction > 0f) {
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset.Zero,
                    size = Size(width = (size.width * fraction).coerceAtLeast(size.height), height = size.height),
                    cornerRadius = radius,
                )
            }
        }
    }
}

@Composable
private fun FinanceLineRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    emphasized: Boolean = false,
) {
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
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = if (emphasized) {
                    MaterialTheme.typography.labelLarge
                } else {
                    MaterialTheme.typography.bodyMedium
                },
                color = if (emphasized) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            style = MetricNumberStyle.copy(
                fontSize = 14.sp,
                fontWeight = if (emphasized) FontWeight.Bold else FontWeight.SemiBold,
            ),
            color = valueColor,
        )
    }
}

@Composable
private fun FinanceBatchRowCard(
    record: PrintRecordEntity,
    settings: AppSettings,
    onClick: () -> Unit,
) {
    val currency = settings.currency
    val isUnprintedOrder = record.isOrder && record.totalGrams <= 0.0
    val batchCost = if (isUnprintedOrder) 0.0 else settings.batchCost(record.totalGrams, record.safeQuantity)
    val earned = record.safeSoldQuantity * (record.salePrice ?: 0.0)

    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PhotoThumbnail(
                photoPath = record.photoPath,
                contentDescription = record.modelName,
                size = 56.dp,
                cornerRadius = 10.dp,
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = record.modelName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = Formatters.formatDate(record.printDateMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (isUnprintedOrder) {
                    Text(
                        text = buildString {
                            append(stringResource(R.string.badge_order))
                            append(" • ")
                            append(Formatters.formatUnitCount(record.safeQuantity))
                            record.dueDateMillis?.let { due ->
                                append(" • ")
                                append(stringResource(R.string.label_due_date_short, Formatters.formatShortDate(due)))
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                } else {
                    Text(
                        text = stringResource(
                            R.string.finance_op_expense,
                            record.safeQuantity,
                            Formatters.formatMoney(batchCost, currency),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Text(
                    text = when {
                        record.isPersonal -> stringResource(R.string.finance_op_personal)
                        record.hasAnySold -> stringResource(
                            R.string.finance_op_income,
                            record.safeSoldQuantity,
                            Formatters.formatMoney(earned, currency),
                        )
                        else -> stringResource(R.string.finance_op_no_sales)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = when {
                        record.isPersonal -> MaterialTheme.colorScheme.secondary
                        record.hasAnySold -> SloyThemeExtras.colors.profitText
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}
