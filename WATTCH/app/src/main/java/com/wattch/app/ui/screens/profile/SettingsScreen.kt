
package com.wattch.app.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wattch.app.data.SampleData
import com.wattch.app.ui.components.FormBanner
import com.wattch.app.ui.components.PasswordField
import com.wattch.app.util.toPeso

private const val APP_VERSION = "0.1.0"

private val SettingsGreen = Color(0xFF16502E)
private val SettingsSecondary = Color(0xFF2E8B34)
private val SettingsBackground = Color(0xFFF4F7F4)
private val SettingsSurface = Color(0xFFFFFFFF)
private val SettingsSurfaceVariant = Color(0xFFE8F0E9)
private val SettingsOutline = Color(0xFFE1E8E2)
private val SettingsMuted = Color(0xFF5B6B61)
private val SettingsTertiaryContainer = Color(0xFFE3F1E1)

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = viewModel()
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val password by viewModel.password.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    var showAbout by remember { mutableStateOf(false) }
    var showPrivacy by remember { mutableStateOf(false) }

    LaunchedEffect(message) {
        val text = message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(text)
        viewModel.messageShown()
    }

    val prefs = settings.notifications

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        SettingsTertiaryContainer.copy(alpha = 0.8f),
                        SettingsBackground,
                        SettingsBackground
                    )
                )
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 430.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            SettingsHeader(onBack = onBack)

            Spacer(Modifier.height(20.dp))

            // NOTIFICATIONS
            SettingsSectionTitle("Notifications")

            SettingsCard {
                SettingsSwitchRow(
                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
                    title = "Bill reminders",
                    description = "Due and overdue",
                    checked = prefs.billReminders,
                    onCheckedChange = { enabled ->
                        viewModel.setNotifications {
                            it.copy(billReminders = enabled)
                        }
                    },
                    isFirst = true
                )

                SettingsDivider()

                SettingsSwitchRow(
                    icon = Icons.Default.Warning,
                    title = "High usage alerts",
                    description = "Sudden rises",
                    checked = prefs.highUsageAlerts,
                    onCheckedChange = { enabled ->
                        viewModel.setNotifications {
                            it.copy(highUsageAlerts = enabled)
                        }
                    }
                )

                SettingsDivider()

                SettingsSwitchRow(
                    icon = Icons.Default.EventAvailable,
                    title = "Attendance reminders",
                    description = "Check in and out",
                    checked = prefs.attendanceReminders,
                    onCheckedChange = { enabled ->
                        viewModel.setNotifications {
                            it.copy(attendanceReminders = enabled)
                        }
                    },
                    isLast = true
                )
            }

            Spacer(Modifier.height(20.dp))

            // SECURITY AND RATE
            SettingsSectionTitle("Security & Rate")

            SettingsCard {
                SettingsInfoRow(
                    icon = Icons.Default.Lock,
                    title = "Change password",
                    description = "8+ characters, letter and number",
                    onClick = viewModel::openPassword,
                    showArrow = true,
                    isFirst = true
                )

                SettingsDivider()

                SettingsInfoRow(
                    icon = Icons.Default.Bolt,
                    title = "Electricity rate",
                    description = "${SampleData.ratePerKwh.toPeso()} per kWh",
                    isLast = true
                )
            }

            Spacer(Modifier.height(20.dp))

            // ABOUT
            SettingsSectionTitle("About")

            SettingsCard {
                SettingsInfoRow(
                    icon = Icons.Default.Info,
                    title = "About WATTCH",
                    description = "Version $APP_VERSION",
                    onClick = { showAbout = true },
                    showArrow = true,
                    isFirst = true
                )

                SettingsDivider()

                SettingsInfoRow(
                    icon = Icons.Default.Shield,
                    title = "Privacy information",
                    description = "How your data is handled",
                    onClick = { showPrivacy = true },
                    showArrow = true,
                    isLast = true
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                shape = RoundedCornerShape(14.dp),
                containerColor = SettingsGreen,
                contentColor = Color.White
            )
        }
    }

    password?.let { form ->
        ChangePasswordDialog(form, viewModel)
    }

    if (showAbout) {
        WattchSettingsInfoDialog(
            title = "About WATTCH",
            sections = listOf(
                "" to "WATTCH helps dormitory residents monitor their appliances, estimate electricity use and cost, and understand their monthly electricity contributions.",
                "Version" to APP_VERSION,
                "Personal estimates" to "Personal appliance estimates are based on the appliance details entered by the user. Actual electricity costs may differ.",
                "Shared room billing" to "Shared room contributions are calculated using building and room meter readings, attendance records, and the building's billing information.",
                "Payments" to "WATTCH provides billing information and estimates. It does not process actual electricity payments."
            ),
            onDismiss = { showAbout = false }
        )
    }

    if (showPrivacy) {
        WattchSettingsInfoDialog(
            title = "Privacy information",
            sections = listOf(
                "What WATTCH stores" to "WATTCH may store your account information, name, email, dormitory and room details, appliance information, attendance records, electricity estimates, billing records, and app settings.",
                "Where it is stored" to "Account and shared billing information are stored using Firebase services. Some app preferences may also be stored locally on your device.",
                "Your password" to "WATTCH uses Firebase Authentication to handle account authentication. Your password is not stored as ordinary readable text in the app's Firestore records.",
                "Logging out" to "Logging out ends your current session. It does not automatically delete your account or saved cloud records.",
                "Removing your data" to "Uninstalling the app does not automatically delete information stored in Firebase. Account or data deletion must be handled through the appropriate account or administrator process."
            ),
            onDismiss = { showPrivacy = false }
        )
    }
}

