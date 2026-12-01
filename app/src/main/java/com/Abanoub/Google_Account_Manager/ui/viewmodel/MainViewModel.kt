package com.Abanoub.Google_Account_Manager.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.Abanoub.Google_Account_Manager.data.preferences.AppSettings
import com.Abanoub.Google_Account_Manager.data.preferences.SettingsDataStore
import com.Abanoub.Google_Account_Manager.data.repository.AccountRepository
import com.Abanoub.Google_Account_Manager.security.CryptoManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    private val settingsDataStore: SettingsDataStore,
    repository: AccountRepository
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsDataStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val unreadNotificationsCount: StateFlow<Int> = repository.observeUnreadNotificationsCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _lockInitialized = MutableStateFlow(false)
    val lockInitialized: StateFlow<Boolean> = _lockInitialized.asStateFlow()

    private val _pendingAccountId = MutableStateFlow<Long?>(null)
    val pendingAccountId: StateFlow<Long?> = _pendingAccountId.asStateFlow()

    init {
        viewModelScope.launch {
            val current = settingsDataStore.settingsFlow.first()
            _isUnlocked.value = !current.appLockEnabled
            _lockInitialized.value = true
        }
    }

    fun verifyPin(pin: String): Boolean {
        val current = settings.value
        val ok = CryptoManager.verifyPin(pin, current.pinSalt, current.pinHash)
        if (ok) _isUnlocked.value = true
        return ok
    }

    fun unlockWithBiometric() {
        _isUnlocked.value = true
    }

    fun setPendingAccountId(accountId: Long?) {
        _pendingAccountId.value = accountId
    }
}
