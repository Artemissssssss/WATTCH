
package com.wattch.app.ui.screens.dashboard

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wattch.app.ui.components.StatusChip
import com.wattch.app.ui.components.WattchCard
import com.wattch.app.ui.components.WattchEase
import com.wattch.app.ui.components.cardBorder
import com.wattch.app.ui.components.pressScale
import com.wattch.app.ui.components.rememberCountUp
import com.wattch.app.ui.theme.StatusPaid
import com.wattch.app.ui.theme.StatusPending
import com.wattch.app.util.toPeso
import java.time.format.DateTimeFormatter
import kotlin.math.abs

private val DeepGreen = Color(0xFF16502E)
private val DarkGreen = Color(0xFF0F3D23)
private val LiftGreen = Color(0xFF2A6B42)
private val LeafGreen = Color(0xFF2E8B34)
private val BrightGreen = Color(0xFF3F9E45)
private val Mint = Color(0xFFE3F1E1)
private val Muted = Color(0xFF5B6B61)
private val Outline = Color(0xFFE1E8E2)
private val OverdueRed = Color(0xFFC0392B)

@Composable
fun ProfileAvatar(
    initials: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(DeepGreen)
            .clickable(
                role = Role.Button,
                onClickLabel = "Open profile",
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            color = Color.White,
            style = MaterialTheme.typography.titleMedium
        )
    }
}

/**
 * Clickable white card used for dashboard tiles.
 */
@Composable
fun TapCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val source = remember { MutableInteractionSource() }

    Card(
        onClick = onClick,
        interactionSource = source,
        modifier = modifier
            .fillMaxWidth()
            .pressScale(source),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        ),
        border = cardBorder()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            content = content
        )
    }
}

/**
 * Green estimated bill card.
 */
@Composable
fun BillHeroCard(state: DashboardUiState) {
    val shownBill = rememberCountUp(state.monthlyBill)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        LiftGreen,
                        DeepGreen,
                        DarkGreen
                    )
                )
            )
    ) {
        // Decorative circles
        Box(
            modifier = Modifier
                .size(144.dp)
                .offset(x = 48.dp, y = (-40).dp)
                .align(Alignment.TopEnd)
                .background(
                    Color.White.copy(alpha = 0.05f),
                    CircleShape
                )
        )

        Box(
            modifier = Modifier
                .size(208.dp)
                .offset(x = 64.dp, y = (-64).dp)
                .align(Alignment.TopEnd)
                .background(
                    Color.White.copy(alpha = 0.05f),
                    CircleShape
                )
        )

        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header and live status
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Bolt,
                    contentDescription = null,
                    tint = Color(0xFFA6D99B),
                    modifier = Modifier.size(22.dp)
                )

                Text(
                    text = state.monthLabel + " Estimate",
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp),
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 14.sp,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(DarkGreen.copy(alpha = 0.65f))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(Color(0xFFA6D99B), CircleShape)
                    )

                    Text(
                        text = "Live",
                        modifier = Modifier.padding(start = 6.dp),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Medium
                    )
                }
            }

            // Estimated bill amount
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = shownBill.toPeso(),
                    color = Color(0xFFA6D99B),
                    fontSize = 32.sp,
                    lineHeight = 36.sp,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold
                )

                Text(
                    text = "${"%.1f".format(state.totalKwh)} kWh estimated at ${state.ratePerKwh.toPeso()}/kWh",
                    color = Color.White.copy(alpha = 0.82f),
                    fontSize = 12.sp
                )
            }

            // Separator line
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.2f))
            )

            // Comparison and due date
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (state.changePercent != null) {
                    TrendPill(
                        changePercent = state.changePercent,
                        vsLabel = state.changeVsLabel
                    )
                }

                state.dueDate?.let { due ->
                    Text(
                        text = "Due ${due.format(DateTimeFormatter.ofPattern("MMM d"))}",
                        color = Color.White.copy(alpha = 0.82f),
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun TrendPill(
    changePercent: Double?,
    vsLabel: String
) {
    val isHigher = (changePercent ?: 0.0) >= 0

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(CircleShape)
            .background(DarkGreen.copy(alpha = 0.65f))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        if (changePercent != null) {
            Icon(
                imageVector = if (isHigher) {
                    Icons.AutoMirrored.Filled.TrendingUp
                } else {
                    Icons.AutoMirrored.Filled.TrendingDown
                },
                contentDescription = null,
                tint = Color(0xFFA6D99B),
                modifier = Modifier.size(16.dp)
            )
        }

        Text(
            text = "${"%.0f".format(abs(changePercent ?: 0.0))}% ${if (isHigher) "higher" else "lower"} vs $vsLabel",
            modifier = Modifier.padding(start = 4.dp),
            color = Color.White,
            fontSize = 11.sp
        )
    }
}

/**
 * Overdue bills alert.
 */
@Composable
fun OverdueBanner(
    count: Int,
    detail: String?,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(OverdueRed)
            .clickable(
                role = Role.Button,
                onClickLabel = "Open billing",
                onClick = onClick
            )
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Default.Warning,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(24.dp)
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
        ) {
            Text(
                text = if (count == 1) {
                    "1 overdue bill"
                } else {
                    "$count overdue bills"
                },
                color = Color.White,
                style = MaterialTheme.typography.titleMedium
            )

            if (!detail.isNullOrBlank()) {
                Text(
                    text = detail,
                    color = Color.White.copy(alpha = 0.9f),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(24.dp)
        )
    }
}

/**
 * Reusable stat tile.
 */
@Composable
fun IconStatTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = LeafGreen
) {
    TapCard(
        onClick = onClick,
        modifier = modifier
    ) {
        IconTile(
            icon = icon,
            tint = tint,
            modifier = Modifier.size(36.dp)
        )

        Spacer(Modifier.height(12.dp))

        Text(
            text = value,
            color = DeepGreen,
            fontSize = 16.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
            maxLines = 1
        )

        Text(
            text = label,
            color = Muted,
            fontSize = 11.sp,
            maxLines = 1
        )
    }
}

