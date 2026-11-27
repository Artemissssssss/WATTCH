package com.wattch.app.ui.screens.consumption

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wattch.app.model.ApplianceCategory
import com.wattch.app.model.ApplianceShare
import com.wattch.app.model.ConsumptionEstimate
import com.wattch.app.model.ConsumptionPeriod
import com.wattch.app.model.DailyConsumptionRecord
import com.wattch.app.model.MonthComparison
import com.wattch.app.model.MonthlyConsumptionRecord
import com.wattch.app.model.displayDate
import com.wattch.app.model.displayName
import com.wattch.app.ui.components.EstimateNote
import com.wattch.app.ui.components.ScreenColumn
import com.wattch.app.ui.components.SectionTitle
import com.wattch.app.ui.components.SkeletonBox
import com.wattch.app.ui.components.SkeletonLine
import com.wattch.app.ui.components.StatusChip
import com.wattch.app.ui.components.WattchCard
import com.wattch.app.ui.theme.StatusOverdue
import com.wattch.app.ui.theme.StatusPaid
import com.wattch.app.ui.theme.StatusPending
import com.wattch.app.util.toKwh
import com.wattch.app.util.toKwhPrecise
import com.wattch.app.util.toLocalDate
import com.wattch.app.util.toPeso
import java.time.YearMonth
import kotlin.math.abs

@Composable
fun ConsumptionScreen(
    onOpenAppliances: () -> Unit,
    viewModel: ConsumptionViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refresh()
    }

    when (val s = state) {
        is ConsumptionUiState.Loading -> LoadingState()

        is ConsumptionUiState.Error -> ErrorState(
            s.message,
            onRetry = viewModel::retry
        )

        is ConsumptionUiState.Content -> ConsumptionContent(
            s,
            viewModel,
            onOpenAppliances
        )
    }
}

// -----------------------------------------------------
// Loading state
// -----------------------------------------------------

@Composable
private fun LoadingState() {
    ScreenColumn(
        title = "Consumption",
        subtitle = "Energy analytics",
        showSkeleton = false
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Total consumption
            WattchCard {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SkeletonLine(width = 110.dp, height = 14.dp)
                    SkeletonLine(width = 190.dp, height = 38.dp)
                    SkeletonLine(width = 140.dp, height = 14.dp)
                }
            }

            // Trends
            WattchCard {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SkeletonLine(width = 120.dp, height = 20.dp)
                    SkeletonLine(width = 180.dp, height = 13.dp)

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        repeat(4) {
                            SkeletonBox(
                                modifier = Modifier
                                    .width(65.dp)
                                    .height(32.dp),
                                shape = RoundedCornerShape(50.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        listOf(55, 90, 70, 120, 85, 110, 65).forEach { barHeight ->
                            SkeletonBox(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(barHeight.dp),
                                shape = RoundedCornerShape(6.dp)
                            )
                        }
                    }

                    SkeletonBox(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp),
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            }

            // Month comparison
            WattchCard {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SkeletonLine(width = 160.dp, height = 20.dp)

                    repeat(2) {
                        SkeletonLine(height = 10.dp)
                        SkeletonLine(width = 100.dp, height = 14.dp)
                    }
                }
            }

            // Appliance breakdown
            WattchCard {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SkeletonLine(width = 170.dp, height = 20.dp)

                    repeat(3) {
                        SkeletonLine(width = 130.dp, height = 14.dp)
                        SkeletonLine(height = 8.dp)
                        SkeletonLine(width = 90.dp, height = 12.dp)
                    }
                }
            }

            // Consumption history
            WattchCard {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SkeletonLine(width = 160.dp, height = 20.dp)

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        repeat(2) {
                            SkeletonBox(
                                modifier = Modifier
                                    .width(90.dp)
                                    .height(32.dp),
                                shape = RoundedCornerShape(50.dp)
                            )
                        }
                    }

                    SkeletonBox(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(65.dp),
                        shape = RoundedCornerShape(14.dp)
                    )

                    repeat(3) {
                        SkeletonBox(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
            }

            // Estimate note
            SkeletonLine(width = 220.dp, height = 14.dp)
        }
    }
}

// -----------------------------------------------------
// Error state
// -----------------------------------------------------

