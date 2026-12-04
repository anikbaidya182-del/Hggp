package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.Order
import com.example.model.OrderStatus
import com.example.model.UiState
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.ProjectTypeChip
import com.example.ui.components.formatBdt
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.ApprovedGreen
import com.example.ui.theme.MonoFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminDashboardScreen(
    ordersState: UiState<List<Order>>,
    isBusy: Boolean,
    onReviewOrder: (Order, OrderStatus, String) -> Unit,
    onDeleteOrder: (Order) -> Unit,
    onCopyTrxId: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf<OrderStatus?>(null) }
    var rejectDialogOrder by remember { mutableStateOf<Order?>(null) }
    var deleteDialogOrder by remember { mutableStateOf<Order?>(null) }
    var rejectReason by remember { mutableStateOf("") }

    if (rejectDialogOrder != null) {
        val target = rejectDialogOrder!!
        AlertDialog(
            onDismissRequest = {
                rejectDialogOrder = null
                rejectReason = ""
            },
            title = { Text("অর্ডার বাতিল করুন") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("“${target.appName}” অর্ডারটি বাতিল করার কারণ লিখুন (ঐচ্ছিক):")
                    OutlinedTextField(
                        value = rejectReason,
                        onValueChange = { if (it.length <= 500) rejectReason = it },
                        placeholder = { Text("যেমন: TrxID মেলেনি") },
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reject_note_input")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onReviewOrder(target, OrderStatus.REJECTED, rejectReason)
                        rejectDialogOrder = null
                        rejectReason = ""
                    },
                    modifier = Modifier.testTag("confirm_reject_button")
                ) {
                    Text("বাতিল নিশ্চিত করুন", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        rejectDialogOrder = null
                        rejectReason = ""
                    }
                ) {
                    Text("ফিরে যান")
                }
            }
        )
    }

    if (deleteDialogOrder != null) {
        val target = deleteDialogOrder!!
        AlertDialog(
            onDismissRequest = { deleteDialogOrder = null },
            title = { Text("অর্ডার স্থায়ীভাবে মুছবেন?") },
            text = { Text("“${target.appName}” (${target.customerEmail}) অর্ডারটি ড্যাশবোর্ড থেকে মুছে ফেলা হবে।") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteOrder(target)
                        deleteDialogOrder = null
                    },
                    modifier = Modifier.testTag("confirm_admin_delete_order_button")
                ) {
                    Text("মুছে ফেলুন", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteDialogOrder = null }) {
                    Text("না")
                }
            }
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        when (ordersState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Text(
                            text = ordersState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            is UiState.Success -> {
                val allOrders = ordersState.data
                val pendingCount = allOrders.count { it.parsedStatus == OrderStatus.PENDING }
                val approvedOrders = allOrders.filter { it.parsedStatus == OrderStatus.APPROVED }
                val approvedRevenue = approvedOrders.sumOf { it.amount }

                val filteredOrders = remember(allOrders, searchQuery, selectedFilter) {
                    allOrders.filter { order ->
                        val matchesStatus = selectedFilter == null || order.parsedStatus == selectedFilter
                        val q = searchQuery.trim()
                        val matchesQuery = q.isEmpty() ||
                            order.appName.contains(q, ignoreCase = true) ||
                            order.customerEmail.contains(q, ignoreCase = true) ||
                            order.trxId.contains(q, ignoreCase = true) ||
                            order.customerName.contains(q, ignoreCase = true)
                        matchesStatus && matchesQuery
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 740.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AdminKpiCard(
                                    label = "মোট অর্ডার",
                                    value = allOrders.size.toString(),
                                    modifier = Modifier.weight(1f)
                                )
                                AdminKpiCard(
                                    label = "অপেক্ষমাণ",
                                    value = pendingCount.toString(),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AdminKpiCard(
                                    label = "অনুমোদিত ✅",
                                    value = approvedOrders.size.toString(),
                                    modifier = Modifier.weight(1f)
                                )
                                AdminKpiCard(
                                    label = "অনুমোদিত আয়",
                                    value = formatBdt(approvedRevenue),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("নাম, Gmail বা TrxID দিয়ে খুঁজুন") },
                            leadingIcon = {
                                Icon(imageVector = Icons.Rounded.Search, contentDescription = null)
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "সার্চ মুছুন"
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_search_input")
                        )
                    }

                    item {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FilterChip(
                                selected = selectedFilter == null,
                                onClick = { selectedFilter = null },
                                label = { Text("সব (${allOrders.size})") },
                                modifier = Modifier.testTag("filter_all")
                            )
                            OrderStatus.entries.forEach { status ->
                                val count = allOrders.count { it.parsedStatus == status }
                                FilterChip(
                                    selected = selectedFilter == status,
                                    onClick = {
                                        selectedFilter = if (selectedFilter == status) null else status
                                    },
                                    label = { Text("${status.labelBn} ($count)") },
                                    modifier = Modifier.testTag("filter_${status.name.lowercase()}")
                                )
                            }
                        }
                    }

                    if (filteredOrders.isEmpty()) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = MaterialTheme.shapes.large,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "এখনো কোনো অর্ডার আসে নাই",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "কাস্টমার অর্ডার দিলেই সাথে সাথে এখানে লাইভ চলে আসবে।",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(filteredOrders, key = { it.id }) { order ->
                            AdminOrderCard(
                                order = order,
                                isBusy = isBusy,
                                onApprove = {
                                    onReviewOrder(order, OrderStatus.APPROVED, "")
                                },
                                onRejectClick = {
                                    rejectDialogOrder = order
                                },
                                onDeleteClick = {
                                    deleteDialogOrder = order
                                },
                                onCopyTrxId = { onCopyTrxId(order.trxId) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminKpiCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        tonalElevation = 1.dp,
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun AdminOrderCard(
    order: Order,
    isBusy: Boolean,
    onApprove: () -> Unit,
    onRejectClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onCopyTrxId: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large,
        tonalElevation = 1.dp,
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_order_card_${order.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Email,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = order.customerEmail,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (order.customerName.isNotBlank()) {
                        Text(
                            text = order.customerName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OrderStatusBadge(status = order.parsedStatus)
                    IconButton(
                        onClick = onDeleteClick,
                        enabled = !isBusy,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("admin_delete_order_button_${order.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "অর্ডার মুছুন",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = order.appName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f, fill = false)
                )
                ProjectTypeChip(projectType = order.parsedProjectType)
            }

            Text(
                text = order.features,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = formatBdt(order.amount),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = formatTimestamp(order.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 10.dp, end = 2.dp)
                    ) {
                        Text(
                            text = "TrxID: ${order.trxId}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                            fontWeight = FontWeight.SemiBold
                        )
                        IconButton(
                            onClick = onCopyTrxId,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "TrxID কপি করুন",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            if (order.adminNote.isNotBlank()) {
                Text(
                    text = "নোট: ${order.adminNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onApprove,
                    enabled = !isBusy && order.parsedStatus != OrderStatus.APPROVED,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ApprovedGreen,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("approve_order_button_${order.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Approve ✅")
                }

                OutlinedButton(
                    onClick = onRejectClick,
                    enabled = !isBusy && order.parsedStatus != OrderStatus.REJECTED,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("reject_order_button_${order.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reject", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
