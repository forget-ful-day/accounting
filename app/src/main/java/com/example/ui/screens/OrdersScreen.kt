package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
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
import com.example.data.OrderStatus
import com.example.data.PrintRecordEntity
import com.example.ui.MainUiState
import com.example.ui.OrderFilter
import com.example.ui.theme.MetricNumberStyle
import com.example.ui.theme.SloyThemeExtras
import com.example.util.Formatters
import java.util.concurrent.TimeUnit

@Composable
fun OrdersScreen(
    uiState: MainUiState,
    onFilterChange: (OrderFilter) -> Unit,
    onUpdateOrderQuantity: (PrintRecordEntity, Int) -> Unit,
    onUpdateReadyQuantity: (PrintRecordEntity, Int) -> Unit,
    onUpdateOrderStatus: (PrintRecordEntity, OrderStatus) -> Unit,
    onCompleteOrderClick: (PrintRecordEntity) -> Unit,
    onEditOrderClick: (PrintRecordEntity) -> Unit,
    onOpenCustomersClick: () -> Unit,
    onAddOrderClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeOrders = uiState.activeOrders
    val visibleOrders = uiState.filteredOrders
    val settings = uiState.settings
    val totalUnits = activeOrders.sumOf { it.safeQuantity }
    val totalPrepayments = activeOrders.sumOf { it.prepayment }
    val totalDebt = activeOrders.sumOf { it.orderDebt }

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .testTag("orders_list"),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = 88.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.screen_orders_title),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = stringResource(R.string.screen_orders_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = onOpenCustomersClick,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("orders_open_customers_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Groups,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.nav_customers),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }

                item(key = "orders_hero") {
                    OrdersSummaryCard(
                        orderCount = activeOrders.size,
                        totalUnits = totalUnits,
                        totalPrepayments = totalPrepayments,
                        totalDebt = totalDebt,
                        settings = settings,
                    )
                }

                item(key = "order_status_filters") {
                    val allOrders = uiState.allOrders
                    val counts = mapOf(
                        OrderFilter.ACTIVE to activeOrders.size,
                        OrderFilter.QUEUED to allOrders.count { it.isActiveOrder && it.parsedOrderStatus == OrderStatus.QUEUED },
                        OrderFilter.PRINTING to allOrders.count { it.isActiveOrder && it.parsedOrderStatus == OrderStatus.PRINTING },
                        OrderFilter.READY to allOrders.count { it.isActiveOrder && it.parsedOrderStatus == OrderStatus.READY },
                        OrderFilter.COMPLETED to allOrders.count { it.parsedOrderStatus == OrderStatus.COMPLETED || it.isFullySold },
                    )
                    val filterLabels = listOf(
                        OrderFilter.ACTIVE to R.string.order_filter_active,
                        OrderFilter.QUEUED to R.string.order_status_queued,
                        OrderFilter.PRINTING to R.string.order_status_printing,
                        OrderFilter.READY to R.string.order_status_ready,
                        OrderFilter.COMPLETED to R.string.order_status_completed,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .testTag("order_filter_row"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        filterLabels.forEach { (filter, labelRes) ->
                            val count = counts[filter] ?: 0
                            FilterChip(
                                selected = uiState.orderFilter == filter,
                                onClick = { onFilterChange(filter) },
                                label = {
                                    Text(
                                        text = "${stringResource(labelRes)} ($count)",
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("order_filter_${filter.name.lowercase()}"),
                            )
                        }
                    }
                }

                if (visibleOrders.isEmpty()) {
                    item(key = "empty_orders") {
                        EmptyOrdersState()
                    }
                } else {
                    items(
                        items = visibleOrders,
                        key = { it.id },
                    ) { order ->
                        OrderCard(
                            order = order,
                            settings = settings,
                            onDecreaseQty = {
                                if (order.safeQuantity > 1) {
                                    onUpdateOrderQuantity(order, order.safeQuantity - 1)
                                }
                            },
                            onIncreaseQty = {
                                onUpdateOrderQuantity(order, (order.safeQuantity + 1).coerceAtMost(999))
                            },
                            onDecreaseReady = {
                                if (order.safeReadyQuantity > 0) {
                                    onUpdateReadyQuantity(order, order.safeReadyQuantity - 1)
                                }
                            },
                            onIncreaseReady = {
                                if (order.safeReadyQuantity < order.safeQuantity) {
                                    onUpdateReadyQuantity(order, order.safeReadyQuantity + 1)
                                }
                            },
                            onStatusChange = { status ->
                                onUpdateOrderStatus(order, status)
                            },
                            onCompleteClick = { onCompleteOrderClick(order) },
                            onHeaderClick = { onEditOrderClick(order) },
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onAddOrderClick,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("orders_fab_add"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.action_add_fab),
            )
        }
    }
}

@Composable
private fun OrdersSummaryCard(
    orderCount: Int,
    totalUnits: Int,
    totalPrepayments: Double,
    totalDebt: Double,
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
            .testTag("orders_summary_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 16.dp, top = 14.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.orders_summary_active),
                        style = MaterialTheme.typography.labelSmall,
                        color = heroMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = orderCount.toString(),
                        style = MetricNumberStyle.copy(fontSize = 20.sp),
                        color = heroText,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.orders_summary_units),
                        style = MaterialTheme.typography.labelSmall,
                        color = heroMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = totalUnits.toString(),
                        style = MetricNumberStyle.copy(fontSize = 20.sp),
                        color = workshopColors.heroAccent,
                    )
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.14f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.orders_summary_prepayment),
                        style = MaterialTheme.typography.labelSmall,
                        color = heroMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = Formatters.formatMoney(totalPrepayments, settings.currency),
                        style = MetricNumberStyle.copy(fontSize = 17.sp),
                        color = Color(0xFF7BE8AB),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("orders_total_prepayment"),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End,
                ) {
                    Text(
                        text = stringResource(R.string.orders_summary_debt),
                        style = MaterialTheme.typography.labelSmall,
                        color = heroMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = Formatters.formatMoney(totalDebt, settings.currency),
                        style = MetricNumberStyle.copy(fontSize = 17.sp),
                        color = if (totalDebt > 0.0) Color(0xFFFFC58A) else heroText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("orders_total_debt"),
                    )
                }
            }
        }
    }
}