@Composable
private fun ErrorState(
    message: String,
    onRetry: () -> Unit
) {
    ScreenColumn(
        title = "Consumption",
        subtitle = "Energy analytics",
        showSkeleton = false
    ) {
        WattchCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Warning,
                    contentDescription = null,
                    tint = StatusOverdue,
                    modifier = Modifier.size(24.dp)
                )

                Spacer(Modifier.size(10.dp))

                Text(
                    "Something went wrong",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(Modifier.height(8.dp))

            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(12.dp))

            Button(
                onClick = onRetry,
                modifier = Modifier.height(48.dp),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = Color.White
                )
            ) {
                Text("Try again")
            }
        }
    }
}

// -----------------------------------------------------
// Consumption content
// -----------------------------------------------------

@Composable
private fun ConsumptionContent(
    state: ConsumptionUiState.Content,
    viewModel: ConsumptionViewModel,
    onOpenAppliances: () -> Unit
) {
    ScreenColumn(
        title = "Consumption",
        subtitle = "Energy analytics",
        showSkeleton = false
    ) {
        if (state.applianceCount == 0) {
            NoAppliancesCard(onOpenAppliances)
        } else {
            TotalCard(state)
        }

        TrendsCard(
            state = state,
            onPeriod = viewModel::selectPeriod,
            onBar = viewModel::selectBar
        )

        if (state.applianceCount > 0 || state.comparison.previousKwh != null) {
            ComparisonCard(state.comparison)
        }

        if (state.applianceCount > 0) {
            BreakdownCard(
                state.breakdown,
                state.estimate
            )
        }

        HistoryCard(
            state = state,
            onView = viewModel::selectHistoryView,
            onToggleMonth = viewModel::toggleMonth,
            onToggleShowAll = viewModel::toggleShowAllDaily
        )

        EstimateNote()
    }
}

// -----------------------------------------------------
// Reference card
// -----------------------------------------------------

@Composable
private fun ReferenceCard(
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            content = content
        )
    }
}

// -----------------------------------------------------
// Dashboard
// -----------------------------------------------------

@Composable
private fun NoAppliancesCard(
    onOpenAppliances: () -> Unit
) {
    WattchCard {
        Text(
            "No appliances registered yet",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(Modifier.height(6.dp))

        Text(
            "Add appliances to see usage and cost.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(12.dp))

        Button(
            onClick = onOpenAppliances,
            modifier = Modifier.height(48.dp),
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.tertiary,
                contentColor = MaterialTheme.colorScheme.onTertiary
            )
        ) {
            Text("Add appliances")
        }
    }
}

@Composable
private fun TotalCard(
    state: ConsumptionUiState.Content
) {
    val colors = MaterialTheme.colorScheme

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.Transparent
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 6.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            colors.primary.copy(alpha = 0.88f),
                            colors.primary,
                            colors.primary.copy(alpha = 0.94f)
                        )
                    )
                )
                .padding(20.dp)
        ) {
            Text(
                "${state.monthLabel} Total",
                style = MaterialTheme.typography.labelLarge,
                color = colors.onPrimary.copy(alpha = 0.78f)
            )

            Spacer(Modifier.height(12.dp))

            Text(
                state.estimate.monthlyKwh.toKwh(),
                style = MaterialTheme.typography.headlineLarge,
                color = colors.onPrimary
            )

            Spacer(Modifier.height(4.dp))

            Text(
                "${state.estimate.monthlyCost.toPeso()} estimated",
                style = MaterialTheme.typography.titleMedium,
                color = colors.onPrimary.copy(alpha = 0.82f)
            )
        }
    }
}

// -----------------------------------------------------
// Trends
// -----------------------------------------------------

