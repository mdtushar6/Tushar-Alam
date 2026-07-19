package com.example.util

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.receiver.NotificationReceiver
import java.util.Calendar

object NotificationHelper {

    private const val REMINDER_CHANNEL_ID = "focus_reminders"
    private const val STREAK_CHANNEL_ID = "streak_milestones"
    
    private const val PREFS_NAME = "brainpal_notifications_prefs"
    private const val KEY_HOUR = "reminder_hour"
    private const val KEY_MINUTE = "reminder_minute"
    private const val KEY_ENABLED = "reminder_enabled"

    fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            
            // Focus reminders channel
            val reminderChannel = NotificationChannel(
                REMINDER_CHANNEL_ID,
                "Focus Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Daily reminders to start focus sessions and control scrolling"
                enableLights(true)
                lightColor = android.graphics.Color.BLUE
                enableVibration(true)
            }
            
            // Streak milestones channel
            val streakChannel = NotificationChannel(
                STREAK_CHANNEL_ID,
                "Streak Milestones",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Congratulations for maintaining focus streaks"
                enableLights(true)
                lightColor = android.graphics.Color.GREEN
                enableVibration(true)
            }
            
            notificationManager.createNotificationChannel(reminderChannel)
            notificationManager.createNotificationChannel(streakChannel)
        }
    }

    fun showFocusReminderNotification(context: Context) {
        val sharedPrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val isEnabled = sharedPrefs.getBoolean(KEY_ENABLED, true)
        if (!isEnabled) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            100,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Random reminder messages to keep it fresh & engaging
        val reminders = listOf(
            "Time to take control! 🧠 Let's start your preferred focus session now.",
            "ফোকাস করার সময় হয়েছে! 🎯 সোশ্যাল মিডিয়া স্ক্রোল লক করুন এবং মন শান্ত করুন।",
            "Be the master of your screen time today. Start a quick focus session!",
            "আপনার ফোকাস সেশন শুরু করুন এবং আজকের লক্ষ্য অর্জন করুন! 🚀"
        )
        val message = reminders.random()

        val builder = NotificationCompat.Builder(context, REMINDER_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Daily Focus Reminder 🧠")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(1, builder.build())
    }

    fun showStreakMilestoneNotification(context: Context, currentStreak: Int) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            200,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = "Amazing Progress! 🔥"
        val message = if (currentStreak <= 1) {
            "You started a new focus streak! 🌟 Day 1 is completed. Keep it going!"
        } else {
            "Congratulations! 🎉 You've maintained your focus streak for $currentStreak days consecutive. Dynamic and powerful!"
        }

        val builder = NotificationCompat.Builder(context, STREAK_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(2, builder.build())
    }

    fun showPomodoroCompletedNotification(context: Context, durationMinutes: Int) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            400,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = "Pomodoro Session Complete! ⏱️"
        val message = "Great job! You successfully finished a $durationMinutes-minute focus session. Your daily streak has been updated! 🌟"

        val builder = NotificationCompat.Builder(context, REMINDER_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(4, builder.build())
    }

    fun saveReminderSettings(context: Context, hour: Int, minute: Int, enabled: Boolean) {
        val sharedPrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        sharedPrefs.edit()
            .putInt(KEY_HOUR, hour)
            .putInt(KEY_MINUTE, minute)
            .putBoolean(KEY_ENABLED, enabled)
            .apply()

        if (enabled) {
            scheduleDailyFocusReminder(context, hour, minute)
        } else {
            cancelDailyFocusReminder(context)
        }
    }

    fun getReminderSettings(context: Context): Triple<Int, Int, Boolean> {
        val sharedPrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val hour = sharedPrefs.getInt(KEY_HOUR, 9)
        val minute = sharedPrefs.getInt(KEY_MINUTE, 0)
        val enabled = sharedPrefs.getBoolean(KEY_ENABLED, true)
        return Triple(hour, minute, enabled)
    }

    fun scheduleDailyFocusReminder(context: Context, hour: Int, minute: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        
        val intent = Intent(context, NotificationReceiver::class.java).apply {
            action = "com.example.ACTION_FOCUS_REMINDER"
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            300,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                pendingIntent
            )
        } else {
            alarmManager.set(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                pendingIntent
            )
        }
    }

    fun cancelDailyFocusReminder(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, NotificationReceiver::class.java).apply {
            action = "com.example.ACTION_FOCUS_REMINDER"
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            300,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }
}
