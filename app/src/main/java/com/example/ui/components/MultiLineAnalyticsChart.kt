package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppSettings
import com.example.data.PrintRecordEntity
import com.example.data.SpoolWeighInEntity
import com.example.ui.theme.SloyThemeExtras
import com.example.ui.theme.WorkshopExtendedColors
import com.example.util.Formatters
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private enum class ChartSeries(val labelRes: Int) {
    SALES(R.string.chart_line_sales),
    TOTAL_PLASTIC(R.string.chart_line_total_plastic),
    NET_PROFIT(R.string.chart_line_net_profit),
    SPOOL_1(R.string.chart_line_spool1),
    SPOOL_2(R.string.chart_line_spool2),
    SPOOL_3(R.string.chart_line_spool3),
    SPOOL_4(R.string.chart_line_spool4);

    fun colorFrom(palette: WorkshopExtendedColors): Color = when (this) {
        SALES -> palette.chartSales
        TOTAL_PLASTIC -> palette.chartPlastic
        NET_PROFIT -> palette.chartProfit
        SPOOL_1 -> palette.chartSpool1
        SPOOL_2 -> palette.chartSpool2
        SPOOL_3 -> palette.chartSpool3
        SPOOL_4 -> palette.chartSpool4
    }
}

private data class ChartPoint(
    val dayMillis: Long,
    val salesCount: Double,
    val totalPlasticGrams: Double,
    val netProfit: Double,
    val spool1Grams: Double,
    val spool2Grams: Double,
    val spool3Grams: Double,
    val spool4Grams: Double,
) {
    fun valueOf(series: ChartSeries): Double = when (series) {
        ChartSeries.SALES -> salesCount
        ChartSeries.TOTAL_PLASTIC -> totalPlasticGrams
        ChartSeries.NET_PROFIT -> netProfit
        ChartSeries.SPOOL_1 -> spool1Grams
        ChartSeries.SPOOL_2 -> spool2Grams
        ChartSeries.SPOOL_3 -> spool3Grams
        ChartSeries.SPOOL_4 -> spool4Grams
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MultiLineAnalyticsChart(
    records: List<PrintRecordEntity>,
    weighIns: List<SpoolWeighInEntity>,
    settings: AppSettings,
    modifier: Modifier = Modifier,
) {
    var visibleSeries by remember { mutableStateOf(ChartSeries.entries.toSet()) }
    var selectedIndex by remember { mutableStateOf<Int?>(null) }

    val points = remember(records, weighIns, settings) {
        buildDailyPoints(records, weighIns, settings)
    }

    val palette = SloyThemeExtras.colors
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val crosshairColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("finance_7line_chart_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.finance_chart_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.finance_chart_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // Toggleable legend for all 7 lines
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ChartSeries.entries.forEach { series ->
                    val enabled = series in visibleSeries
                    val seriesColor = series.colorFrom(palette)
                    FilterChip(
                        selected = enabled,
                        onClick = {
                            visibleSeries = if (enabled) {
                                visibleSeries - series
                            } else {
                                visibleSeries + series
                            }
                        },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(
                                        color = if (enabled) seriesColor else seriesColor.copy(alpha = 0.35f),
                                        shape = CircleShape,
                                    ),
                            )
                        },
                        label = {
                            Text(
                                text = stringResource(series.labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = seriesColor.copy(alpha = 0.16f),
                            selectedLabelColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("chart_legend_${series.name.lowercase()}"),
                    )
                }
            }

            if (points.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.finance_chart_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            } else {
                // Compute independent normalized scale per group so all 7 lines are legible together
                val plasticSeriesMax = max(
                    1.0,
                    points.maxOf { p ->
                        maxOf(p.totalPlasticGrams, p.spool1Grams, p.spool2Grams, p.spool3Grams, p.spool4Grams)
                    },
                )
                val salesMax = max(1.0, points.maxOf { it.salesCount })
                val profitMin = min(0.0, points.minOf { it.netProfit })
                val profitMax = max(0.0, points.maxOf { it.netProfit })
                val profitSpan = max(1.0, profitMax - profitMin)

                fun normalize(series: ChartSeries, value: Double): Float = when (series) {
                    ChartSeries.SALES -> (value / salesMax).toFloat().coerceIn(0f, 1f)
                    ChartSeries.NET_PROFIT -> ((value - profitMin) / profitSpan).toFloat().coerceIn(0f, 1f)
                    else -> (value / plasticSeriesMax).toFloat().coerceIn(0f, 1f)
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .background(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = MaterialTheme.shapes.medium,
                        )
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(182.dp)
                            .pointerInput(points) {
                                detectTapGestures { offset ->
                                    if (points.size == 1) {
                                        selectedIndex = 0
                                    } else {
                                        val stepX = size.width.toFloat() / (points.size - 1).coerceAtLeast(1)
                                        val idx = (offset.x / stepX).roundToInt().coerceIn(0, points.lastIndex)
                                        selectedIndex = idx
                                    }
                                }
                            },
                    ) {
                        val width = size.width
                        val height = size.height
                        val horizontalLines = 4
                        for (i in 0..horizontalLines) {
                            val y = height * (i.toFloat() / horizontalLines.toFloat())
                            drawLine(
                                color = gridColor,
                                start = Offset(0f, y),
                                end = Offset(width, y),
                                strokeWidth = 1.dp.toPx(),
                            )
                        }

                        val xForIndex: (Int) -> Float = { idx ->
                            if (points.size <= 1) width / 2f
                            else width * (idx.toFloat() / (points.size - 1).toFloat())
                        }

                        selectedIndex?.let { sel ->
                            val sx = xForIndex(sel.coerceIn(0, points.lastIndex))
                            drawLine(
                                color = crosshairColor,
                                start = Offset(sx, 0f),
                                end = Offset(sx, height),
                                strokeWidth = 1.5.dp.toPx(),
                            )
                        }

                        ChartSeries.entries
                            .filter { it in visibleSeries }
                            .forEach { series ->
                                val seriesColor = series.colorFrom(palette)
                                if (points.size == 1) {
                                    val y = height - normalize(series, points[0].valueOf(series)) * height
                                    drawCircle(
                                        color = seriesColor,
                                        radius = 4.dp.toPx(),
                                        center = Offset(width / 2f, y),
                                    )
                                } else {
                                    val path = Path()
                                    points.forEachIndexed { idx, point ->
                                        val x = xForIndex(idx)
                                        val y = height - normalize(series, point.valueOf(series)) * height
                                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                    }
                                    drawPath(
                                        path = path,
                                        color = seriesColor,
                                        style = Stroke(
                                            width = if (series == ChartSeries.TOTAL_PLASTIC || series == ChartSeries.NET_PROFIT) {
                                                2.5.dp.toPx()
                                            } else {
                                                2.dp.toPx()
                                            },
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round,
                                        ),
                                    )
                                    selectedIndex?.let { sel ->
                                        val safeIdx = sel.coerceIn(0, points.lastIndex)
                                        val x = xForIndex(safeIdx)
                                        val y = height - normalize(series, points[safeIdx].valueOf(series)) * height
                                        drawCircle(
                                            color = seriesColor,
                                            radius = 4.dp.toPx(),
                                            center = Offset(x, y),
                                        )
                                    }
                                }
                            }
                    }
                }

                // X-axis first/middle/last labels
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = Formatters.formatChartDay(points.first().dayMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (points.size > 2) {
                        Text(
                            text = Formatters.formatChartDay(points[points.size / 2].dayMillis),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (points.size > 1) {
                        Text(
                            text = Formatters.formatChartDay(points.last().dayMillis),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Selected point tooltip readout
                val activePoint = selectedIndex?.let { points.getOrNull(it) } ?: points.last()
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = Formatters.formatDate(activePoint.dayMillis),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            ChartSeries.entries
                                .filter { it in visibleSeries }
                                .forEach { series ->
                                    val valueStr = when (series) {
                                        ChartSeries.SALES -> "${activePoint.salesCount.roundToInt()} шт."
                                        ChartSeries.NET_PROFIT -> Formatters.formatMoney(
                                            activePoint.netProfit,
                                            settings.currency,
                                            showPlus = true,
                                        )
                                        else -> Formatters.formatGrams(
                                            activePoint.valueOf(series),
                                            settings.weightUnit,
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .background(series.colorFrom(palette), CircleShape),
                                        )
                                        Text(
                                            text = "${stringResource(series.labelRes)}: $valueStr",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                        }
                    }
                }
            }
        }
    }
}

private fun buildDailyPoints(
    records: List<PrintRecordEntity>,
    weighIns: List<SpoolWeighInEntity>,
    settings: AppSettings,
): List<ChartPoint> {
    val allDays = sortedSetOf<Long>()
    records.forEach { allDays.add(Formatters.startOfDayMillis(it.printDateMillis)) }
    weighIns.forEach { allDays.add(Formatters.startOfDayMillis(it.dateMillis)) }
    if (allDays.isEmpty()) return emptyList()

    val sortedWeighIns = weighIns.sortedBy { it.dateMillis }
    val recordsByDay = records.groupBy { Formatters.startOfDayMillis(it.printDateMillis) }

    var lastS1 = 0.0
    var lastS2 = 0.0
    var lastS3 = 0.0
    var lastS4 = 0.0
    var cumulativePlastic = 0.0
    var weighIdx = 0

    return allDays.map { day ->
        val dayRecords = recordsByDay[day].orEmpty()
        val printedDay = dayRecords.filter { !it.isActiveOrder && !(it.isOrder && it.totalGrams <= 0.0) }
        val sellableDay = printedDay.filter { !it.isPersonal && !it.isFailed }

        val salesCount = sellableDay.sumOf { it.safeSoldQuantity }.toDouble()
        val dayPlastic = printedDay.sumOf { it.totalGrams }
        cumulativePlastic += dayPlastic

        val dayEarned = sellableDay.sumOf { it.safeSoldQuantity * (it.salePrice ?: 0.0) }
        val dayCost = printedDay.sumOf { settings.batchCost(it.totalGrams, it.safeQuantity) }
        val netProfit = if (abs(dayEarned - dayCost) < 0.005) 0.0 else dayEarned - dayCost

        while (weighIdx < sortedWeighIns.size && Formatters.startOfDayMillis(sortedWeighIns[weighIdx].dateMillis) <= day) {
            val w = sortedWeighIns[weighIdx]
            lastS1 = w.netSpool(w.spool1GrossGrams, settings.spoolTareGrams)
            lastS2 = w.netSpool(w.spool2GrossGrams, settings.spoolTareGrams)
            lastS3 = w.netSpool(w.spool3GrossGrams, settings.spoolTareGrams)
            lastS4 = w.netSpool(w.spool4GrossGrams, settings.spoolTareGrams)
            weighIdx++
        }

        ChartPoint(
            dayMillis = day,
            salesCount = salesCount,
            totalPlasticGrams = cumulativePlastic,
            netProfit = netProfit,
            spool1Grams = lastS1,
            spool2Grams = lastS2,
            spool3Grams = lastS3,
            spool4Grams = lastS4,
        )
    }
}
