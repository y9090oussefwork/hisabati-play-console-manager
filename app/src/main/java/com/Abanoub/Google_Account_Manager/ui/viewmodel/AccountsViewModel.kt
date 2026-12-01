package com.Abanoub.Google_Account_Manager.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.Abanoub.Google_Account_Manager.data.local.entity.AccountStatus
import com.Abanoub.Google_Account_Manager.data.local.entity.AccountWithDetails
import com.Abanoub.Google_Account_Manager.data.local.entity.AppStatus
import com.Abanoub.Google_Account_Manager.data.local.entity.TestStatus
import com.Abanoub.Google_Account_Manager.data.local.entity.UpdateScheduleStatus
import com.Abanoub.Google_Account_Manager.data.repository.AccountRepository
import com.Abanoub.Google_Account_Manager.util.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

enum class UpdateFilter(val labelAr: String) {
    ALL("كل المواعيد"),
    DUE_TODAY("مستحق اليوم أو متأخر"),
    UPCOMING_WEEK("خلال 7 أيام")
}

class AccountsViewModel(
    private val repository: AccountRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _testFilter = MutableStateFlow<TestStatus?>(null)
    val testFilter: StateFlow<TestStatus?> = _testFilter.asStateFlow()

    private val _appStatusFilter = MutableStateFlow<AppStatus?>(null)
    val appStatusFilter: StateFlow<AppStatus?> = _appStatusFilter.asStateFlow()

    private val _accountStatusFilter = MutableStateFlow<AccountStatus?>(null)
    val accountStatusFilter: StateFlow<AccountStatus?> = _accountStatusFilter.asStateFlow()

    private val _updateFilter = MutableStateFlow(UpdateFilter.ALL)
    val updateFilter: StateFlow<UpdateFilter> = _updateFilter.asStateFlow()

    val filteredAccounts: StateFlow<List<AccountWithDetails>> = combine(
        repository.observeAllAccounts(),
        _searchQuery,
        _testFilter,
        _appStatusFilter,
        _accountStatusFilter,
        _updateFilter
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val accounts = values[0] as List<AccountWithDetails>
        val query = values[1] as String
        val testStatus = values[2] as TestStatus?
        val appStatus = values[3] as AppStatus?
        val accStatus = values[4] as AccountStatus?
        val updateFilter = values[5] as UpdateFilter

        val q = query.trim().lowercase()
        val now = System.currentTimeMillis()
        val weekAhead = DateUtils.addDays(now, 7)

        accounts.filter { item ->
            val acc = item.account
            val matchesQuery = if (q.isEmpty()) {
                true
            } else {
                acc.email.lowercase().contains(q) ||
                    acc.ownerName.lowercase().contains(q) ||
                    acc.developerName.lowercase().contains(q) ||
                    acc.phoneNumber.lowercase().contains(q) ||
                    item.apps.any { it.app.appName.lowercase().contains(q) }
            }

            val matchesTest = if (testStatus == null) {
                true
            } else {
                val latestStatus = item.latestTestSession?.status ?: TestStatus.NOT_STARTED.name
                latestStatus == testStatus.name
            }

            val matchesAppStatus = if (appStatus == null) {
                true
            } else {
                item.apps.any { it.app.appStatus == appStatus.name }
            }

            val matchesAccStatus = if (accStatus == null) {
                true
            } else {
                acc.accountStatus == accStatus.name
            }

            val matchesUpdate = when (updateFilter) {
                UpdateFilter.ALL -> true
                UpdateFilter.DUE_TODAY -> item.apps.any { app ->
                    val sch = app.activeSchedule
                    sch != null &&
                        sch.status != UpdateScheduleStatus.COMPLETED.name &&
                        DateUtils.isDueTodayOrOverdue(sch.nextUpdateDate, now)
                }
                UpdateFilter.UPCOMING_WEEK -> item.apps.any { app ->
                    val sch = app.activeSchedule
                    sch != null &&
                        sch.status != UpdateScheduleStatus.COMPLETED.name &&
                        sch.nextUpdateDate <= weekAhead
                }
            }

            matchesQuery && matchesTest && matchesAppStatus && matchesAccStatus && matchesUpdate
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setTestFilter(status: TestStatus?) {
        _testFilter.value = status
    }

    fun setAppStatusFilter(status: AppStatus?) {
        _appStatusFilter.value = status
    }

    fun setAccountStatusFilter(status: AccountStatus?) {
        _accountStatusFilter.value = status
    }

    fun setUpdateFilter(filter: UpdateFilter) {
        _updateFilter.value = filter
    }

    suspend fun findAccountIdByQr(rawQr: String): Long? {
        return repository.getAccountByUid(rawQr)?.account?.id
    }

    suspend fun replaceAccountUid(accountId: Long, rawQr: String): Boolean {
        return repository.replaceAccountUid(accountId, rawQr)
    }
}
