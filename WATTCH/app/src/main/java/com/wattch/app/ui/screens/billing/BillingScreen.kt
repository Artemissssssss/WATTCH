
package com.wattch.app.ui.screens.billing

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wattch.app.data.TenantBillShare
import com.wattch.app.model.BillRecord
import com.wattch.app.model.PaymentStatus
import com.wattch.app.model.displayDate
import com.wattch.app.model.displayName
import com.wattch.app.ui.components.EmptyStateCard
import com.wattch.app.ui.components.EstimateNote
import com.wattch.app.ui.components.ScreenColumn
import com.wattch.app.ui.components.WattchCard
import com.wattch.app.ui.components.pressScale
import com.wattch.app.ui.components.rememberCountUp
import com.wattch.app.util.toKwh
import com.wattch.app.util.toPeso
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun BillingScreen(
    onOpenBill: (String) -> Unit,
    onOpenAppliances: () -> Unit,
    viewModel: BillingViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var confirmPaidId by remember {
        mutableStateOf<String?>(null)
    }

    var editingCharges by remember {
        mutableStateOf(false)
    }

    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ScreenColumn(
            title = "Billing",
            subtitle = state.location
        ) {
            val current = state.current

            if (current != null) {
                BillingCurrentBillCard(
                    bill = current,
                    today = state.today,
                    onMarkPaid = {
                        if (!current.isPaid) {
                            confirmPaidId = current.id
                        }
                    }
                )
            } else {
                BillingNoCurrentBillCard(
                    onOpenAppliances = onOpenAppliances
                )
            }

            SharedRoomBillingSection(
                state = state
            )

            BillingPaymentStatusSection(
                state = state,
                onSelect = viewModel::selectFilter
            )

            if (current != null) {
                BillingSectionHeading(
                    title = "Room Bill Breakdown",
                    action = "Add charges",
                    onAction = {
                        editingCharges = true
                    }
                )

                BillingBreakdownCard(current)
            }

            BillingSectionHeading(title = "Room Bill History")

            BillingHistorySection(
                state = state,
                onOpen = onOpenBill,
                onAddSample = viewModel::addSampleBills,
                onOpenAppliances = onOpenAppliances
            )

            EstimateNote()
        }
    }

    confirmPaidId?.let { id ->
        val bill = state.billFor(id)

        if (bill == null) {
            confirmPaidId = null
        } else {
            ConfirmPaidDialog(
                bill = bill,
                onConfirm = {
                    viewModel.markPaid(id)
                    confirmPaidId = null
                },
                onDismiss = {
                    confirmPaidId = null
                }
            )
        }
    }

    if (editingCharges) {
        OtherChargesDialog(
            initial = state.otherCharges,
            onSave = {
                viewModel.saveOtherCharges(it)
                editingCharges = false
            },
            onDismiss = {
                editingCharges = false
            }
        )
    }
}

/* ---------------------------------------------------------
   COLLAPSIBLE CONTAINER
--------------------------------------------------------- */

@Composable
private fun CollapsibleBillingSection(
    title: String,
    subtitle: String? = null,
    initiallyExpanded: Boolean = false,
    trailingContent: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    var expanded by remember {
        mutableStateOf(initiallyExpanded)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                1.dp,
                MaterialTheme.colorScheme.outline,
                RoundedCornerShape(18.dp)
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable {
                    expanded = !expanded
                }
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )

                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (trailingContent != null) {
                trailingContent()
                Spacer(modifier = Modifier.size(8.dp))
            }

            Icon(
                imageVector = if (expanded) {
                    Icons.Default.ExpandLess
                } else {
                    Icons.Default.ExpandMore
                },
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = MaterialTheme.colorScheme.primary
            )
        }

        if (expanded) {
            androidx.compose.material3.HorizontalDivider(
                color = MaterialTheme.colorScheme.outline
            )

            content()
        }
    }
}

