package com.Abanoub.Google_Account_Manager

import android.app.Application
import com.Abanoub.Google_Account_Manager.data.local.AppDatabase
import com.Abanoub.Google_Account_Manager.data.preferences.SettingsDataStore
import com.Abanoub.Google_Account_Manager.data.repository.AccountRepository
import com.Abanoub.Google_Account_Manager.worker.NotificationHelper
import com.Abanoub.Google_Account_Manager.worker.ScheduleCheckWorker

class HisabatiApplication : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val repository: AccountRepository by lazy { AccountRepository(this, database) }
    val settingsDataStore: SettingsDataStore by lazy { SettingsDataStore(this) }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
        ScheduleCheckWorker.schedulePeriodic(this)
        ScheduleCheckWorker.runImmediateCheck(this)
    }
}
