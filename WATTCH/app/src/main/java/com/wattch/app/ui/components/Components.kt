package com.wattch.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import com.wattch.app.ui.theme.ActionGradient
import com.wattch.app.ui.theme.WattchTint
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wattch.app.ui.theme.WattchSecondary
import com.wattch.app.util.ESTIMATE_NOTE

/**
 * Shared mobile page shell: a mint-to-neutral background, reference-sized title header,
 * consistent section spacing, and a shimmering skeleton that crossfades into content on first open.
 * Optional [subtitle] appears as the small contextual eyebrow above the page title, matching
 * the Wattch mobile reference. Screens that already manage their own loading pass showSkeleton = false.
 */
@Composable
fun ScreenColumn(
    title: String,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
    showSkeleton: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val wash = MaterialTheme.colorScheme.tertiaryContainer
    val loading = if (showSkeleton) rememberFirstLoad(500L) else false
    Box(
        Modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(Brush.verticalGradient(listOf(wash.copy(alpha = 0.85f), Color.Transparent), endY = size.height * 0.36f))
            },
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = ScreenMaxWidth)
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, top = 20.dp, end = 20.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.enterAnimation(0)) {
                Column(Modifier.weight(1f)) {
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Spacer(Modifier.height(2.dp))
                    }
                    Text(
                        title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.semantics { heading() }
                    )
                }
                actions()
            }
            androidx.compose.animation.AnimatedContent(
                targetState = loading,
                transitionSpec = { fadeIn(tween(350)) togetherWith fadeOut(tween(150)) },
                label = "screen"
            ) { isLoading ->
                if (isLoading) ScreenSkeleton()
                else Column(Modifier.enterAnimation(1), verticalArrangement = Arrangement.spacedBy(16.dp)) { content() }
            }
            Spacer(Modifier.height(96.dp))
        }
    }
}

/** Placeholder shaped like a typical screen: hero card, two tiles, three rows. */
@Composable
fun ScreenSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier.semantics(mergeDescendants = true) { contentDescription = "Loading" },
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SkeletonBlock(Modifier.fillMaxWidth(), 150.dp, RoundedCornerShape(28.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SkeletonBlock(Modifier.weight(1f), 96.dp, RoundedCornerShape(28.dp))
            SkeletonBlock(Modifier.weight(1f), 96.dp, RoundedCornerShape(28.dp))
        }
        repeat(3) { SkeletonBlock(Modifier.fillMaxWidth(), 72.dp, RoundedCornerShape(24.dp)) }
    }
}

/** Widest the main content column gets. Wide enough for two appliance columns on tablets. */
val ScreenMaxWidth = 430.dp

@Composable
fun WattchCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    brush: Brush? = null,
    contentPadding: androidx.compose.ui.unit.Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val heroBrush = brush ?: if (containerColor == MaterialTheme.colorScheme.primary) com.wattch.app.ui.theme.ForestGradient else null
    val shape = RoundedCornerShape(28.dp)
    val tintShadow = com.wattch.app.ui.theme.WattchPrimary
    Card(
        modifier = modifier
            .fillMaxWidth()
            .shadow(if (heroBrush != null) 14.dp else 8.dp, shape, ambientColor = tintShadow.copy(alpha = 0.12f), spotColor = tintShadow.copy(alpha = 0.22f)),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = if (heroBrush != null) Color.Transparent else containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = if (heroBrush == null) cardBorder() else null
    ) {
        Column(
            Modifier.fillMaxWidth().then(if (heroBrush != null) Modifier.background(heroBrush).drawBehind {
                // Two faint rings in the corner, like a signal radiating from the bolt.
                val c = androidx.compose.ui.geometry.Offset(size.width * 0.96f, size.height * 0.04f)
                drawCircle(Color.White.copy(alpha = 0.06f), radius = size.width * 0.34f, center = c)
                drawCircle(Color.White.copy(alpha = 0.05f), radius = size.width * 0.52f, center = c)
            } else Modifier).padding(contentPadding),
            content = content
        )
    }
}

/** Shared hairline border for surface cards. */
@Composable
fun cardBorder(): BorderStroke = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(4.dp).height(16.dp).background(ActionGradient, RoundedCornerShape(2.dp)))
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
fun StatTile(label: String, value: String, caption: String, modifier: Modifier = Modifier) {
    WattchCard(modifier = modifier, contentPadding = 16.dp) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        if (caption.isNotBlank()) Text(caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun QuickAction(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val source = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .pressScale(source)
            .clip(RoundedCornerShape(16.dp))
            .clickable(interactionSource = source, indication = androidx.compose.material3.ripple(), role = Role.Button, onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(MaterialTheme.colorScheme.tertiaryContainer, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            // The label below already names the action, so the icon stays silent for screen readers.
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center)
    }
}

@Composable
fun StatusChip(text: String, color: Color, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .background(color.copy(alpha = 0.12f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(6.dp).background(color, CircleShape))
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, color = color, maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    }
}

@Composable
fun EstimateNote(modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Info, contentDescription = null, tint = WattchSecondary, modifier = Modifier.size(14.dp))
        Spacer(Modifier.size(6.dp))
        Text("Estimates, not meter readings", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Simple bar chart drawn with plain boxes (no chart library). */
@Composable
fun SimpleBarChart(data: List<Pair<String, Double>>, modifier: Modifier = Modifier) {
    val max = (data.maxOfOrNull { it.second } ?: 1.0).coerceAtLeast(0.1)
    var grown by remember { androidx.compose.runtime.mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(Unit) { grown = true }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(150.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        data.forEachIndexed { i, (label, value) ->
            val target = (value / max).toFloat().coerceIn(0.03f, 1f)
            val fraction by androidx.compose.animation.core.animateFloatAsState(
                if (grown) target else 0f,
                androidx.compose.animation.core.tween(650, delayMillis = i * 60, easing = WattchEase),
                label = "bar"
            )
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(110.dp * fraction)
                        .background(ActionGradient, RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                )
                Spacer(Modifier.height(6.dp))
                Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** Friendly placeholder for screens or lists with nothing to show yet. */
@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    WattchCard(modifier) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(8.dp))
            val breathe by androidx.compose.animation.core.rememberInfiniteTransition(label = "empty").animateFloat(
                1f, 1.08f,
                androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(1200, easing = androidx.compose.animation.core.FastOutSlowInEasing), androidx.compose.animation.core.RepeatMode.Reverse),
                label = "breathe"
            )
            Box(
                Modifier.size(72.dp).graphicsLayer { scaleX = breathe; scaleY = breathe }.background(WattchTint, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.height(14.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center)
            Spacer(Modifier.height(4.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(16.dp))
                PrimaryButton(text = actionLabel, onClick = onAction)
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}