@Composable
private fun SettingsHeader(onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 20.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .shadow(2.dp, CircleShape)
                .clip(CircleShape)
                .background(SettingsSurface)
                .border(1.dp, SettingsOutline, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = SettingsGreen
                )
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Settings",
                fontSize = 28.sp,
                lineHeight = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                color = SettingsGreen
            )

            Box(
                modifier = Modifier
                    .width(32.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(SettingsSecondary)
            )
        }
    }
}

@Composable
private fun SettingsSectionTitle(title: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(16.dp)
                .clip(RoundedCornerShape(50))
                .background(SettingsSecondary)
        )

        Text(
            text = title,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.SemiBold,
            color = SettingsGreen
        )
    }
}

@Composable
private fun SettingsCard(
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = SettingsGreen.copy(alpha = 0.04f),
                spotColor = SettingsGreen.copy(alpha = 0.06f)
            )
            .clip(RoundedCornerShape(16.dp))
            .background(SettingsSurface)
            .border(
                width = 1.dp,
                color = SettingsOutline,
                shape = RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 16.dp, vertical = 16.dp),
        content = content
    )
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        color = SettingsOutline,
        thickness = 1.dp
    )
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    isFirst: Boolean = false,
    isLast: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                onCheckedChange(!checked)
            }
            .padding(
                top = if (isFirst) 0.dp else 12.dp,
                bottom = if (isLast) 0.dp else 12.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = SettingsGreen,
            modifier = Modifier.size(20.dp)
        )

        Spacer(Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                fontSize = 15.sp,
                lineHeight = 21.sp,
                fontWeight = FontWeight.SemiBold,
                color = SettingsGreen
            )

            Text(
                text = description,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = SettingsMuted
            )
        }

        Spacer(Modifier.width(8.dp))

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = SettingsSurface,
                checkedTrackColor = SettingsGreen,
                checkedBorderColor = SettingsGreen,
                uncheckedThumbColor = SettingsMuted,
                uncheckedTrackColor = SettingsSurfaceVariant,
                uncheckedBorderColor = SettingsOutline
            )
        )
    }
}

@Composable
private fun SettingsInfoRow(
    icon: ImageVector,
    title: String,
    description: String,
    onClick: (() -> Unit)? = null,
    showArrow: Boolean = false,
    isFirst: Boolean = false,
    isLast: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
            .padding(
                top = if (isFirst) 0.dp else 12.dp,
                bottom = if (isLast) 0.dp else 12.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = SettingsGreen,
            modifier = Modifier.size(20.dp)
        )

        Spacer(Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                fontSize = 15.sp,
                lineHeight = 21.sp,
                fontWeight = FontWeight.SemiBold,
                color = SettingsGreen
            )

            Text(
                text = description,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = SettingsMuted
            )
        }

        if (showArrow) {
            Spacer(Modifier.width(8.dp))

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = SettingsMuted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun ChangePasswordDialog(
    form: ChangePasswordState,
    viewModel: SettingsViewModel
) {
    AlertDialog(
        onDismissRequest = viewModel::closePassword,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                "Change password",
                color = MaterialTheme.colorScheme.primary
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                form.formError?.let {
                    FormBanner(it, isError = true)
                }

                PasswordField(
                    value = form.current,
                    onValueChange = viewModel::onCurrentChange,
                    label = "Current password",
                    visible = form.currentVisible,
                    onToggleVisible = viewModel::toggleCurrentVisible,
                    error = form.currentError,
                    enabled = !form.isLoading
                )

                PasswordField(
                    value = form.newPassword,
                    onValueChange = viewModel::onNewChange,
                    label = "New password",
                    visible = form.newVisible,
                    onToggleVisible = viewModel::toggleNewVisible,
                    error = form.newError,
                    helper = "8+ characters, letter and number",
                    enabled = !form.isLoading
                )

                PasswordField(
                    value = form.confirm,
                    onValueChange = viewModel::onConfirmChange,
                    label = "Confirm new password",
                    visible = form.confirmVisible,
                    onToggleVisible = viewModel::toggleConfirmVisible,
                    error = form.confirmError,
                    enabled = !form.isLoading,
                    imeAction = ImeAction.Done,
                    onImeAction = viewModel::submitPassword
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = viewModel::submitPassword,
                enabled = !form.isLoading
            ) {
                Text(
                    if (form.isLoading) "Saving…" else "Change password",
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = viewModel::closePassword,
                enabled = !form.isLoading
            ) {
                Text(
                    "Cancel",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    )
}

@Composable
private fun WattchSettingsInfoDialog(
    title: String,
    sections: List<Pair<String, String>>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                sections.forEach { (heading, description) ->
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (heading.isNotBlank()) {
                            Text(
                                text = heading,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 14.sp
                            )
                        }

                        Text(
                            text = description,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    "Close",
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    )
}