@Composable
fun IconTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    tint: Color = LeafGreen
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Mint),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

/**
 * Monthly usage chart.
 */
@Composable
fun MonthlyConsumptionCard(
    trend: List<Pair<String, Double>>,
    onDetails: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        ),
        border = BorderStroke(
            1.dp,
            Outline
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconTile(
                    icon = Icons.Default.Info,
                    modifier = Modifier.size(40.dp)
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp)
                ) {
                    Text(
                        text = "Monthly Usage",
                        color = DeepGreen,
                        style = MaterialTheme.typography.titleMedium
                    )

                    Text(
                        text = "Last 6 months · kWh",
                        color = Muted,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                TextButton(onClick = onDetails) {
                    Text(
                        text = "Details",
                        color = DeepGreen
                    )
                }
            }

            MonthlyBarChart(trend)

            androidx.compose.foundation.Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
            ) {
                drawLine(
                    color = Outline,
                    start = androidx.compose.ui.geometry.Offset.Zero,
                    end = androidx.compose.ui.geometry.Offset(size.width, 0f),
                    strokeWidth = 1.dp.toPx()
                )
            }

            ChartLegend()
        }
    }
}

@Composable
private fun ChartLegend() {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LegendItem(
            color = LeafGreen,
            text = "This month (live estimate)"
        )

        LegendItem(
            color = LeafGreen.copy(alpha = 0.3f),
            text = "Earlier months"
        )
    }
}

@Composable
private fun LegendItem(
    color: Color,
    text: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, CircleShape)
        )

        Text(
            text = text,
            modifier = Modifier.padding(start = 8.dp),
            color = Muted,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun MonthlyBarChart(
    data: List<Pair<String, Double>>
) {
    var started by remember { mutableStateOf(false) }

    LaunchedEffect(data) {
        started = true
    }

    val visibleData = data.takeLast(6)
    val maxValue = (visibleData.maxOfOrNull { it.second } ?: 1.0)
        .coerceAtLeast(1.0)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        visibleData.forEachIndexed { index, (label, value) ->
            ChartBar(
                label = label,
                value = value,
                fraction = if (started) {
                    (value / maxValue).toFloat().coerceIn(0.05f, 1f)
                } else {
                    0f
                },
                highlighted = index == visibleData.lastIndex,
                delayMillis = 120 + (index * 60)
            )
        }
    }
}

