package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Recycling
import androidx.compose.material.icons.rounded.Science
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
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.data.RecyclingEntryEntity
import com.example.data.WasteStatus
import com.example.ui.MainUiState
import com.example.ui.TimePeriod
import com.example.ui.components.MultiLineAnalyticsChart
import com.example.ui.components.PhotoThumbnail
import com.example.ui.theme.MetricLargeStyle
import com.example.ui.theme.MetricNumberStyle
import com.example.ui.theme.SloyThemeExtras
import com.example.util.Formatters
import com.example.util.ImportPreview

private enum class ExpenseDetailKey {
    PLASTIC,
    ELECTRICITY,
    OTHER,
    WASTE,
    RECYCLING_INCOME,
}

@Composable
fun FinanceScreen(
    uiState: MainUiState,
    onTimePeriodChange: (TimePeriod) -> Unit,
    onExportPdfReport: (Uri) -> Unit,
    onExportCsvReport: (Uri) -> Unit,
    onExportZipBackup: (Uri) -> Unit,
    onParseCsvImport: (Uri, (ImportPreview?) -> Unit) -> Unit,
    onApplyCsvImport: (ImportPreview, Boolean) -> Unit,
    onCancelCsvImport: (ImportPreview?) -> Unit,
    onEditRecordClick: (PrintRecordEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val stats = uiState.periodStats
    val periodRecords = uiState.periodRecords
    val periodWeighIns = uiState.periodWeighIns
    val periodRecycling = uiState.periodCompletedRecyclingEntries
    val settings = uiState.settings
    val currency = settings.currency
    val unit = settings.weightUnit
    var pendingImport by remember { mutableStateOf<ImportPreview?>(null) }
    var expandedExpense by remember { mutableStateOf<ExpenseDetailKey?>(null) }

    val createPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri ->
        if (uri != null) onExportPdfReport(uri)
    }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) onExportCsvReport(uri)
    }

    val createZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri ->
        if (uri != null) onExportZipBackup(uri)
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            onParseCsvImport(uri) { preview -> pendingImport = preview }
        }
    }

    val periodLabel = stringResource(uiState.timePeriod.labelRes)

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

            // Period filter: День / Неделя / Месяц / Всё
            item(key = "period_tabs") {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("finance_period_tabs"),
                ) {
                    val periods = TimePeriod.entries
                    periods.forEachIndexed { index, period ->
                        SegmentedButton(
                            selected = uiState.timePeriod == period,
                            onClick = { onTimePeriodChange(period) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = periods.size,
                            ),
                            icon = {},
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("finance_period_${period.name.lowercase()}"),
                        ) {
                            Text(
                                text = stringResource(period.labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }

            // Balance Hero Card
            item(key = "balance_hero") {
                val workshopColors = SloyThemeExtras.colors
                val heroGradient = Brush.linearGradient(
                    colors = listOf(workshopColors.heroStart, workshopColors.heroEnd),
                )
                val isPositive = stats.netBalance >= -0.004
                val balanceColor = if (isPositive) Color(0xFF7BE8AB) else Color(0xFFFFB4AB)
                val heroText = Color(0xFFF7F5F2)
                val heroMuted = Color(0xFFC8D4CC)
                val stripeColor = if (isPositive) workshopColors.heroAccent else Color(0xFFFFB56B)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .background(heroGradient)
                        .drawBehind {
                            drawRect(
                                color = stripeColor,
                                size = Size(5.dp.toPx(), size.height),
                            )
                        }
                        .testTag("finance_balance_card"),
                ) {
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

                        HorizontalDivider(color = Color.White.copy(alpha = 0.14f))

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
                                    text = if (stats.recyclingEarned > 0.0) {
                                        stringResource(
                                            R.string.finance_earned_sub_with_recycling,
                                            stats.soldUnits,
                                            Formatters.formatMoney(stats.recyclingEarned, currency),
                                        )
                                    } else {
                                        stringResource(R.string.finance_earned_sub, stats.soldUnits)
                                    },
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

            // 7-Line Interactive Analytics Chart
            item(key = "analytics_chart_7") {
                MultiLineAnalyticsChart(
                    records = periodRecords,
                    weighIns = periodWeighIns,
                    settings = settings,
                )
            }

            // Expense & Profit Breakdown Card with tappable tooltip rows
            item(key = "breakdown") {
                val isRecycled = stats.latestWasteStatus == WasteStatus.RECYCLING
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
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.finance_expenses_breakdown),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.finance_tooltip_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        ExpandableFinanceLineRow(
                            icon = Icons.Rounded.Layers,
                            label = stringResource(
                                R.string.finance_plastic_spent,
                                Formatters.formatGrams(stats.totalGrams, unit),
                            ),
                            value = Formatters.formatMoney(stats.totalPlasticSpent, currency),
                            expanded = expandedExpense == ExpenseDetailKey.PLASTIC,
                            detailText = "${Formatters.formatGrams(stats.totalGrams, unit)} × ${Formatters.formatMoney(settings.pricePerKg, currency)}/кг = ${Formatters.formatMoney(stats.totalPlasticSpent, currency)}",
                            onClick = {
                                expandedExpense = if (expandedExpense == ExpenseDetailKey.PLASTIC) null else ExpenseDetailKey.PLASTIC
                            },
                            testTag = "expense_row_plastic",
                        )

                        ExpandableFinanceLineRow(
                            icon = Icons.Rounded.Bolt,
                            label = stringResource(
                                R.string.finance_electricity_spent,
                                stats.totalUnits,
                                Formatters.formatMoney(settings.overheadPerUnit, currency),
                            ),
                            value = Formatters.formatMoney(stats.totalElectricitySpent, currency),
                            expanded = expandedExpense == ExpenseDetailKey.ELECTRICITY,
                            detailText = "${stats.totalUnits} шт. × ${Formatters.formatMoney(settings.overheadPerUnit, currency)} = ${Formatters.formatMoney(stats.totalElectricitySpent, currency)}",
                            onClick = {
                                expandedExpense = if (expandedExpense == ExpenseDetailKey.ELECTRICITY) null else ExpenseDetailKey.ELECTRICITY
                            },
                            testTag = "expense_row_electricity",
                        )

                        ExpandableFinanceLineRow(
                            icon = Icons.Rounded.Science,
                            label = stringResource(
                                R.string.finance_other_spent,
                                stats.totalUnits,
                                Formatters.formatMoney(settings.otherExpensePerUnit, currency),
                            ),
                            value = Formatters.formatMoney(stats.totalOtherSpent, currency),
                            expanded = expandedExpense == ExpenseDetailKey.OTHER,
                            detailText = "${stats.totalUnits} шт. × ${Formatters.formatMoney(settings.otherExpensePerUnit, currency)} (клей/спирт) = ${Formatters.formatMoney(stats.totalOtherSpent, currency)}",
                            onClick = {
                                expandedExpense = if (expandedExpense == ExpenseDetailKey.OTHER) null else ExpenseDetailKey.OTHER
                            },
                            testTag = "expense_row_other",
                        )

                        val effectiveWasteGrams = if (isRecycled && stats.latestWasteAfterRecycleGrams > 0.0) {
                            stats.latestWasteAfterRecycleGrams
                        } else {
                            stats.latestWasteGrams
                        }
                        val wasteBaseLabel = stringResource(
                            R.string.finance_waste_latest,
                            Formatters.formatGrams(effectiveWasteGrams, unit),
                            Formatters.formatGrams(settings.wasteBinTareGrams, unit),
                        )
                        val recycledRateText = Formatters.formatMoney(settings.recycledPricePerGram, currency)
                        val wasteLabel = if (isRecycled && effectiveWasteGrams > 0.0) {
                            "$wasteBaseLabel • ${stringResource(R.string.finance_waste_recycled_tag, recycledRateText)}"
                        } else {
                            wasteBaseLabel
                        }
                        val wasteDetail = if (isRecycled) {
                            if (stats.latestWasteAfterRecycleGrams > 0.0) {
                                val loss = (stats.latestWasteGrams - stats.latestWasteAfterRecycleGrams).coerceAtLeast(0.0)
                                "До переработки: ${Formatters.formatGrams(stats.latestWasteGrams, unit)} • после переработки: ${Formatters.formatGrams(stats.latestWasteAfterRecycleGrams, unit)} (потери ${Formatters.formatGrams(loss, unit)}). ${Formatters.formatGrams(stats.latestWasteAfterRecycleGrams, unit)} × $recycledRateText/г = ${Formatters.formatMoney(stats.latestWasteCost, currency)}."
                            } else {
                                "Отходы в переработку (${Formatters.formatGrams(stats.latestWasteGrams, unit)}) × $recycledRateText/г = ${Formatters.formatMoney(stats.latestWasteCost, currency)}."
                            }
                        } else {
                            "Чистые отходы (${Formatters.formatGrams(stats.latestWasteGrams, unit)}) × ${Formatters.formatMoney(settings.pricePerKg, currency)}/кг = ${Formatters.formatMoney(stats.latestWasteCost, currency)}."
                        }
                        ExpandableFinanceLineRow(
                            icon = if (isRecycled) Icons.Rounded.Recycling else Icons.Rounded.DeleteSweep,
                            label = wasteLabel,
                            value = Formatters.formatMoney(stats.latestWasteCost, currency),
                            valueColor = when {
                                stats.latestWasteCost <= 0.0 -> MaterialTheme.colorScheme.onSurface
                                isRecycled -> SloyThemeExtras.colors.profitText
                                else -> MaterialTheme.colorScheme.error
                            },
                            expanded = expandedExpense == ExpenseDetailKey.WASTE,
                            detailText = wasteDetail,
                            onClick = {
                                expandedExpense = if (expandedExpense == ExpenseDetailKey.WASTE) null else ExpenseDetailKey.WASTE
                            },
                            testTag = "expense_row_waste",
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        FinanceLineRow(
                            icon = Icons.Rounded.TrendingDown,
                            label = stringResource(R.string.finance_total_spent_row),
                            value = Formatters.formatMoney(stats.totalSpent, currency),
                            valueColor = MaterialTheme.colorScheme.onSurface,
                            emphasized = true,
                        )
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
                        if (stats.recyclingEarned > 0.0) {
                            ExpandableFinanceLineRow(
                                icon = Icons.Rounded.Recycling,
                                label = stringResource(
                                    R.string.finance_recycling_income_row,
                                    Formatters.formatGrams(stats.recycledGrams, unit),
                                ),
                                value = Formatters.formatMoney(stats.recyclingEarned, currency, showPlus = true),
                                valueColor = SloyThemeExtras.colors.profitText,
                                expanded = expandedExpense == ExpenseDetailKey.RECYCLING_INCOME,
                                detailText = "Завершено переработок: ${stats.recyclingCount}. Всего переработано ${Formatters.formatGrams(stats.recycledGrams, unit)} → в доходы записано +${Formatters.formatMoney(stats.recyclingEarned, currency)}.",
                                onClick = {
                                    expandedExpense = if (expandedExpense == ExpenseDetailKey.RECYCLING_INCOME) null else ExpenseDetailKey.RECYCLING_INCOME
                                },
                                testTag = "income_row_recycling",
                            )
                        }
                        FinanceLineRow(
                            icon = Icons.Rounded.Inventory2,
                            label = stringResource(R.string.finance_stock_value),
                            value = Formatters.formatMoney(stats.stockValueCost, currency),
                        )
                    }
                }
            }

            // Export PDF / ZIP / CSV & Import Card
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
                                val fileName = "sloy_report_${Formatters.formatFileDate(System.currentTimeMillis())}.pdf"
                                createPdfLauncher.launch(fileName)
                            },
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("finance_export_pdf_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PictureAsPdf,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.finance_export_pdf_button, periodLabel))
                        }

                        OutlinedButton(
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

            // Operations list by model batch for selected period
            item(key = "ops_header") {
                Text(
                    text = stringResource(R.string.finance_operations_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp, start = 2.dp),
                )
            }

            if (periodRecords.isEmpty() && periodRecycling.isEmpty()) {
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
                    items = periodRecycling,
                    key = { "recycle_${it.id}" },
                ) { entry ->
                    FinanceRecyclingRowCard(
                        entry = entry,
                        settings = settings,
                    )
                }
                items(
                    items = periodRecords,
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
                            color = SloyThemeExtras.colors.warning,
                        )
                    }
                    if (preview.weighIns.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.dialog_import_weigh_ins, preview.weighIns.size),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    if (preview.recyclingEntries.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.dialog_import_recycling, preview.recyclingEntries.size),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    if (preview.customers.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.dialog_import_customers, preview.customers.size),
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
private fun ExpandableFinanceLineRow(
    icon: ImageVector,
    label: String,
    value: String,
    detailText: String,
    expanded: Boolean,
    onClick: () -> Unit,
    testTag: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 4.dp, vertical = 6.dp)
                .testTag(testTag),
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
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = stringResource(R.string.cd_info),
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
                    modifier = Modifier.size(16.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = value,
                style = MetricNumberStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                color = valueColor,
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
            ) {
                Text(
                    text = detailText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun FinanceLineRow(
    icon: ImageVector,
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    emphasized: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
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
    val workshopColors = SloyThemeExtras.colors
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
        border = BorderStroke(
            width = 1.dp,
            color = if (record.isFailed) {
                workshopColors.warning.copy(alpha = 0.65f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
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
                        record.isFailed -> stringResource(R.string.finance_op_failed)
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
                        record.isFailed -> workshopColors.warning
                        record.isPersonal -> MaterialTheme.colorScheme.secondary
                        record.hasAnySold -> workshopColors.profitText
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}

@Composable
private fun FinanceRecyclingRowCard(
    entry: RecyclingEntryEntity,
    settings: AppSettings,
) {
    val workshopColors = SloyThemeExtras.colors
    val after = entry.weightAfterGrams ?: entry.weightBeforeGrams

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
        border = BorderStroke(1.dp, workshopColors.profitText.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("finance_recycling_row_${entry.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(workshopColors.profitContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Recycling,
                    contentDescription = null,
                    tint = workshopColors.profitText,
                    modifier = Modifier.size(26.dp),
                )
            }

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
                        text = if (entry.note.isNotBlank()) {
                            "${stringResource(R.string.finance_op_recycling_title)} • ${entry.note}"
                        } else {
                            stringResource(R.string.finance_op_recycling_title)
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = Formatters.formatDate(entry.dateMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Text(
                    text = stringResource(
                        R.string.finance_op_recycling_detail,
                        Formatters.formatGrams(entry.weightBeforeGrams, settings.weightUnit),
                        Formatters.formatGrams(after, settings.weightUnit),
                        Formatters.formatGrams(entry.recycledGrams, settings.weightUnit),
                        Formatters.formatMoney(entry.pricePerGram, settings.currency),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Text(
                    text = stringResource(
                        R.string.finance_op_recycling_income,
                        Formatters.formatMoney(entry.incomeAmount, settings.currency),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = workshopColors.profitText,
                )
            }
        }
    }
}
