package com.Abanoub.Google_Account_Manager.worker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            NotificationHelper.createChannels(context)
            ScheduleCheckWorker.schedulePeriodic(context)
            ScheduleCheckWorker.runImmediateCheck(context)
        }
    }
}
