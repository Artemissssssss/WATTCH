
package com.wattch.app.ui.screens.profile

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
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wattch.app.data.SampleData
import com.wattch.app.data.SessionUser

private val ProfileGreen = Color(0xFF16502E)
private val ProfileGreenDeep = Color(0xFF0F3D23)
private val ProfileGreenLift = Color(0xFF2A6B42)
private val ProfileSecondary = Color(0xFF2E8B34)
private val ProfileTertiary = Color(0xFFA6D99B)
private val ProfileTertiaryContainer = Color(0xFFE3F1E1)
private val ProfileBackground = Color(0xFFF4F7F4)
private val ProfileSurface = Color(0xFFFFFFFF)
private val ProfileMuted = Color(0xFF5B6B61)
private val ProfileOutline = Color(0xFFE1E8E2)
private val ProfileError = Color(0xFFC0392B)

@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: ProfileViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(message) {
        val text = message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(text)
        viewModel.messageShown()
    }

    val user = state.user ?: SessionUser(
        SampleData.userName,
        SampleData.userEmail,
        SampleData.dormitory,
        SampleData.room
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        ProfileTertiaryContainer.copy(alpha = 0.8f),
                        ProfileBackground,
                        ProfileBackground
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
            ProfileHeader(onBack = onBack)

            Spacer(Modifier.height(16.dp))

            ProfileIdentityCard(
                initials = user.initials,
                name = user.fullName,
                email = user.email
            )

            Spacer(Modifier.height(24.dp))

            ProfileSectionTitle("Room")

            ProfileRoomCard(
                dormitory = user.dormitory,
                room = user.room
            )

            Spacer(Modifier.height(24.dp))

            ProfileSectionTitle("Settings")

            ProfileSettingsCard(
                onClick = onOpenSettings
            )

            Spacer(Modifier.height(24.dp))

            ProfileSectionTitle("Account")

            ProfileLogoutButton(
                onClick = viewModel::askLogout
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 430.dp)
                .fillMaxWidth()
                .padding(16.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                shape = RoundedCornerShape(14.dp),
                containerColor = ProfileGreen,
                contentColor = Color.White
            )
        }
    }

    if (state.showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = viewModel::cancelLogout,
            containerColor = ProfileSurface,
            title = {
                Text(
                    text = "Log out?",
                    color = ProfileGreen,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "You'll return to login. Your data stays saved.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ProfileMuted
                )
            },
            confirmButton = {
                TextButton(
                    onClick = viewModel::confirmLogout
                ) {
                    Text(
                        text = "Log out",
                        color = ProfileError
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = viewModel::cancelLogout
                ) {
                    Text(
                        text = "Cancel",
                        color = ProfileMuted
                    )
                }
            }
        )
    }
}

@Composable
private fun ProfileHeader(
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 20.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .shadow(2.dp, CircleShape)
                .clip(CircleShape)
                .background(ProfileSurface)
                .border(1.dp, ProfileOutline, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = ProfileGreen
                )
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Profile",
                fontSize = 28.sp,
                lineHeight = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                color = ProfileGreen
            )

            Box(
                modifier = Modifier
                    .width(32.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(ProfileSecondary)
            )
        }
    }
}

@Composable
private fun ProfileIdentityCard(
    initials: String,
    name: String,
    email: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 14.dp,
                shape = RoundedCornerShape(28.dp),
                ambientColor = ProfileGreen.copy(alpha = 0.12f),
                spotColor = ProfileGreen.copy(alpha = 0.18f)
            )
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        ProfileGreenLift,
                        ProfileGreen,
                        ProfileGreenDeep
                    )
                )
            )
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(ProfileTertiary),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initials,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Bold,
                color = ProfileGreen
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = name,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = email,
                fontSize = 14.sp,
                lineHeight = 21.sp,
                color = Color.White.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProfileSectionTitle(
    title: String
) {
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
                .background(ProfileSecondary)
        )

        Text(
            text = title,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.SemiBold,
            color = ProfileGreen
        )
    }
}

@Composable
private fun ProfileRoomCard(
    dormitory: String,
    room: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(28.dp),
                ambientColor = ProfileGreen.copy(alpha = 0.04f),
                spotColor = ProfileGreen.copy(alpha = 0.06f)
            )
            .clip(RoundedCornerShape(28.dp))
            .background(ProfileSurface)
            .border(
                width = 1.dp,
                color = ProfileOutline,
                shape = RoundedCornerShape(28.dp)
            )
            .padding(16.dp)
    ) {
        ProfileRoomInfoRow(
            icon = Icons.Default.Home,
            label = "Dormitory",
            value = dormitory
        )

        Spacer(Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(ProfileOutline)
        )

        Spacer(Modifier.height(16.dp))

        ProfileRoomInfoRow(
            icon = Icons.Default.Star,
            label = "Room",
            value = room
        )
    }
}

@Composable
private fun ProfileRoomInfoRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(ProfileTertiaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ProfileGreen,
                modifier = Modifier.size(20.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Medium,
                color = ProfileMuted
            )

            Text(
                text = value,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = ProfileGreen,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProfileSettingsCard(
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(20.dp),
                ambientColor = ProfileGreen.copy(alpha = 0.04f),
                spotColor = ProfileGreen.copy(alpha = 0.06f)
            )
            .clip(RoundedCornerShape(20.dp))
            .background(ProfileSurface)
            .border(
                width = 1.dp,
                color = ProfileOutline,
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(ProfileTertiaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = null,
                tint = ProfileGreen,
                modifier = Modifier.size(20.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "App settings",
                fontSize = 16.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = ProfileGreen
            )

            Text(
                text = "Alerts and password",
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = ProfileMuted
            )
        }

        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = ProfileMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ProfileLogoutButton(
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(CircleShape)
            .background(ProfileSurface)
            .border(
                width = 1.dp,
                color = ProfileError.copy(alpha = 0.4f),
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
            contentDescription = null,
            tint = ProfileError,
            modifier = Modifier.size(18.dp)
        )

        Spacer(Modifier.width(8.dp))

        Text(
            text = "Log out",
            fontSize = 15.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.SemiBold,
            color = ProfileError
        )
    }
}