@Composable
private fun TrendsCard(
    state: ConsumptionUiState.Content,
    onPeriod: (ConsumptionPeriod) -> Unit,
    onBar: (String) -> Unit
) {
    val period = state.selection.period
    val recorded = state.recordedBars

    ReferenceCard {
        Text(
            "Trends",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(Modifier.height(3.dp))

        Text(
            when (period) {
                ConsumptionPeriod.DAILY ->
                    "Daily estimates, last 14 days"

                ConsumptionPeriod.WEEKLY ->
                    "Weekly totals, last 8 weeks"

                ConsumptionPeriod.MONTHLY ->
                    "Monthly estimates, last 6 months"

                ConsumptionPeriod.YEARLY ->
                    "Yearly totals"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ConsumptionPeriod.entries.forEach { p ->
                FilterChip(
                    selected = period == p,
                    onClick = { onPeriod(p) },
                    label = {
                        Text(p.label)
                    },
                    shape = RoundedCornerShape(50.dp)
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        if (recorded.isEmpty()) {
            EmptyNote(
                "No saved estimates in this view yet",
                "Saved on days you use the app."
            )
        } else {
            ConsumptionBarChart(
                bars = state.bars,
                selectedKey = state.selectedBar.key,
                onSelect = onBar
            )

            Spacer(Modifier.height(14.dp))

            SelectedBarDetail(state)

            Spacer(Modifier.height(10.dp))

            Text(
                "${recorded.sumOf { it.kwh ?: 0.0 }.toKwhPrecise()} · " +
                        "${recorded.sumOf { it.cost ?: 0.0 }.toPeso()} saved",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SelectedBarDetail(
    state: ConsumptionUiState.Content
) {
    val bar = state.selectedBar

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                RoundedCornerShape(14.dp)
            )
            .padding(12.dp)
    ) {
        Text(
            bar.title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )

        val kwh = bar.kwh
        val cost = bar.cost

        if (kwh != null && cost != null) {
            Spacer(Modifier.height(4.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    kwh.toKwhPrecise(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )

                Text(
                    cost.toPeso(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

// -----------------------------------------------------
// Month comparison
// -----------------------------------------------------

@Composable
private fun ComparisonCard(
    comparison: MonthComparison
) {
    val previousKwh = comparison.previousKwh
    val previousCost = comparison.previousCost

    val largest = maxOf(
        comparison.currentKwh,
        previousKwh ?: 0.0
    )

    ReferenceCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "vs Last Month",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )

            comparison.changePercent?.let { change ->
                val higher = change >= 0

                StatusChip(
                    text = "${"%.1f".format(abs(change))}% " +
                            if (higher) "higher" else "lower",
                    color = if (higher) StatusPending else StatusPaid
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        if (previousKwh != null && previousCost != null) {
            CompareRow(
                comparison.previousLabel,
                previousKwh,
                previousCost,
                largest,
                MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
            )
        } else {
            Text(
                "No saved estimate for ${comparison.previousLabel} yet.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(18.dp))

        CompareRow(
            comparison.currentLabel,
            comparison.currentKwh,
            comparison.currentCost,
            largest,
            MaterialTheme.colorScheme.secondary
        )
    }
}

@Composable
private fun CompareRow(
    label: String,
    kwh: Double,
    cost: Double,
    largest: Double,
    barColor: Color
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f)
        )

        Text(
            kwh.toKwhPrecise(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false
        )
    }

    Spacer(Modifier.height(6.dp))

    LinearProgressIndicator(
        progress = {
            if (largest > 0) {
                (kwh / largest).toFloat().coerceIn(0f, 1f)
            } else {
                0f
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(50)),
        color = barColor,
        trackColor = MaterialTheme.colorScheme.surfaceVariant
    )

    Spacer(Modifier.height(2.dp))

    Text(
        cost.toPeso(),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

// -----------------------------------------------------
// Appliance breakdown
// -----------------------------------------------------

@Composable
private fun BreakdownCard(
    breakdown: List<ApplianceShare>,
    estimate: ConsumptionEstimate
) {
    ReferenceCard {
        Text(
            "Appliance breakdown",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(Modifier.height(16.dp))

        breakdown.forEachIndexed { index, share ->
            val a = share.appliance

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${ApplianceCategory.fromLabel(a.category).emoji}  " +
                            a.name +
                            if (a.quantity > 1) " × ${a.quantity}" else "",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    share.kwh.toKwhPrecise(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(Modifier.height(9.dp))

            LinearProgressIndicator(
                progress = {
                    (share.percent / 100.0)
                        .toFloat()
                        .coerceIn(0f, 1f)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50)),
                color = MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Spacer(Modifier.height(5.dp))

            Row(Modifier.fillMaxWidth()) {
                Text(
                    share.cost.toPeso(),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    "${"%.0f".format(share.percent)}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (index < breakdown.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 12.dp),
            color = MaterialTheme.colorScheme.outline
        )

        Row(Modifier.fillMaxWidth()) {
            Text(
                "Total",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )

            Text(
                "${estimate.monthlyKwh.toKwhPrecise()} · " +
                        estimate.monthlyCost.toPeso(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

// -----------------------------------------------------
// Consumption history
// -----------------------------------------------------

@Composable
private fun HistoryCard(
    state: ConsumptionUiState.Content,
    onView: (HistoryView) -> Unit,
    onToggleMonth: (String) -> Unit,
    onToggleShowAll: () -> Unit
) {
    val view = state.selection.historyView

    SectionTitle("Consumption history")

    WattchCard {
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HistoryView.entries.forEach { v ->
                FilterChip(
                    selected = view == v,
                    onClick = { onView(v) },
                    label = { Text(v.label) }
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        when (view) {
            HistoryView.MONTHLY -> MonthlyHistory(
                state,
                onToggleMonth
            )

            HistoryView.DAILY -> DailyHistory(
                state,
                onToggleShowAll
            )
        }
    }
}

@Composable
private fun TotalsRow(
    label: String,
    kwh: Double,
    cost: Double,
    count: Int,
    unit: String
) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                RoundedCornerShape(14.dp)
            )
            .padding(12.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text(
            cost.toPeso(),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            "${kwh.toKwhPrecise()} · $count $unit${if (count == 1) "" else "s"}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MonthlyHistory(
    state: ConsumptionUiState.Content,
    onToggleMonth: (String) -> Unit
) {
    val records = state.monthlyHistory

    if (records.isEmpty()) {
        EmptyNote(
            "No monthly summaries yet",
            "Add appliances to start saving estimates."
        )
        return
    }

    TotalsRow(
        "Total",
        state.totalMonthlyKwh,
        state.totalMonthlyExpenses,
        records.size,
        "month"
    )

    Spacer(Modifier.height(8.dp))

    val currentMonth = YearMonth.now()

    records.forEachIndexed { index, record ->
        MonthlyRow(
            record = record,
            isCurrent = record.month == currentMonth,
            expanded = state.selection.expandedMonthKey == record.month.toString(),
            onClick = {
                onToggleMonth(record.month.toString())
            }
        )

        if (index < records.lastIndex) {
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outline
            )
        }
    }
}

@Composable
private fun MonthlyRow(
    record: MonthlyConsumptionRecord,
    isCurrent: Boolean,
    expanded: Boolean,
    onClick: () -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .animateContentSize()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        record.month.displayName(),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    record.kwh.toKwhPrecise() +
                            if (isCurrent) " · This month" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.size(8.dp))

            Text(
                record.cost.toPeso(),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                softWrap = false
            )

            Icon(
                if (expanded) {
                    Icons.Default.KeyboardArrowUp
                } else {
                    Icons.Default.KeyboardArrowDown
                },
                contentDescription = if (expanded) {
                    "Hide details"
                } else {
                    "Show details"
                },
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (expanded) {
            Spacer(Modifier.height(8.dp))

            DetailLine(
                "Electricity rate",
                "${record.ratePerKwh.toPeso()} per kWh"
            )

            DetailLine(
                "Appliances counted",
                "${record.applianceCount}"
            )

            DetailLine(
                "Average per day",
                (record.kwh / record.month.lengthOfMonth()).toKwhPrecise()
            )

            if (record.updatedAtMillis > 0) {
                DetailLine(
                    "Last updated",
                    record.updatedAtMillis.toLocalDate().displayDate()
                )
            }

            Text(
                if (isCurrent) "In progress." else "Final estimate.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun DetailLine(
    label: String,
    value: String
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )

        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun DailyHistory(
    state: ConsumptionUiState.Content,
    onToggleShowAll: () -> Unit
) {
    val all = state.dailyHistory

    if (all.isEmpty()) {
        EmptyNote(
            "No daily records yet",
            "One record per day."
        )
        return
    }

    TotalsRow(
        "Total",
        state.totalDailyKwh,
        state.totalDailyExpenses,
        all.size,
        "day"
    )

    Spacer(Modifier.height(8.dp))

    val shown = state.visibleDailyHistory

    shown.forEachIndexed { index, record ->
        DailyRow(record)

        if (index < shown.lastIndex) {
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outline
            )
        }
    }

    if (all.size > DAILY_HISTORY_PREVIEW) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            TextButton(
                onClick = onToggleShowAll
            ) {
                Text(
                    if (state.selection.showAllDaily) {
                        "Show fewer"
                    } else {
                        "Show all ${all.size} records"
                    },
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

@Composable
private fun DailyRow(
    record: DailyConsumptionRecord
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                record.date.displayDate(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )

            Text(
                record.kwh.toKwhPrecise(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Text(
            record.cost.toPeso(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

// -----------------------------------------------------
// Empty state
// -----------------------------------------------------

@Composable
private fun EmptyNote(
    title: String,
    message: String
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(4.dp))

        Text(
            message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}