/* ---------------------------------------------------------
   CURRENT ROOM BILL
--------------------------------------------------------- */

@Composable
private fun BillingCurrentBillCard(
    bill: BillRecord,
    today: LocalDate,
    onMarkPaid: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val status = bill.statusOn(today)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 14.dp,
                shape = RoundedCornerShape(28.dp),
                ambientColor = Color(0x3026502E),
                spotColor = Color(0x3026502E)
            )
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF2A6B42),
                        primary,
                        Color(0xFF0F3D23)
                    )
                )
            )
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "ROOM BILL ESTIMATE",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.76f),
                fontWeight = FontWeight.SemiBold
            )

            BillingHeroStatus(status)
        }

        Text(
            text = bill.total.toPeso(),
            style = MaterialTheme.typography.headlineLarge,
            color = tertiary,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = bill.month.displayName(),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.92f)
            )

            Text(
                text = "Due ${bill.dueDate.displayDate()}",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.72f)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    if (bill.isPaid) Color.White.copy(alpha = 0.16f)
                    else Color(0xFFE3F1E1)
                )
                .clickable(
                    enabled = !bill.isPaid,
                    onClick = onMarkPaid
                )
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = if (bill.isPaid) Color.White else primary,
                modifier = Modifier.size(19.dp)
            )

            Spacer(modifier = Modifier.size(8.dp))

            Text(
                text = if (bill.isPaid) "Payment recorded" else "Mark as paid",
                style = MaterialTheme.typography.labelLarge,
                color = if (bill.isPaid) Color.White else primary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun BillingHeroStatus(status: PaymentStatus) {
    val statusColor = status.billingStatusColor()

    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.96f))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .background(statusColor, CircleShape)
        )

        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            color = statusColor,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/* ---------------------------------------------------------
   PERSONAL CONTRIBUTION
--------------------------------------------------------- */

