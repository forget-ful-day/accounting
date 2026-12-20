package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.ui.theme.MetricNumberStyle
import com.example.ui.theme.SloyThemeExtras
import com.example.util.Formatters
import java.util.concurrent.TimeUnit

@Composable
fun OrdersScreen(
    uiState: MainUiState,
    onUpdateOrderQuantity: (PrintRecordEntity, Int) -> Unit,
    onCompleteOrderClick: (PrintRecordEntity) -> Unit,
    onEditOrderClick: (PrintRecordEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val orders = uiState.activeOrders
    val settings = uiState.settings
    val totalUnits = orders.sumOf { it.safeQuantity }
    val totalPrepayments = orders.sumOf { it.prepayment }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("orders_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header") {
                Column(modifier = Modifier.padding(top = 4.dp)) {
                    Text(
                        text = stringResource(R.string.screen_orders_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = stringResource(R.string.screen_orders_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (orders.isNotEmpty()) {
                item(key = "orders_hero") {
                    OrdersSummaryCard(
                        orderCount = orders.size,
                        totalUnits = totalUnits,
                        totalPrepayments = totalPrepayments,
                        settings = settings,
                    )
                }
            }

            if (orders.isEmpty()) {
                item(key = "empty_orders") {
                    EmptyOrdersState()
                }
            } else {
                items(
                    items = orders,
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
                        onCompleteClick = { onCompleteOrderClick(order) },
                        onHeaderClick = { onEditOrderClick(order) },
                    )
                }
            }

            item(key = "bottom_spacer") {
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun OrdersSummaryCard(
    orderCount: Int,
    totalUnits: Int,
    totalPrepayments: Double,
    settings: AppSettings,
) {
    val workshopColors = SloyThemeExtras.colors
    val gradient = Brush.linearGradient(
        colors = listOf(workshopColors.heroStart, workshopColors.heroEnd),
    )
    val heroText = Color(0xFFF7F5F2)
    val heroMuted = Color(0xFFB8BFC7)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(gradient)
            .testTag("orders_summary_card"),
    ) {
        Box(
            modifier = Modifier
                .width(5.dp)
                .matchParentSize()
                .background(workshopColors.heroAccent)
                .align(Alignment.CenterStart),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 16.dp, top = 14.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.orders_summary_active),
                    style = MaterialTheme.typography.labelSmall,
                    color = heroMuted,
                )
                Text(
                    text = orderCount.toString(),
                    style = MetricNumberStyle.copy(fontSize = 20.sp),
                    color = heroText,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.orders_summary_units),
                    style = MaterialTheme.typography.labelSmall,
                    color = heroMuted,
                )
                Text(
                    text = totalUnits.toString(),
                    style = MetricNumberStyle.copy(fontSize = 20.sp),
                    color = workshopColors.heroAccent,
                )
            }
            Column(
                modifier = Modifier.weight(1.3f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                horizontalAlignment = Alignment.End,
            ) {
                Text(
                    text = stringResource(R.string.orders_summary_prepayment),
                    style = MaterialTheme.typography.labelSmall,
                    color = heroMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = Formatters.formatMoney(totalPrepayments, settings.currency),
                    style = MetricNumberStyle.copy(fontSize = 16.sp),
                    color = Color(0xFF7BE8AB),
                    maxLines = 1,
                )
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
    onCompleteClick: () -> Unit,
    onHeaderClick: () -> Unit,
) {
    val todayMillis = Formatters.todayLocalStartMillis()
    val dueMillis = order.dueDateMillis
    val daysDiff = dueMillis?.let {
        TimeUnit.MILLISECONDS.toDays(it - todayMillis).toInt()
    }
    val isOverdue = daysDiff != null && daysDiff < 0
    val isUrgent = daysDiff != null && daysDiff in 0..1

    val borderColor = when {
        isOverdue -> MaterialTheme.colorScheme.error.copy(alpha = 0.65f)
        isUrgent -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.65f)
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
            // Tappable header: model name, customer, deadline badge, prepayment badge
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
                            isOverdue -> MaterialTheme.colorScheme.errorContainer
                            isUrgent -> MaterialTheme.colorScheme.tertiaryContainer
                            else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        }
                        val badgeFg = when {
                            isOverdue -> MaterialTheme.colorScheme.onErrorContainer
                            isUrgent -> MaterialTheme.colorScheme.onTertiaryContainer
                            else -> MaterialTheme.colorScheme.onPrimaryContainer
                        }
                        val dateText = Formatters.formatShortDate(dueMillis)
                        val label = when {
                            isOverdue -> stringResource(R.string.label_overdue, dateText)
                            daysDiff == 0 -> stringResource(R.string.label_due_today, dateText)
                            daysDiff == 1 -> stringResource(R.string.label_due_tomorrow, dateText)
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
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = badgeFg,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = badgeFg,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                // Customer + Prepayment row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f),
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

                    if (order.prepayment > 0.0) {
                        Surface(
                            color = SloyThemeExtras.colors.profitContainer,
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
                                    tint = SloyThemeExtras.colors.profitText,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = stringResource(
                                        R.string.label_order_prepayment_chip,
                                        Formatters.formatMoney(order.prepayment, settings.currency),
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SloyThemeExtras.colors.profitText,
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

            // Quantity stepper + Complete button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.label_order_qty),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 4.dp),
                    )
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

                Button(
                    onClick = onCompleteClick,
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("order_done_button_${order.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_order_done),
                        maxLines = 1,
                        softWrap = false,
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
