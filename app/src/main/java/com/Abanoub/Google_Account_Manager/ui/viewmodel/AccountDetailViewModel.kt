package com.Abanoub.Google_Account_Manager.ui.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.Abanoub.Google_Account_Manager.data.local.entity.AccountTransactionEntity
import com.Abanoub.Google_Account_Manager.data.local.entity.AccountWithDetails
import com.Abanoub.Google_Account_Manager.data.local.entity.AppEntity
import com.Abanoub.Google_Account_Manager.data.local.entity.TransactionCategory
import com.Abanoub.Google_Account_Manager.data.local.entity.UpdateScheduleEntity
import com.Abanoub.Google_Account_Manager.data.repository.AccountRepository
import com.Abanoub.Google_Account_Manager.data.repository.AppDraft
import com.Abanoub.Google_Account_Manager.worker.ScheduleCheckWorker
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AccountDetailViewModel(
    private val app: Application,
    private val repository: AccountRepository,
    private val accountId: Long
) : ViewModel() {

    val accountDetails: StateFlow<AccountWithDetails?> = repository.observeAccountById(accountId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun startFourteenDayTest(appId: Long? = null, appName: String = "") {
        viewModelScope.launch {
            repository.startFourteenDayTest(accountId, appId, appName)
            ScheduleCheckWorker.runImmediateCheck(app)
        }
    }

    fun addOrUpdateApp(draft: AppDraft) {
        viewModelScope.launch {
            repository.addOrUpdateApp(accountId, draft)
            ScheduleCheckWorker.runImmediateCheck(app)
        }
    }

    fun deleteApp(appEntity: AppEntity) {
        viewModelScope.launch {
            repository.deleteApp(appEntity)
        }
    }

    fun postponeUpdate(schedule: UpdateScheduleEntity, newDateMillis: Long) {
        viewModelScope.launch {
            repository.postponeUpdateSchedule(schedule, newDateMillis)
            ScheduleCheckWorker.runImmediateCheck(app)
        }
    }

    fun markUpdateDone(schedule: UpdateScheduleEntity) {
        viewModelScope.launch {
            repository.markUpdateCompleted(schedule)
        }
    }

    fun addTransaction(
        category: TransactionCategory,
        amount: Double,
        quantity: Int,
        notes: String
    ) {
        viewModelScope.launch {
            repository.addTransaction(accountId, category, amount, quantity, notes)
        }
    }

    fun deleteTransaction(transaction: AccountTransactionEntity) {
        viewModelScope.launch {
            repository.deleteTransaction(transaction)
        }
    }

    fun deleteAccount(onDeleted: () -> Unit) {
        val current = accountDetails.value ?: return
        viewModelScope.launch {
            repository.deleteAccount(current)
            onDeleted()
        }
    }
}
