package com.Abanoub.Google_Account_Manager.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String) {
    data object Dashboard : Screen("dashboard")
    data object Accounts : Screen("accounts")
    data object Scanner : Screen("scanner")
    data object Notifications : Screen("notifications")
    data object Settings : Screen("settings")

    data object AccountForm : Screen("account_form?accountId={accountId}&preboundUid={preboundUid}") {
        fun createRoute(accountId: Long? = null, preboundUid: String? = null): String {
            val idPart = accountId ?: -1L
            val uidPart = preboundUid ?: ""
            return "account_form?accountId=$idPart&preboundUid=$uidPart"
        }
    }

    data object AccountDetail : Screen("account_detail/{accountId}") {
        fun createRoute(accountId: Long): String = "account_detail/$accountId"
    }

    data object QrDisplay : Screen("qr_display/{accountId}") {
        fun createRoute(accountId: Long = 0L): String = "qr_display/$accountId"
    }

    data object ReplaceQrScanner : Screen("replace_qr_scanner/{accountId}") {
        fun createRoute(accountId: Long): String = "replace_qr_scanner/$accountId"
    }

    data object ProfitReport : Screen("profit_report")

    data object AccountSettings : Screen("account_settings/{accountId}") {
        fun createRoute(accountId: Long): String = "account_settings/$accountId"
    }

    data object AppsOverview : Screen("apps_overview/{filterKey}") {
        fun createRoute(filterKey: String = "ALL"): String = "apps_overview/$filterKey"
    }
}

data class BottomNavItem(
    val screen: Screen,
    val label: String,
    val icon: ImageVector
)

val bottomNavItems = listOf(
    BottomNavItem(Screen.Dashboard, "الرئيسية", Icons.Rounded.Home),
    BottomNavItem(Screen.Accounts, "الحسابات", Icons.Rounded.AccountCircle),
    BottomNavItem(Screen.Scanner, "مسح الباركود", Icons.Rounded.QrCodeScanner),
    BottomNavItem(Screen.Notifications, "الإشعارات", Icons.Rounded.Notifications),
    BottomNavItem(Screen.Settings, "الإعدادات", Icons.Rounded.Settings)
)
