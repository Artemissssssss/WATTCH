package com.wattch.app.ui.screens.appliances

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wattch.app.model.Appliance
import com.wattch.app.model.ApplianceCategory
import java.text.DecimalFormat
import java.text.NumberFormat
import java.util.Locale

// Colors are unchanged.
private val DetailPrimary = Color(0xFF16502E)
private val DetailPrimaryDeep = Color(0xFF0F3D23)
private val DetailPrimaryLift = Color(0xFF2A6B42)
private val DetailSecondary = Color(0xFF2E8B34)
private val DetailTertiary = Color(0xFFA6D99B)
private val DetailTertiaryContainer = Color(0xFFE3F1E1)
private val DetailBackground = Color(0xFFF4F7F4)
private val DetailSurface = Color.White
private val DetailSurfaceVariant = Color(0xFFE8F0E9)
private val DetailOutline = Color(0xFFE1E8E2)
private val DetailSecondaryText = Color(0xFF5B6B61)
private val DetailOverdue = Color(0xFFC0392B)

private val ContentMaxWidth = 430.dp
private val MinTouchTarget = 48.dp

@Composable
fun ApplianceDetailScreen(
    applianceKey: String,
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    viewModel: AppliancesViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val appliance = state.items.firstOrNull {
        it.key == applianceKey
    }

    var showDeleteDialog by remember {
        mutableStateOf(false)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        DetailTertiaryContainer.copy(alpha = 0.8f),
                        DetailBackground,
                        DetailBackground
                    )
                )
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        if (appliance == null) {
            Column(
                modifier = Modifier
                    .statusBarsPadding()
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Appliance not found",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DetailPrimaryDeep
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier.heightIn48()
                ) {
                    Text("Go back")
                }
            }
        } else {
            ApplianceDetailContent(
                appliance = appliance,
                totalKwh = state.totalKwh,
                rate = state.ratePerKwh,
                onBack = onBack,
                onEdit = {
                    onEdit(appliance.key)
                },
                onDelete = {
                    showDeleteDialog = true
                }
            )
        }
    }

    if (showDeleteDialog && appliance != null) {
        AlertDialog(
            onDismissRequest = {
                showDeleteDialog = false
            },
            containerColor = DetailSurface,
            title = {
                Text(
                    text = "Delete appliance?",
                    color = DetailPrimaryDeep,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to delete ${appliance.name}? This action cannot be undone.",
                    color = DetailSecondaryText
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false

                        viewModel.delete(appliance.key) { removed ->
                            if (removed != null) {
                                onBack()
                            }
                        }
                    }
                ) {
                    Text(
                        text = "Delete",
                        color = DetailOverdue,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                    }
                ) {
                    Text(
                        text = "Cancel",
                        color = DetailSecondaryText
                    )
                }
            }
        )
    }
}