@Composable
private fun RowScope.ChartBar(
    label: String,
    value: Double,
    fraction: Float,
    highlighted: Boolean,
    delayMillis: Int
) {
    val animated by animateFloatAsState(
        targetValue = fraction,
        animationSpec = tween(
            durationMillis = 600,
            delayMillis = delayMillis,
            easing = WattchEase
        ),
        label = "monthly-chart-bar"
    )

    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom
    ) {
        Text(
            text = "%.0f".format(value),
            color = if (highlighted) DeepGreen else Muted,
            fontSize = 11.sp,
            fontWeight = if (highlighted) {
                androidx.compose.ui.text.font.FontWeight.Bold
            } else {
                androidx.compose.ui.text.font.FontWeight.Medium
            },
            maxLines = 1
        )

        Spacer(Modifier.height(4.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp * animated)
                .clip(
                    RoundedCornerShape(
                        topStart = 5.dp,
                        topEnd = 5.dp
                    )
                )
                .background(
                    if (highlighted) {
                        Brush.verticalGradient(
                            colors = listOf(
                                BrightGreen,
                                LeafGreen
                            )
                        )
                    } else {
                        Brush.verticalGradient(
                            colors = listOf(
                                LeafGreen.copy(alpha = 0.3f),
                                LeafGreen.copy(alpha = 0.3f)
                            )
                        )
                    }
                )
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = label,
            color = if (highlighted) DeepGreen else Muted,
            fontSize = 11.sp,
            fontWeight = if (highlighted) {
                androidx.compose.ui.text.font.FontWeight.Bold
            } else {
                androidx.compose.ui.text.font.FontWeight.Normal
            },
            maxLines = 1
        )
    }
}

/**
 * Existing saving tip card retained.
 */
@Composable
fun SavingTipCard(
    tip: SavingTip,
    position: Int,
    total: Int,
    onNext: () -> Unit
) {
    WattchCard(
        containerColor = MaterialTheme.colorScheme.tertiaryContainer
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(36.dp)
                    .background(DeepGreen, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Notifications,
                    contentDescription = null,
                    tint = Color(0xFFA6D99B),
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(Modifier.weight(1f)) {
                Text(
                    "Saving reminder",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    tip.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = DeepGreen
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Crossfade(
            targetState = tip.message,
            label = "tip"
        ) { message ->
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = DeepGreen
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Tip $position of $total",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = Muted
            )

            TextButton(onClick = onNext) {
                Text("Next tip", color = LeafGreen)
            }
        }
    }
}

/**
 * Existing attendance card retained for other dashboard uses.
 */
@Composable
fun AttendanceCard(
    summary: AttendanceSummary,
    onClick: () -> Unit
) {
    val color = if (summary.isCheckedIn) StatusPaid else StatusPending

    TapCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(44.dp)
                    .background(color.copy(alpha = 0.12f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (summary.isCheckedIn) {
                        Icons.Default.CheckCircle
                    } else {
                        Icons.Default.DateRange
                    },
                    contentDescription = null,
                    tint = color
                )
            }

            Column(
                Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp)
            ) {
                Text(
                    "Attendance",
                    style = MaterialTheme.typography.titleMedium,
                    color = DeepGreen
                )

                Text(
                    summary.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted
                )
            }

            StatusChip(summary.statusLabel, color)

            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = Muted
            )
        }
    }
}

/**
 * Existing generic stat tile retained.
 */
@Composable
fun StatTapTile(
    label: String,
    value: String,
    caption: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    TapCard(
        onClick = onClick,
        modifier = modifier
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = Muted
        )

        Spacer(Modifier.height(6.dp))

        Text(
            value,
            style = MaterialTheme.typography.titleLarge,
            color = DeepGreen
        )

        Text(
            caption,
            style = MaterialTheme.typography.bodySmall,
            color = Muted
        )
    }
}