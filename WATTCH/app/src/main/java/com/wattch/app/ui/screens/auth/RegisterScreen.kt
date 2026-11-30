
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wattch.app.ui.components.FormBanner
import com.wattch.app.ui.theme.StatusOverdue

private val RegisterPrimary = Color(0xFF16502E)
private val RegisterDeep = Color(0xFF0F3D23)
private val RegisterLift = Color(0xFF2A6B42)
private val RegisterMuted = Color(0xFF5B6B61)
private val RegisterOutline = Color(0xFFE1E8E2)
private val RegisterBackground = Color(0xFFF4F7F4)

@Composable
fun RegisterScreen(
    onRegistered: (String) -> Unit,
    onBackToLogin: () -> Unit,
    viewModel: RegisterViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.registered.collect {
            onRegistered(it)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        RegisterLift,
                        RegisterPrimary,
                        RegisterDeep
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

            // SAME LOGO AS LOGIN SCREEN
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

            // HEADER TEXT
            Column(
                modifier = Modifier.padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Create your account",
                    color = Color.White,
                    fontSize = 32.sp,
                    lineHeight = 36.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.8).sp
                )

                Text(
                    text = "Use the invitation code from your dormitory admin to get started.",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 14.sp,
                    lineHeight = 21.sp
                )
            }
        }

        // WHITE REGISTRATION FORM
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

            // SCROLLABLE FORM
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {

                state.formError?.let {
                    FormBanner(it, isError = true)
                }

                // FULL NAME
                RegisterInputField(
                    value = state.fullName,
                    onValueChange = viewModel::onNameChange,
                    label = "Full name",
                    placeholder = "Enter your full name",
                    leadingIcon = Icons.Default.Person,
                    error = state.nameError,
                    enabled = !state.isLoading,
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                )

                // EMAIL
                RegisterInputField(
                    value = state.email,
                    onValueChange = viewModel::onEmailChange,
                    label = "Email address",
                    placeholder = "Enter your email address",
                    leadingIcon = Icons.Default.Email,
                    error = state.emailError,
                    enabled = !state.isLoading,
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                )

                // PASSWORD
                RegisterPasswordField(
                    value = state.password,
                    onValueChange = { value ->
                        viewModel.onPasswordChange(value)
                        viewModel.onConfirmChange(value)
                    },
                    visible = state.passwordVisible,
                    onToggleVisible = viewModel::togglePasswordVisible,
                    error = state.passwordError,
                    enabled = !state.isLoading
                )

                // INVITATION CODE
                RegisterInputField(
                    value = state.dormCode,
                    onValueChange = viewModel::onCodeChange,
                    label = "Invitation code",
                    placeholder = "Enter 8-character code",
                    leadingIcon = Icons.Default.Home,
                    error = state.codeError,
                    helper = "8-character code from your dorm admin (e.g. 6F7X885A)",
                    enabled = !state.isLoading,
                    capitalization = KeyboardCapitalization.Characters,
                    imeAction = ImeAction.Done,
                    onImeAction = viewModel::register
                )

                // TERMS AND CONDITIONS
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = state.acceptedTerms,
                            onCheckedChange = viewModel::onTermsChange,
                            enabled = !state.isLoading,
                            modifier = Modifier.size(24.dp),
                            colors = CheckboxDefaults.colors(
                                checkedColor = RegisterPrimary,
                                uncheckedColor = RegisterOutline,
                                checkmarkColor = Color.White
                            )
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 8.dp)
                        ) {
                            Text(
                                text = "I agree to the WATTCH Terms and Conditions.",
                                color = RegisterPrimary,
                                fontSize = 13.sp,
                                lineHeight = 19.sp
                            )

                            Text(
                                text = "Read terms",
                                color = RegisterPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = TextDecoration.Underline,
                                modifier = Modifier
                                    .clickable {
                                        viewModel.showTerms(true)
                                    }
                                    .padding(vertical = 4.dp)
                            )
                        }
                    }

                    state.termsError?.let {
                        Text(
                            text = it,
                            color = StatusOverdue,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                }

                // CREATE ACCOUNT BUTTON
                Button(
                    onClick = viewModel::register,
                    enabled = !state.isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RegisterPrimary,
                        contentColor = Color.White,
                        disabledContainerColor = RegisterPrimary.copy(alpha = 0.6f)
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
                            text = "Create account",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // BOTTOM LOGIN SECTION
            Spacer(modifier = Modifier.height(16.dp))

            HorizontalDivider(color = RegisterOutline)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Already have an account?",
                    color = RegisterMuted,
                    fontSize = 14.sp
                )

                Text(
                    text = "Log in",
                    color = RegisterPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier
                        .clickable(enabled = !state.isLoading) {
                            onBackToLogin()
                        }
                        .padding(
                            start = 6.dp,
                            top = 8.dp,
                            bottom = 8.dp
                        )
                )
            }
        }
    }

    // TERMS DIALOG
    if (state.showTerms) {
        AlertDialog(
            onDismissRequest = {
                viewModel.showTerms(false)
            },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    "Terms and Conditions",
                    color = MaterialTheme.colorScheme.primary
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TERMS.forEach {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = viewModel::acceptTerms
                ) {
                    Text(
                        "I agree",
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        viewModel.showTerms(false)
                    }
                ) {
                    Text(
                        "Close",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        )
    }
}

@Composable
private fun RegisterInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    leadingIcon: ImageVector,
    error: String?,
    enabled: Boolean,
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    imeAction: ImeAction = ImeAction.Next,
    helper: String? = null,
    onImeAction: (() -> Unit)? = null
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            color = RegisterPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )

        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = RegisterPrimary,
                fontSize = 14.sp
            ),
            cursorBrush = SolidColor(RegisterPrimary),
            keyboardOptions = KeyboardOptions(
                keyboardType = keyboardType,
                capitalization = capitalization,
                imeAction = imeAction
            ),
            keyboardActions = KeyboardActions(
                onNext = {},
                onDone = {
                    onImeAction?.invoke()
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(RegisterBackground)
                .border(
                    width = 1.dp,
                    color = if (error != null) {
                        Color(0xFFC0392B)
                    } else {
                        RegisterOutline
                    },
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
                        tint = RegisterMuted,
                        modifier = Modifier.size(20.dp)
                    )

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                color = RegisterMuted.copy(alpha = 0.7f),
                                fontSize = 14.sp
                            )
                        }

                        innerTextField()
                    }
                }
            }
        )

        helper?.let {
            Text(
                text = it,
                color = RegisterMuted,
                fontSize = 11.sp,
                lineHeight = 16.sp
            )
        }

        error?.let {
            Text(
                text = it,
                color = Color(0xFFC0392B),
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun RegisterPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    visible: Boolean,
    onToggleVisible: () -> Unit,
    error: String?,
    enabled: Boolean
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "Password",
            color = RegisterPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )

        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = RegisterPrimary,
                fontSize = 14.sp
            ),
            cursorBrush = SolidColor(RegisterPrimary),
            visualTransformation = if (visible) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Next
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(RegisterBackground)
                .border(
                    width = 1.dp,
                    color = if (error != null) {
                        Color(0xFFC0392B)
                    } else {
                        RegisterOutline
                    },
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
                        tint = RegisterMuted,
                        modifier = Modifier.size(20.dp)
                    )

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (value.isEmpty()) {
                            Text(
                                text = "8+ characters, letter and number",
                                color = RegisterMuted.copy(alpha = 0.7f),
                                fontSize = 13.sp
                            )
                        }

                        innerTextField()
                    }

                    Text(
                        text = if (visible) "Hide" else "Show",
                        color = RegisterPrimary,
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

        error?.let {
            Text(
                text = it,
                color = Color(0xFFC0392B),
                fontSize = 12.sp
            )
        }
    }
}

private val TERMS = listOf(
    "1. Prototype. WATTCH is an early prototype. Features and data may change or be reset at any time.",
    "2. Your account. Your account details are saved only on this device. Keep your password private; you are responsible for activity under your account.",
    "3. Estimates. Usage and bill figures are estimates based on the information you enter and are not official utility charges.",
    "4. Dormitory use. Use WATTCH in line with your dormitory's rules, and only with the room or invitation you were given.",
    "5. Privacy. No account data is sent online in this prototype."
)
