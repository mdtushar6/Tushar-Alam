package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.util.NotificationHelper

class NotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null) return

        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            // Re-schedule notifications on device reboot
            val (hour, minute, enabled) = NotificationHelper.getReminderSettings(context)
            if (enabled) {
                NotificationHelper.scheduleDailyFocusReminder(context, hour, minute)
            }
        } else if (intent?.action == "com.example.ACTION_FOCUS_REMINDER") {
            // Show the notification
            NotificationHelper.showFocusReminderNotification(context)

            // Re-schedule for the next day to keep it repeating daily
            val (hour, minute, enabled) = NotificationHelper.getReminderSettings(context)
            if (enabled) {
                NotificationHelper.scheduleDailyFocusReminder(context, hour, minute)
            }
        }
    }
}
