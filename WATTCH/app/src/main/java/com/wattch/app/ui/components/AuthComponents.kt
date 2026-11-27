package com.wattch.app.ui.components

import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.foundation.background
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.ripple
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import com.wattch.app.ui.theme.ActionGradient
import com.wattch.app.ui.theme.ForestGradient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.wattch.app.ui.theme.StatusOverdue
import com.wattch.app.ui.theme.StatusPaid
import com.wattch.app.ui.theme.WattchAccent
import com.wattch.app.ui.theme.WattchPrimary

private val FieldShape = RoundedCornerShape(14.dp)

@Composable
fun WattchTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    error: String? = null,
    helper: String? = null,
    enabled: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: () -> Unit = {},
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingContent: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 4
) {
    val focusManager = LocalFocusManager.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        label = { Text(label) },
        leadingIcon = if (leadingIcon != null) {
            { Icon(leadingIcon, contentDescription = null) }
        } else null,
        trailingIcon = trailingContent,
        supportingText = if (error != null || helper != null) {
            { Text(error ?: helper.orEmpty()) }
        } else null,
        isError = error != null,
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        visualTransformation = visualTransformation,
        keyboardOptions = KeyboardOptions(
            capitalization = capitalization,
            keyboardType = keyboardType,
            imeAction = imeAction
        ),
        keyboardActions = KeyboardActions(
            onNext = { focusManager.moveFocus(FocusDirection.Down) },
            onDone = {
                focusManager.clearFocus()
                onImeAction()
            }
        ),
        shape = FieldShape,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.secondary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            focusedLabelColor = MaterialTheme.colorScheme.secondary,
            cursorColor = MaterialTheme.colorScheme.primary,
            focusedLeadingIconColor = MaterialTheme.colorScheme.secondary,
            unfocusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            errorContainerColor = MaterialTheme.colorScheme.surface,
            errorBorderColor = StatusOverdue,
            errorLabelColor = StatusOverdue,
            errorSupportingTextColor = StatusOverdue
        )
    )
}

