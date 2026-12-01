package com.Abanoub.Google_Account_Manager.util

import com.Abanoub.Google_Account_Manager.data.local.entity.UpdateIntervalType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object DateUtils {
    const val TEST_DURATION_DAYS = 14
    private val arabicLocale = Locale("ar", "EG")

    fun formatDate(millis: Long?): String {
        if (millis == null || millis <= 0L) return "غير محدد"
        val sdf = SimpleDateFormat("dd MMM yyyy", arabicLocale)
        return sdf.format(Date(millis))
    }

    fun formatDateTime(millis: Long?): String {
        if (millis == null || millis <= 0L) return "غير محدد"
        val sdf = SimpleDateFormat("dd MMM yyyy - hh:mm a", arabicLocale)
        return sdf.format(Date(millis))
    }

    fun addDays(baseMillis: Long, days: Int): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = baseMillis
            add(Calendar.DAY_OF_YEAR, days)
        }
        return cal.timeInMillis
    }

    fun calculateTestEndDate(startMillis: Long): Long {
        return addDays(startMillis, TEST_DURATION_DAYS)
    }

    fun calculateRemainingDays(endMillis: Long, nowMillis: Long = System.currentTimeMillis()): Int {
        val diff = endMillis - nowMillis
        if (diff <= 0L) return 0
        return kotlin.math.ceil(diff.toDouble() / TimeUnit.DAYS.toMillis(1)).toInt()
    }

    fun calculateNextUpdateDate(
        intervalType: UpdateIntervalType,
        trackingStartMillis: Long,
        manualDateMillis: Long?
    ): Long {
        val days = intervalType.days
        return if (days != null) {
            addDays(trackingStartMillis, days)
        } else {
            manualDateMillis ?: addDays(trackingStartMillis, 3)
        }
    }

    fun startOfDay(millis: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun endOfDay(millis: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }

    fun isDueTodayOrOverdue(targetMillis: Long, nowMillis: Long = System.currentTimeMillis()): Boolean {
        return targetMillis <= endOfDay(nowMillis)
    }

    fun isToday(targetMillis: Long, nowMillis: Long = System.currentTimeMillis()): Boolean {
        return targetMillis in startOfDay(nowMillis)..endOfDay(nowMillis)
    }

    fun formatAccountAge(createdMillis: Long?, nowMillis: Long = System.currentTimeMillis()): String {
        if (createdMillis == null || createdMillis <= 0L) return "غير محدد"
        val totalDays = TimeUnit.MILLISECONDS.toDays((nowMillis - createdMillis).coerceAtLeast(0L)).toInt()
        val years = totalDays / 365
        val months = (totalDays % 365) / 30
        val days = (totalDays % 365) % 30
        val parts = mutableListOf<String>()
        if (years > 0) parts.add("$years سنة")
        if (months > 0) parts.add("$months شهر")
        if (days > 0 || parts.isEmpty()) parts.add("$days يوم")
        return "منذ ${parts.joinToString(" و ")} ($totalDays يوم)"
    }
}
