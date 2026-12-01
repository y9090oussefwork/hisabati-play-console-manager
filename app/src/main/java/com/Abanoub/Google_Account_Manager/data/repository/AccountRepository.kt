package com.Abanoub.Google_Account_Manager.data.repository

import android.content.Context
import com.Abanoub.Google_Account_Manager.data.local.AppDatabase
import com.Abanoub.Google_Account_Manager.data.local.entity.AccountEntity
import com.Abanoub.Google_Account_Manager.data.local.entity.AccountStatus
import com.Abanoub.Google_Account_Manager.data.local.entity.AccountTransactionEntity
import com.Abanoub.Google_Account_Manager.data.local.entity.AccountType
import com.Abanoub.Google_Account_Manager.data.local.entity.AccountWithDetails
import com.Abanoub.Google_Account_Manager.data.local.entity.AppEntity
import com.Abanoub.Google_Account_Manager.data.local.entity.AppStatus
import com.Abanoub.Google_Account_Manager.data.local.entity.NotificationLogEntity
import com.Abanoub.Google_Account_Manager.data.local.entity.TestSessionEntity
import com.Abanoub.Google_Account_Manager.data.local.entity.TestStatus
import com.Abanoub.Google_Account_Manager.data.local.entity.TransactionCategory
import com.Abanoub.Google_Account_Manager.data.local.entity.UpdateIntervalType
import com.Abanoub.Google_Account_Manager.data.local.entity.UpdateScheduleEntity
import com.Abanoub.Google_Account_Manager.data.local.entity.UpdateScheduleStatus
import com.Abanoub.Google_Account_Manager.security.CryptoManager
import com.Abanoub.Google_Account_Manager.security.SecureImageStorage
import com.Abanoub.Google_Account_Manager.util.DateUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

data class DashboardStats(
    val totalAccounts: Int = 0,
    val activeAccounts: Int = 0,
    val testingAccounts: Int = 0,
    val completedTests: Int = 0,
    val totalApps: Int = 0,
    val updatesDueToday: Int = 0,
    val nearestTestEndDate: Long? = null,
    val totalExpenses: Double = 0.0,
    val totalIncome: Double = 0.0,
    val netProfit: Double = 0.0
)

data class AppDraft(
    val id: Long = 0,
    val appName: String,
    val appImagePath: String? = null,
    val appUrl: String = "",
    val publishDate: Long? = null,
    val lastUpdatedAt: Long? = null,
    val appStatus: AppStatus = AppStatus.CLOSED_TEST,
    val statusNote: String = "",
    val updateIntervalType: UpdateIntervalType = UpdateIntervalType.THREE_DAYS,
    val trackingStartDate: Long = System.currentTimeMillis(),
    val manualUpdateDate: Long? = null,
    val hasUpdateSchedule: Boolean = true
)

