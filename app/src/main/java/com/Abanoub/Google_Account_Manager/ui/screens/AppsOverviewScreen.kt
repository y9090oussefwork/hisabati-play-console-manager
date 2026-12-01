package com.Abanoub.Google_Account_Manager.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.Abanoub.Google_Account_Manager.data.local.entity.AppStatus
import com.Abanoub.Google_Account_Manager.data.local.entity.TestStatus
import com.Abanoub.Google_Account_Manager.data.local.entity.UpdateScheduleStatus
import com.Abanoub.Google_Account_Manager.ui.components.StatusChip
import com.Abanoub.Google_Account_Manager.ui.theme.StatusDanger
import com.Abanoub.Google_Account_Manager.ui.theme.StatusInfo
import com.Abanoub.Google_Account_Manager.ui.theme.StatusSuccess
import com.Abanoub.Google_Account_Manager.ui.theme.StatusWarning
import com.Abanoub.Google_Account_Manager.ui.viewmodel.DashboardViewModel
import com.Abanoub.Google_Account_Manager.util.DateUtils
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppsOverviewScreen(
    filterKey: String,
    viewModel: DashboardViewModel,
    onBack: () -> Unit,
    onAccountClick: (Long) -> Unit
) {
    val accounts by viewModel.recentAccounts.collectAsState()
    val now = System.currentTimeMillis()

    val title = when (filterKey) {
        "CLOSED_TEST" -> "تطبيقات قيد الاختبار (14 يوماً)"
        "UPDATES_DUE" -> "تطبيقات تحتاج تحديث اليوم"
        "FOLLOW_UP" -> "تطبيقات تحتاج متابعة"
        "READY_REVIEW" -> "تطبيقات جاهزة للمراجعة"
        else -> "جميع التطبيقات المسجلة"
    }

    val filteredApps = remember(accounts, filterKey) {
        accounts.flatMap { acc ->
            acc.apps.map { aws -> Triple(acc, aws, acc.testSessions.filter { it.appId == aws.app.id }.maxByOrNull { it.createdAt }) }
        }.filter { (acc, aws, session) ->
            val app = aws.app
            val st = runCatching { AppStatus.valueOf(app.appStatus) }.getOrDefault(AppStatus.CLOSED_TEST)
            val sch = aws.activeSchedule
            when (filterKey) {
                "CLOSED_TEST" -> st == AppStatus.CLOSED_TEST
                "UPDATES_DUE" -> sch != null &&
                    sch.status != UpdateScheduleStatus.COMPLETED.name &&
                    sch.status != UpdateScheduleStatus.IGNORED.name &&
                    DateUtils.isDueTodayOrOverdue(sch.nextUpdateDate, now)
                "FOLLOW_UP" -> st == AppStatus.IN_REVIEW || st == AppStatus.PRODUCTION || st == AppStatus.DRAFT
                "READY_REVIEW" -> st == AppStatus.CLOSED_TEST &&
                    (session?.status == TestStatus.COMPLETED.name || (session != null && session.endDate <= now))
                else -> true
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = { Text("$title (${filteredApps.size})") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                }
            )
        }
    ) { padding ->
        if (filteredApps.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.Rounded.Apps,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = "لا توجد تطبيقات في هذا القسم حالياً",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredApps, key = { it.second.app.id }) { (acc, aws, session) ->
                    val app = aws.app
                    val st = runCatching { AppStatus.valueOf(app.appStatus) }.getOrDefault(AppStatus.CLOSED_TEST)
                    val chipColor = when (st) {
                        AppStatus.PUBLISHED -> StatusSuccess
                        AppStatus.CLOSED_TEST, AppStatus.IN_REVIEW, AppStatus.PRODUCTION -> StatusWarning
                        AppStatus.REMOVED_BY_GOOGLE, AppStatus.DELETED, AppStatus.REJECTED -> StatusDanger
                        else -> StatusInfo
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onAccountClick(acc.account.id) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!app.appImagePath.isNullOrBlank() && File(app.appImagePath).exists()) {
                                Image(
                                    painter = rememberAsyncImagePainter(File(app.appImagePath)),
                                    contentDescription = app.appName,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(12.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                Spacer(Modifier.width(12.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.appName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "الحساب: ${acc.account.ownerName.ifBlank { acc.account.developerName }}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (st == AppStatus.CLOSED_TEST && session != null) {
                                    val rem = DateUtils.calculateRemainingDays(session.endDate)
                                    Text(
                                        text = "متبقي في الاختبار: $rem يوم",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = StatusWarning
                                    )
                                } else if (aws.activeSchedule != null) {
                                    Text(
                                        text = "التحديث القادم: ${DateUtils.formatDate(aws.activeSchedule!!.nextUpdateDate)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            StatusChip(text = st.labelAr, color = chipColor)
                        }
                    }
                }
            }
        }
    }
}
