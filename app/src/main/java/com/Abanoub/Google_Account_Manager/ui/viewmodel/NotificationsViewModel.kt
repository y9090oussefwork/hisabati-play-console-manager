package com.Abanoub.Google_Account_Manager.ui.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.Abanoub.Google_Account_Manager.data.local.entity.NotificationLogEntity
import com.Abanoub.Google_Account_Manager.data.local.entity.UpdateScheduleEntity
import com.Abanoub.Google_Account_Manager.data.repository.AccountRepository
import com.Abanoub.Google_Account_Manager.util.DateUtils
import com.Abanoub.Google_Account_Manager.worker.ScheduleCheckWorker
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class UpcomingScheduleUi(
    val schedule: UpdateScheduleEntity,
    val appName: String,
    val accountName: String,
    val isDueOrOverdue: Boolean
)

class NotificationsViewModel(
    private val app: Application,
    private val repository: AccountRepository
) : ViewModel() {

    val notifications: StateFlow<List<NotificationLogEntity>> = repository.observeNotifications()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val upcomingSchedules: StateFlow<List<UpcomingScheduleUi>> = combine(
        repository.observePendingSchedules(),
        repository.observeAllAccounts()
    ) { schedules, accounts ->
        val now = System.currentTimeMillis()
        val accountMap = accounts.associateBy { it.account.id }
        val appMap = accounts.flatMap { it.apps }.associateBy { it.app.id }

        schedules.map { sch ->
            val appName = appMap[sch.appId]?.app?.appName ?: "تطبيق غير معروف"
            val acc = accountMap[sch.accountId]?.account
            val accName = acc?.ownerName?.ifBlank { acc.developerName.ifBlank { acc.email } } ?: "حساب"
            UpcomingScheduleUi(
                schedule = sch,
                appName = appName,
                accountName = accName,
                isDueOrOverdue = DateUtils.isDueTodayOrOverdue(sch.nextUpdateDate, now)
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun markAsRead(id: Long) {
        viewModelScope.launch { repository.markNotificationAsRead(id) }
    }

    fun markAllAsRead() {
        viewModelScope.launch { repository.markAllNotificationsAsRead() }
    }

    fun completeAction(log: NotificationLogEntity) {
        viewModelScope.launch { repository.completeNotificationAction(log) }
    }

    fun ignoreAction(log: NotificationLogEntity) {
        viewModelScope.launch { repository.ignoreNotificationAction(log) }
    }

    fun postponeAction(log: NotificationLogEntity, newDateMillis: Long) {
        viewModelScope.launch {
            repository.postponeNotificationAction(log, newDateMillis)
            ScheduleCheckWorker.runImmediateCheck(app)
        }
    }

    fun deleteNotification(id: Long) {
        viewModelScope.launch { repository.deleteNotification(id) }
    }

    fun deleteNotifications(ids: List<Long>) {
        viewModelScope.launch { repository.deleteNotifications(ids) }
    }
}
