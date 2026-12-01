package com.Abanoub.Google_Account_Manager.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.Abanoub.Google_Account_Manager.data.local.entity.NotificationLogEntity
import com.Abanoub.Google_Account_Manager.data.local.entity.NotificationType
import com.Abanoub.Google_Account_Manager.ui.components.PostponeDurationDialog
import com.Abanoub.Google_Account_Manager.ui.components.SoftFilterChip
import com.Abanoub.Google_Account_Manager.ui.components.StatusChip
import com.Abanoub.Google_Account_Manager.ui.theme.StatusDanger
import com.Abanoub.Google_Account_Manager.ui.theme.StatusInfo
import com.Abanoub.Google_Account_Manager.ui.theme.StatusSuccess
import com.Abanoub.Google_Account_Manager.ui.theme.StatusWarning
import com.Abanoub.Google_Account_Manager.ui.viewmodel.NotificationsViewModel
import com.Abanoub.Google_Account_Manager.util.DateUtils

private enum class NotificationFilterTab(val labelAr: String) {
    ALL("الإشعارات"),
    UPCOMING("المواعيد القادمة"),
    UNREAD("غير مقروءة"),
    TESTS("الاختبارات")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotificationsScreen(
    viewModel: NotificationsViewModel,
    onOpenAccount: (Long) -> Unit
) {
    val notifications by viewModel.notifications.collectAsState()
    val upcomingSchedules by viewModel.upcomingSchedules.collectAsState()

    var activeTab by remember { mutableStateOf(NotificationFilterTab.ALL) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }
    var postponeLogTarget by remember { mutableStateOf<NotificationLogEntity?>(null) }

    val filteredNotifications = remember(notifications, activeTab) {
        when (activeTab) {
            NotificationFilterTab.ALL -> notifications
            NotificationFilterTab.UNREAD -> notifications.filter { !it.isRead }
            NotificationFilterTab.TESTS -> notifications.filter {
                it.type == NotificationType.TEST_COMPLETED.name || it.type == NotificationType.TEST_ONE_DAY_LEFT.name
            }
            NotificationFilterTab.UPCOMING -> emptyList()
        }
    }

    if (postponeLogTarget != null) {
        PostponeDurationDialog(
            initialDateMillis = System.currentTimeMillis(),
            onDateSelected = { newDate ->
                viewModel.postponeAction(postponeLogTarget!!, newDate)
            },
            onDismiss = { postponeLogTarget = null }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "الإشعارات والتنبيهات",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${notifications.count { !it.isRead }} غير مقروء  •  ${upcomingSchedules.size} موعد قادم",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    if (activeTab != NotificationFilterTab.UPCOMING && notifications.isNotEmpty()) {
                        IconButton(onClick = {
                            selectionMode = !selectionMode
                            selectedIds = emptySet()
                        }) {
                            Icon(
                                imageVector = if (selectionMode) Icons.Rounded.Close else Icons.Rounded.Checklist,
                                contentDescription = "تحديد"
                            )
                        }
                    }
                    if (!selectionMode && activeTab != NotificationFilterTab.UPCOMING && notifications.any { !it.isRead }) {
                        TextButton(onClick = viewModel::markAllAsRead) {
                            Icon(Icons.Rounded.DoneAll, contentDescription = null)
                            Text(" قراءة الكل")
                        }
                    }
                }
            }
        }

        // Clean Filter Tabs
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NotificationFilterTab.entries.forEach { tab ->
                    val label = if (tab == NotificationFilterTab.UPCOMING && upcomingSchedules.isNotEmpty()) {
                        "${tab.labelAr} (${upcomingSchedules.size})"
                    } else {
                        tab.labelAr
                    }
                    SoftFilterChip(
                        selected = activeTab == tab,
                        onClick = {
                            activeTab = tab
                            selectionMode = false
                            selectedIds = emptySet()
                        },
                        label = { Text(label) }
                    )
                }
            }
        }

        if (activeTab == NotificationFilterTab.UPCOMING) {
            if (upcomingSchedules.isEmpty()) {
                item {
                    EmptyNotificationsCard("لا توجد مواعيد تحديث مجدولة حالياً")
                }
            } else {
                items(upcomingSchedules, key = { "sch_${it.schedule.id}" }) { item ->
                    val accent = if (item.isDueOrOverdue) StatusDanger else StatusWarning
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenAccount(item.schedule.accountId) },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(accent.copy(alpha = 0.13f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = accent
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.appName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "الحساب: ${item.accountName}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "موعد التحديث: ${DateUtils.formatDate(item.schedule.nextUpdateDate)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accent
                                )
                            }
                            StatusChip(
                                text = if (item.isDueOrOverdue) "مستحق" else "قادم",
                                color = accent
                            )
                        }
                    }
                }
            }
        } else {
            if (selectionMode && filteredNotifications.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(onClick = {
                            selectedIds = if (selectedIds.size == filteredNotifications.size) {
                                emptySet()
                            } else {
                                filteredNotifications.map { it.id }.toSet()
                            }
                        }) {
                            Icon(Icons.Rounded.SelectAll, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(
                                if (selectedIds.size == filteredNotifications.size) "إلغاء التحديد"
                                else "تحديد الكل"
                            )
                        }
                        if (selectedIds.isNotEmpty()) {
                            FilledTonalButton(onClick = {
                                viewModel.deleteNotifications(selectedIds.toList())
                                selectedIds = emptySet()
                                selectionMode = false
                            }) {
                                Icon(
                                    Icons.Rounded.DeleteSweep,
                                    contentDescription = null,
                                    tint = Color(0xFFB91C1C)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("حذف المحدد (${selectedIds.size})")
                            }
                        }
                    }
                }
            }

            if (filteredNotifications.isEmpty()) {
                item {
                    EmptyNotificationsCard("لا توجد إشعارات في هذا القسم حالياً")
                }
            } else {
                items(filteredNotifications, key = { it.id }) { log ->
                    val isSelected = log.id in selectedIds
                    val (typeIcon, typeColor) = when (log.type) {
                        NotificationType.TEST_COMPLETED.name -> Icons.Rounded.CheckCircle to StatusSuccess
                        NotificationType.TEST_ONE_DAY_LEFT.name -> Icons.Rounded.Science to StatusWarning
                        NotificationType.UPDATE_DUE.name -> Icons.Rounded.NotificationsActive to StatusDanger
                        else -> Icons.Rounded.Schedule to StatusInfo
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (selectionMode) {
                                    selectedIds = if (isSelected) selectedIds - log.id else selectedIds + log.id
                                } else {
                                    viewModel.markAsRead(log.id)
                                    onOpenAccount(log.accountId)
                                }
                            },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (log.isRead) {
                                MaterialTheme.colorScheme.surface
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                            }
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (selectionMode) {
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { checked ->
                                            selectedIds = if (checked) selectedIds + log.id else selectedIds - log.id
                                        }
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(typeColor.copy(alpha = 0.13f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = typeIcon,
                                            contentDescription = null,
                                            tint = typeColor,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = log.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = if (log.isRead) FontWeight.SemiBold else FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = log.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = DateUtils.formatDateTime(log.createdAt),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (log.actionState != "ACTIVE") {
                                    val (lbl, clr) = when (log.actionState) {
                                        "DONE" -> "تم الانتهاء" to StatusSuccess
                                        "POSTPONED" -> "مؤجل" to StatusWarning
                                        else -> "تم التجاهل" to StatusInfo
                                    }
                                    StatusChip(text = lbl, color = clr)
                                }
                            }

                            if (!selectionMode) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (log.actionState == "ACTIVE") {
                                        FilledTonalButton(onClick = { viewModel.completeAction(log) }) {
                                            Icon(
                                                Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text("تم الانتهاء")
                                        }
                                        if (log.type == NotificationType.UPDATE_DUE.name && log.appId != null) {
                                            OutlinedButton(onClick = { postponeLogTarget = log }) {
                                                Icon(
                                                    Icons.Rounded.Schedule,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text("تأجيل")
                                            }
                                        }
                                        TextButton(onClick = { viewModel.ignoreAction(log) }) {
                                            Text("تجاهل")
                                        }
                                    }
                                    TextButton(onClick = { viewModel.deleteNotification(log.id) }) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = null,
                                            tint = Color(0xFFB91C1C),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("حذف", color = Color(0xFFB91C1C))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyNotificationsCard(message: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Rounded.NotificationsNone,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(44.dp)
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
