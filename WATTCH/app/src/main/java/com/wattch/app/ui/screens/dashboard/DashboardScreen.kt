
package com.wattch.app.ui.screens.dashboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wattch.app.navigation.Screen
import com.wattch.app.ui.components.DashboardSkeleton
import com.wattch.app.ui.components.QuickAction
import com.wattch.app.ui.components.ScreenColumn
import com.wattch.app.ui.components.rememberFirstLoad
import com.wattch.app.util.toKwh

@Composable
fun DashboardScreen(
    onNavigateTab: (String) -> Unit,
    onAddAppliance: () -> Unit,
    onOpenProfile: () -> Unit,
    viewModel: DashboardViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val loading = rememberFirstLoad()

    ScreenColumn(
        showSkeleton = false,
        title = "Hi, ${state.firstName}",
        subtitle = state.location,
        actions = {
            ProfileAvatar(
                initials = state.initials,
                onClick = onOpenProfile
            )
        }
    ) {
        AnimatedContent(
            targetState = loading,
            transitionSpec = {
                fadeIn(tween(350)) togetherWith fadeOut(tween(150))
            },
            label = "dashboard"
        ) { isLoading ->
            if (isLoading) {
                DashboardSkeleton()
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Monthly estimated bill
                    BillHeroCard(state)

                    // Overdue bill alert
                    if (state.overdueBills > 0) {
                        OverdueBanner(
                            count = state.overdueBills,
                            detail = state.overdueBillDetail,
                            onClick = {
                                onNavigateTab(Screen.Billing.route)
                            }
                        )
                    }

                    // Three dashboard metrics
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        IconStatTile(
                            icon = Icons.Default.BarChart,
                            value = state.totalKwh.toKwh(),
                            label = "kWh Usage",
                            onClick = {
                                onNavigateTab(Screen.Consumption.route)
                            },
                            modifier = Modifier.weight(1f)
                        )

                        IconStatTile(
                            icon = Icons.Default.AddCircle,
                            value = "${state.applianceCount}",
                            label = "Appliances",
                            onClick = {
                                onNavigateTab(Screen.Appliances.route)
                            },
                            modifier = Modifier.weight(1f)
                        )

                        IconStatTile(
                            icon = androidx.compose.material.icons.Icons.Default.EventAvailable,
                            value = if (state.attendance.isCheckedIn) "In" else "Out",
                            label = "Today",
                            onClick = {
                                onNavigateTab(Screen.Attendance.route)
                            },
                            modifier = Modifier.weight(1f),
                            tint = if (state.attendance.isCheckedIn) {
                                androidx.compose.ui.graphics.Color(0xFF2E8B34)
                            } else {
                                androidx.compose.ui.graphics.Color(0xFFB26A00)
                            }
                        )
                    }

                    // Quick actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        QuickAction(
                            Icons.Default.EventAvailable,
                            "Check in",
                            { onNavigateTab(Screen.Attendance.route) },
                            Modifier.weight(1f)
                        )

                        QuickAction(
                            Icons.Default.AddCircle,
                            "Add",
                            onAddAppliance,
                            Modifier.weight(1f)
                        )

                        QuickAction(
                            Icons.Default.BarChart,
                            "Usage",
                            { onNavigateTab(Screen.Consumption.route) },
                            Modifier.weight(1f)
                        )

                        QuickAction(
                            Icons.Default.ReceiptLong,
                            "Bills",
                            { onNavigateTab(Screen.Billing.route) },
                            Modifier.weight(1f)
                        )
                    }

                    // Monthly usage chart
                    MonthlyConsumptionCard(state.monthlyTrend) {
                        onNavigateTab(Screen.Consumption.route)
                    }

                    // Estimate disclaimer
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    ) {
                        Text(
                            text = "ⓘ",
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.titleMedium
                        )

                        Text(
                            text = "Estimates, not meter readings",
                            modifier = Modifier.padding(start = 8.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}
