package com.Abanoub.Google_Account_Manager.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.Abanoub.Google_Account_Manager.data.local.entity.AccountEntity
import com.Abanoub.Google_Account_Manager.data.local.entity.AccountStatus
import com.Abanoub.Google_Account_Manager.data.local.entity.AccountType
import com.Abanoub.Google_Account_Manager.data.local.entity.AppStatus
import com.Abanoub.Google_Account_Manager.data.local.entity.UpdateIntervalType
import com.Abanoub.Google_Account_Manager.data.repository.AccountRepository
import com.Abanoub.Google_Account_Manager.data.repository.AppDraft
import com.Abanoub.Google_Account_Manager.security.CryptoManager
import com.Abanoub.Google_Account_Manager.security.SecureImageStorage
import com.Abanoub.Google_Account_Manager.util.PlayStoreScraper
import com.Abanoub.Google_Account_Manager.worker.ScheduleCheckWorker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AccountFormState(
    val existingAccount: AccountEntity? = null,
    val preboundAccountUid: String? = null,
    val accountType: AccountType = AccountType.NEW,
    val email: String = "",
    val password: String = "",
    val developerName: String = "",
    val developerImagePath: String? = null,
    val developerUrl: String = "",
    val phoneNumber: String = "",
    val ownerName: String = "",
    val accountCreatedDate: Long? = null,
    val phoneType: String = "",
    val idCardFrontImagePath: String? = null,
    val idCardBackImagePath: String? = null,
    val notes: String = "",
    val accountStatus: AccountStatus = AccountStatus.ACTIVE,
    val apps: List<AppDraft> = emptyList(),
    val isFetchingFromUrl: Boolean = false,
    val fetchMessage: String? = null,
    val isSaving: Boolean = false,
    val errorMessage: String? = null
)

