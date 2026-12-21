package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.data.PrintRecordEntity
import com.example.ui.MainUiState
import com.example.ui.ModelFilter
import com.example.ui.ModelSort
import com.example.ui.PrintStats
import com.example.ui.TimePeriod
import com.example.ui.WarehouseItem
import com.example.ui.components.PhotoThumbnail
import com.example.ui.theme.MetricLargeStyle
import com.example.ui.theme.MetricNumberStyle
import com.example.ui.theme.SloyThemeExtras
import com.example.util.Formatters

@Composable
fun ModelsScreen(
    uiState: MainUiState,
    onFilterChange: (ModelFilter) -> Unit,
    onSortChange: (ModelSort) -> Unit,
    onTagClick: (String?) -> Unit,
    onTimePeriodChange: (TimePeriod) -> Unit,
    onUpdateSoldQuantity: (PrintRecordEntity, Int) -> Unit,
    onUpdateSalePrice: (PrintRecordEntity, Double?) -> Unit,
    onEditRecordClick: (PrintRecordEntity) -> Unit,
    onAddPrintClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val models = uiState.filteredModels
    val settings = uiState.settings
    val warehouse = uiState.warehouseItems
    val availableTags = uiState.availableTags

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .testTag("models_list"),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = 88.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "header") {
                    Column(modifier = Modifier.padding(top = 4.dp)) {
                        Text(
                            text = stringResource(R.string.screen_models_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = stringResource(R.string.screen_models_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Period filter synced with Finance
                item(key = "period_tabs") {
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("models_period_tabs"),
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
                                    .testTag("models_period_${period.name.lowercase()}"),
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

                item(key = "stats_dashboard") {
                    StatsHeroCard(
                        stats = uiState.periodStats,
                        settings = settings,
                    )
                }

                if (warehouse.isNotEmpty()) {
                    item(key = "warehouse_summary") {
                        WarehouseSummaryCard(items = warehouse)
                    }
                }

                item(key = "filter_tabs") {
                    val modelRecords = uiState.modelRecords
                    val allCount = modelRecords.size
                    val unsoldCount = modelRecords.count { !it.isPersonal && !it.isFailed && it.remainingQuantity > 0 }
                    val soldCount = modelRecords.count { !it.isPersonal && !it.isFailed && it.hasAnySold }
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("model_filter_tabs"),
                    ) {
                        val options = listOf(
                            Triple(
                                ModelFilter.ALL,
                                "${stringResource(R.string.filter_all)} ($allCount)",
                                "filter_all_tab",
                            ),
                            Triple(
                                ModelFilter.UNSOLD,
                                "${stringResource(R.string.filter_unsold)} ($unsoldCount)",
                                "filter_unsold_tab",
                            ),
                            Triple(
                                ModelFilter.SOLD,
                                "${stringResource(R.string.filter_sold)} ($soldCount)",
                                "filter_sold_tab",
                            ),
                        )
                        options.forEachIndexed { index, (filter, label, tag) ->
                            SegmentedButton(
                                selected = uiState.modelFilter == filter,
                                onClick = { onFilterChange(filter) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = options.size,
                                ),
                                icon = {},
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag(tag),
                            ) {
                                Text(
                                    text = label,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                    }
                }

                // Sort chips
                item(key = "sort_chips") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .testTag("model_sort_row"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val sorts = listOf(
                            ModelSort.DATE_DESC to R.string.sort_date,
                            ModelSort.WEIGHT_DESC to R.string.sort_weight,
                            ModelSort.COST_DESC to R.string.sort_cost,
                            ModelSort.QTY_DESC to R.string.sort_qty,
                        )
                        sorts.forEach { (sort, labelRes) ->
                            FilterChip(
                                selected = uiState.modelSort == sort,
                                onClick = { onSortChange(sort) },
                                label = {
                                    Text(
                                        text = stringResource(labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("model_sort_${sort.name.lowercase()}"),
                            )
                        }
                    }
                }

                // Tag filter chips
                if (availableTags.isNotEmpty()) {
                    item(key = "tag_chips") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .testTag("model_tags_filter_row"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = uiState.selectedTag == null,
                                onClick = { onTagClick(null) },
                                label = {
                                    Text(
                                        text = stringResource(R.string.filter_all),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                    )
                                },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                            availableTags.forEach { tag ->
                                FilterChip(
                                    selected = uiState.selectedTag.equals(tag, ignoreCase = true),
                                    onClick = { onTagClick(tag) },
                                    label = {
                                        Text(
                                            text = "#$tag",
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                        )
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("model_tag_chip_$tag"),
                                )
                            }
                        }
                    }
                }

                if (models.isEmpty()) {
                    item(key = "empty_models") {
                        EmptyModelsState(filter = uiState.modelFilter)
                    }
                } else {
                    items(
                        items = models,
                        key = { it.id },
                    ) { record ->
                        ModelSaleCard(
                            record = record,
                            settings = settings,
                            onTagClick = onTagClick,
                            onUpdateSoldQuantity = { qty -> onUpdateSoldQuantity(record, qty) },
                            onUpdateSalePrice = { price -> onUpdateSalePrice(record, price) },
                            onEditClick = { onEditRecordClick(record) },
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onAddPrintClick,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("models_fab_add"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.action_add_fab),
            )
        }
    }
}

@Composable
private fun WarehouseSummaryCard(items: List<WarehouseItem>) {
    var expanded by remember { mutableStateOf(false) }
    val totalInStock = items.sumOf { it.inStock }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("warehouse_summary_card"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Inventory2,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(R.string.warehouse_summary_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = Formatters.formatUnitCount(totalInStock),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    items.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.modelName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = stringResource(
                                        R.string.warehouse_item_detail,
                                        item.inStock,
                                        item.totalAdded,
                                        item.totalSold,
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = "${item.inStock} шт.",
                                style = MetricNumberStyle.copy(fontSize = 14.sp),
                                color = if (item.inStock > 0) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsHeroCard(
    stats: PrintStats,
    settings: AppSettings,
) {
    val currency = settings.currency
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
            .testTag("summary_stats_card"),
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
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.stat_total_revenue),
                        style = MaterialTheme.typography.labelMedium,
                        color = heroMuted,
                    )
                    Text(
                        text = Formatters.formatMoney(stats.totalEarned, currency),
                        style = MetricLargeStyle.copy(fontSize = 26.sp, lineHeight = 30.sp),
                        color = heroText,
                    )
                }

                if (stats.soldUnits > 0) {
                    val isPositive = stats.profitOnSold >= -0.004
                    val badgeBg = if (isPositive) Color(0xFF194B33) else Color(0xFF5D2222)
                    val badgeFg = if (isPositive) Color(0xFF7BE8AB) else Color(0xFFFFB4AB)
                    Surface(
                        color = badgeBg,
                        shape = RoundedCornerShape(50),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = if (isPositive) {
                                    Icons.Rounded.TrendingUp
                                } else {
                                    Icons.Rounded.TrendingDown
                                },
                                contentDescription = null,
                                tint = badgeFg,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = Formatters.formatMoney(stats.profitOnSold, currency, showPlus = true),
                                style = MetricNumberStyle.copy(fontSize = 13.sp),
                                color = badgeFg,
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.14f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                HeroStatItem(
                    label = stringResource(R.string.stat_total_models),
                    value = stats.totalUnits.toString(),
                    textColor = heroText,
                    mutedColor = heroMuted,
                    modifier = Modifier.weight(1f),
                )
                HeroStatItem(
                    label = stringResource(R.string.stat_sold_models),
                    value = stats.soldUnits.toString(),
                    textColor = workshopColors.heroAccent,
                    mutedColor = heroMuted,
                    modifier = Modifier.weight(1f),
                )
                HeroStatItem(
                    label = stringResource(R.string.stat_total_grams),
                    value = Formatters.formatGrams(stats.totalGrams, settings.weightUnit),
                    textColor = heroText,
                    mutedColor = heroMuted,
                    modifier = Modifier.weight(1.2f),
                )
            }

            Text(
                text = stringResource(
                    R.string.label_rate_hint,
                    Formatters.formatMoney(settings.pricePerKg, currency),
                    Formatters.formatMoney(settings.overheadPerUnit, currency),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = heroMuted,
            )
        }
    }
}

@Composable
private fun HeroStatItem(
    label: String,
    value: String,
    textColor: Color,
    mutedColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = mutedColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            style = MetricNumberStyle,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ModelSaleCard(
    record: PrintRecordEntity,
    settings: AppSettings,
    onTagClick: (String) -> Unit,
    onUpdateSoldQuantity: (Int) -> Unit,
    onUpdateSalePrice: (Double?) -> Unit,
    onEditClick: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val workshopColors = SloyThemeExtras.colors
    val currency = settings.currency
    val unit = settings.weightUnit
    val isUnprintedOrder = record.isOrder && record.totalGrams <= 0.0
    val unitCost = if (isUnprintedOrder) {
        0.0
    } else {
        settings.unitCostFromBatch(record.totalGrams, record.safeQuantity)
    }
    val totalQty = record.safeQuantity
    val soldQty = record.safeSoldQuantity

    var salePriceText by remember(record.id) {
        mutableStateOf(record.salePrice?.let(Formatters::formatInputNumber) ?: "")
    }
    var priceError by remember(record.id) { mutableStateOf(false) }

    LaunchedEffect(record.salePrice) {
        val currentParsed = Formatters.parseDecimalInput(salePriceText)
        if (record.salePrice != null && currentParsed != record.salePrice) {
            salePriceText = Formatters.formatInputNumber(record.salePrice)
            priceError = false
        }
    }

    val liveSalePrice = Formatters.parseDecimalInput(salePriceText) ?: record.salePrice ?: 0.0
    val revenueForCard = soldQty * liveSalePrice
    val profitForCard = soldQty * (liveSalePrice - unitCost)
    val isProfitPositive = profitForCard >= -0.004

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
        border = BorderStroke(
            width = 1.dp,
            color = when {
                record.isFailed -> workshopColors.warning.copy(alpha = 0.7f)
                record.isFullySold -> workshopColors.profitText.copy(alpha = 0.5f)
                record.hasAnySold -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                else -> MaterialTheme.colorScheme.outlineVariant
            },
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("model_sale_card_${record.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .clickable(onClick = onEditClick)
                    .padding(2.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box {
                    PhotoThumbnail(
                        photoPath = record.photoPath,
                        contentDescription = record.modelName,
                        size = 76.dp,
                        cornerRadius = 12.dp,
                    )
                    if (totalQty > 1) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp),
                        ) {
                            Text(
                                text = "×$totalQty",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        when {
                            record.isFailed -> Surface(
                                color = workshopColors.warningContainer,
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.badge_failed),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = workshopColors.onWarningContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                            record.isOrder -> Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.badge_order),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                            record.isPersonal -> Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.badge_for_self),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = record.modelName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = onEditClick,
                            modifier = Modifier.testTag("edit_record_${record.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = stringResource(R.string.cd_edit_record),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    if (record.isOrder && isUnprintedOrder) {
                        val dueMillis = record.dueDateMillis
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = Formatters.formatUnitCount(totalQty),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (dueMillis != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.EventNote,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.label_due_date_short, Formatters.formatShortDate(dueMillis)),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.tertiary,
                                    )
                                }
                            }
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Scale,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = if (totalQty > 1) {
                                        "${Formatters.formatGrams(record.totalGrams, unit)} ($totalQty шт.)"
                                    } else {
                                        Formatters.formatGrams(record.totalGrams, unit)
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarToday,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = Formatters.formatDate(record.printDateMillis),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        if (record.safeSupportGrams > 0.0) {
                            Text(
                                text = stringResource(
                                    R.string.weight_breakdown_line,
                                    Formatters.formatGrams(record.totalGrams, unit),
                                    Formatters.formatGrams(record.safeSupportGrams, unit),
                                    Formatters.formatGrams(record.netGrams, unit),
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    if (!isUnprintedOrder) {
                        Text(
                            text = stringResource(
                                R.string.label_cost_per_unit,
                                Formatters.formatMoney(unitCost, currency),
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }

                    if (record.note.isNotBlank()) {
                        Text(
                            text = record.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (record.parsedTags.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            record.parsedTags.forEach { tag ->
                                Surface(
                                    onClick = { onTagClick(tag) },
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = RoundedCornerShape(6.dp),
                                ) {
                                    Text(
                                        text = "#$tag",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

            when {
                record.isFailed -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = workshopColors.warning,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.label_failed_card),
                            style = MaterialTheme.typography.bodySmall,
                            color = workshopColors.onWarningContainer,
                        )
                    }
                }
                record.isPersonal -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.label_for_self_card),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                totalQty == 1 -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.label_sold),
                            style = MaterialTheme.typography.titleSmall,
                            color = if (soldQty > 0) {
                                workshopColors.profitText
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                        Switch(
                            checked = soldQty > 0,
                            onCheckedChange = { checked ->
                                onUpdateSoldQuantity(if (checked) 1 else 0)
                            },
                            modifier = Modifier.testTag("sold_switch_${record.id}"),
                        )
                    }
                }
                else -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.label_sold_progress, soldQty, totalQty),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (soldQty > 0) {
                                        workshopColors.profitText
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                                Text(
                                    text = stringResource(R.string.label_in_stock, record.remainingQuantity),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                IconButton(
                                    onClick = { onUpdateSoldQuantity(soldQty - 1) },
                                    enabled = soldQty > 0,
                                    modifier = Modifier.testTag("sold_minus_${record.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Remove,
                                        contentDescription = stringResource(R.string.cd_decrease_qty),
                                    )
                                }
                                Surface(
                                    color = if (soldQty > 0) {
                                        workshopColors.profitContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Text(
                                        text = "$soldQty/$totalQty",
                                        style = MetricNumberStyle.copy(fontSize = 14.sp),
                                        color = if (soldQty > 0) {
                                            workshopColors.profitText
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                                IconButton(
                                    onClick = { onUpdateSoldQuantity(soldQty + 1) },
                                    enabled = soldQty < totalQty,
                                    modifier = Modifier.testTag("sold_plus_${record.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = stringResource(R.string.cd_increase_qty),
                                    )
                                }
                            }
                        }

                        if (soldQty < totalQty) {
                            TextButton(
                                onClick = { onUpdateSoldQuantity(totalQty) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("sell_all_${record.id}"),
                            ) {
                                Text(stringResource(R.string.action_sell_all))
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = !record.isFailed && !record.isPersonal && soldQty > 0,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val commitPrice = {
                        val parsed = Formatters.parseDecimalInput(salePriceText)
                        if (parsed == null || parsed < 0.0) {
                            priceError = true
                        } else {
                            priceError = false
                            val finalPrice = if (settings.roundPriceTo5) settings.applyPriceRounding(parsed) else parsed
                            salePriceText = Formatters.formatInputNumber(finalPrice)
                            onUpdateSalePrice(finalPrice)
                            focusManager.clearFocus()
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        OutlinedTextField(
                            value = salePriceText,
                            onValueChange = { raw ->
                                val filtered = raw.filter { it.isDigit() || it == '.' || it == ',' }
                                salePriceText = filtered
                                priceError = false
                                val parsed = Formatters.parseDecimalInput(filtered)
                                if (parsed != null && parsed >= 0.0) {
                                    onUpdateSalePrice(parsed)
                                }
                            },
                            label = { Text(stringResource(R.string.label_sale_price)) },
                            placeholder = { Text(stringResource(R.string.hint_sale_price)) },
                            suffix = { Text(currency.symbol) },
                            singleLine = true,
                            isError = priceError,
                            supportingText = if (priceError) {
                                { Text(stringResource(R.string.error_sale_price_invalid)) }
                            } else if (settings.roundPriceTo5) {
                                { Text(stringResource(R.string.calc_order_rounded_hint)) }
                            } else null,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Done,
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { commitPrice() },
                            ),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sale_price_input_${record.id}"),
                        )

                        FilledTonalButton(
                            onClick = commitPrice,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .padding(top = 8.dp)
                                .heightIn(min = 56.dp)
                                .testTag("apply_sale_price_${record.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = stringResource(R.string.action_apply_price),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    val containerColor = if (isProfitPositive) {
                        workshopColors.profitContainer
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    }
                    val contentColor = if (isProfitPositive) {
                        workshopColors.profitText
                    } else {
                        MaterialTheme.colorScheme.onErrorContainer
                    }
                    Surface(
                        color = containerColor,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = if (isProfitPositive) {
                                            Icons.Rounded.TrendingUp
                                        } else {
                                            Icons.Rounded.TrendingDown
                                        },
                                        contentDescription = null,
                                        tint = contentColor,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = if (isProfitPositive) {
                                            stringResource(R.string.label_profit)
                                        } else {
                                            stringResource(R.string.label_loss)
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = contentColor,
                                    )
                                }
                                Text(
                                    text = Formatters.formatMoney(profitForCard, currency, showPlus = true),
                                    style = MetricNumberStyle.copy(fontWeight = FontWeight.Bold),
                                    color = contentColor,
                                    modifier = Modifier.testTag("profit_value_${record.id}"),
                                )
                            }
                            if (soldQty > 1) {
                                Text(
                                    text = stringResource(
                                        R.string.label_revenue_for_card,
                                        Formatters.formatMoney(revenueForCard, currency),
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = contentColor.copy(alpha = 0.85f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyModelsState(filter: ModelFilter) {
    val (titleRes, subtitleRes) = when (filter) {
        ModelFilter.ALL -> R.string.empty_models_all_title to R.string.empty_models_all_subtitle
        ModelFilter.SOLD -> R.string.empty_models_sold_title to R.string.empty_models_sold_subtitle
        ModelFilter.UNSOLD -> R.string.empty_models_unsold_title to R.string.empty_models_unsold_subtitle
    }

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
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Inventory2,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
            }
            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(subtitleRes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