/** Password input with a Show/Hide toggle (text-based, so no extra icon library is needed). */
@Composable
fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    visible: Boolean,
    onToggleVisible: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    error: String? = null,
    helper: String? = null,
    enabled: Boolean = true,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: () -> Unit = {}
) {
    WattchTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        modifier = modifier,
        leadingIcon = leadingIcon,
        error = error,
        helper = helper,
        enabled = enabled,
        keyboardType = KeyboardType.Password,
        imeAction = imeAction,
        onImeAction = onImeAction,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingContent = {
            TextButton(
                onClick = onToggleVisible,
                modifier = Modifier.semantics {
                    contentDescription = if (visible) "Hide password" else "Show password"
                }
            ) {
                Text(if (visible) "Hide" else "Show", color = MaterialTheme.colorScheme.secondary)
            }
        }
    )
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    loadingText: String = "Please wait…",
    showArrow: Boolean = true
) {
    val source = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .pressScale(source)
            .clip(shape)
            .background(ActionGradient)
            .alpha(if (isLoading) 0.92f else 1f)
            .clickable(
                interactionSource = source,
                indication = ripple(color = Color.White),
                role = Role.Button,
                onClick = { if (!isLoading) onClick() }
            )
            .semantics { if (isLoading) contentDescription = loadingText },
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = isLoading,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
            label = "btn"
        ) { loading ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (loading) {
                    BarLoader(color = Color.White, barHeight = 16.dp)
                    Spacer(Modifier.size(12.dp))
                    Text(loadingText, style = MaterialTheme.typography.labelLarge, color = Color.White)
                } else {
                    Text(text, style = MaterialTheme.typography.labelLarge, color = Color.White)
                    if (showArrow) {
                        Spacer(Modifier.size(8.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

/** Inline banner for form-level errors or confirmations. */
@Composable
fun FormBanner(text: String, isError: Boolean, modifier: Modifier = Modifier) {
    val color = if (isError) StatusOverdue else StatusPaid
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(color.copy(alpha = 0.10f), RoundedCornerShape(12.dp))
            .padding(12.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            if (isError) Icons.Default.Warning else Icons.Default.CheckCircle,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.size(8.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = color)
    }
}

@Composable
fun LabeledCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Row(
        modifier = modifier
            .toggleable(value = checked, onValueChange = onCheckedChange, role = Role.Checkbox)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            colors = CheckboxDefaults.colors(
                checkedColor = MaterialTheme.colorScheme.primary,
                checkmarkColor = Color.White,
                uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        )
        Spacer(Modifier.size(10.dp))
        content()
    }
}

/**
 * Responsive shell for authentication screens, matching the portal's login.
 * Phones: forest hero (logo, tagline) with the form on a rounded white sheet sliding up over it.
 * Wide screens: hero panel on the left, form on the right.
 */
@Composable
fun AuthScreenLayout(
    headline: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit
) {
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val wide = maxWidth >= 840.dp
        if (wide) {
            Row(Modifier.fillMaxSize()) {
                AuthHero(headline, subtitle, Modifier.weight(1f).fillMaxHeight(), roomy = true)
                AuthFormPane(Modifier.weight(1f).fillMaxHeight(), content)
            }
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
            ) {
                AuthHero(headline, subtitle, Modifier.fillMaxWidth(), roomy = false)
                AuthSheet(Modifier.offset(y = (-28).dp).enterAnimation(2, 36.dp), content)
            }
        }
    }
}

@Composable
private fun AuthFormPane(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    Box(modifier, contentAlignment = Alignment.Center) {
        AuthSheet(
            Modifier.widthIn(max = 480.dp).verticalScroll(rememberScrollState()).imePadding().enterAnimation(1),
            content
        )
    }
}

@Composable
private fun AuthSheet(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .padding(horizontal = 24.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        content = content
    )
}

/** Forest-green auth header with the brand, page headline, and supporting copy. */
@Composable
private fun AuthHero(
    headline: String,
    subtitle: String,
    modifier: Modifier,
    roomy: Boolean
) {
    Column(
        modifier
            .background(ForestGradient)
            .padding(horizontal = 24.dp, vertical = if (roomy) 48.dp else 32.dp)
            .padding(bottom = if (roomy) 0.dp else 28.dp),
        verticalArrangement = Arrangement.spacedBy(if (roomy) 28.dp else 20.dp, if (roomy) Alignment.CenterVertically else Alignment.Top)
    ) {
        WattchWordmark(Modifier.enterAnimation(0))
        Column(Modifier.enterAnimation(2), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(headline, style = MaterialTheme.typography.headlineLarge, color = Color.White)
            if (subtitle.isNotBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.82f))
            }
        }
        if (roomy) HeroBars(Modifier.enterAnimation(4))
    }
}

/** Looping bars on a frosted card, the same motif as the portal's login. */
@Composable
private fun HeroBars(modifier: Modifier = Modifier) {
    val heights = listOf(.25f, .35f, .3f, .5f, .4f, .65f, .55f, .8f, .6f, .75f, .5f, .95f, .7f, .85f, .55f, .8f)
    val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "hero")
    Row(
        modifier
            .fillMaxWidth()
            .height(120.dp)
            .background(Color.White.copy(alpha = 0.07f), RoundedCornerShape(20.dp))
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        heights.forEachIndexed { i, h ->
            val k by t.animateFloat(
                0.75f, 1f,
                androidx.compose.animation.core.infiniteRepeatable(
                    tween(1400 + (i % 4) * 200, delayMillis = i * 60, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                    androidx.compose.animation.core.RepeatMode.Reverse
                ),
                label = "h$i"
            )
            Box(Modifier.weight(1f).fillMaxHeight(h * k).background(WattchAccent.copy(alpha = 0.55f), RoundedCornerShape(3.dp)))
        }
    }
}
