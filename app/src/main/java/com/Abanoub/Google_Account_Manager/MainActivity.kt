package com.Abanoub.Google_Account_Manager

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.Abanoub.Google_Account_Manager.ui.navigation.Screen
import com.Abanoub.Google_Account_Manager.ui.navigation.bottomNavItems
import com.Abanoub.Google_Account_Manager.ui.screens.AccountDetailScreen
import com.Abanoub.Google_Account_Manager.ui.screens.AccountFormScreen
import com.Abanoub.Google_Account_Manager.ui.screens.AccountInfoSettingsScreen
import com.Abanoub.Google_Account_Manager.ui.screens.AccountsScreen
import com.Abanoub.Google_Account_Manager.ui.screens.AppsOverviewScreen
import com.Abanoub.Google_Account_Manager.ui.screens.DashboardScreen
import com.Abanoub.Google_Account_Manager.ui.screens.LockScreen
import com.Abanoub.Google_Account_Manager.ui.screens.NotificationsScreen
import com.Abanoub.Google_Account_Manager.ui.screens.ProfitReportScreen
import com.Abanoub.Google_Account_Manager.ui.screens.QrDisplayScreen
import com.Abanoub.Google_Account_Manager.ui.screens.QrScannerScreen
import com.Abanoub.Google_Account_Manager.ui.screens.SettingsScreen
import com.Abanoub.Google_Account_Manager.ui.theme.HisabatiTheme
import com.Abanoub.Google_Account_Manager.ui.viewmodel.AccountDetailViewModel
import com.Abanoub.Google_Account_Manager.ui.viewmodel.AccountFormViewModel
import com.Abanoub.Google_Account_Manager.ui.viewmodel.AccountsViewModel
import com.Abanoub.Google_Account_Manager.ui.viewmodel.DashboardViewModel
import com.Abanoub.Google_Account_Manager.ui.viewmodel.HisabatiViewModelFactory
import com.Abanoub.Google_Account_Manager.ui.viewmodel.MainViewModel
import com.Abanoub.Google_Account_Manager.ui.viewmodel.NotificationsViewModel
import com.Abanoub.Google_Account_Manager.ui.viewmodel.SettingsViewModel
import com.Abanoub.Google_Account_Manager.worker.NotificationHelper

class MainActivity : FragmentActivity() {

    private lateinit var mainViewModel: MainViewModel

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as HisabatiApplication
        mainViewModel = ViewModelProvider(
            this,
            HisabatiViewModelFactory(app)
        )[MainViewModel::class.java]

        handleDeepLinkIntent(intent)
        requestNotificationPermissionIfNeeded()