@Composable
private fun OrderCard(
    order: PrintRecordEntity,
    settings: AppSettings,
    onDecreaseQty: () -> Unit,
    onIncreaseQty: () -> Unit,
    onDecreaseReady: () -> Unit,
    onIncreaseReady: () -> Unit,
    onStatusChange: (OrderStatus) -> Unit,
    onCompleteClick: () -> Unit,
    onHeaderClick: () -> Unit,
) {
    val workshopColors = SloyThemeExtras.colors
    val todayMillis = Formatters.todayLocalStartMillis()
    val dueMillis = order.dueDateMillis
    val daysDiff = dueMillis?.let {
        TimeUnit.MILLISECONDS.toDays(it - todayMillis).toInt()
    }
    val status = order.parsedOrderStatus
    val isCompleted = status == OrderStatus.COMPLETED || order.isFullySold
    val isOverdue = !isCompleted && daysDiff != null && daysDiff < 0
    val isTomorrow = !isCompleted && daysDiff == 1
    val isToday = !isCompleted && daysDiff == 0

    val borderColor = when {
        isOverdue -> MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
        isTomorrow || isToday -> workshopColors.warning.copy(alpha = 0.75f)
        isCompleted -> workshopColors.profitText.copy(alpha = 0.45f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("order_card_${order.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Tappable header: model name, due badge, customer, note, financial chips
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .clickable(onClick = onHeaderClick)
                    .padding(2.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Text(
                        text = order.modelName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (dueMillis != null) {
                        Spacer(Modifier.width(8.dp))
                        val badgeBg = when {
                            isCompleted -> workshopColors.profitContainer
                            isOverdue -> MaterialTheme.colorScheme.errorContainer
                            isTomorrow || isToday -> workshopColors.warningContainer
                            else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                        }
                        val badgeFg = when {
                            isCompleted -> workshopColors.profitText
                            isOverdue -> MaterialTheme.colorScheme.onErrorContainer
                            isTomorrow || isToday -> workshopColors.onWarningContainer
                            else -> MaterialTheme.colorScheme.onPrimaryContainer
                        }
                        val dateText = Formatters.formatShortDate(dueMillis)
                        val label = when {
                            isCompleted -> dateText
                            isOverdue -> stringResource(R.string.label_overdue, dateText)
                            isToday -> stringResource(R.string.label_due_today, dateText)
                            isTomorrow -> stringResource(R.string.label_due_tomorrow, dateText)
                            daysDiff != null -> stringResource(R.string.label_due_in_days, dateText, daysDiff)
                            else -> stringResource(R.string.label_due_date_short, dateText)
                        }
                        Surface(
                            color = badgeBg,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = if (isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = badgeFg,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = badgeFg,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }

                // Customer row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = if (order.customerName.isNotBlank()) {
                            stringResource(R.string.label_order_customer, order.customerName)
                        } else {
                            stringResource(R.string.label_order_no_customer)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (order.customerName.isNotBlank()) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (order.note.isNotBlank()) {
                    Text(
                        text = order.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Prepayment & Debt chips
                if (order.prepayment > 0.0 || order.effectiveOrderTotal > 0.0) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (order.prepayment > 0.0) {
                            Surface(
                                color = workshopColors.profitContainer,
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Payments,
                                        contentDescription = null,
                                        tint = workshopColors.profitText,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.label_order_prepayment_chip,
                                            Formatters.formatMoney(order.prepayment, settings.currency),
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = workshopColors.profitText,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                        if (!isCompleted && order.orderDebt > 0.0) {
                            Surface(
                                color = workshopColors.warningContainer,
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.label_order_debt_chip,
                                        Formatters.formatMoney(order.orderDebt, settings.currency),
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = workshopColors.onWarningContainer,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        } else if (order.effectiveOrderTotal > 0.0) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.label_order_agreed_total,
                                        Formatters.formatMoney(order.effectiveOrderTotal, settings.currency),
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Status chips row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val statusItems = listOf(
                    OrderStatus.QUEUED to R.string.order_status_queued,
                    OrderStatus.PRINTING to R.string.order_status_printing,
                    OrderStatus.READY to R.string.order_status_ready,
                    OrderStatus.COMPLETED to R.string.order_status_completed,
                )
                statusItems.forEach { (itemStatus, labelRes) ->
                    FilterChip(
                        selected = status == itemStatus,
                        onClick = { onStatusChange(itemStatus) },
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
                            .testTag("order_status_${order.id}_${itemStatus.storageKey.lowercase()}"),
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

            // Ready progress ("X из Y шт. готово")
            val ready = order.safeReadyQuantity
            val total = order.safeQuantity
            val progress = (ready.toFloat() / total.toFloat()).coerceIn(0f, 1f)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.label_order_ready_progress, ready, total),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (ready >= total) workshopColors.profitText else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!isCompleted) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onDecreaseReady,
                                enabled = ready > 0,
                                modifier = Modifier.testTag("order_ready_minus_${order.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = stringResource(R.string.cd_decrease_qty),
                                )
                            }
                            Text(
                                text = "$ready/$total",
                                style = MetricNumberStyle.copy(fontSize = 13.sp),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            IconButton(
                                onClick = onIncreaseReady,
                                enabled = ready < total,
                                modifier = Modifier.testTag("order_ready_plus_${order.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = stringResource(R.string.cd_increase_qty),
                                )
                            }
                        }
                    }
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                )
            }

            if (!isCompleted) {
                // Separate row for ordered quantity stepper so nothing clips on narrow screens
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.label_order_qty),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        IconButton(
                            onClick = onDecreaseQty,
                            enabled = order.safeQuantity > 1,
                            modifier = Modifier.testTag("order_qty_minus_${order.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = stringResource(R.string.cd_decrease_qty),
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text(
                                text = Formatters.formatUnitCount(order.safeQuantity),
                                style = MetricNumberStyle.copy(fontSize = 14.sp),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("order_qty_value_${order.id}"),
                            )
                        }
                        IconButton(
                            onClick = onIncreaseQty,
                            modifier = Modifier.testTag("order_qty_plus_${order.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.cd_increase_qty),
                            )
                        }
                    }
                }

                // Full-width primary action button so icon + label never clip
                Button(
                    onClick = onCompleteClick,
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("order_done_button_${order.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_order_done),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyOrdersState() {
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
                    imageVector = Icons.Rounded.EventNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
            }
            Text(
                text = stringResource(R.string.empty_models_orders_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.empty_models_orders_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
