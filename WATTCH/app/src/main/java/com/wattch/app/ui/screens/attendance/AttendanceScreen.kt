
package com.wattch.app.ui.screens.attendance

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wattch.app.ui.components.EmptyStateCard
import com.wattch.app.ui.components.PulsingDot
import com.wattch.app.ui.components.ScreenColumn
import com.wattch.app.ui.components.SectionTitle
import com.wattch.app.ui.components.StatTile
import com.wattch.app.ui.components.StatusChip
import com.wattch.app.ui.components.WattchCard
import com.wattch.app.ui.theme.StatusOverdue
import com.wattch.app.ui.theme.StatusPaid
import com.wattch.app.ui.theme.StatusPending
import kotlinx.coroutines.flow.collectLatest

@Composable
fun AttendanceScreen(
    viewModel: AttendanceViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isProcessing by viewModel.isProcessing.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var lastMessageIsError by remember { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refresh()
    }

    LaunchedEffect(viewModel) {
        viewModel.messages.collectLatest { message ->
            lastMessageIsError = message.isError
            snackbarHostState.showSnackbar(message.text)
        }
    }

    Box(Modifier.fillMaxSize()) {
        ScreenColumn(
            title = "Attendance",
            subtitle = state.location
        ) {
            TodayCard(
                state = state,
                isProcessing = isProcessing,
                onCheckIn = viewModel::checkIn,
                onCheckOut = viewModel::checkOut
            )

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatTile(
                    "Days Present",
                    "${state.totalPresent}",
                    "Recorded days",
                    Modifier.weight(1f)
                )

                StatTile(
                    "Days Away",
                    "${state.totalAbsent}",
                    "Recorded days",
                    Modifier.weight(1f)
                )
            }

            SectionTitle("Recent History")

            if (state.history.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.DateRange,
                    title = "No attendance yet",
                    message = "Tap Check in to start."
                )
            } else {
                state.history.forEach { group ->
                    HistoryGroupCard(group)
                }
            }

            Spacer(Modifier.height(16.dp))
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
                containerColor = if (lastMessageIsError) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.primary
                },
                contentColor = if (lastMessageIsError) {
                    MaterialTheme.colorScheme.onError
                } else {
                    MaterialTheme.colorScheme.onPrimary
                }
            )
        }
    }
}

@Composable
private fun TodayCard(
    state: AttendanceUiState,
    isProcessing: Boolean,
    onCheckIn: () -> Unit,
    onCheckOut: () -> Unit
) {
    // isPresent means a record exists for today.
    // A missing checkout time means the user is still checked in.
    val isCheckedIn = state.isPresent && state.checkOutText == "—"
    val isCheckedOut = state.isPresent && state.checkOutText != "—"

    val statusColor = when {
        isCheckedIn -> StatusPaid
        isCheckedOut -> StatusPaid
        else -> StatusPending
    }

    val statusLabel = when {
        isCheckedIn -> "Checked In"
        isCheckedOut -> "Checked Out"
        else -> "Not Checked In"
    }

    WattchCard {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = state.dateLabel,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(Modifier.height(18.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .background(
                            statusColor.copy(alpha = 0.12f),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (state.isPresent) {
                            Icons.Default.CheckCircle
                        } else {
                            Icons.Default.DateRange
                        },
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(27.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 14.dp)
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.titleLarge,
                        color = statusColor
                    )

                    Spacer(Modifier.height(3.dp))

                    Text(
                        text = when {
                            isCheckedIn ->
                                "Room occupancy logged for today"

                            isCheckedOut ->
                                "Your attendance has been completed"

                            else ->
                                "Check in when you arrive at your room"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (isCheckedIn) {
                    PulsingDot(color = statusColor)
                }
            }

            Spacer(Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TimeCell(
                    label = "Check-in time",
                    value = state.checkInText,
                    modifier = Modifier.weight(1f)
                )

                TimeCell(
                    label = "Check-out time",
                    value = state.checkOutText,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(20.dp))

            when {
                isCheckedIn -> {
                    Button(
                        onClick = onCheckOut,
                        enabled = !isProcessing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White
                        )
                    ) {
                        if (isProcessing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(19.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )

                            Spacer(Modifier.width(8.dp))

                            Text("Check out")
                        }
                    }
                }

                isCheckedOut -> {
                    OutlinedButton(
                        onClick = {},
                        enabled = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outline
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            disabledContentColor = StatusPaid
                        )
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )

                        Spacer(Modifier.width(8.dp))

                        Text("Attendance completed")
                    }
                }

                else -> {
                    Button(
                        onClick = onCheckIn,
                        enabled = !isProcessing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = Color.White
                        )
                    ) {
                        if (isProcessing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(19.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )

                            Spacer(Modifier.width(8.dp))

                            Text("Check in")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(
                MaterialTheme.colorScheme.surfaceVariant,
                RoundedCornerShape(14.dp)
            )
            .padding(12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(5.dp))

        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun HistoryGroupCard(group: HistoryGroup) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = group.title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        WattchCard {
            Column {
                group.entries.forEachIndexed { index, entry ->
                    HistoryRow(entry)

                    if (index < group.entries.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 12.dp),
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryRow(entry: HistoryEntry) {
    val color = when (entry.status) {
        EntryStatus.PRESENT,
        EntryStatus.CHECKED_IN -> StatusPaid

        EntryStatus.NO_CHECKOUT -> StatusPending

        EntryStatus.ABSENT -> StatusOverdue
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        ) {
            Text(
                text = entry.dayLabel,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(Modifier.height(3.dp))

            Text(
                text = entry.timeText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        StatusChip(
            entry.status.label,
            color
        )
    }
}