        setContent {
            val settings by mainViewModel.settings.collectAsState()
            val isUnlocked by mainViewModel.isUnlocked.collectAsState()
            val lockInitialized by mainViewModel.lockInitialized.collectAsState()
            val unreadCount by mainViewModel.unreadNotificationsCount.collectAsState()
            val pendingAccountId by mainViewModel.pendingAccountId.collectAsState()

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                HisabatiTheme(themeMode = settings.themeMode) {
                    if (!lockInitialized) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else if (settings.appLockEnabled && !isUnlocked) {
                        LockScreen(
                            biometricEnabled = settings.biometricEnabled,
                            onVerifyPin = mainViewModel::verifyPin,
                            onBiometricSuccess = mainViewModel::unlockWithBiometric
                        )
                    } else {
                        HisabatiAppContent(
                            app = app,
                            unreadCount = unreadCount,
                            pendingAccountId = pendingAccountId,
                            onConsumePendingAccountId = { mainViewModel.setPendingAccountId(null) }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleDeepLinkIntent(intent)
    }

    private fun handleDeepLinkIntent(intent: Intent?) {
        val accountId = intent?.getLongExtra(NotificationHelper.EXTRA_ACCOUNT_ID, -1L) ?: -1L
        if (accountId > 0L) {
            mainViewModel.setPendingAccountId(accountId)
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

@Composable
private fun HisabatiAppContent(
    app: HisabatiApplication,
    unreadCount: Int,
    pendingAccountId: Long?,
    onConsumePendingAccountId: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val showBottomBar = currentRoute in bottomNavItems.map { it.screen.route }

    LaunchedEffect(pendingAccountId) {
        if (pendingAccountId != null && pendingAccountId > 0L) {
            navController.navigate(Screen.AccountDetail.createRoute(pendingAccountId))
            onConsumePendingAccountId()
        }
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp,
                    shadowElevation = 10.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        bottomNavItems.forEach { item ->
                            val selected = currentRoute == item.screen.route
                            val interactionSource = remember { MutableInteractionSource() }
                            val contentColor = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                        else Color.Transparent
                                    )
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = null
                                    ) {
                                        navController.navigate(item.screen.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                    .padding(vertical = 8.dp, horizontal = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                if (item.screen == Screen.Notifications && unreadCount > 0) {
                                    BadgedBox(badge = { Badge { Text(unreadCount.toString()) } }) {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = item.label,
                                            tint = contentColor,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.label,
                                        tint = contentColor,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = item.label,
                                    color = contentColor,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Dashboard.route,
            modifier = Modifier.padding(padding),
            enterTransition = {
                slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                    animationSpec = tween(260)
                )
            },
            exitTransition = {
                slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                    animationSpec = tween(260)
                )
            },
            popEnterTransition = {
                slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = tween(260)
                )
            },
            popExitTransition = {
                slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = tween(260)
                )
            }
        ) {
            composable(Screen.Dashboard.route) {
                val vm: DashboardViewModel = viewModel(factory = HisabatiViewModelFactory(app))
                DashboardScreen(
                    viewModel = vm,
                    onAddAccount = { navController.navigate(Screen.AccountForm.createRoute()) },
                    onScanQr = { navController.navigate(Screen.Scanner.route) },
                    onPrintBlankQr = { navController.navigate(Screen.QrDisplay.createRoute(0L)) },
                    onAccountClick = { id -> navController.navigate(Screen.AccountDetail.createRoute(id)) },
                    onViewAllAccounts = { navController.navigate(Screen.Accounts.route) },
                    onOpenAppsOverview = { filterKey -> navController.navigate(Screen.AppsOverview.createRoute(filterKey)) },
                    onOpenProfitReport = { navController.navigate(Screen.ProfitReport.route) }
                )
            }

            composable(Screen.Accounts.route) {
                val vm: AccountsViewModel = viewModel(factory = HisabatiViewModelFactory(app))
                AccountsScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onAddAccount = { navController.navigate(Screen.AccountForm.createRoute()) },
                    onAccountClick = { id -> navController.navigate(Screen.AccountDetail.createRoute(id)) },
                    onOpenProfitReport = { navController.navigate(Screen.ProfitReport.route) }
                )
            }

            composable(
                route = Screen.AppsOverview.route,
                arguments = listOf(navArgument("filterKey") { type = NavType.StringType })
            ) { entry ->
                val filterKey = entry.arguments?.getString("filterKey") ?: "ALL"
                val vm: DashboardViewModel = viewModel(factory = HisabatiViewModelFactory(app))
                AppsOverviewScreen(
                    filterKey = filterKey,
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onAccountClick = { id -> navController.navigate(Screen.AccountDetail.createRoute(id)) }
                )
            }

            composable(Screen.ProfitReport.route) {
                val vm: DashboardViewModel = viewModel(factory = HisabatiViewModelFactory(app))
                ProfitReportScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onAccountClick = { id -> navController.navigate(Screen.AccountDetail.createRoute(id)) }
                )
            }

            composable(Screen.Scanner.route) {
                val vm: AccountsViewModel = viewModel(factory = HisabatiViewModelFactory(app))
                QrScannerScreen(
                    accountsViewModel = vm,
                    onAccountFound = { foundId ->
                        navController.navigate(Screen.AccountDetail.createRoute(foundId)) {
                            popUpTo(Screen.Scanner.route) { inclusive = true }
                        }
                    },
                    onBlankQrScanned = { uid ->
                        navController.navigate(Screen.AccountForm.createRoute(preboundUid = uid)) {
                            popUpTo(Screen.Scanner.route) { inclusive = true }
                        }
                    }
                )
            }

            composable(Screen.Notifications.route) {
                val vm: NotificationsViewModel = viewModel(factory = HisabatiViewModelFactory(app))
                NotificationsScreen(
                    viewModel = vm,
                    onOpenAccount = { id -> navController.navigate(Screen.AccountDetail.createRoute(id)) }
                )
            }

            composable(Screen.Settings.route) {
                val vm: SettingsViewModel = viewModel(factory = HisabatiViewModelFactory(app))
                SettingsScreen(viewModel = vm)
            }

            composable(
                route = Screen.AccountForm.route,
                arguments = listOf(
                    navArgument("accountId") {
                        type = NavType.LongType
                        defaultValue = -1L
                    },
                    navArgument("preboundUid") {
                        type = NavType.StringType
                        defaultValue = ""
                    }
                )
            ) { entry ->
                val argId = entry.arguments?.getLong("accountId")?.takeIf { it > 0L }
                val preboundUid = entry.arguments?.getString("preboundUid")?.takeIf { it.isNotBlank() }
                val vm: AccountFormViewModel = viewModel(
                    factory = HisabatiViewModelFactory(app, accountId = argId, preboundUid = preboundUid)
                )
                AccountFormScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onSaved = { savedId ->
                        navController.navigate(Screen.AccountDetail.createRoute(savedId)) {
                            popUpTo(Screen.AccountForm.route) { inclusive = true }
                        }
                    }
                )
            }

            composable(
                route = Screen.AccountDetail.route,
                arguments = listOf(navArgument("accountId") { type = NavType.LongType })
            ) { entry ->
                val accountId = entry.arguments?.getLong("accountId") ?: 0L
                val vm: AccountDetailViewModel = viewModel(
                    factory = HisabatiViewModelFactory(app, accountId = accountId)
                )
                AccountDetailScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onEditAccount = { id -> navController.navigate(Screen.AccountForm.createRoute(id)) },
                    onOpenAccountSettings = { id -> navController.navigate(Screen.AccountSettings.createRoute(id)) }
                )
            }

            composable(
                route = Screen.AccountSettings.route,
                arguments = listOf(navArgument("accountId") { type = NavType.LongType })
            ) { entry ->
                val accountId = entry.arguments?.getLong("accountId") ?: 0L
                val vm: AccountDetailViewModel = viewModel(
                    factory = HisabatiViewModelFactory(app, accountId = accountId)
                )
                AccountInfoSettingsScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onEditAccount = { id -> navController.navigate(Screen.AccountForm.createRoute(id)) },
                    onPrintQr = { id -> navController.navigate(Screen.QrDisplay.createRoute(id)) },
                    onReplaceQr = { id -> navController.navigate(Screen.ReplaceQrScanner.createRoute(id)) }
                )
            }

            composable(
                route = Screen.ReplaceQrScanner.route,
                arguments = listOf(navArgument("accountId") { type = NavType.LongType })
            ) { entry ->
                val accountId = entry.arguments?.getLong("accountId") ?: 0L
                val vm: AccountsViewModel = viewModel(factory = HisabatiViewModelFactory(app))
                QrScannerScreen(
                    accountsViewModel = vm,
                    onAccountFound = {},
                    onBlankQrScanned = {},
                    replaceForAccountId = accountId,
                    onQrReplaced = { navController.popBackStack() }
                )
            }

            composable(
                route = Screen.QrDisplay.route,
                arguments = listOf(navArgument("accountId") { type = NavType.LongType })
            ) { entry ->
                val accountId = entry.arguments?.getLong("accountId") ?: 0L
                val isBlankMode = accountId <= 0L
                val vm: AccountDetailViewModel? = if (!isBlankMode) {
                    viewModel(factory = HisabatiViewModelFactory(app, accountId = accountId))
                } else {
                    null
                }
                QrDisplayScreen(
                    isBlankMode = isBlankMode,
                    viewModel = vm,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
