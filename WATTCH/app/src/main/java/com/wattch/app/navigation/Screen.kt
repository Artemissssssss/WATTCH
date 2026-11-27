
package com.wattch.app.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(
    val route: String,
    val label: String,
    val icon: ImageVector? = null
) {
    data object Dashboard : Screen(
        "dashboard",
        "Home",
        Icons.Default.Home
    )

    data object AdminDashboard : Screen(
        "admin_dashboard",
        "Admin Dashboard",
        Icons.Default.Home
    )

    data object Attendance : Screen(
        "attendance",
        "Attendance",
        Icons.Default.EventAvailable
    )

    data object Appliances : Screen(
        "appliances",
        "Appliances",
        Icons.Default.Devices
    )

    data object Consumption : Screen(
        "consumption",
        "Usage",
        Icons.Default.BarChart
    )

    data object Billing : Screen(
        "billing",
        "Billing",
        Icons.Default.ReceiptLong
    )

    data object Profile : Screen("profile", "Profile")
    data object Settings : Screen("settings", "Settings")
    data object Login : Screen("login", "Log in")
    data object Register : Screen("register", "Register")

    companion object {
        val bottomTabs: List<Screen>
            get() = listOf(
                Dashboard,
                Attendance,
                Appliances,
                Consumption,
                Billing
            )

        val authRoutes: Set<String>
            get() = setOf(
                Login.route,
                Register.route
            )
    }
}
