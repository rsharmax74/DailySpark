package com.dailyspark.wallpaper.worker

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object WallpaperScheduler {

    private const val UNIQUE_WORK_NAME = "dailyspark_daily_wallpaper"
    private const val ALARM_REQUEST_CODE = 1001
    private const val TEST_ALARM_REQUEST_CODE = 1002

    fun scheduleDaily(context: Context, hour: Int, minute: Int) {
        val triggerAtMillis = computeNextTriggerMillis(hour, minute)
        scheduleAlarm(context, triggerAtMillis, isTest = false)

        // Secondary WorkManager backup (KEEP so opening the app never resets the timer)
        val initialDelay = (triggerAtMillis - System.currentTimeMillis()).coerceAtLeast(1_000L)
        val request = PeriodicWorkRequestBuilder<DailyWallpaperWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelay, TimeUnit.MILLISECONDS)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun scheduleTestInSeconds(context: Context, seconds: Int = 5) {
        val triggerAtMillis = System.currentTimeMillis() + (seconds * 1_000L)
        scheduleAlarm(context, triggerAtMillis, isTest = true)
    }

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, DailyWallpaperAlarmReceiver::class.java).apply {
            action = DailyWallpaperAlarmReceiver.ACTION_CHANGE_WALLPAPER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pi)
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
    }

    fun formatNextRun(hour: Int, minute: Int): String {
        val triggerMillis = computeNextTriggerMillis(hour, minute)
        return SimpleDateFormat("EEE, h:mm a", Locale.getDefault()).format(Date(triggerMillis))
    }

    private fun scheduleAlarm(context: Context, triggerAtMillis: Long, isTest: Boolean) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, DailyWallpaperAlarmReceiver::class.java).apply {
            action = DailyWallpaperAlarmReceiver.ACTION_CHANGE_WALLPAPER
            putExtra(DailyWallpaperAlarmReceiver.EXTRA_IS_TEST, isTest)
        }
        val reqCode = if (isTest) TEST_ALARM_REQUEST_CODE else ALARM_REQUEST_CODE
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        if (canExact) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    private fun computeNextTriggerMillis(hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (target.timeInMillis <= now.timeInMillis + 1_000L) {
            target.add(Calendar.DAY_OF_YEAR, 1)
        }
        return target.timeInMillis
    }
}