class AccountRepository(
    private val context: Context,
    private val db: AppDatabase
) {
    private val accountDao = db.accountDao()
    private val appDao = db.appDao()
    private val testSessionDao = db.testSessionDao()
    private val updateScheduleDao = db.updateScheduleDao()
    private val notificationLogDao = db.notificationLogDao()
    private val transactionDao = db.transactionDao()

    fun observeAllAccounts(): Flow<List<AccountWithDetails>> = accountDao.observeAllWithDetails()

    fun observeAccountById(accountId: Long): Flow<AccountWithDetails?> =
        accountDao.observeByIdWithDetails(accountId)

    fun observeDashboardStats(): Flow<DashboardStats> = observeAllAccounts().map { accounts ->
        val now = System.currentTimeMillis()
        val activeAccounts = accounts.count { it.account.accountStatus == AccountStatus.ACTIVE.name }
        val testingSessions = accounts.mapNotNull { it.latestTestSession }
        val testingAccounts = accounts.count { acc ->
            acc.latestTestSession?.status == TestStatus.IN_PROGRESS.name ||
                acc.apps.any { it.app.appStatus == AppStatus.CLOSED_TEST.name }
        }
        val completedTests = accounts.sumOf { acc ->
            acc.testSessions.count { it.status == TestStatus.COMPLETED.name }
        }
        val allApps = accounts.flatMap { it.apps }
        val updatesDueToday = allApps.count { appWithSchedule ->
            val schedule = appWithSchedule.activeSchedule
            schedule != null &&
                schedule.status != UpdateScheduleStatus.COMPLETED.name &&
                schedule.status != UpdateScheduleStatus.IGNORED.name &&
                DateUtils.isDueTodayOrOverdue(schedule.nextUpdateDate, now)
        }
        val nearestTestEnd = testingSessions
            .filter { it.status == TestStatus.IN_PROGRESS.name && it.endDate >= now }
            .minByOrNull { it.endDate }
            ?.endDate

        val totalExpenses = accounts.sumOf { it.totalExpenses }
        val totalIncome = accounts.sumOf { it.totalIncome }

        DashboardStats(
            totalAccounts = accounts.size,
            activeAccounts = activeAccounts,
            testingAccounts = testingAccounts,
            completedTests = completedTests,
            totalApps = allApps.size,
            updatesDueToday = updatesDueToday,
            nearestTestEndDate = nearestTestEnd,
            totalExpenses = totalExpenses,
            totalIncome = totalIncome,
            netProfit = totalIncome - totalExpenses
        )
    }

    fun observeNotifications(): Flow<List<NotificationLogEntity>> = notificationLogDao.observeAll()

    fun observeUnreadNotificationsCount(): Flow<Int> = notificationLogDao.observeUnreadCount()

    fun observePendingSchedules(): Flow<List<UpdateScheduleEntity>> =
        updateScheduleDao.observePendingSchedules()

    suspend fun getAccountByUid(uid: String): AccountWithDetails? {
        val cleanUid = uid.removePrefix("GAM_ACC:").trim()
        return accountDao.getByUidWithDetailsOnce(cleanUid)
    }

    suspend fun getAccountByIdOnce(accountId: Long): AccountWithDetails? =
        accountDao.getByIdWithDetailsOnce(accountId)

    suspend fun getAllAccountsOnce(): List<AccountWithDetails> =
        accountDao.getAllWithDetailsOnce()

    suspend fun saveAccountWithApps(
        existingAccount: AccountEntity?,
        preboundAccountUid: String?,
        accountType: AccountType,
        email: String,
        plainPassword: String,
        developerName: String,
        developerImagePath: String?,
        developerUrl: String,
        phoneNumber: String,
        ownerName: String,
        accountCreatedDate: Long?,
        phoneType: String,
        idCardFrontImagePath: String?,
        idCardBackImagePath: String?,
        notes: String,
        accountStatus: AccountStatus,
        appDrafts: List<AppDraft>
    ): Long {
        val now = System.currentTimeMillis()
        val encryptedPass = if (plainPassword.isNotBlank()) {
            CryptoManager.encrypt(plainPassword)
        } else {
            existingAccount?.encryptedPassword ?: ""
        }

        val accountToSave = if (existingAccount != null) {
            existingAccount.copy(
                accountType = accountType.name,
                email = email.trim(),
                encryptedPassword = encryptedPass,
                developerName = developerName.trim(),
                developerImagePath = developerImagePath,
                developerUrl = developerUrl.trim(),
                phoneNumber = phoneNumber.trim(),
                ownerName = ownerName.trim(),
                accountCreatedDate = accountCreatedDate,
                phoneType = phoneType.trim(),
                idCardFrontImagePath = idCardFrontImagePath,
                idCardBackImagePath = idCardBackImagePath,
                notes = notes.trim(),
                accountStatus = accountStatus.name,
                updatedAt = now
            )
        } else {
            AccountEntity(
                accountUid = preboundAccountUid?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString(),
                accountType = accountType.name,
                email = email.trim(),
                encryptedPassword = encryptedPass,
                developerName = developerName.trim(),
                developerImagePath = developerImagePath,
                developerUrl = developerUrl.trim(),
                phoneNumber = phoneNumber.trim(),
                ownerName = ownerName.trim(),
                accountCreatedDate = accountCreatedDate,
                phoneType = phoneType.trim(),
                idCardFrontImagePath = idCardFrontImagePath,
                idCardBackImagePath = idCardBackImagePath,
                notes = notes.trim(),
                accountStatus = accountStatus.name,
                createdAt = now,
                updatedAt = now
            )
        }

        val accountId = if (existingAccount != null) {
            accountDao.update(accountToSave)
            existingAccount.id
        } else {
            accountDao.insert(accountToSave)
        }

        // Sync apps
        val existingApps = if (existingAccount != null) {
            accountDao.getByIdWithDetailsOnce(accountId)?.apps.orEmpty()
        } else {
            emptyList()
        }
        val draftIds = appDrafts.mapNotNull { if (it.id > 0L) it.id else null }.toSet()
        existingApps.filter { it.app.id !in draftIds }.forEach { removed ->
            SecureImageStorage.deleteFile(removed.app.appImagePath)
            appDao.delete(removed.app)
        }

        appDrafts.forEach { draft ->
            if (draft.appName.isNotBlank()) {
                val appEntity = AppEntity(
                    id = draft.id,
                    accountId = accountId,
                    appName = draft.appName.trim(),
                    appImagePath = draft.appImagePath,
                    appUrl = draft.appUrl.trim(),
                    publishDate = draft.publishDate,
                    lastUpdatedAt = draft.lastUpdatedAt,
                    appStatus = draft.appStatus.name,
                    statusNote = draft.statusNote.trim()
                )
                val savedAppId = if (draft.id > 0L) {
                    appDao.update(appEntity)
                    draft.id
                } else {
                    appDao.insert(appEntity)
                }

                if (draft.appStatus == AppStatus.CLOSED_TEST) {
                    ensureActiveTestSessionForApp(accountId, savedAppId, draft.appName.trim())
                } else {
                    completeActiveTestSessionForApp(accountId, savedAppId)
                }

                if (draft.hasUpdateSchedule) {
                    val activeTestStart = if (draft.appStatus == AppStatus.CLOSED_TEST) {
                        testSessionDao.getActiveSessions()
                            .firstOrNull { it.accountId == accountId && (it.appId == savedAppId || it.appId == null) }
                            ?.startDate ?: draft.trackingStartDate
                    } else {
                        draft.trackingStartDate
                    }
                    val nextDate = DateUtils.calculateNextUpdateDate(
                        draft.updateIntervalType,
                        activeTestStart,
                        draft.manualUpdateDate
                    )
                    val existingSchedules = updateScheduleDao.getByAppId(savedAppId)
                    val pending = existingSchedules.firstOrNull {
                        it.status != UpdateScheduleStatus.COMPLETED.name &&
                            it.status != UpdateScheduleStatus.IGNORED.name
                    }
                    if (pending != null) {
                        updateScheduleDao.update(
                            pending.copy(
                                intervalType = draft.updateIntervalType.name,
                                trackingStartDate = activeTestStart,
                                nextUpdateDate = nextDate
                            )
                        )
                    } else {
                        updateScheduleDao.insert(
                            UpdateScheduleEntity(
                                appId = savedAppId,
                                accountId = accountId,
                                intervalType = draft.updateIntervalType.name,
                                trackingStartDate = activeTestStart,
                                nextUpdateDate = nextDate,
                                status = UpdateScheduleStatus.PENDING.name
                            )
                        )
                    }
                }
            }
        }

        return accountId
    }

    suspend fun addOrUpdateApp(accountId: Long, draft: AppDraft): Long {
        val appEntity = AppEntity(
            id = draft.id,
            accountId = accountId,
            appName = draft.appName.trim(),
            appImagePath = draft.appImagePath,
            appUrl = draft.appUrl.trim(),
            publishDate = draft.publishDate,
            lastUpdatedAt = draft.lastUpdatedAt,
            appStatus = draft.appStatus.name,
            statusNote = draft.statusNote.trim()
        )
        val savedAppId = if (draft.id > 0L) {
            appDao.update(appEntity)
            draft.id
        } else {
            appDao.insert(appEntity)
        }

        if (draft.appStatus == AppStatus.CLOSED_TEST) {
            ensureActiveTestSessionForApp(accountId, savedAppId, draft.appName.trim())
        } else {
            completeActiveTestSessionForApp(accountId, savedAppId)
        }

        if (draft.hasUpdateSchedule) {
            val activeTestStart = if (draft.appStatus == AppStatus.CLOSED_TEST) {
                testSessionDao.getActiveSessions()
                    .firstOrNull { it.accountId == accountId && (it.appId == savedAppId || it.appId == null) }
                    ?.startDate ?: draft.trackingStartDate
            } else {
                draft.trackingStartDate
            }
            val nextDate = DateUtils.calculateNextUpdateDate(
                draft.updateIntervalType,
                activeTestStart,
                draft.manualUpdateDate
            )
            val existing = updateScheduleDao.getByAppId(savedAppId)
                .firstOrNull {
                    it.status != UpdateScheduleStatus.COMPLETED.name &&
                        it.status != UpdateScheduleStatus.IGNORED.name
                }
            if (existing != null) {
                updateScheduleDao.update(
                    existing.copy(
                        intervalType = draft.updateIntervalType.name,
                        trackingStartDate = activeTestStart,
                        nextUpdateDate = nextDate,
                        status = UpdateScheduleStatus.PENDING.name
                    )
                )
            } else {
                updateScheduleDao.insert(
                    UpdateScheduleEntity(
                        appId = savedAppId,
                        accountId = accountId,
                        intervalType = draft.updateIntervalType.name,
                        trackingStartDate = activeTestStart,
                        nextUpdateDate = nextDate,
                        status = UpdateScheduleStatus.PENDING.name
                    )
                )
            }
        }
        return savedAppId
    }

    private suspend fun ensureActiveTestSessionForApp(
        accountId: Long,
        appId: Long,
        appName: String
    ) {
        val activeForApp = testSessionDao.getActiveSessions()
            .filter { it.accountId == accountId && it.appId == appId }
        if (activeForApp.isEmpty()) {
            val now = System.currentTimeMillis()
            testSessionDao.insert(
                TestSessionEntity(
                    accountId = accountId,
                    appId = appId,
                    appNameSnapshot = appName,
                    startDate = now,
                    endDate = DateUtils.calculateTestEndDate(now),
                    status = TestStatus.IN_PROGRESS.name
                )
            )
            accountDao.getByIdWithDetailsOnce(accountId)?.account?.let { acc ->
                if (acc.accountStatus != AccountStatus.TESTING.name) {
                    accountDao.update(
                        acc.copy(accountStatus = AccountStatus.TESTING.name, updatedAt = now)
                    )
                }
            }
        }
    }

    private suspend fun completeActiveTestSessionForApp(accountId: Long, appId: Long) {
        testSessionDao.getActiveSessions()
            .filter { it.accountId == accountId && it.appId == appId }
            .forEach { session ->
                testSessionDao.update(session.copy(status = TestStatus.COMPLETED.name))
            }
    }

    suspend fun replaceAccountUid(accountId: Long, newRawUid: String): Boolean {
        val cleanUid = newRawUid.removePrefix("GAM_ACC:").trim()
        if (cleanUid.isBlank()) return false
        val existingWithUid = accountDao.getByUidWithDetailsOnce(cleanUid)
        if (existingWithUid != null && existingWithUid.account.id != accountId) {
            return false
        }
        val current = accountDao.getByIdWithDetailsOnce(accountId)?.account ?: return false
        accountDao.update(current.copy(accountUid = cleanUid, updatedAt = System.currentTimeMillis()))
        return true
    }

    suspend fun deleteApp(app: AppEntity) {
        SecureImageStorage.deleteFile(app.appImagePath)
        appDao.delete(app)
    }

    suspend fun deleteAccount(accountWithDetails: AccountWithDetails) {
        SecureImageStorage.deleteFile(accountWithDetails.account.idCardFrontImagePath)
        SecureImageStorage.deleteFile(accountWithDetails.account.idCardBackImagePath)
        SecureImageStorage.deleteFile(accountWithDetails.account.developerImagePath)
        accountWithDetails.apps.forEach {
            SecureImageStorage.deleteFile(it.app.appImagePath)
        }
        accountDao.delete(accountWithDetails.account)
    }

    suspend fun startFourteenDayTest(
        accountId: Long,
        appId: Long? = null,
        appNameSnapshot: String = ""
    ): Long {
        val now = System.currentTimeMillis()
        val existing = testSessionDao.getActiveSessions().filter {
            it.accountId == accountId && (appId == null || it.appId == appId || it.appId == null)
        }
        existing.forEach {
            testSessionDao.update(it.copy(status = TestStatus.COMPLETED.name))
        }
        val endDate = DateUtils.calculateTestEndDate(now)
        val sessionId = testSessionDao.insert(
            TestSessionEntity(
                accountId = accountId,
                appId = appId,
                appNameSnapshot = appNameSnapshot,
                startDate = now,
                endDate = endDate,
                status = TestStatus.IN_PROGRESS.name
            )
        )
        accountDao.getByIdWithDetailsOnce(accountId)?.account?.let { acc ->
            accountDao.update(
                acc.copy(
                    accountStatus = AccountStatus.TESTING.name,
                    updatedAt = now
                )
            )
        }
        // Align linked app update schedules to start from day 1 of this test
        if (appId != null) {
            updateScheduleDao.getByAppId(appId)
                .filter {
                    it.status != UpdateScheduleStatus.COMPLETED.name &&
                        it.status != UpdateScheduleStatus.IGNORED.name
                }
                .forEach { sch ->
                    val interval = runCatching { UpdateIntervalType.valueOf(sch.intervalType) }
                        .getOrDefault(UpdateIntervalType.THREE_DAYS)
                    if (interval != UpdateIntervalType.MANUAL) {
                        updateScheduleDao.update(
                            sch.copy(
                                trackingStartDate = now,
                                nextUpdateDate = DateUtils.calculateNextUpdateDate(interval, now, null)
                            )
                        )
                    }
                }
        }
        return sessionId
    }

    suspend fun postponeUpdateSchedule(schedule: UpdateScheduleEntity, newDateMillis: Long) {
        updateScheduleDao.update(
            schedule.copy(
                nextUpdateDate = newDateMillis,
                intervalType = UpdateIntervalType.MANUAL.name,
                status = UpdateScheduleStatus.POSTPONED.name,
                lastNotifiedAt = null
            )
        )
    }

    suspend fun markUpdateCompleted(schedule: UpdateScheduleEntity) {
        val now = System.currentTimeMillis()
        updateScheduleDao.update(
            schedule.copy(status = UpdateScheduleStatus.COMPLETED.name)
        )
        appDao.getById(schedule.appId)?.let { app ->
            appDao.update(app.copy(lastUpdatedAt = now))
        }
    }

    suspend fun addTransaction(
        accountId: Long,
        category: TransactionCategory,
        amount: Double,
        quantity: Int,
        notes: String
    ) {
        transactionDao.insert(
            AccountTransactionEntity(
                accountId = accountId,
                type = category.type.name,
                category = category.name,
                amount = amount,
                quantity = quantity.coerceAtLeast(1),
                notes = notes.trim(),
                date = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteTransaction(transaction: AccountTransactionEntity) {
        transactionDao.delete(transaction)
    }

    suspend fun completeNotificationAction(log: NotificationLogEntity) {
        notificationLogDao.updateActionState(log.id, "DONE")
        if (log.appId != null) {
            updateScheduleDao.getByAppId(log.appId)
                .filter {
                    it.status != UpdateScheduleStatus.COMPLETED.name &&
                        it.status != UpdateScheduleStatus.IGNORED.name
                }
                .forEach { markUpdateCompleted(it) }
        }
    }

    suspend fun ignoreNotificationAction(log: NotificationLogEntity) {
        notificationLogDao.updateActionState(log.id, "IGNORED")
        if (log.appId != null) {
            updateScheduleDao.getByAppId(log.appId)
                .filter {
                    it.status != UpdateScheduleStatus.COMPLETED.name &&
                        it.status != UpdateScheduleStatus.IGNORED.name
                }
                .forEach {
                    updateScheduleDao.update(it.copy(status = UpdateScheduleStatus.IGNORED.name))
                }
        }
    }

    suspend fun postponeNotificationAction(log: NotificationLogEntity, newDateMillis: Long) {
        notificationLogDao.updateActionState(log.id, "POSTPONED")
        if (log.appId != null) {
            val existing = updateScheduleDao.getByAppId(log.appId)
                .firstOrNull { it.status != UpdateScheduleStatus.COMPLETED.name }
            if (existing != null) {
                postponeUpdateSchedule(existing, newDateMillis)
            } else {
                updateScheduleDao.insert(
                    UpdateScheduleEntity(
                        appId = log.appId,
                        accountId = log.accountId,
                        intervalType = UpdateIntervalType.MANUAL.name,
                        trackingStartDate = System.currentTimeMillis(),
                        nextUpdateDate = newDateMillis,
                        status = UpdateScheduleStatus.POSTPONED.name
                    )
                )
            }
        }
    }

    suspend fun markNotificationAsRead(id: Long) = notificationLogDao.markAsRead(id)

    suspend fun markAllNotificationsAsRead() = notificationLogDao.markAllAsRead()

    suspend fun deleteNotification(id: Long) = notificationLogDao.deleteById(id)

    suspend fun deleteNotifications(ids: List<Long>) {
        if (ids.isNotEmpty()) notificationLogDao.deleteByIds(ids)
    }

    suspend fun clearAllData() {
        notificationLogDao.deleteAll()
        accountDao.deleteAll()
        SecureImageStorage.clearAll(context)
    }
}
