package com.wattch.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Shape
import com.wattch.app.ui.theme.shimmer

/** A shimmering placeholder block. Give it the same size as the content it stands in for so nothing jumps. */
@Composable
fun SkeletonBox(modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(8.dp)) {
    Column(modifier.clip(shape).shimmer()) {}
}

@Composable
fun SkeletonLine(width: Dp? = null, height: Dp = 14.dp, modifier: Modifier = Modifier) {
    SkeletonBox(
        modifier = (if (width != null) modifier.width(width) else modifier.fillMaxWidth()).height(height),
        shape = RoundedCornerShape(6.dp)
    )
}

/** Card-shaped placeholder: title line + N text lines. */
@Composable
fun SkeletonCard(modifier: Modifier = Modifier, lines: Int = 2) {
    WattchCard(modifier) {
        SkeletonLine(width = 120.dp, height = 16.dp)
        repeat(lines) {
            Column(Modifier.height(10.dp)) {}
            SkeletonLine(width = if (it == lines - 1) 180.dp else null)
        }
    }
}

/** Placeholder for StatTile. */
@Composable
fun SkeletonStatTile(modifier: Modifier = Modifier) {
    WattchCard(modifier) {
        SkeletonLine(width = 70.dp, height = 12.dp)
        Column(Modifier.height(10.dp)) {}
        SkeletonLine(width = 100.dp, height = 24.dp)
        Column(Modifier.height(8.dp)) {}
        SkeletonLine(width = 80.dp, height = 12.dp)
    }
}

/** Placeholder for a list row (avatar + two lines), repeated. Announces "Loading" once to screen readers. */
@Composable
fun SkeletonList(count: Int = 4, modifier: Modifier = Modifier) {
    Column(
        modifier.semantics(mergeDescendants = true) { contentDescription = "Loading" },
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(count) {
            WattchCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    SkeletonBox(Modifier.size(44.dp), CircleShape)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SkeletonLine(width = 150.dp, height = 14.dp)
                        SkeletonLine(width = 100.dp, height = 12.dp)
                    }
                }
            }
        }
    }
}
