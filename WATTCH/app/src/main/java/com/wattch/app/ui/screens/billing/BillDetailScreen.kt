
package com.wattch.app.ui.screens.billing

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wattch.app.model.PaymentStatus
import com.wattch.app.model.displayName
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

// ---------------------------------------------------------
// BILL DETAIL COLORS
// ---------------------------------------------------------

private val BillBackground = Color(0xFFF4F7F4)
private val BillSurface = Color(0xFFFFFFFF)

private val BillPrimary = Color(0xFF16502E)
private val BillPrimaryDeep = Color(0xFF0F3D23)
private val BillPrimaryLift = Color(0xFF2A6B42)

private val BillSecondary = Color(0xFF2E8B34)
private val BillTertiary = Color(0xFFA6D99B)
private val BillTertiaryContainer = Color(0xFFE3F1E1)

private val BillTextSecondary = Color(0xFF5B6B61)
private val BillOutline = Color(0xFFE1E8E2)

private val BillPaid = Color(0xFF2E8B34)
private val BillPending = Color(0xFFB26A00)
private val BillOverdue = Color(0xFFC0392B)

// ---------------------------------------------------------
// BILL DETAIL SCREEN
// ---------------------------------------------------------

@Composable
fun BillDetailScreen(
    billId: String,
    onBack: () -> Unit,
    viewModel: BillingViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var confirmPaid by remember {
        mutableStateOf(false)
    }

    val bill = state.billFor(billId)

    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        BillTertiaryContainer.copy(alpha = 0.8f),
                        BillBackground,
                        BillBackground
                    )
                )
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 430.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = 20.dp,
                    vertical = 20.dp
                )
                .padding(bottom = 8.dp)
        ) {

            // HEADER

            BillDetailHeader(
                month = bill?.month?.displayName() ?: "Bill",
                onBack = onBack
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (bill == null) {

                Text(
                    text = "This bill could not be found.",
                    color = BillTextSecondary,
                    fontSize = 14.sp,
                    lineHeight = 21.sp
                )

            } else {

                val status = bill.statusOn(state.today)

                // ESTIMATED BILL CARD

                BillSummaryCard(
                    amount = bill.total,
                    kwh = bill.kwh,
                    dueDate = bill.dueDate.format(
                        DateTimeFormatter.ofPattern(
                            "MMM d, yyyy",
                            Locale.US
                        )
                    ),
                    status = status,
                    onPaymentClick = {
                        if (status == PaymentStatus.PAID) {
                            viewModel.undoPaid(bill.id)
                        } else {
                            confirmPaid = true
                        }
                    }
                )

                Spacer(modifier = Modifier.height(16.dp))

                // BILL BREAKDOWN

                BillBreakdownSection(
                    kwh = bill.kwh,
                    ratePerKwh = bill.ratePerKwh,
                    electricityCost = bill.electricityCost,
                    otherCharges = bill.otherChargesTotal,
                    total = bill.total
                )

                Spacer(modifier = Modifier.height(16.dp))

                // SNAPSHOT AND ESTIMATE NOTE

                Column(
                    modifier = Modifier.padding(
                        horizontal = 4.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {

                    if (
                        bill.month != YearMonth.from(state.today) ||
                        bill.isPaid
                    ) {
                        Text(
                            text = "Saved as it was at month close.",
                            color = BillTextSecondary,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = BillPrimary,
                            modifier = Modifier.size(18.dp)
                        )

                        Text(
                            text = "Estimates, not meter readings",
                            color = BillTextSecondary,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    }
                }
            }
        }
    }

    // PAYMENT CONFIRMATION

    if (confirmPaid && bill != null) {
        AlertDialog(
            onDismissRequest = {
                confirmPaid = false
            },
            title = {
                Text(
                    text = "Mark bill as paid",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to mark the ${bill.month.displayName()} bill as paid?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.markPaid(bill.id)
                        confirmPaid = false
                    }
                ) {
                    Text("Mark as paid")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        confirmPaid = false
                    }
                ) {
                    Text("Cancel")
                }
            },
            containerColor = BillSurface,
            shape = RoundedCornerShape(24.dp)
        )
    }
}

// ---------------------------------------------------------
// HEADER
// ---------------------------------------------------------

@Composable
private fun BillDetailHeader(
    month: String,
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .shadow(
                    elevation = 2.dp,
                    shape = CircleShape
                )
                .clip(CircleShape)
                .background(BillSurface)
                .clickable(role = Role.Button, onClickLabel = "Back to billing", onClick = onBack),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back to billing",
                tint = BillPrimary,
                modifier = Modifier.size(20.dp)
            )
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Bill details",
                color = BillTextSecondary,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Medium
            )

            Text(
                text = month,
                color = BillPrimary,
                fontSize = 28.sp,
                lineHeight = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )

            Box(
                modifier = Modifier
                    .width(32.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(BillSecondary)
            )
        }
    }
}

