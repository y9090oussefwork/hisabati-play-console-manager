package com.Abanoub.Google_Account_Manager.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.Abanoub.Google_Account_Manager.MainActivity
import com.Abanoub.Google_Account_Manager.R
import java.io.File

object NotificationHelper {
    const val CHANNEL_TESTS = "hisabati_tests_channel"
    const val CHANNEL_UPDATES = "hisabati_updates_channel"
    const val EXTRA_ACCOUNT_ID = "extra_account_id"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val testChannel = NotificationChannel(
                CHANNEL_TESTS,
                "تنبيهات الاختبار المغلق (14 يوماً)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "إشعارات اقتراب وانتهاء مدة الاختبار المغلق 14 يوماً"
            }

            val updateChannel = NotificationChannel(
                CHANNEL_UPDATES,
                "مواعيد تحديث التطبيقات",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "تذكيرات مواعيد تحديث التطبيقات المنشورة"
            }

            manager.createNotificationChannel(testChannel)
            manager.createNotificationChannel(updateChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showNotification(
        context: Context,
        notificationId: Int,
        channelId: String,
        title: String,
        body: String,
        accountId: Long,
        appImagePath: String? = null,
        includeOpenAction: Boolean = true
    ) {
        if (!hasNotificationPermission(context)) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_ACCOUNT_ID, accountId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            accountId.toInt() + notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        if (includeOpenAction) {
            builder.addAction(
                R.mipmap.ic_launcher,
                "فتح تفاصيل الحساب",
                pendingIntent
            )
        }

        if (!appImagePath.isNullOrBlank()) {
            val file = File(appImagePath)
            if (file.exists()) {
                val bitmap = BitmapFactory.decodeFile(file.absolutePath)
                if (bitmap != null) {
                    builder.setLargeIcon(bitmap)
                    builder.setStyle(
                        NotificationCompat.BigPictureStyle()
                            .bigPicture(bitmap)
                            .setSummaryText(body)
                    )
                }
            }
        }

        try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        } catch (_: SecurityException) {
        }
    }
}
