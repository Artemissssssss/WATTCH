
package com.wattch.app.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Exact WATTCH colors from the React source
private val Deep = Color(0xFF16502E)
private val Leaf = Color(0xFF2E8B34)
private val Lime = Color(0xFFA6D99B)
private val MintSoft = Color(0xFFE3F1E1)
private val MutedLight = Color(0xFF5B6B61)

private data class NavPalette(
    val bar: Color,
    val muted: Color,
    val selected: Color,
    val pill: Color,
    val outerRing: Color,
    val shadow: Color
)

// Always use the original React light palette
private fun paletteFor() = NavPalette(
    bar = Color(0xFFFFFFFF),
    muted = MutedLight,
    selected = Deep,
    pill = MintSoft,
    outerRing = Color.White,
    shadow = Deep
)

private fun <T> motionSpec(
    reduce: Boolean,
    spec: FiniteAnimationSpec<T>
): FiniteAnimationSpec<T> = if (reduce) snap() else spec

@Composable
fun PillNavBar(
    tabs: List<Screen>,
    isSelected: (Screen) -> Boolean,
    onSelect: (Screen) -> Unit,
    modifier: Modifier = Modifier,
    centerIndex: Int = tabs.size / 2,
    reduceMotion: Boolean = rememberReduceMotion()
) {
    val palette = paletteFor()
    val bump = 20.dp
    val barShape = RoundedCornerShape(
        topStart = 24.dp,
        topEnd = 24.dp
    )

    Box(
        modifier = modifier
            .widthIn(max = 430.dp)
            .fillMaxWidth()
    ) {

        // Main navigation bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = bump)
                .shadow(
                    elevation = 14.dp,
                    shape = barShape,
                    clip = false,
                    ambientColor = palette.shadow.copy(alpha = 0.25f),
                    spotColor = palette.shadow.copy(alpha = 0.25f)
                )
                .background(palette.bar, barShape)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .height(64.dp)
                .padding(horizontal = 8.dp)
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { index, tab ->
                if (index == centerIndex) {
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                } else {
                    NavTab(
                        tab = tab,
                        selected = isSelected(tab),
                        onClick = { onSelect(tab) },
                        palette = palette,
                        reduceMotion = reduceMotion
                    )
                }
            }
        }

        // Raised center Appliances button
        tabs.getOrNull(centerIndex)?.let { tab ->
            CenterButton(
                tab = tab,
                selected = isSelected(tab),
                onClick = { onSelect(tab) },
                palette = palette,
                reduceMotion = reduceMotion,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }
}

@Composable
private fun RowScope.NavTab(
    tab: Screen,
    selected: Boolean,
    onClick: () -> Unit,
    palette: NavPalette,
    reduceMotion: Boolean
) {
    val icon = tab.icon ?: return

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val tint by animateColorAsState(
        targetValue = if (selected) palette.selected else palette.muted,
        animationSpec = motionSpec(reduceMotion, tween(200)),
        label = "tabTint"
    )

    val pillAlpha by animateFloatAsState(
        targetValue = when {
            selected -> 1f
            pressed -> 0.55f
            else -> 0f
        },
        animationSpec = motionSpec(reduceMotion, tween(180)),
        label = "pillAlpha"
    )

    val pillWidth by animateFloatAsState(
        targetValue = if (selected || pressed) 1f else 0.45f,
        animationSpec = motionSpec(
            reduceMotion,
            spring(
                Spring.DampingRatioMediumBouncy,
                Spring.StiffnessMediumLow
            )
        ),
        label = "pillWidth"
    )

    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = motionSpec(
            reduceMotion,
            spring(
                Spring.DampingRatioMediumBouncy,
                Spring.StiffnessMedium
            )
        ),
        label = "pressScale"
    )

    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Icon and active background
        Box(
            modifier = Modifier.size(
                width = 56.dp,
                height = 32.dp
            ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        scaleX = pillWidth
                        alpha = pillAlpha
                    }
                    .background(palette.pill, CircleShape)
            )

            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(24.dp)
            )
        }

        // Tab label
        Text(
            text = tab.label,
            color = tint,
            fontSize = 11.sp,
            fontWeight = if (selected) {
                FontWeight.SemiBold
            } else {
                FontWeight.Medium
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
private fun CenterButton(
    tab: Screen,
    selected: Boolean,
    onClick: () -> Unit,
    palette: NavPalette,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val icon = tab.icon ?: return

    val interaction = remember {
        MutableInteractionSource()
    }

    val pressed by interaction.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = motionSpec(
            reduceMotion,
            spring(
                Spring.DampingRatioMediumBouncy,
                Spring.StiffnessMedium
            )
        ),
        label = "centerPress"
    )

    // Change the center button color when Appliances is selected.
    val containerColor by animateColorAsState(
        targetValue = if (selected) palette.pill else Deep,
        animationSpec = motionSpec(
            reduceMotion,
            tween(200)
        ),
        label = "centerContainerColor"
    )

    val iconColor by animateColorAsState(
        targetValue = if (selected) Deep else Color.White,
        animationSpec = motionSpec(
            reduceMotion,
            tween(200)
        ),
        label = "centerIconColor"
    )

    Box(
        modifier = modifier.size(64.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .shadow(
                    elevation = 10.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = Deep.copy(alpha = 0.30f),
                    spotColor = Deep.copy(alpha = 0.30f)
                )
                .selectable(
                    selected = selected,
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Tab,
                    onClick = onClick
                )
                .background(Color.White, CircleShape)
                .padding(4.dp)
                .background(Leaf, CircleShape)
                .padding(4.dp)
                .background(containerColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = tab.label,
                tint = iconColor,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}