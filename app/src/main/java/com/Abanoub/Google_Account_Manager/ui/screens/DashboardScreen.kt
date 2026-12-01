package com.Abanoub.Google_Account_Manager.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.Abanoub.Google_Account_Manager.ui.components.AccountSummaryCard
import com.Abanoub.Google_Account_Manager.ui.components.SoftFilterChip
import com.Abanoub.Google_Account_Manager.ui.components.StatMetricCard
import com.Abanoub.Google_Account_Manager.ui.theme.StatusDanger
import com.Abanoub.Google_Account_Manager.ui.theme.StatusInfo
import com.Abanoub.Google_Account_Manager.ui.theme.StatusSuccess
import com.Abanoub.Google_Account_Manager.ui.theme.StatusWarning
import com.Abanoub.Google_Account_Manager.ui.viewmodel.DashboardTimeFilter
import com.Abanoub.Google_Account_Manager.ui.viewmodel.DashboardViewModel
import com.Abanoub.Google_Account_Manager.util.DateUtils

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onAddAccount: () -> Unit,
    onScanQr: () -> Unit,
    onPrintBlankQr: () -> Unit,
    onAccountClick: (Long) -> Unit,
    onViewAllAccounts: () -> Unit,
    onOpenAppsOverview: (String) -> Unit,
    onOpenProfitReport: () -> Unit
) {
    val stats by viewModel.stats.collectAsState()
    val timeFilter by viewModel.timeFilter.collectAsState()
    val accounts by viewModel.recentAccounts.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "حساباتي – Play Console",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "نظرة عامة سريعة • اضغط على أي بطاقة للانتقال مباشرة",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Quick Actions
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onAddAccount,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("إضافة حساب")
                    }
                    FilledTonalButton(
                        onClick = onScanQr,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.QrCodeScanner, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("مسح باركود")
                    }
                }
                OutlinedButton(
                    onClick = onPrintBlankQr,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.QrCode2, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("طباعة باركود حساب فارغ")
                }
            }
        }

        // Time Period Filter Row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DashboardTimeFilter.entries.forEach { tf ->
                    SoftFilterChip(
                        selected = timeFilter == tf,
                        onClick = { viewModel.setTimeFilter(tf) },
                        label = { Text(tf.labelAr) }
                    )
                }
            }
        }

        // Clickable Financial Summary Card (filtered by Today / Yesterday / 7 days / Month / All)
        item {
            val isProfit = stats.periodNetProfit >= 0.0
            val accent = if (isProfit) StatusSuccess else StatusDanger
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenProfitReport),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = accent
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                "الأرباح والمصروفات (${timeFilter.labelAr})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "دخل: ${"%.0f".format(stats.periodIncome)}  •  مصروفات: ${"%.0f".format(stats.periodExpenses)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = (if (isProfit) "+" else "") + "%.0f".format(stats.periodNetProfit),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }
            }
        }

        // Unified Red / Amber / Green Actionable Metrics Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatMetricCard(
                        title = "تحتاج تحديث اليوم",
                        value = stats.updatesDueToday.toString(),
                        icon = Icons.Rounded.NotificationsActive,
                        accentColor = if (stats.updatesDueToday > 0) StatusDanger else StatusSuccess,
                        onClick = { onOpenAppsOverview("UPDATES_DUE") },
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricCard(
                        title = "قيد الاختبار (14 يوم)",
                        value = stats.testingAppsCount.toString(),
                        icon = Icons.Rounded.Science,
                        accentColor = StatusWarning,
                        onClick = { onOpenAppsOverview("CLOSED_TEST") },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatMetricCard(
                        title = "تحتاج متابعة",
                        value = stats.followUpAppsCount.toString(),
                        icon = Icons.Rounded.PendingActions,
                        accentColor = StatusWarning,
                        onClick = { onOpenAppsOverview("FOLLOW_UP") },
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricCard(
                        title = "جاهزة للمراجعة",
                        value = stats.readyForReviewCount.toString(),
                        icon = Icons.Rounded.CheckCircle,
                        accentColor = StatusSuccess,
                        onClick = { onOpenAppsOverview("READY_REVIEW") },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatMetricCard(
                        title = "إجمالي الحسابات",
                        value = stats.totalAccounts.toString(),
                        icon = Icons.Rounded.AccountCircle,
                        accentColor = StatusInfo,
                        onClick = onViewAllAccounts,
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricCard(
                        title = "الحسابات النشطة",
                        value = stats.activeAccounts.toString(),
                        icon = Icons.Rounded.VerifiedUser,
                        accentColor = StatusSuccess,
                        onClick = onViewAllAccounts,
                        modifier = Modifier.weight(1f)
                    )
                }

                StatMetricCard(
                    title = "إجمالي التطبيقات المسجلة",
                    value = stats.totalApps.toString(),
                    icon = Icons.Rounded.Apps,
                    accentColor = StatusInfo,
                    onClick = { onOpenAppsOverview("ALL") },
                    modifier = Modifier.fillMaxWidth()
                )

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = stats.nearestTestAccountId != null) {
                            stats.nearestTestAccountId?.let(onAccountClick)
                        },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.EventAvailable,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "أقرب موعد انتهاء اختبار",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Text(
                            text = stats.nearestTestEndDate?.let { DateUtils.formatDate(it) }
                                ?: "لا يوجد اختبار نشط",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "أحدث الحسابات",
                    style = MaterialTheme.typography.titleLarge
                )
                if (accounts.isNotEmpty()) {
                    FilledTonalButton(onClick = onViewAllAccounts) {
                        Text("عرض الكل")
                    }
                }
            }
        }

        if (accounts.isNotEmpty()) {
            items(accounts.take(5), key = { it.account.id }) { item ->
                AccountSummaryCard(
                    item = item,
                    onClick = { onAccountClick(item.account.id) }
                )
            }
        }
    }
}