@Composable
private fun SharedRoomBillingSection(
    state: BillingUiState
) {
    val roomBill = state.roomBill
    val myShare = state.myTenantShare

    CollapsibleBillingSection(
        title = "Personal Contribution",
        subtitle = when {
            roomBill == null -> "No dorm bill available"
            state.isRoomAdmin -> "${roomBill.month.displayName()} · Tenant contributions"
            else -> "${roomBill.month.displayName()} · Your dorm share"
        },
        trailingContent = {
            when {
                roomBill == null -> Unit

                state.isRoomAdmin -> {
                    Text(
                        text = roomBill.totalAmount.toPeso(),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }

                myShare != null -> {
                    Text(
                        text = myShare.totalShare.toPeso(),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    ) {
        if (roomBill == null) {
            Text(
                text = "No dorm bill has been saved for this month.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@CollapsibleBillingSection
        }

        if (state.isRoomAdmin) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Dorm bill total",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = roomBill.totalAmount.toPeso(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.ExtraBold
                )

                Text(
                    text = "Tenant contributions",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )

                val visibleShares = state.visibleTenantShares

                if (visibleShares.isEmpty()) {
                    Text(
                        text = "No tenant contributions available.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    visibleShares.forEach { tenant ->
                        TenantShareRow(tenant)
                    }
                }
            }
        } else {
            if (myShare == null) {
                Text(
                    text = "Your contribution is not available yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "YOUR DORM CONTRIBUTION",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )

                        Text(
                            text = myShare.totalShare.toPeso(),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    androidx.compose.material3.HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline
                    )

                    Text(
                        text = "Your Share Breakdown",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )

                    BillingBreakdownRow(
                        label = "Room electricity",
                        description = "Based on daily attendance",
                        value = myShare.usageBasedShare.toPeso()
                    )

                    BillingBreakdownRow(
                        label = "Common-area electricity",
                        description = "Equal share among building tenants",
                        value = myShare.commonAreaShare.toPeso()
                    )

                    BillingBreakdownRow(
                        label = "Fixed charges",
                        description = "Equal share among building tenants",
                        value = myShare.fixedChargeShare.toPeso()
                    )

                    androidx.compose.material3.HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Total contribution",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = myShare.totalShare.toPeso(),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

/* ---------------------------------------------------------
   TENANT CONTRIBUTION ROW
--------------------------------------------------------- */

@Composable
private fun TenantShareRow(tenant: TenantBillShare) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = tenant.tenantName,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )

        BillingBreakdownRow(
            label = "Room electricity",
            description = "${tenant.presentDays} attendance days",
            value = tenant.usageBasedShare.toPeso()
        )

        BillingBreakdownRow(
            label = "Common-area electricity",
            description = "Equal building share",
            value = tenant.commonAreaShare.toPeso()
        )

        BillingBreakdownRow(
            label = "Fixed charges",
            description = "Equal building share",
            value = tenant.fixedChargeShare.toPeso()
        )

        androidx.compose.material3.HorizontalDivider(
            color = MaterialTheme.colorScheme.outline
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Total contribution",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = tenant.totalShare.toPeso(),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

/* ---------------------------------------------------------
   PAYMENT STATUS
--------------------------------------------------------- */

@Composable
private fun BillingPaymentStatusSection(
    state: BillingUiState,
    onSelect: (BillFilter) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BillingSectionTitle(
                title = "Room Bill Status",
                modifier = Modifier.weight(1f)
            )

            if (state.outstandingTotal > 0.0) {
                Text(
                    text = "${state.outstandingTotal.toPeso()} unpaid",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            listOf(
                BillFilter.PENDING,
                BillFilter.OVERDUE,
                BillFilter.PAID
            ).forEach { filter ->
                val status = filter.status ?: PaymentStatus.PENDING

                BillingStatusTile(
                    label = status.label,
                    count = state.countFor(filter),
                    color = status.billingStatusColor(),
                    selected = state.filter == filter,
                    onClick = { onSelect(filter) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun BillingSectionTitle(
    title: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 4.dp, height = 17.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.secondary)
        )

        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun BillingStatusTile(
    label: String,
    count: Int,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember {
        MutableInteractionSource()
    }

    val shape = RoundedCornerShape(16.dp)

    val displayedCount = rememberCountUp(
        count.toDouble(),
        700
    ).toInt()

    val backgroundColor = if (selected) {
        MaterialTheme.colorScheme.tertiaryContainer
    } else {
        MaterialTheme.colorScheme.surface
    }

    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outline
    }

    Column(
        modifier = modifier
            .pressScale(interactionSource)
            .shadow(
                elevation = if (selected) 0.dp else 3.dp,
                shape = shape,
                ambientColor = Color(0x1426502E),
                spotColor = Color(0x1426502E)
            )
            .clip(shape)
            .background(backgroundColor)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = borderColor,
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(color, CircleShape)
            )

            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        Text(
            text = displayedCount.toString(),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )
    }
}

/* ---------------------------------------------------------
   SECTION HEADINGS
--------------------------------------------------------- */

@Composable
private fun BillingSectionHeading(
    title: String,
    action: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BillingSectionTitle(
            title = title,
            modifier = Modifier.weight(1f)
        )

        if (action != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(
                    text = action,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

/* ---------------------------------------------------------
   ROOM BILL BREAKDOWN
--------------------------------------------------------- */

@Composable
private fun BillingBreakdownCard(
    bill: BillRecord
) {
    CollapsibleBillingSection(
        title = "Bill details",
        subtitle = "Energy estimate and other charges"
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            BillingBreakdownRow(
                label = "Energy estimate",
                description = bill.kwh.toKwh(),
                value = bill.electricityCost.toPeso()
            )

            if (bill.otherCharges.isNotEmpty()) {
                bill.otherCharges.forEach { charge ->
                    BillingBreakdownRow(
                        label = charge.label,
                        description = "Additional charge",
                        value = charge.amount.toPeso()
                    )
                }
            } else {
                BillingBreakdownRow(
                    label = "Other charges",
                    description = "No additional charges",
                    value = "₱0.00"
                )
            }

            androidx.compose.material3.HorizontalDivider(
                color = MaterialTheme.colorScheme.outline
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total due",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = bill.total.toPeso(),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/* ---------------------------------------------------------
   BREAKDOWN ROW
--------------------------------------------------------- */

@Composable
private fun BillingBreakdownRow(
    label: String,
    description: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.size(12.dp))

        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End
        )
    }
}

/* ---------------------------------------------------------
   ROOM BILL HISTORY
--------------------------------------------------------- */

@Composable
private fun BillingHistorySection(
    state: BillingUiState,
    onOpen: (String) -> Unit,
    onAddSample: () -> Unit,
    onOpenAppliances: () -> Unit
) {
    val bills = state.visibleBills

    if (state.allBills.isEmpty()) {
        WattchCard {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "No room bills saved",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Your room electricity estimates will appear here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onOpenAppliances) {
                        Text(
                            text = "Add appliances",
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    TextButton(onClick = onAddSample) {
                        Text(
                            text = "Load sample bills",
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        return
    }

    if (bills.isEmpty()) {
        EmptyStateCard(
            icon = Icons.Default.CheckCircle,
            title = "No ${state.filter.label.lowercase()} bills",
            message = "Bills with this status will appear here."
        )

        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        bills.forEach { bill ->
            BillingHistoryCard(
                bill = bill,
                today = state.today,
                onClick = { onOpen(bill.id) }
            )
        }
    }
}

@Composable
private fun BillingHistoryCard(
    bill: BillRecord,
    today: LocalDate,
    onClick: () -> Unit
) {
    val status = bill.statusOn(today)
    val isCurrent = bill.month == YearMonth.from(today)

    val borderColor = if (status == PaymentStatus.OVERDUE) {
        Color(0xFFE9C7C4)
    } else {
        MaterialTheme.colorScheme.outline
    }

    val interactionSource = remember {
        MutableInteractionSource()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interactionSource)
            .shadow(
                elevation = 3.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = Color(0x1026502E),
                spotColor = Color(0x1026502E)
            )
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = bill.month.displayName(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = if (isCurrent) {
                        "This month · ${bill.kwh.toKwh()}"
                    } else {
                        "${bill.periodText()} · ${bill.kwh.toKwh()}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.size(10.dp))

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = bill.total.toPeso(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )

                BillingHistoryStatus(status)
            }
        }
    }
}

@Composable
private fun BillingHistoryStatus(status: PaymentStatus) {
    val color = status.billingStatusColor()

    val background = when (status) {
        PaymentStatus.PAID -> Color(0xFFE3F1E1)
        PaymentStatus.PENDING -> Color(0xFFFFF1D9)
        PaymentStatus.OVERDUE -> Color(0xFFC0392B)
    }

    val textColor = if (status == PaymentStatus.OVERDUE) {
        Color.White
    } else {
        color
    }

    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(background)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (status != PaymentStatus.OVERDUE) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(color, CircleShape)
            )
        }

        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

/* ---------------------------------------------------------
   EMPTY CURRENT ROOM BILL
--------------------------------------------------------- */

@Composable
private fun BillingNoCurrentBillCard(
    onOpenAppliances: () -> Unit
) {
    WattchCard {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "No room estimate this month",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Add appliances to estimate room electricity.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(4.dp))

            androidx.compose.material3.Button(
                onClick = onOpenAppliances,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Add appliances")
            }
        }
    }
}

/* ---------------------------------------------------------
   STATUS COLORS
--------------------------------------------------------- */

private fun PaymentStatus.billingStatusColor(): Color {
    return when (this) {
        PaymentStatus.PAID -> Color(0xFF2E8B34)
        PaymentStatus.PENDING -> Color(0xFFB26A00)
        PaymentStatus.OVERDUE -> Color(0xFFC0392B)
    }
}
