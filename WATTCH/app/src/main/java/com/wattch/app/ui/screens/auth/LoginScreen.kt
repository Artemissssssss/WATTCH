
package com.wattch.app.ui.screens.auth

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wattch.app.ui.components.FormBanner
import com.wattch.app.ui.components.PasswordField
import com.wattch.app.ui.components.WattchTextField

private val WattchPrimary = Color(0xFF16502E)
private val WattchDeep = Color(0xFF0F3D23)
private val WattchLift = Color(0xFF2A6B42)
private val WattchMuted = Color(0xFF5B6B61)
private val WattchOutline = Color(0xFFE1E8E2)
private val WattchBackground = Color(0xFFF4F7F4)

@Composable
fun LoginScreen(
    registeredEmail: String?,
    onRegisteredHandled: () -> Unit,
    onRegisterClick: () -> Unit,
    viewModel: LoginViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(registeredEmail) {
        if (registeredEmail != null) {
            viewModel.onRegistered(registeredEmail)
            onRegisteredHandled()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        WattchLift,
                        WattchPrimary,
                        WattchDeep
                    )
                )
            )
    ) {

        // BRAND HEADER
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 24.dp,
                    top = 28.dp,
                    end = 24.dp,
                    bottom = 24.dp
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // LOGO - KEPT UNCHANGED
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.size(40.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFE8F5E9)
                ) {
                    Canvas(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        val iconSize = 23.dp.toPx()
                        val left = (size.width - iconSize) / 2f
                        val top = (size.height - iconSize) / 2f
                        val scale = iconSize / 24f

                        val zap = Path().apply {
                            moveTo(left + 4f * scale, top + 14f * scale)
                            cubicTo(
                                left + 3.2f * scale, top + 14f * scale,
                                left + 2.75f * scale, top + 13.08f * scale,
                                left + 3.25f * scale, top + 12.45f * scale
                            )
                            lineTo(left + 13.15f * scale, top + 0.35f * scale)
                            cubicTo(
                                left + 13.75f * scale, top - 0.35f * scale,
                                left + 14.9f * scale, top + 0.15f * scale,
                                left + 14.65f * scale, top + 1.05f * scale
                            )
                            lineTo(left + 12f * scale, top + 9f * scale)
                            lineTo(left + 19f * scale, top + 9f * scale)
                            cubicTo(
                                left + 19.8f * scale, top + 9f * scale,
                                left + 20.25f * scale, top + 9.92f * scale,
                                left + 19.75f * scale, top + 10.55f * scale
                            )
                            lineTo(left + 9.85f * scale, top + 22.65f * scale)
                            cubicTo(
                                left + 9.25f * scale, top + 23.35f * scale,
                                left + 8.1f * scale, top + 22.85f * scale,
                                left + 8.35f * scale, top + 21.95f * scale
                            )
                            lineTo(left + 11f * scale, top + 15f * scale)
                            lineTo(left + 4f * scale, top + 15f * scale)
                            close()
                        }

                        drawPath(
                            path = zap,
                            color = Color(0xFF2E7D32)
                        )
                    }
                }

                Column {
                    Text(
                        text = "WATTCH",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )

                    Text(
                        text = "ENERGY MANAGEMENT",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.6.sp
                    )
                }
            }

            // WELCOME TEXT
            Column(
                modifier = Modifier.padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Welcome back",
                    color = Color.White,
                    fontSize = 32.sp,
                    lineHeight = 36.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.8).sp
                )

                Text(
                    text = "Sign in to track your dorm room's energy usage and monthly bills.",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 14.sp,
                    lineHeight = 21.sp
                )
            }
        }

        // WHITE LOGIN FORM SHEET
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .shadow(
                    elevation = 12.dp,
                    shape = RoundedCornerShape(
                        topStart = 28.dp,
                        topEnd = 28.dp
                    )
                )
                .clip(
                    RoundedCornerShape(
                        topStart = 28.dp,
                        topEnd = 28.dp
                    )
                )
                .background(Color.White)
                .padding(
                    horizontal = 24.dp,
                    vertical = 24.dp
                )
        ) {

            // SCROLLABLE FORM CONTENT
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {

                state.infoMessage?.let {
                    FormBanner(it, isError = false)
                }

                state.formError?.let {
                    FormBanner(it, isError = true)
                }

                // EMAIL FIELD
                LoginInputField(
                    value = state.email,
                    onValueChange = viewModel::onEmailChange,
                    label = "Email address",
                    leadingIcon = Icons.Default.Email,
                    error = state.emailError,
                    enabled = !state.isLoading,
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                )

                // PASSWORD FIELD
                LoginPasswordInput(
                    value = state.password,
                    onValueChange = viewModel::onPasswordChange,
                    visible = state.passwordVisible,
                    onToggleVisible = viewModel::togglePasswordVisible,
                    error = state.passwordError,
                    enabled = !state.isLoading,
                    onImeAction = viewModel::login
                )

                // REMEMBER ME AND FORGOT PASSWORD
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clickable(enabled = !state.isLoading, role = Role.Checkbox) {
                                viewModel.onRememberChange(!state.rememberMe)
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Checkbox(
                            checked = state.rememberMe,
                            onCheckedChange = viewModel::onRememberChange,
                            enabled = !state.isLoading,
                            modifier = Modifier.size(20.dp),
                            colors = CheckboxDefaults.colors(
                                checkedColor = WattchPrimary,
                                uncheckedColor = WattchOutline,
                                checkmarkColor = Color.White
                            )
                        )

                        Text(
                            text = "Remember me",
                            color = WattchPrimary,
                            fontSize = 14.sp
                        )
                    }

                    Text(
                        text = "Forgot password?",
                        color = WattchPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable(enabled = !state.isLoading, role = Role.Button) {
                                viewModel.openForgot()
                            }
                            .padding(horizontal = 4.dp, vertical = 8.dp)
                    )
                }

                // LOGIN BUTTON
                Button(
                    onClick = viewModel::login,
                    enabled = !state.isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WattchPrimary,
                        contentColor = Color.White,
                        disabledContainerColor = WattchPrimary.copy(alpha = 0.6f)
                    ),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = 2.dp,
                        pressedElevation = 0.dp
                    )
                ) {
                    if (state.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = "Log in",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // BOTTOM REGISTER SECTION
            Spacer(modifier = Modifier.height(16.dp))

            HorizontalDivider(color = WattchOutline)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "New to Wattch?",
                    color = WattchMuted,
                    fontSize = 14.sp
                )

                Text(
                    text = "Create account",
                    color = WattchPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable(enabled = !state.isLoading, role = Role.Button) {
                            onRegisterClick()
                        }
                        .padding(
                            start = 10.dp,
                            end = 10.dp,
                            top = 8.dp,
                            bottom = 8.dp
                        )
                )
            }
        }
    }

    // FORGOT PASSWORD DIALOG
    state.forgot?.let { forgot ->
        ForgotPasswordDialog(
            state = forgot,
            onEmailChange = viewModel::onForgotEmailChange,
            onPasswordChange = viewModel::onForgotPasswordChange,
            onConfirmChange = viewModel::onForgotConfirmChange,
            onToggleVisible = viewModel::toggleForgotPasswordVisible,
            onSubmit = viewModel::submitForgot,
            onDismiss = viewModel::closeForgot
        )
    }
}