// ---------------------------------------------------------
// FOREST SUMMARY CARD
// ---------------------------------------------------------

@Composable
private fun BillSummaryCard(
    amount: Double,
    kwh: Double,
    dueDate: String,
    status: PaymentStatus,
    onPaymentClick: () -> Unit
) {
    val statusColor = when (status) {
        PaymentStatus.PAID -> BillPaid
        PaymentStatus.PENDING -> BillPending
        PaymentStatus.OVERDUE -> BillOverdue
    }

    val buttonText = when (status) {
        PaymentStatus.PAID -> "Undo payment"
        PaymentStatus.PENDING,
        PaymentStatus.OVERDUE -> "Mark as paid"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 14.dp,
                shape = RoundedCornerShape(28.dp),
                ambientColor = BillPrimary.copy(alpha = 0.18f),
                spotColor = BillPrimary.copy(alpha = 0.18f)
            )
            .clip(RoundedCornerShape(28.dp))
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        BillPrimaryLift,
                        BillPrimary,
                        BillPrimaryDeep
                    )
                )
            )
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        // CARD HEADER

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Estimated bill",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 15.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.SemiBold
            )

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(statusColor)
                    .padding(
                        horizontal = 12.dp,
                        vertical = 6.dp
                    )
            ) {
                Text(
                    text = status.label,
                    color = Color.White,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // AMOUNT AND BILL INFORMATION

        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = amount.toPeso(),
                color = BillTertiary,
                fontSize = 32.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Text(
                text = "${kwh.toKwh()} · Due $dueDate",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }

        // PAYMENT BUTTON

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(CircleShape)
                .background(BillTertiary)
                .clickable(onClick = onPaymentClick),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = BillPrimary,
                    modifier = Modifier.size(18.dp)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = buttonText,
                    color = BillPrimary,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

// ---------------------------------------------------------
// BILL BREAKDOWN SECTION
// ---------------------------------------------------------

@Composable
private fun BillBreakdownSection(
    kwh: Double,
    ratePerKwh: Double,
    electricityCost: Double,
    otherCharges: Double,
    total: Double
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        // SECTION TITLE

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(16.dp)
                    .clip(CircleShape)
                    .background(BillSecondary)
            )

            Text(
                text = "Bill breakdown",
                color = BillPrimary,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        // BREAKDOWN CARD

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 8.dp,
                    shape = RoundedCornerShape(28.dp),
                    ambientColor = BillPrimary.copy(alpha = 0.06f),
                    spotColor = BillPrimary.copy(alpha = 0.06f)
                )
                .clip(RoundedCornerShape(28.dp))
                .background(BillSurface)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BillBreakdownRow(
                label = "Energy usage",
                value = kwh.toKwh()
            )

            BillBreakdownRow(
                label = "Electricity rate",
                value = "${ratePerKwh.toPeso()} / kWh"
            )

            BillBreakdownRow(
                label = "Energy subtotal",
                value = electricityCost.toPeso()
            )

            BillBreakdownRow(
                label = "Other charges",
                value = otherCharges.toPeso()
            )

            // DIVIDER

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(BillOutline)
            )

            // TOTAL

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total due",
                    color = BillPrimary,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = total.toPeso(),
                    color = BillPrimary,
                    fontSize = 20.sp,
                    lineHeight = 26.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End
                )
            }
        }
    }
}

// ---------------------------------------------------------
// BREAKDOWN ROW
// ---------------------------------------------------------

@Composable
private fun BillBreakdownRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = BillTextSecondary,
            fontSize = 14.sp,
            lineHeight = 21.sp,
            fontWeight = FontWeight.Normal,
            modifier = Modifier.weight(1f)
        )

        Spacer(modifier = Modifier.width(12.dp))

        Text(
            text = value,
            color = BillPrimary,
            fontSize = 14.sp,
            lineHeight = 21.sp,
            fontWeight = FontWeight.Normal,
            textAlign = TextAlign.End
        )
    }
}

// ---------------------------------------------------------
// FORMATTING
// ---------------------------------------------------------

private fun Double.toPeso(): String {
    return String.format(
        Locale.US,
        "₱%,.2f",
        this
    )
}

private fun Double.toKwh(): String {
    return String.format(
        Locale.US,
        "%.1f kWh",
        this
    )
}
