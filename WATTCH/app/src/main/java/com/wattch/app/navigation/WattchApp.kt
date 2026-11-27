
package com.wattch.app.navigation

import com.wattch.app.ui.components.WattchLoadingScreen
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wattch.app.WattchApplication
import com.wattch.app.data.AuthState
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.wattch.app.ui.screens.appliances.ApplianceDetailScreen
import com.wattch.app.ui.screens.appliances.ApplianceFormScreen
import com.wattch.app.ui.screens.appliances.AppliancesScreen
import com.wattch.app.ui.screens.attendance.AttendanceScreen
import com.wattch.app.ui.screens.billing.BillDetailScreen
import com.wattch.app.ui.screens.billing.BillingScreen
import com.wattch.app.ui.screens.consumption.ConsumptionScreen
import com.wattch.app.ui.screens.dashboard.DashboardScreen
import com.wattch.app.ui.screens.auth.LoginScreen
import com.wattch.app.ui.screens.auth.RegisterScreen
import com.wattch.app.ui.screens.profile.ProfileScreen
import com.wattch.app.ui.screens.profile.SettingsScreen

fun NavHostController.navigateTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

private const val KEY_REGISTERED_EMAIL = "registered_email"

@Composable
fun WattchApp() {
    val authRepository = (
            LocalContext.current.applicationContext as WattchApplication
            ).authRepository

    val authState by authRepository.authState.collectAsStateWithLifecycle()

    // Keep showing the animated loading screen until authentication is resolved.
    if (authState is AuthState.Checking) {
        WattchLoadingScreen()
        return
    }

    val isLoggedIn = authState is AuthState.LoggedIn

    val startRoute = remember {
        if (isLoggedIn) Screen.Dashboard.route else Screen.Login.route
    }

    val reduceMotion = rememberReduceMotion()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination

    val showBottomBar = Screen.bottomTabs.any { tab ->
        destination?.hierarchy?.any {
            it.route == tab.route
        } == true
    }

    // Keep navigation in step with the auth state.
    LaunchedEffect(isLoggedIn) {
        val current = navController.currentBackStackEntry
            ?.destination
            ?.route ?: return@LaunchedEffect

        val onAuthScreen = current in Screen.authRoutes

        if (isLoggedIn && onAuthScreen) {
            navController.navigate(Screen.Dashboard.route) {
                popUpTo(navController.graph.id) {
                    inclusive = true
                }
                launchSingleTop = true
            }
        } else if (!isLoggedIn && !onAuthScreen) {
            navController.navigate(Screen.Login.route) {
                popUpTo(navController.graph.id) {
                    inclusive = true
                }
                launchSingleTop = true
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = startRoute,
                enterTransition = {
                    wattchEnter(reduceMotion)
                },
                exitTransition = {
                    wattchExit(reduceMotion)
                },
                popEnterTransition = {
                    wattchPopEnter(reduceMotion)
                },
                popExitTransition = {
                    wattchPopExit(reduceMotion)
                },
                modifier = Modifier
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
            ) {
                composable(Screen.Login.route) { entry ->
                    val registeredEmail by entry.savedStateHandle
                        .getStateFlow<String?>(KEY_REGISTERED_EMAIL, null)
                        .collectAsStateWithLifecycle()

                    LoginScreen(
                        registeredEmail = registeredEmail,
                        onRegisteredHandled = {
                            entry.savedStateHandle.set<String?>(
                                KEY_REGISTERED_EMAIL,
                                null
                            )
                        },
                        onRegisterClick = {
                            navController.navigate(Screen.Register.route) {
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable(Screen.Register.route) {
                    RegisterScreen(
                        onRegistered = { email ->
                            navController.previousBackStackEntry
                                ?.savedStateHandle
                                ?.set<String?>(
                                    KEY_REGISTERED_EMAIL,
                                    email
                                )

                            navController.popBackStack()
                        },
                        onBackToLogin = {
                            navController.popBackStack()
                        }
                    )
                }

                composable(Screen.Dashboard.route) {
                    DashboardScreen(
                        onNavigateTab = {
                            navController.navigateTab(it)
                        },
                        onAddAppliance = {
                            navController.navigate(ApplianceRoutes.NEW) {
                                launchSingleTop = true
                            }
                        },
                        onOpenProfile = {
                            navController.navigate(Screen.Profile.route)
                        }
                    )
                }

                composable(Screen.Attendance.route) {
                    AttendanceScreen()
                }

                composable(Screen.Appliances.route) {
                    AppliancesScreen(
                        onAdd = {
                            navController.navigate(ApplianceRoutes.NEW) {
                                launchSingleTop = true
                            }
                        },
                        onOpen = { key ->
                            navController.navigate(
                                ApplianceRoutes.detail(key)
                            ) {
                                launchSingleTop = true
                            }
                        },
                        onEdit = { key ->
                            navController.navigate(
                                ApplianceRoutes.edit(key)
                            ) {
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable(ApplianceRoutes.NEW) {
                    ApplianceFormScreen(
                        onBack = {
                            navController.popBackStack()
                        }
                    )
                }

                // EDIT APPLIANCE
                composable(
                    route = ApplianceRoutes.EDIT,
                    arguments = listOf(
                        navArgument(ApplianceRoutes.ARG_ID) {
                            type = NavType.StringType
                        }
                    )
                ) {
                    ApplianceFormScreen(
                        onBack = {
                            navController.popBackStack()
                        }
                    )
                }

                // APPLIANCE DETAILS
                composable(
                    route = ApplianceRoutes.DETAIL,
                    arguments = listOf(
                        navArgument(ApplianceRoutes.ARG_ID) {
                            type = NavType.StringType
                        }
                    )
                ) { entry ->
                    ApplianceDetailScreen(
                        applianceKey = entry.arguments
                            ?.getString(ApplianceRoutes.ARG_ID)
                            .orEmpty(),
                        onBack = {
                            navController.popBackStack()
                        },
                        onEdit = { key ->
                            navController.navigate(
                                ApplianceRoutes.edit(key)
                            ) {
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable(Screen.Consumption.route) {
                    ConsumptionScreen(
                        onOpenAppliances = {
                            navController.navigateTab(
                                Screen.Appliances.route
                            )
                        }
                    )
                }

                composable(Screen.Billing.route) {
                    BillingScreen(
                        onOpenBill = {
                            navController.navigate(
                                BillingRoutes.detail(it)
                            ) {
                                launchSingleTop = true
                            }
                        },
                        onOpenAppliances = {
                            navController.navigateTab(
                                Screen.Appliances.route
                            )
                        }
                    )
                }

                composable(
                    route = BillingRoutes.DETAIL,
                    arguments = listOf(
                        navArgument(BillingRoutes.ARG_ID) {
                            type = NavType.StringType
                        }
                    )
                ) { entry ->
                    BillDetailScreen(
                        billId = entry.arguments
                            ?.getString(BillingRoutes.ARG_ID)
                            .orEmpty(),
                        onBack = {
                            navController.popBackStack()
                        }
                    )
                }

                composable(Screen.Profile.route) {
                    ProfileScreen(
                        onBack = {
                            navController.popBackStack()
                        },
                        onOpenSettings = {
                            navController.navigate(Screen.Settings.route) {
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable(Screen.Settings.route) {
                    SettingsScreen(
                        onBack = {
                            navController.popBackStack()
                        }
                    )
                }
            }
        }

        // The bar glides up when you enter the main app and down when you leave it.
        AnimatedVisibility(
            visible = showBottomBar,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = if (reduceMotion) {
                EnterTransition.None
            } else {
                slideInVertically(
                    tween(ENTER_MS, easing = EaseOutSoft)
                ) { it / 2 } +
                        fadeIn(tween(ENTER_MS, easing = EaseOutSoft))
            },
            exit = if (reduceMotion) {
                ExitTransition.None
            } else {
                slideOutVertically(
                    tween(EXIT_MS, easing = FastOutLinearInEasing)
                ) { it / 2 } +
                        fadeOut(tween(EXIT_MS, easing = FastOutLinearInEasing))
            }
        ) {
            PillNavBar(
                tabs = Screen.bottomTabs,
                isSelected = { tab ->
                    destination?.hierarchy?.any {
                        it.route == tab.route
                    } == true
                },
                onSelect = {
                    navController.navigateTab(it.route)
                },
                reduceMotion = reduceMotion
            )
        }
    }
}
