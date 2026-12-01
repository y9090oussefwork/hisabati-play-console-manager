package com.Abanoub.Google_Account_Manager.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.Abanoub.Google_Account_Manager.HisabatiApplication

class HisabatiViewModelFactory(
    private val app: HisabatiApplication,
    private val accountId: Long? = null,
    private val preboundUid: String? = null
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(MainViewModel::class.java) ->
                MainViewModel(app.settingsDataStore, app.repository) as T
            modelClass.isAssignableFrom(DashboardViewModel::class.java) ->
                DashboardViewModel(app.repository) as T
            modelClass.isAssignableFrom(AccountsViewModel::class.java) ->
                AccountsViewModel(app.repository) as T
            modelClass.isAssignableFrom(AccountFormViewModel::class.java) ->
                AccountFormViewModel(app, app.repository, accountId, preboundUid) as T
            modelClass.isAssignableFrom(AccountDetailViewModel::class.java) ->
                AccountDetailViewModel(app, app.repository, accountId ?: 0L) as T
            modelClass.isAssignableFrom(NotificationsViewModel::class.java) ->
                NotificationsViewModel(app, app.repository) as T
            modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
                SettingsViewModel(app, app.database, app.repository, app.settingsDataStore) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
