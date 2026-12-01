package com.Abanoub.Google_Account_Manager.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.Abanoub.Google_Account_Manager.data.local.entity.AccountStatus
import com.Abanoub.Google_Account_Manager.data.local.entity.AccountWithDetails
import com.Abanoub.Google_Account_Manager.data.local.entity.AppStatus
import com.Abanoub.Google_Account_Manager.data.local.entity.TestStatus
import com.Abanoub.Google_Account_Manager.data.local.entity.TransactionType
import com.Abanoub.Google_Account_Manager.data.local.entity.UpdateScheduleStatus
import com.Abanoub.Google_Account_Manager.data.repository.AccountRepository
import com.Abanoub.Google_Account_Manager.util.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar

enum class DashboardTimeFilter(val labelAr: String) {
    TODAY("اليوم"),
    YESTERDAY("أمس"),
    LAST_7_DAYS("آخر 7 أيام"),
    THIS_MONTH("هذا الشهر"),
    ALL("الكل")
}

data class EnhancedDashboardStats(
    val totalAccounts: Int = 0,
    val activeAccounts: Int = 0,
    val testingAppsCount: Int = 0,
    val followUpAppsCount: Int = 0,
    val readyForReviewCount: Int = 0,
    val totalApps: Int = 0,
    val updatesDueToday: Int = 0,
    val nearestTestEndDate: Long? = null,
    val nearestTestAccountId: Long? = null,
    val periodExpenses: Double = 0.0,
    val periodIncome: Double = 0.0,
    val periodNetProfit: Double = 0.0
)

class DashboardViewModel(
    repository: AccountRepository
) : ViewModel() {

    private val _timeFilter = MutableStateFlow(DashboardTimeFilter.THIS_MONTH)
    val timeFilter: StateFlow<DashboardTimeFilter> = _timeFilter.asStateFlow()

    val recentAccounts: StateFlow<List<AccountWithDetails>> = repository.observeAllAccounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stats: StateFlow<EnhancedDashboardStats> = combine(
        repository.observeAllAccounts(),
        _timeFilter
    ) { accounts, filter ->
        val now = System.currentTimeMillis()
        val (startMillis, endMillis) = getTimeRange(filter, now)

        val activeAccounts = accounts.count { it.account.accountStatus == AccountStatus.ACTIVE.name }
        val allApps = accounts.flatMap { it.apps }

        val testingAppsCount = allApps.count { it.app.appStatus == AppStatus.CLOSED_TEST.name }
        val followUpAppsCount = allApps.count {
            it.app.appStatus == AppStatus.IN_REVIEW.name ||
                it.app.appStatus == AppStatus.PRODUCTION.name ||
                it.app.appStatus == AppStatus.DRAFT.name
        }

        val readyForReviewCount = accounts.sumOf { acc ->
            acc.apps.count { aws ->
                if (aws.app.appStatus != AppStatus.CLOSED_TEST.name) return@count false
                val session = acc.testSessions.filter { it.appId == aws.app.id }.maxByOrNull { it.createdAt }
                session != null && (session.status == TestStatus.COMPLETED.name || session.endDate <= now)
            }
        }

        val updatesDueToday = allApps.count { aws ->
            val sch = aws.activeSchedule
            sch != null &&
                sch.status != UpdateScheduleStatus.COMPLETED.name &&
                sch.status != UpdateScheduleStatus.IGNORED.name &&
                DateUtils.isDueTodayOrOverdue(sch.nextUpdateDate, now)
        }

        val nearestSession = accounts.flatMap { it.testSessions }
            .filter { it.status == TestStatus.IN_PROGRESS.name && it.endDate >= now }
            .minByOrNull { it.endDate }

        val periodTx = accounts.flatMap { it.transactions }
            .filter { it.date in startMillis..endMillis }
        val periodExpenses = periodTx.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }
        val periodIncome = periodTx.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount }

        EnhancedDashboardStats(
            totalAccounts = accounts.size,
            activeAccounts = activeAccounts,
            testingAppsCount = testingAppsCount,
            followUpAppsCount = followUpAppsCount,
            readyForReviewCount = readyForReviewCount,
            totalApps = allApps.size,
            updatesDueToday = updatesDueToday,
            nearestTestEndDate = nearestSession?.endDate,
            nearestTestAccountId = nearestSession?.accountId,
            periodExpenses = periodExpenses,
            periodIncome = periodIncome,
            periodNetProfit = periodIncome - periodExpenses
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), EnhancedDashboardStats())

    fun setTimeFilter(filter: DashboardTimeFilter) {
        _timeFilter.value = filter
    }

    private fun getTimeRange(filter: DashboardTimeFilter, now: Long): Pair<Long, Long> {
        return when (filter) {
            DashboardTimeFilter.TODAY -> DateUtils.startOfDay(now) to DateUtils.endOfDay(now)
            DashboardTimeFilter.YESTERDAY -> {
                val yest = DateUtils.addDays(now, -1)
                DateUtils.startOfDay(yest) to DateUtils.endOfDay(yest)
            }
            DashboardTimeFilter.LAST_7_DAYS -> {
                DateUtils.startOfDay(DateUtils.addDays(now, -6)) to DateUtils.endOfDay(now)
            }
            DashboardTimeFilter.THIS_MONTH -> {
                val startOfMonth = Calendar.getInstance().apply {
                    timeInMillis = now
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
                startOfMonth to DateUtils.endOfDay(now)
            }
            DashboardTimeFilter.ALL -> 0L to Long.MAX_VALUE
        }
    }
}
