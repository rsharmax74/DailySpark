package com.dailyspark.wallpaper.worker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.dailyspark.wallpaper.data.AppPreferences
import com.dailyspark.wallpaper.wallpaper.WallpaperHelper
import com.dailyspark.wallpaper.wallpaper.WallpaperRenderer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DailyWallpaperAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val prefs = AppPreferences(context)
        val action = intent?.action

        // Re-schedule after reboot or time/timezone change
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED
        ) {
            if (prefs.autoChangeEnabled) {
                WallpaperScheduler.scheduleDaily(context, prefs.changeHour, prefs.changeMinute)
            }
            return
        }

        val isTest = intent?.getBooleanExtra(EXTRA_IS_TEST, false) ?: false
        if (!prefs.autoChangeEnabled && !isTest) {
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val nextQuote = prefs.advanceQuote()
                val bitmap = WallpaperRenderer.render(
                    context = context,
                    quote = nextQuote,
                    accent = prefs.accentTheme,
                    showDate = prefs.showDateOnWallpaper,
                    showAuthor = prefs.showAuthorOnWallpaper,
            showFrame = prefs.showCornerFrame
                )
                val result = WallpaperHelper.applyWallpaper(
                    context = context,
                    bitmap = bitmap,
                    target = prefs.wallpaperTarget
                )
                bitmap.recycle()

                if (result.isSuccess) {
                    val ts = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date())
                    val prefix = if (isTest) "Test auto-applied" else "Auto-applied"
                    prefs.lastUpdatedText = "$prefix $ts"
                }

                // Always chain the next day's alarm when auto-change is enabled
                if (!isTest && prefs.autoChangeEnabled) {
                    WallpaperScheduler.scheduleDaily(context, prefs.changeHour, prefs.changeMinute)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_CHANGE_WALLPAPER = "com.dailyspark.wallpaper.ACTION_CHANGE_WALLPAPER"
        const val EXTRA_IS_TEST = "extra_is_test"
    }
}
