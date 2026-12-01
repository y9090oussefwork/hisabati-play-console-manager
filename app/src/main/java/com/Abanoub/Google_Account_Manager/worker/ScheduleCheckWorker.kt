package com.Abanoub.Google_Account_Manager.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.Abanoub.Google_Account_Manager.data.local.AppDatabase
import com.Abanoub.Google_Account_Manager.data.local.entity.AccountStatus
import com.Abanoub.Google_Account_Manager.data.local.entity.NotificationLogEntity
import com.Abanoub.Google_Account_Manager.data.local.entity.NotificationType
import com.Abanoub.Google_Account_Manager.data.local.entity.TestStatus
import com.Abanoub.Google_Account_Manager.data.preferences.SettingsDataStore
import com.Abanoub.Google_Account_Manager.util.DateUtils
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class ScheduleCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val db = AppDatabase.getInstance(applicationContext)
        val settings = SettingsDataStore(applicationContext).settingsFlow.first()
        val now = System.currentTimeMillis()

        val testDao = db.testSessionDao()
        val scheduleDao = db.updateScheduleDao()
        val accountDao = db.accountDao()
        val appDao = db.appDao()
        val logDao = db.notificationLogDao()

        // 1. Check active 14-day tests
        val activeTests = testDao.getActiveSessions()
        for (session in activeTests) {
            val accountDetails = accountDao.getByIdWithDetailsOnce(session.accountId) ?: continue
            val accountName = accountDetails.account.ownerName.ifBlank {
                accountDetails.account.developerName.ifBlank { accountDetails.account.email }
            }
            val appName = session.appNameSnapshot.ifBlank {
                accountDetails.apps.firstOrNull()?.app?.appName ?: "تطبيق الحساب"
            }
            val remainingDays = DateUtils.calculateRemainingDays(session.endDate, now)

            if (now >= session.endDate) {
                // Test completed!
                if (!session.notifiedCompleted) {
                    val title = "مبروك! تم انتهاء الاختبار لمدة 14 يوماً"
                    val body = "الحساب: $accountName\nالتطبيق: $appName"
                    if (settings.notificationsEnabled) {
                        NotificationHelper.showNotification(
                            context = applicationContext,
                            notificationId = (20000 + session.id).toInt(),
                            channelId = NotificationHelper.CHANNEL_TESTS,
                            title = title,
                            body = body,
                            accountId = session.accountId
                        )
                    }
                    logDao.insert(
                        NotificationLogEntity(
                            accountId = session.accountId,
                            appId = session.appId,
                            title = title,
                            message = body,
                            type = NotificationType.TEST_COMPLETED.name,
                            scheduledTime = session.endDate
                        )
                    )
                }
                testDao.update(
                    session.copy(
                        status = TestStatus.COMPLETED.name,
                        notifiedCompleted = true
                    )
                )
                if (accountDetails.account.accountStatus == AccountStatus.TESTING.name) {
                    accountDao.update(
                        accountDetails.account.copy(
                            accountStatus = AccountStatus.ACTIVE.name,
                            updatedAt = now
                        )
                    )
                }
            } else if (remainingDays <= 1 && !session.notifiedBeforeEnd) {
                val title = "تنبيه: متبقي يوم واحد على انتهاء الاختبار"
                val body = "الحساب: $accountName • التطبيق: $appName"
                if (settings.notificationsEnabled) {
                    NotificationHelper.showNotification(
                        context = applicationContext,
                        notificationId = (10000 + session.id).toInt(),
                        channelId = NotificationHelper.CHANNEL_TESTS,
                        title = title,
                        body = body,
                        accountId = session.accountId
                    )
                }
                logDao.insert(
                    NotificationLogEntity(
                        accountId = session.accountId,
                        appId = session.appId,
                        title = title,
                        message = body,
                        type = NotificationType.TEST_ONE_DAY_LEFT.name,
                        scheduledTime = now
                    )
                )
                testDao.update(session.copy(notifiedBeforeEnd = true))
            }
        }

        // 2. Check app update schedules
        val pendingSchedules = scheduleDao.getPendingSchedulesOnce()
        for (schedule in pendingSchedules) {
            val alreadyNotifiedToday = schedule.lastNotifiedAt != null &&
                DateUtils.isToday(schedule.lastNotifiedAt, now)
            if (alreadyNotifiedToday) continue

            val isDue = DateUtils.isDueTodayOrOverdue(schedule.nextUpdateDate, now)
            if (isDue) {
                val accountDetails = accountDao.getByIdWithDetailsOnce(schedule.accountId) ?: continue
                val app = appDao.getById(schedule.appId) ?: continue
                val devName = accountDetails.account.developerName.ifBlank { "غير محدد" }
                val ownerName = accountDetails.account.ownerName.ifBlank { "غير محدد" }

                val title = "موعد تحديث التطبيق: ${app.appName}"
                val body = "المطور: $devName • صاحب الحساب: $ownerName"
                if (settings.notificationsEnabled) {
                    NotificationHelper.showNotification(
                        context = applicationContext,
                        notificationId = (30000 + schedule.id).toInt(),
                        channelId = NotificationHelper.CHANNEL_UPDATES,
                        title = title,
                        body = body,
                        accountId = schedule.accountId,
                        appImagePath = app.appImagePath,
                        includeOpenAction = true
                    )
                }
                logDao.insert(
                    NotificationLogEntity(
                        accountId = schedule.accountId,
                        appId = app.id,
                        title = title,
                        message = body,
                        type = NotificationType.UPDATE_DUE.name,
                        scheduledTime = schedule.nextUpdateDate
                    )
                )
                scheduleDao.update(schedule.copy(lastNotifiedAt = now))
            }
        }

        return Result.success()
    }

    companion object {
        private const val PERIODIC_WORK_NAME = "hisabati_schedule_check_periodic"

        fun schedulePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<ScheduleCheckWorker>(6, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun runImmediateCheck(context: Context) {
            val request = OneTimeWorkRequestBuilder<ScheduleCheckWorker>().build()
            WorkManager.getInstance(context).enqueue(request)
        }
    }
}