@Composable
private fun LoginInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    leadingIcon: ImageVector,
    error: String?,
    enabled: Boolean,
    keyboardType: KeyboardType,
    imeAction: ImeAction
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            color = WattchPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )

        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = WattchPrimary,
                fontSize = 14.sp
            ),
            cursorBrush = SolidColor(WattchPrimary),
            keyboardOptions = KeyboardOptions(
                keyboardType = keyboardType,
                imeAction = imeAction
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(WattchBackground)
                .border(
                    width = 1.dp,
                    color = if (error != null) Color(0xFFC0392B) else WattchOutline,
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(horizontal = 16.dp),
            decorationBox = { innerTextField ->
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = WattchMuted,
                        modifier = Modifier.size(20.dp)
                    )

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (value.isEmpty()) {
                            Text(
                                text = label,
                                color = WattchMuted.copy(alpha = 0.7f),
                                fontSize = 14.sp
                            )
                        }

                        innerTextField()
                    }
                }
            }
        )

        if (error != null) {
            Text(
                text = error,
                color = Color(0xFFC0392B),
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun LoginPasswordInput(
    value: String,
    onValueChange: (String) -> Unit,
    visible: Boolean,
    onToggleVisible: () -> Unit,
    error: String?,
    enabled: Boolean,
    onImeAction: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "Password",
            color = WattchPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )

        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = WattchPrimary,
                fontSize = 14.sp
            ),
            cursorBrush = SolidColor(WattchPrimary),
            visualTransformation = if (visible) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = { onImeAction() }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(WattchBackground)
                .border(
                    width = 1.dp,
                    color = if (error != null) Color(0xFFC0392B) else WattchOutline,
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(
                    start = 16.dp,
                    top = 8.dp,
                    end = 8.dp,
                    bottom = 8.dp
                ),
            decorationBox = { innerTextField ->
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = WattchMuted,
                        modifier = Modifier.size(20.dp)
                    )

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (value.isEmpty()) {
                            Text(
                                text = "Password",
                                color = WattchMuted.copy(alpha = 0.7f),
                                fontSize = 14.sp
                            )
                        }

                        innerTextField()
                    }

                    Text(
                        text = if (visible) "Hide" else "Show",
                        color = WattchPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable(
                                enabled = enabled,
                                role = Role.Button,
                                onClick = onToggleVisible
                            )
                            .padding(horizontal = 8.dp)
                    )
                }
            }
        )

        if (error != null) {
            Text(
                text = error,
                color = Color(0xFFC0392B),
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun ForgotPasswordDialog(
    state: ForgotPasswordState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmChange: (String) -> Unit,
    onToggleVisible: () -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {
            if (!state.isLoading) onDismiss()
        },
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                "Reset password",
                color = MaterialTheme.colorScheme.primary
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.formError?.let {
                    FormBanner(it, isError = true)
                }

                WattchTextField(
                    value = state.email,
                    onValueChange = onEmailChange,
                    label = "Email",
                    leadingIcon = Icons.Default.Email,
                    error = state.emailError,
                    enabled = !state.isLoading,
                    keyboardType = KeyboardType.Email
                )

                PasswordField(
                    value = state.newPassword,
                    onValueChange = onPasswordChange,
                    label = "New password",
                    visible = state.passwordVisible,
                    onToggleVisible = onToggleVisible,
                    leadingIcon = Icons.Default.Lock,
                    error = state.passwordError,
                    enabled = !state.isLoading
                )

                PasswordField(
                    value = state.confirmPassword,
                    onValueChange = onConfirmChange,
                    label = "Confirm new password",
                    visible = state.passwordVisible,
                    onToggleVisible = onToggleVisible,
                    leadingIcon = Icons.Default.Lock,
                    error = state.confirmError,
                    enabled = !state.isLoading,
                    imeAction = ImeAction.Done,
                    onImeAction = onSubmit
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onSubmit,
                enabled = !state.isLoading
            ) {
                Text(
                    if (state.isLoading) "Updating..." else "Reset password",
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !state.isLoading
            ) {
                Text(
                    "Cancel",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    )
}
