package com.wattch.app.ui.screens.billing

import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight

import com.wattch.app.ui.components.pressScale
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.wattch.app.model.BillRecord
import com.wattch.app.model.MAX_OTHER_CHARGES
import com.wattch.app.model.OtherCharge
import com.wattch.app.model.PaymentStatus
import com.wattch.app.model.displayDate
import com.wattch.app.model.displayName
import com.wattch.app.model.parseChargeAmount
import com.wattch.app.ui.components.PrimaryButton
import com.wattch.app.ui.components.StatusChip
import com.wattch.app.ui.components.WattchCard
import com.wattch.app.ui.components.WattchTextField
import com.wattch.app.ui.theme.StatusOverdue
import com.wattch.app.ui.theme.StatusPaid
import com.wattch.app.ui.theme.StatusPending
import com.wattch.app.util.toKwh
import com.wattch.app.util.toKwhPrecise
import com.wattch.app.util.toPeso
import java.time.LocalDate
import java.time.YearMonth

fun PaymentStatus.color(): Color = when (this) {
    PaymentStatus.PAID -> StatusPaid
    PaymentStatus.PENDING -> StatusPending
    PaymentStatus.OVERDUE -> StatusOverdue
}

@Composable
fun BillStatusChip(status: PaymentStatus, modifier: Modifier = Modifier) {
    val c = status.color()
    Row(
        modifier
            .background(c.copy(alpha = 0.12f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(6.dp).background(c, androidx.compose.foundation.shape.CircleShape))
        Spacer(Modifier.size(6.dp))
        Text(status.label, style = MaterialTheme.typography.labelMedium, color = c, maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    }
}

/** One-line status explanation: due date, or the payment date once paid. */
fun BillRecord.statusLine(today: LocalDate): String = when (statusOn(today)) {
    PaymentStatus.PAID -> "Paid on ${paidDate!!.displayDate()}"
    PaymentStatus.PENDING -> "Due ${dueDate.displayDate()}"
    PaymentStatus.OVERDUE -> "Was due ${dueDate.displayDate()}"
}

fun BillRecord.periodText(): String = "${periodStart.displayDate()} – ${periodEnd.displayDate()}"

@Composable
private fun LabelValue(label: String, value: String, onDark: Boolean = false) {
    val muted = if (onDark) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f) else MaterialTheme.colorScheme.onSurfaceVariant
    val strong = if (onDark) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = muted, modifier = Modifier.weight(1f))
        Spacer(Modifier.size(12.dp))
        Text(value, style = MaterialTheme.typography.bodySmall, color = strong)
    }
}

