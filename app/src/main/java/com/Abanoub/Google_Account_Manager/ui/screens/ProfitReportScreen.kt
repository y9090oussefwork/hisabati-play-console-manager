package com.Abanoub.Google_Account_Manager.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.Abanoub.Google_Account_Manager.data.local.entity.AccountStatus
import com.Abanoub.Google_Account_Manager.ui.components.SoftFilterChip
import com.Abanoub.Google_Account_Manager.ui.components.StatusChip
import com.Abanoub.Google_Account_Manager.ui.theme.StatusDanger
import com.Abanoub.Google_Account_Manager.ui.theme.StatusInfo
import com.Abanoub.Google_Account_Manager.ui.theme.StatusSuccess
import com.Abanoub.Google_Account_Manager.ui.theme.StatusWarning
import com.Abanoub.Google_Account_Manager.ui.viewmodel.DashboardViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfitReportScreen(
    viewModel: DashboardViewModel,
    onBack: () -> Unit,
    onAccountClick: (Long) -> Unit
) {
    val allAccounts by viewModel.recentAccounts.collectAsState()
    var statusFilter by remember { mutableStateOf<AccountStatus?>(null) }

    val accounts = remember(allAccounts, statusFilter) {
        if (statusFilter == null) allAccounts
        else allAccounts.filter { it.account.accountStatus == statusFilter!!.name }
    }

    val totalExpenses = accounts.sumOf { it.totalExpenses }
    val totalIncome = accounts.sumOf { it.totalIncome }
    val netProfit = totalIncome - totalExpenses
    val profitPct = if (totalExpenses > 0.0) ((netProfit / totalExpenses) * 100.0) else 0.0

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = { Text("تقرير الأرباح والخسائر") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                val isProfit = netProfit >= 0.0
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "الملخص المالي (${accounts.size} حساب)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("إجمالي المصروفات", style = MaterialTheme.typography.labelMedium)
                                Text(
                                    "%.2f".format(totalExpenses),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = StatusDanger,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column {
                                Text("إجمالي الدخل", style = MaterialTheme.typography.labelMedium)
                                Text(
                                    "%.2f".format(totalIncome),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = StatusSuccess,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("الصافي (${"%.1f".format(profitPct)}%)", style = MaterialTheme.typography.labelMedium)
                                Text(
                                    text = (if (isProfit) "+" else "") + "%.2f".format(netProfit),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = if (isProfit) StatusSuccess else StatusDanger,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SoftFilterChip(
                        selected = statusFilter == null,
                        onClick = { statusFilter = null },
                        label = { Text("كل الحسابات") }
                    )
                    AccountStatus.entries.forEach { st ->
                        SoftFilterChip(
                            selected = statusFilter == st,
                            onClick = { statusFilter = if (statusFilter == st) null else st },
                            label = { Text(st.labelAr) }
                        )
                    }
                }
            }

            items(accounts, key = { it.account.id }) { item ->
                val acc = item.account
                val st = runCatching { AccountStatus.valueOf(acc.accountStatus) }
                    .getOrDefault(AccountStatus.ACTIVE)
                val isProfit = item.netProfit >= 0.0
                val accPct = if (item.totalExpenses > 0.0) {
                    (item.netProfit / item.totalExpenses) * 100.0
                } else 0.0

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onAccountClick(acc.id) },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = acc.ownerName.ifBlank { acc.email.ifBlank { "حساب بدون اسم" } },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "المطور: ${acc.developerName.ifBlank { "غير محدد" }}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusChip(
                                text = st.labelAr,
                                color = when (st) {
                                    AccountStatus.ACTIVE -> StatusSuccess
                                    AccountStatus.SOLD -> StatusInfo
                                    AccountStatus.DELETED, AccountStatus.SUSPENDED -> StatusDanger
                                    AccountStatus.TESTING, AccountStatus.REVIEW -> StatusWarning
                                }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "المصروفات: ${"%.2f".format(item.totalExpenses)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = StatusDanger
                            )
                            Text(
                                "الدخل: ${"%.2f".format(item.totalIncome)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = StatusSuccess
                            )
                            Text(
                                text = "${if (isProfit) "+" else ""}${"%.2f".format(item.netProfit)} (${"%.0f".format(accPct)}%)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isProfit) StatusSuccess else StatusDanger
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