class AccountFormViewModel(
    private val app: Application,
    private val repository: AccountRepository,
    private val accountId: Long?,
    private val preboundUid: String? = null
) : ViewModel() {

    private val _state = MutableStateFlow(AccountFormState(preboundAccountUid = preboundUid))
    val state: StateFlow<AccountFormState> = _state.asStateFlow()

    init {
        if (accountId != null && accountId > 0L) {
            viewModelScope.launch {
                val details = repository.getAccountByIdOnce(accountId) ?: return@launch
                val acc = details.account
                _state.value = AccountFormState(
                    existingAccount = acc,
                    preboundAccountUid = acc.accountUid,
                    accountType = runCatching { AccountType.valueOf(acc.accountType) }
                        .getOrDefault(AccountType.NEW),
                    email = acc.email,
                    password = CryptoManager.decrypt(acc.encryptedPassword),
                    developerName = acc.developerName,
                    developerImagePath = acc.developerImagePath,
                    developerUrl = acc.developerUrl,
                    phoneNumber = acc.phoneNumber,
                    ownerName = acc.ownerName,
                    accountCreatedDate = acc.accountCreatedDate,
                    phoneType = acc.phoneType,
                    idCardFrontImagePath = acc.idCardFrontImagePath,
                    idCardBackImagePath = acc.idCardBackImagePath,
                    notes = acc.notes,
                    accountStatus = runCatching { AccountStatus.valueOf(acc.accountStatus) }
                        .getOrDefault(AccountStatus.ACTIVE),
                    apps = details.apps.map { aws ->
                        val sch = aws.activeSchedule
                        AppDraft(
                            id = aws.app.id,
                            appName = aws.app.appName,
                            appImagePath = aws.app.appImagePath,
                            appUrl = aws.app.appUrl,
                            publishDate = aws.app.publishDate,
                            lastUpdatedAt = aws.app.lastUpdatedAt,
                            appStatus = runCatching { AppStatus.valueOf(aws.app.appStatus) }
                                .getOrDefault(AppStatus.CLOSED_TEST),
                            statusNote = aws.app.statusNote,
                            updateIntervalType = sch?.let {
                                runCatching { UpdateIntervalType.valueOf(it.intervalType) }
                                    .getOrDefault(UpdateIntervalType.THREE_DAYS)
                            } ?: UpdateIntervalType.THREE_DAYS,
                            trackingStartDate = sch?.trackingStartDate ?: System.currentTimeMillis(),
                            manualUpdateDate = sch?.nextUpdateDate,
                            hasUpdateSchedule = sch != null
                        )
                    }
                )
            }
        }
    }

    fun updateAccountType(v: AccountType) = _state.update { it.copy(accountType = v) }
    fun updateEmail(v: String) = _state.update { it.copy(email = v, errorMessage = null) }
    fun updatePassword(v: String) = _state.update { it.copy(password = v) }
    fun updateDeveloperName(v: String) = _state.update { it.copy(developerName = v, errorMessage = null) }
    fun updateDeveloperUrl(v: String) = _state.update { it.copy(developerUrl = v, fetchMessage = null) }
    fun updatePhoneNumber(v: String) = _state.update { it.copy(phoneNumber = v) }
    fun updateOwnerName(v: String) = _state.update { it.copy(ownerName = v, errorMessage = null) }
    fun updateCreatedDate(v: Long?) = _state.update { it.copy(accountCreatedDate = v) }
    fun updatePhoneType(v: String) = _state.update { it.copy(phoneType = v) }
    fun updateNotes(v: String) = _state.update { it.copy(notes = v) }
    fun updateAccountStatus(v: AccountStatus) = _state.update { it.copy(accountStatus = v) }

    fun setDeveloperImageFromUri(uri: Uri) {
        SecureImageStorage.saveFromUri(app, uri, "dev")?.let { path ->
            _state.update { it.copy(developerImagePath = path) }
        }
    }

    fun clearDeveloperImage() = _state.update { it.copy(developerImagePath = null) }

    fun setIdCardFrontFromUri(uri: Uri) {
        SecureImageStorage.saveFromUri(app, uri, "idfront")?.let { path ->
            _state.update { it.copy(idCardFrontImagePath = path) }
        }
    }

    fun clearIdCardFront() = _state.update { it.copy(idCardFrontImagePath = null) }

    fun setIdCardBackFromUri(uri: Uri) {
        SecureImageStorage.saveFromUri(app, uri, "idback")?.let { path ->
            _state.update { it.copy(idCardBackImagePath = path) }
        }
    }

    fun clearIdCardBack() = _state.update { it.copy(idCardBackImagePath = null) }

    fun fetchFromDeveloperUrl() {
        val url = _state.value.developerUrl.trim()
        if (url.isBlank()) {
            _state.update { it.copy(fetchMessage = "يرجى إدخال رابط صفحة المطور أولاً") }
            return
        }
        _state.update { it.copy(isFetchingFromUrl = true, fetchMessage = null) }
        viewModelScope.launch {
            val result = PlayStoreScraper.fetchDeveloperPage(app, url)
            result.onSuccess { data ->
                _state.update { current ->
                    val existingAppNames = current.apps.map { it.appName.lowercase() }.toSet()
                    val newApps = data.apps.filter { it.appName.lowercase() !in existingAppNames }
                    current.copy(
                        isFetchingFromUrl = false,
                        developerName = current.developerName.ifBlank { data.developerName },
                        developerImagePath = current.developerImagePath ?: data.developerImagePath,
                        apps = current.apps + newApps,
                        fetchMessage = "تم سحب البيانات بنجاح (${newApps.size} تطبيق)"
                    )
                }
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        isFetchingFromUrl = false,
                        fetchMessage = err.message ?: "تعذر جلب البيانات من الرابط، تأكد من الاتصال بالإنترنت"
                    )
                }
            }
        }
    }

    fun addOrUpdateAppDraft(index: Int?, draft: AppDraft) {
        _state.update { current ->
            val mutable = current.apps.toMutableList()
            if (index != null && index in mutable.indices) {
                mutable[index] = draft
            } else {
                mutable.add(draft)
            }
            current.copy(apps = mutable)
        }
    }

    fun removeAppDraft(index: Int) {
        _state.update { current ->
            val mutable = current.apps.toMutableList()
            if (index in mutable.indices) {
                mutable.removeAt(index)
            }
            current.copy(apps = mutable)
        }
    }

    fun saveAccount(onSaved: (Long) -> Unit) {
        val current = _state.value
        if (current.ownerName.isBlank() && current.developerName.isBlank() && current.email.isBlank()) {
            _state.update {
                it.copy(errorMessage = "يرجى إدخال اسم صاحب الحساب أو اسم المطور أو البريد الإلكتروني على الأقل")
            }
            return
        }

        _state.update { it.copy(isSaving = true, errorMessage = null) }
        viewModelScope.launch {
            val savedId = repository.saveAccountWithApps(
                existingAccount = current.existingAccount,
                preboundAccountUid = current.preboundAccountUid,
                accountType = current.accountType,
                email = current.email,
                plainPassword = current.password,
                developerName = current.developerName,
                developerImagePath = current.developerImagePath,
                developerUrl = current.developerUrl,
                phoneNumber = current.phoneNumber,
                ownerName = current.ownerName,
                accountCreatedDate = current.accountCreatedDate,
                phoneType = current.phoneType,
                idCardFrontImagePath = current.idCardFrontImagePath,
                idCardBackImagePath = current.idCardBackImagePath,
                notes = current.notes,
                accountStatus = current.accountStatus,
                appDrafts = current.apps
            )
            ScheduleCheckWorker.runImmediateCheck(app)
            _state.update { it.copy(isSaving = false) }
            onSaved(savedId)
        }
    }
}