/** The headline billing card: amount, status, and a tidy details panel. */
@Composable
fun BillSummaryCard(bill: BillRecord, today: LocalDate, heading: String) {
    val status = bill.statusOn(today)
    val soft = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.72f)
    WattchCard(containerColor = MaterialTheme.colorScheme.primary) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(heading.uppercase(), style = MaterialTheme.typography.labelSmall, color = soft, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            // White pill keeps the status colour readable on the dark card.
            Box(Modifier.background(Color.White, RoundedCornerShape(50))) { BillStatusChip(status) }
        }
        Spacer(Modifier.height(12.dp))
        Text(bill.total.toPeso(), style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.tertiary, maxLines = 1)
        Text(bill.month.displayName(), style = MaterialTheme.typography.bodyMedium, color = soft)
        Spacer(Modifier.height(16.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 4.dp)
        ) {
            SummaryRow("Consumption", bill.kwh.toKwh())
            SummaryDivider()
            SummaryRow("Rate", "${bill.ratePerKwh.toPeso()} / kWh")
            SummaryDivider()
            SummaryRow("Period", bill.periodText())
            SummaryDivider()
            SummaryRow("Payment", bill.statusLine(today), emphasize = true)
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String, emphasize: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.72f), maxLines = 1, softWrap = false)
        Spacer(Modifier.size(12.dp))
        Text(
            value,
            style = if (emphasize) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium,
            color = if (emphasize) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onPrimary,
            textAlign = androidx.compose.ui.text.style.TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SummaryDivider() = HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

/**
 * Per-appliance costs, total consumption and cost, other charges and the final amount.
 * Reads only from the saved [bill], so an old bill always shows what it was when saved.
 */
@Composable
fun BillBreakdownCard(bill: BillRecord, modifier: Modifier = Modifier) {
    WattchCard(modifier) {
        if (bill.items.isEmpty()) {
            Text("No appliances were included in this bill.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        bill.items.forEachIndexed { i, item ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(item.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                    Text(item.kwh.toKwhPrecise(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(item.cost.toPeso(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            }
            if (i < bill.items.lastIndex) {
                HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outline)
            }
        }

        if (bill.items.isNotEmpty()) HorizontalDivider(Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outline)
        LabelValue("Total estimated consumption", bill.kwh.toKwh())
        LabelValue("Rate", "${bill.ratePerKwh.toPeso()} per kWh")
        LabelValue("Total estimated electricity cost", bill.electricityCost.toPeso())

        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outline)
        if (bill.otherCharges.isEmpty()) {
            LabelValue("Other charges", "None")
        } else {
            bill.otherCharges.forEach { LabelValue(it.label, it.amount.toPeso()) }
            LabelValue("Other charges total", bill.otherChargesTotal.toPeso())
        }

        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outline)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Final estimated amount", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
            Text(bill.total.toPeso(), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
}

/** A row in the billing history: month and amount on top, status and actions below. */
@Composable
fun BillHistoryCard(
    bill: BillRecord,
    today: LocalDate,
    onOpen: () -> Unit,
    onMarkPaid: () -> Unit
) {
    val status = bill.statusOn(today)
    val isCurrent = bill.month == YearMonth.from(today)
    val source = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    WattchCard(
        Modifier
            .pressScale(source)
            .clip(RoundedCornerShape(24.dp))
            .clickable(interactionSource = source, indication = androidx.compose.material3.ripple(), onClick = onOpen)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(bill.month.displayName(), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                }
                Text(if (isCurrent) "This month" else bill.periodText(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
            Spacer(Modifier.size(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(bill.total.toPeso(), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, maxLines = 1, softWrap = false)
                Spacer(Modifier.height(6.dp))
                BillStatusChip(status)
            }
        }
        HorizontalDivider(Modifier.padding(top = 12.dp), color = MaterialTheme.colorScheme.outline)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(bill.statusLine(today), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (!bill.isPaid) {
                TextButton(onClick = onMarkPaid) { Text("Mark paid", color = MaterialTheme.colorScheme.secondary, maxLines = 1, softWrap = false) }
            }
            androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Details", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun PrototypePaymentNote() {
    Text(
        "Prototype: no real payment.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** Payment actions for one bill: mark as paid, or undo it. */
@Composable
fun PaymentActions(bill: BillRecord, onMarkPaid: () -> Unit, onUndo: () -> Unit) {
    if (bill.isPaid) {
        OutlinedButton(onClick = onUndo, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(50)) {
            Text("Undo payment", color = MaterialTheme.colorScheme.primary)
        }
    } else {
        PrimaryButton(text = "Mark as paid", onClick = onMarkPaid)
    }
    Spacer(Modifier.height(6.dp))
    PrototypePaymentNote()
}

@Composable
fun ConfirmPaidDialog(bill: BillRecord, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Mark as paid?", color = MaterialTheme.colorScheme.primary) },
        text = {
            Text(
                "${bill.month.displayName()} · ${bill.total.toPeso()}\n\n" +
                    "This records today (${LocalDate.now().displayDate()}) as the payment date. " +
                    "Prototype: no real payment.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Mark as paid", color = MaterialTheme.colorScheme.secondary) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
    )
}

private class ChargeRow(label: String, amount: String) {
    var label by mutableStateOf(label)
    var amount by mutableStateOf(amount)
}

/** Edit the extra charges (fees, adjustments) added on top of the electricity cost. */
@Composable
fun OtherChargesDialog(
    initial: List<OtherCharge>,
    onSave: (List<OtherCharge>) -> Unit,
    onDismiss: () -> Unit
) {
    val rows = remember {
        mutableStateListOf<ChargeRow>().also { list ->
            initial.forEach { list.add(ChargeRow(it.label, it.amount.toString().removeSuffix(".0"))) }
        }
    }
    var error by remember { mutableStateOf<String?>(null) }

    fun trySave() {
        val result = mutableListOf<OtherCharge>()
        for (row in rows) {
            val label = row.label.trim()
            val amountText = row.amount.trim()
            if (label.isEmpty() && amountText.isEmpty()) continue // ignore untouched rows
            if (label.isEmpty()) { error = "Give each charge a name."; return }
            val amount = parseChargeAmount(amountText)
            if (amount == null) { error = "Enter a valid amount for \"$label\" (0 or more)."; return }
            result.add(OtherCharge(label.take(40), amount))
        }
        onSave(result)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Other charges", color = MaterialTheme.colorScheme.primary) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Extra fees added to your bill.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (rows.isEmpty()) {
                    Text("No other charges.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                rows.forEachIndexed { index, row ->
                    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            WattchTextField(
                                value = row.label,
                                onValueChange = { row.label = it; error = null },
                                label = "Name",
                                capitalization = KeyboardCapitalization.Sentences
                            )
                            WattchTextField(
                                value = row.amount,
                                onValueChange = { row.amount = it; error = null },
                                label = "Amount (₱)",
                                keyboardType = KeyboardType.Decimal
                            )
                        }
                        IconButton(onClick = { rows.removeAt(index); error = null }) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove charge", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                    if (index < rows.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                }
                if (rows.size < MAX_OTHER_CHARGES) {
                    OutlinedButton(onClick = { rows.add(ChargeRow("", "")); error = null }, shape = RoundedCornerShape(50)) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("  Add charge", color = MaterialTheme.colorScheme.primary)
                    }
                }
                error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = StatusOverdue) }
            }
        },
        confirmButton = { TextButton(onClick = { trySave() }) { Text("Save", color = MaterialTheme.colorScheme.secondary) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
    )
}