@Composable
private fun ApplianceDetailContent(
    appliance: Appliance,
    totalKwh: Double,
    rate: Double,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val dailyKwh =
        appliance.wattage * appliance.quantity * appliance.hoursPerDay / 1000.0

    val monthlyKwh = appliance.monthlyKwh
    val monthlyCost = appliance.monthlyCost(rate)

    val usageShare = if (totalKwh > 0.0) {
        (monthlyKwh / totalKwh).coerceIn(0.0, 1.0)
    } else {
        0.0
    }

    val percentage = (usageShare * 100).toInt()

    // Fix: was a fixed width(430.dp) + heightIn(min = 884.dp), which clipped or
    // overflowed on narrow/short screens. Now fills the screen up to a max width.
    Column(
        modifier = Modifier
            .widthIn(max = ContentMaxWidth)
            .fillMaxWidth()
            .fillMaxHeight()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 8.dp, bottom = 28.dp)
            .navigationBarsPadding()
    ) {
        // HEADER

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Fix: 48dp touch target (visual circle stays 40dp), button role + label.
            Box(
                modifier = Modifier
                    .size(MinTouchTarget)
                    .clip(CircleShape)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = "Go back",
                        onClick = onBack
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .shadow(3.dp, CircleShape)
                        .clip(CircleShape)
                        .background(DetailSurface)
                        .border(1.dp, DetailOutline, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "←",
                        fontSize = 23.sp,
                        color = DetailPrimaryDeep,
                        modifier = Modifier.clearAndSetSemantics {
                            contentDescription = "Back"
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = appliance.category,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = DetailSecondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = appliance.name,
                    fontSize = 28.sp,
                    lineHeight = 34.sp,
                    fontWeight = FontWeight.Bold,
                    color = DetailPrimaryDeep,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() }
                )

                Spacer(modifier = Modifier.height(7.dp))

                Box(
                    modifier = Modifier
                        .width(32.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(DetailSecondary)
                )
            }
        }

        // MONTHLY COST HERO CARD

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 14.dp,
                    shape = RoundedCornerShape(28.dp)
                )
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            DetailPrimaryLift,
                            DetailPrimary,
                            DetailPrimaryDeep
                        )
                    )
                )
                .padding(20.dp)
                .semantics(mergeDescendants = true) {}
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color.White.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    // Decorative glyph: hidden from screen readers.
                    Text(
                        text = applianceCategorySymbol(appliance.category),
                        fontSize = 21.sp,
                        color = DetailTertiary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clearAndSetSemantics {}
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = "Estimated monthly cost",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(17.dp))

            Text(
                text = formatPeso(monthlyCost),
                fontSize = 32.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.ExtraBold,
                color = DetailTertiary
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "${formatKwh(monthlyKwh)} kWh × ${formatPeso(rate)} per kWh",
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = Color.White.copy(alpha = 0.75f)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // USAGE DETAILS

        DetailSectionTitle(title = "Usage details")

        Spacer(modifier = Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 8.dp,
                    shape = RoundedCornerShape(24.dp)
                )
                .clip(RoundedCornerShape(24.dp))
                .background(DetailSurface)
                .border(
                    width = 1.dp,
                    color = DetailOutline,
                    shape = RoundedCornerShape(24.dp)
                )
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            DetailRow(
                label = "Wattage (each)",
                value = "${appliance.wattage} W"
            )

            DetailDivider()

            DetailRow(
                label = "Quantity",
                value = "${appliance.quantity}"
            )

            DetailDivider()

            DetailRow(
                label = "Hours per day",
                value = "${formatNumber(appliance.hoursPerDay)} hrs"
            )

            DetailDivider()

            DetailRow(
                label = "Days per month",
                value = "${appliance.daysPerMonth} days"
            )

            DetailDivider()

            DetailRow(
                label = "Daily usage",
                value = "${formatKwh(dailyKwh)} kWh",
                valueColor = DetailPrimary,
                valueWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // SHARE OF USAGE

        DetailSectionTitle(title = "Share of usage")

        Spacer(modifier = Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 8.dp,
                    shape = RoundedCornerShape(24.dp)
                )
                .clip(RoundedCornerShape(24.dp))
                .background(DetailSurface)
                .border(
                    width = 1.dp,
                    color = DetailOutline,
                    shape = RoundedCornerShape(24.dp)
                )
                .padding(16.dp)
        ) {
            // Fix: long text no longer collides with the kWh value on narrow
            // screens or large font sizes.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "$percentage% of ${formatKwh(totalKwh)} kWh total",
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = DetailSecondaryText,
                    modifier = Modifier.weight(1f)
                )

                Text(
                    text = "${formatKwh(monthlyKwh)} kWh",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = DetailPrimaryDeep,
                    textAlign = TextAlign.End
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Progress bar exposed to screen readers.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(DetailSurfaceVariant)
                    .semantics {
                        contentDescription = "Share of total usage"
                        progressBarRangeInfo = ProgressBarRangeInfo(
                            current = usageShare.toFloat(),
                            range = 0f..1f
                        )
                    }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(usageShare.toFloat())
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(DetailSecondary)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // EDIT APPLIANCE

        Button(
            onClick = onEdit,
            modifier = Modifier
                .fillMaxWidth()
                .height(MinTouchTarget),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = DetailPrimary,
                contentColor = Color.White
            ),
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = 0.dp
            )
        ) {
            Text(
                text = "Edit appliance",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // DELETE APPLIANCE

        OutlinedButton(
            onClick = onDelete,
            modifier = Modifier
                .fillMaxWidth()
                .height(MinTouchTarget),
            shape = CircleShape,
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = DetailSurface,
                contentColor = DetailOverdue
            ),
            border = BorderStroke(
                width = 1.dp,
                color = DetailOverdue.copy(alpha = 0.4f)
            )
        ) {
            Text(
                text = "Delete appliance",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // ESTIMATE NOTE

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "ⓘ",
                fontSize = 15.sp,
                color = DetailSecondaryText,
                modifier = Modifier.clearAndSetSemantics {}
            )

            Spacer(modifier = Modifier.width(7.dp))

            Text(
                text = "Estimates, not meter readings",
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = DetailSecondaryText
            )
        }
    }
}

@Composable
private fun DetailSectionTitle(
    title: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.semantics { heading() }
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(16.dp)
                .clip(RoundedCornerShape(50))
                .background(DetailSecondary)
        )

        Spacer(modifier = Modifier.width(9.dp))

        Text(
            text = title,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.SemiBold,
            color = DetailPrimaryDeep
        )
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    valueColor: Color = DetailPrimaryDeep,
    valueWeight: FontWeight = FontWeight.SemiBold
) {
    // Fix: label takes remaining space and wraps; value stays right-aligned,
    // so nothing overlaps at large font scales. Read as one item by TalkBack.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            color = DetailSecondaryText,
            fontWeight = FontWeight.Normal,
            modifier = Modifier.weight(1f)
        )

        Text(
            text = value,
            fontSize = 16.sp,
            color = valueColor,
            fontWeight = valueWeight,
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun DetailDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(DetailOutline)
    )
}

private fun Modifier.heightIn48(): Modifier = this.height(MinTouchTarget)

private fun applianceCategorySymbol(category: String): String {
    return when (ApplianceCategory.fromLabel(category)) {
        ApplianceCategory.COOLING -> "❄"
        ApplianceCategory.LIGHTING -> "☼"
        ApplianceCategory.KITCHEN -> "⌂"
        ApplianceCategory.ENTERTAINMENT -> "▣"
        ApplianceCategory.COMPUTING -> "▤"
        ApplianceCategory.OTHER -> "⚡"
    }
}

private fun formatPeso(value: Double): String {
    val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }

    return "₱${formatter.format(value)}"
}

private fun formatKwh(value: Double): String {
    return DecimalFormat("#,##0.##").format(value)
}

private fun formatNumber(value: Double): String {
    return DecimalFormat("#,##0.##").format(value)
}
