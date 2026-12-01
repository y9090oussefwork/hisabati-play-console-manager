package com.Abanoub.Google_Account_Manager.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.Abanoub.Google_Account_Manager.data.local.entity.AccountStatus
import com.Abanoub.Google_Account_Manager.data.local.entity.AppStatus
import com.Abanoub.Google_Account_Manager.data.local.entity.TestStatus
import com.Abanoub.Google_Account_Manager.ui.components.AccountSummaryCard
import com.Abanoub.Google_Account_Manager.ui.components.FilterDropdownColumn
import com.Abanoub.Google_Account_Manager.ui.components.appStatusDotColor
import com.Abanoub.Google_Account_Manager.ui.theme.StatusDanger
import com.Abanoub.Google_Account_Manager.ui.theme.StatusInfo
import com.Abanoub.Google_Account_Manager.ui.theme.StatusSuccess
import com.Abanoub.Google_Account_Manager.ui.theme.StatusWarning
import com.Abanoub.Google_Account_Manager.ui.theme.StatusSuccess
import com.Abanoub.Google_Account_Manager.ui.viewmodel.AccountsViewModel
import com.Abanoub.Google_Account_Manager.ui.viewmodel.UpdateFilter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AccountsScreen(
    viewModel: AccountsViewModel,
    onBack: () -> Unit,
    onAddAccount: () -> Unit,
    onAccountClick: (Long) -> Unit,
    onOpenProfitReport: () -> Unit
) {
    val accounts by viewModel.filteredAccounts.collectAsState()
    val query by viewModel.searchQuery.collectAsState()
    val testFilter by viewModel.testFilter.collectAsState()
    val appStatusFilter by viewModel.appStatusFilter.collectAsState()
    val accountStatusFilter by viewModel.accountStatusFilter.collectAsState()
    val updateFilter by viewModel.updateFilter.collectAsState()

    var showFilters by remember { mutableStateOf(false) }

    val totalExpenses = accounts.sumOf { it.totalExpenses }
    val totalIncome = accounts.sumOf { it.totalIncome }
    val netProfit = totalIncome - totalExpenses
    val profitPct = if (totalExpenses > 0.0) (netProfit / totalExpenses) * 100.0 else 0.0
    val isProfit = netProfit >= 0.0

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                    Text(
                        text = "الحسابات (${accounts.size})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(onClick = { showFilters = !showFilters }) {
                    Icon(
                        imageVector = Icons.Rounded.FilterList,
                        contentDescription = "تصفية الحسابات",
                        tint = if (showFilters || accountStatusFilter != null || appStatusFilter != null || testFilter != null || updateFilter != UpdateFilter.ALL) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddAccount) {
                Icon(Icons.Rounded.Add, contentDescription = "إضافة حساب")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 6.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Clickable Mini Profit/Loss Card -> Opens Detailed ProfitReportScreen
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenProfitReport),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = if (isProfit) StatusSuccess else StatusDanger
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "صافي الربح / الخسارة (${"%.0f".format(profitPct)}%)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${if (isProfit) "+" else ""}${"%.2f".format(netProfit)}  •  اضغط للتفاصيل",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isProfit) StatusSuccess else StatusDanger
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "عرض تقرير الأرباح",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = viewModel::updateSearchQuery,
                    placeholder = { Text("ابحث بالاسم، البريد، المطور أو التطبيق...", maxLines = 1) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                Icon(Icons.Rounded.Clear, contentDescription = "مسح")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 3 Side-by-Side Dropdown Filters (حالة الحساب | الاختبار | حالة التطبيق)
            item {
                AnimatedVisibility(visible = showFilters) {
                    val activeFilterCount = listOfNotNull(
                        accountStatusFilter,
                        testFilter,
                        appStatusFilter
                    ).size

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.FilterList,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Text(
                                        text = "تصفية الحسابات",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (activeFilterCount > 0) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                text = "$activeFilterCount نشط",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }

                                if (activeFilterCount > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.10f),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                viewModel.setAccountStatusFilter(null)
                                                viewModel.setTestFilter(null)
                                                viewModel.setAppStatusFilter(null)
                                                viewModel.setUpdateFilter(UpdateFilter.ALL)
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Clear,
                                                contentDescription = null,
                                                tint = StatusDanger,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "إعادة ضبط",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = StatusDanger
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterDropdownColumn(
                                    title = "حالة الحساب",
                                    selectedOption = accountStatusFilter,
                                    selectedLabel = accountStatusFilter?.labelAr ?: "الكل",
                                    options = listOf<AccountStatus?>(null) + AccountStatus.entries,
                                    optionLabel = { it?.labelAr ?: "الكل" },
                                    optionDotColor = { status ->
                                        when (status) {
                                            AccountStatus.ACTIVE -> StatusSuccess
                                            AccountStatus.TESTING, AccountStatus.REVIEW -> StatusWarning
                                            AccountStatus.SOLD -> StatusInfo
                                            AccountStatus.SUSPENDED, AccountStatus.DELETED -> StatusDanger
                                            null -> null
                                        }
                                    },
                                    isActive = accountStatusFilter != null,
                                    onSelect = { viewModel.setAccountStatusFilter(it) },
                                    modifier = Modifier.weight(1f)
                                )
                                FilterDropdownColumn(
                                    title = "الاختبار",
                                    selectedOption = testFilter,
                                    selectedLabel = testFilter?.labelAr ?: "الكل",
                                    options = listOf<TestStatus?>(null) + TestStatus.entries,
                                    optionLabel = { it?.labelAr ?: "الكل" },
                                    optionDotColor = { status ->
                                        when (status) {
                                            TestStatus.COMPLETED -> StatusSuccess
                                            TestStatus.IN_PROGRESS -> StatusWarning
                                            TestStatus.NOT_STARTED -> StatusInfo
                                            null -> null
                                        }
                                    },
                                    isActive = testFilter != null,
                                    onSelect = { viewModel.setTestFilter(it) },
                                    modifier = Modifier.weight(1f)
                                )
                                FilterDropdownColumn(
                                    title = "حالة التطبيق",
                                    selectedOption = appStatusFilter,
                                    selectedLabel = appStatusFilter?.labelAr ?: "الكل",
                                    options = listOf<AppStatus?>(null) + AppStatus.entries,
                                    optionLabel = { it?.labelAr ?: "الكل" },
                                    optionDotColor = ::appStatusDotColor,
                                    isActive = appStatusFilter != null,
                                    onSelect = { viewModel.setAppStatusFilter(it) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            if (accounts.isEmpty()) {
                item {
                    Text(
                        text = "لا توجد نتائج مطابقة للبحث أو التصفية",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 24.dp)
                    )
                }
            } else {
                items(accounts, key = { it.account.id }) { item ->
                    AccountSummaryCard(
                        item = item,
                        onClick = { onAccountClick(item.account.id) }
                    )
                }
            }
        }
    }
}
