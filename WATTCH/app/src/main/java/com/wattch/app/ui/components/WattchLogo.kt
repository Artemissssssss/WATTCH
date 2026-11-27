package com.wattch.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wattch.app.ui.theme.WattchAccent
import com.wattch.app.ui.theme.WattchGreenBright
import com.wattch.app.ui.theme.WattchSecondary

/**
 * WATTCH mark: a rounded square holding a lightning bolt.
 * onDark = true  -> white tile, green bolt (as on the dark forest panels).
 * onDark = false -> green tile, white bolt (for light backgrounds).
 */
@Composable
fun WattchLogoMark(modifier: Modifier = Modifier, size: Dp = 44.dp, onDark: Boolean = true) {
    val tile = if (onDark) Color.White else WattchSecondary
    val bolt = if (onDark) WattchSecondary else Color.White
    Canvas(modifier.size(size).semantics { contentDescription = "WATTCH logo" }) {
        val w = this.size.width
        drawRoundRect(tile, size = Size(w, w), cornerRadius = CornerRadius(w * 0.26f))
        val p = Path().apply {
            moveTo(w * 0.56f, w * 0.17f)
            lineTo(w * 0.29f, w * 0.55f)
            lineTo(w * 0.47f, w * 0.55f)
            lineTo(w * 0.42f, w * 0.83f)
            lineTo(w * 0.72f, w * 0.43f)
            lineTo(w * 0.53f, w * 0.43f)
            close()
        }
        drawPath(p, bolt)
        // A round join softens the bolt's corners like the portal's logo.
        drawPath(p, bolt, style = Stroke(width = w * 0.05f, join = StrokeJoin.Round))
    }
}

/** Mark + "WATTCH" + small caps descriptor, as in the portal header. */
@Composable
fun WattchWordmark(
    modifier: Modifier = Modifier,
    onDark: Boolean = true,
    descriptor: String = "ENERGY MANAGEMENT"
) {
    val title = if (onDark) Color.White else MaterialTheme.colorScheme.primary
    val sub = if (onDark) WattchAccent else MaterialTheme.colorScheme.secondary
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        WattchLogoMark(onDark = onDark)
        Spacer(Modifier.width(12.dp))
        Column {
            Text("WATTCH", style = MaterialTheme.typography.titleLarge, color = title)
            Text(descriptor, style = MaterialTheme.typography.labelSmall, color = sub)
        }
    }
}

/** Soft glow colour used behind the mark while loading. */
val LogoGlow = WattchGreenBright
