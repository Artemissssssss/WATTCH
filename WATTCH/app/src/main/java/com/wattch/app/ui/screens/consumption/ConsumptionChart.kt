
package com.wattch.app.ui.screens.consumption

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wattch.app.model.ChartBar
import com.wattch.app.util.toKwhPrecise

private val MIN_SLOT_WIDTH = 46.dp
private val MAX_SLOT_WIDTH = 96.dp
private val PLOT_HEIGHT = 110.dp
private val CHART_HEIGHT = 196.dp

/**
 * Compact value labels so they fit above a bar: 0.58, 36.8, 1,240.
 */
internal fun Double.toChartValue(): String = when {
    this >= 100 -> "%,.0f".format(this)
    this >= 10 -> "%.1f".format(this)
    else -> "%.2f".format(this)
}

/**
 * Bar chart drawn with plain boxes (no chart library). Tap a bar to select it.
 * Periods with no saved estimate show a flat marker instead of a bar. It scrolls sideways
 * when there are more bars than fit, starting at the most recent period.
 */
@Composable
fun ConsumptionBarChart(
    bars: List<ChartBar>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (bars.isEmpty()) return

    val maxValue = (bars.maxOfOrNull { it.kwh ?: 0.0 } ?: 0.0)
        .coerceAtLeast(0.01)

    val scrollState = rememberScrollState()

    LaunchedEffect(bars.first().key, bars.size) {
        scrollState.scrollTo(scrollState.maxValue)
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth()
    ) {
        val slotWidth: Dp = (maxWidth / bars.size)
            .coerceIn(MIN_SLOT_WIDTH, MAX_SLOT_WIDTH)

        Row(
            modifier = Modifier
                .horizontalScroll(scrollState)
                .widthIn(min = maxWidth),
            horizontalArrangement = Arrangement.Center
        ) {
            bars.forEach { bar ->
                BarSlot(
                    bar = bar,
                    isSelected = bar.key == selectedKey,
                    fraction = ((bar.kwh ?: 0.0) / maxValue)
                        .toFloat()
                        .coerceIn(0f, 1f),
                    width = slotWidth,
                    onSelect = onSelect
                )
            }
        }
    }
}

@Composable
private fun BarSlot(
    bar: ChartBar,
    isSelected: Boolean,
    fraction: Float,
    width: Dp,
    onSelect: (String) -> Unit
) {
    val animated by animateFloatAsState(
        targetValue = fraction,
        animationSpec = tween(450),
        label = "consumptionBar"
    )

    val colors = MaterialTheme.colorScheme
    val kwh = bar.kwh

    val barColor = when {
        kwh == null -> colors.outline
        isSelected -> colors.secondary
        else -> colors.secondary.copy(alpha = 0.35f)
    }

    val description = if (kwh != null) {
        "${bar.title}: estimated ${kwh.toKwhPrecise()}"
    } else {
        "${bar.title}: no saved estimate"
    }

    Column(
        modifier = Modifier
            .width(width)
            .height(CHART_HEIGHT)
            .padding(horizontal = 2.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isSelected) colors.surfaceVariant else Color.Transparent
            )
            .clickable {
                onSelect(bar.key)
            }
            .semantics {
                contentDescription = description
                selected = isSelected
            }
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom
    ) {
        Text(
            text = kwh?.toChartValue() ?: "–",
            style = MaterialTheme.typography.labelMedium,
            color = if (isSelected) colors.primary else colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Clip,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(4.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth(0.55f)
                .height(
                    if (kwh == null) {
                        3.dp
                    } else {
                        maxOf(3.dp, PLOT_HEIGHT * animated)
                    }
                )
                .background(
                    barColor,
                    RoundedCornerShape(
                        topStart = 8.dp,
                        topEnd = 8.dp
                    )
                )
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = bar.label,
            style = MaterialTheme.typography.labelMedium,
            color = if (isSelected) colors.primary else colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Clip
        )

        Text(
            text = bar.subLabel.ifEmpty { " " },
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Clip
        )
    }
}
