package com.Abanoub.Google_Account_Manager.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.Abanoub.Google_Account_Manager.data.local.AppDatabase
import com.Abanoub.Google_Account_Manager.data.preferences.AppSettings
import com.Abanoub.Google_Account_Manager.data.preferences.SettingsDataStore
import com.Abanoub.Google_Account_Manager.data.preferences.ThemeMode
import com.Abanoub.Google_Account_Manager.data.repository.AccountRepository
import com.Abanoub.Google_Account_Manager.util.BackupManager
import com.Abanoub.Google_Account_Manager.util.ExportManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsViewModel(
    private val app: Application,
    private val db: AppDatabase,
    private val repository: AccountRepository,
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsDataStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun clearMessage() {
        _statusMessage.value = null
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsDataStore.setThemeMode(mode) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.setNotificationsEnabled(enabled) }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.setBiometricEnabled(enabled) }
    }

    fun setPin(pin: String) {
        viewModelScope.launch {
            settingsDataStore.setPin(pin)
            _statusMessage.value = "تم تفعيل قفل التطبيق برمز PIN بنجاح"
        }
    }

    fun disableAppLock() {
        viewModelScope.launch {
            settingsDataStore.disableAppLock()
            _statusMessage.value = "تم إلغاء قفل التطبيق"
        }
    }

    fun exportExcel() {
        viewModelScope.launch {
            val accounts = withContext(Dispatchers.IO) { repository.getAllAccountsOnce() }
            if (accounts.isEmpty()) {
                _statusMessage.value = "لا توجد حسابات لتصديرها"
                return@launch
            }
            val file = withContext(Dispatchers.IO) { ExportManager.exportToExcel(app, accounts) }
            ExportManager.shareExportedFile(
                app,
                file,
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "تصدير بيانات الحسابات (Excel)"
            )
            _statusMessage.value = "تم إنشاء ملف Excel منسق بنجاح"
        }
    }

    fun exportPdf() {
        viewModelScope.launch {
            val accounts = withContext(Dispatchers.IO) { repository.getAllAccountsOnce() }
            if (accounts.isEmpty()) {
                _statusMessage.value = "لا توجد حسابات لتصديرها"
                return@launch
            }
            val file = withContext(Dispatchers.IO) { ExportManager.exportToPdf(app, accounts) }
            ExportManager.shareExportedFile(
                app,
                file,
                "application/pdf",
                "تصدير بيانات الحسابات (PDF)"
            )
            _statusMessage.value = "تم إنشاء ملف PDF منسق بنجاح"
        }
    }

    fun exportBackup(uri: Uri, passphrase: String) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                BackupManager.exportEncryptedBackup(app, db, uri, passphrase)
            }
            result.onSuccess { count ->
                _statusMessage.value = "تم حفظ النسخة الاحتياطية المشفرة ($count حساب)"
            }.onFailure { err ->
                _statusMessage.value = err.message ?: "فشل إنشاء النسخة الاحتياطية"
            }
        }
    }

    fun restoreBackup(uri: Uri, passphrase: String) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                BackupManager.restoreEncryptedBackup(app, db, uri, passphrase)
            }
            result.onSuccess { count ->
                _statusMessage.value = "تمت استعادة $count حساب بنجاح"
            }.onFailure {
                _statusMessage.value = "فشل الاستعادة: تأكد من صحة كلمة المرور والملف"
            }
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllData()
            _statusMessage.value = "تم حذف جميع البيانات والصور بنجاح"
        }
    }
}
