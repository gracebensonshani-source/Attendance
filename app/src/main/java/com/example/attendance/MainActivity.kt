package com.example.attendance

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.attendance.ui.AttendanceViewModel
import com.example.attendance.ui.screens.AnalyticsScreen
import com.example.attendance.ui.screens.BiometricLockScreen
import com.example.attendance.ui.screens.HomeScreen
import com.example.attendance.ui.screens.LoginScreen
import com.example.attendance.ui.screens.QrScanScreen
import com.example.attendance.ui.screens.RecordsScreen
import com.example.attendance.ui.screens.ScheduleScreen
import com.example.attendance.ui.screens.SettingsScreen
import com.example.attendance.ui.screens.SplashScreen
import com.example.attendance.ui.theme.AttendanceTheme
import java.util.Locale

class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }

        setContent {
            val viewModel: AttendanceViewModel = viewModel()
            val userSettings by viewModel.userSettings.collectAsState()

            var isUnlocked by remember { mutableStateOf(!userSettings.isBiometricEnabled) }
            var showSplash by remember { mutableStateOf(true) }
            var isLoggedIn by remember { mutableStateOf(false) }

            // Apply selected language locale
            val currentLocale = remember(userSettings.language) { Locale.forLanguageTag(userSettings.language) }
            CompositionLocalProvider(
                LocalConfiguration provides Configuration(resources.configuration).apply {
                    setLocale(currentLocale)
                }
            ) {
                AttendanceTheme(themePreference = userSettings.theme) {
                    if (showSplash) {
                        SplashScreen(onTimeout = { showSplash = false })
                    } else if (!isLoggedIn) {
                        LoginScreen(
                            userSettings = userSettings,
                            onRegister = { u, p, n -> viewModel.preferencesRepository.registerAccount(u, p, n) },
                            onLoginSuccess = { isLoggedIn = true }
                        )
                    } else if (userSettings.isBiometricEnabled && !isUnlocked) {
                        BiometricLockScreen(onUnlocked = { isUnlocked = true })
                    } else {
                        MainAppNavigation(viewModel = viewModel)
                    }
                }
            }
        }
    }
}

sealed class Screen(val route: String, val titleRes: Int, val icon: ImageVector) {
    object Home : Screen("home", R.string.nav_home, Icons.Default.Home)
    object Qr : Screen("qr", R.string.nav_qr, Icons.Default.QrCodeScanner)
    object Records : Screen("records", R.string.nav_records, Icons.AutoMirrored.Filled.ListAlt)
    object Analytics : Screen("analytics", R.string.nav_analytics, Icons.Default.Analytics)
    object Schedule : Screen("schedule", R.string.nav_schedule, Icons.Default.Schedule)
    object Settings : Screen("settings", R.string.nav_settings, Icons.Default.Settings)
}

@Composable
fun MainAppNavigation(viewModel: AttendanceViewModel) {
    val navController = rememberNavController()
    val items = listOf(
        Screen.Home,
        Screen.Qr,
        Screen.Records,
        Screen.Analytics,
        Screen.Schedule,
        Screen.Settings
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route

                items.forEach { screen ->
                    NavigationBarItem(
                        icon = { Icon(screen.icon, contentDescription = stringResource(screen.titleRes)) },
                        label = { Text(stringResource(screen.titleRes)) },
                        selected = currentRoute == screen.route,
                        onClick = {
                            if (currentRoute != screen.route) {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.startDestinationId) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Home.route) {
                HomeScreen(
                    viewModel = viewModel,
                    onNavigateToQr = { navController.navigate(Screen.Qr.route) }
                )
            }
            composable(Screen.Qr.route) {
                QrScanScreen(viewModel = viewModel)
            }
            composable(Screen.Records.route) {
                RecordsScreen(viewModel = viewModel)
            }
            composable(Screen.Analytics.route) {
                AnalyticsScreen(viewModel = viewModel)
            }
            composable(Screen.Schedule.route) {
                ScheduleScreen(viewModel = viewModel)
            }
            composable(Screen.Settings.route) {
                SettingsScreen(viewModel = viewModel)
            }
        }
    }
}