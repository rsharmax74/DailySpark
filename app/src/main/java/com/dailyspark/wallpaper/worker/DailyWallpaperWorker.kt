package com.dailyspark.wallpaper.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.dailyspark.wallpaper.data.AppPreferences
import com.dailyspark.wallpaper.wallpaper.WallpaperHelper
import com.dailyspark.wallpaper.wallpaper.WallpaperRenderer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DailyWallpaperWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = AppPreferences(applicationContext)
        if (!prefs.autoChangeEnabled) {
            return Result.success()
        }

        val nextQuote = prefs.advanceQuote()
        val bitmap = WallpaperRenderer.render(
            context = applicationContext,
            quote = nextQuote,
            accent = prefs.accentTheme,
            showDate = prefs.showDateOnWallpaper,
            showAuthor = prefs.showAuthorOnWallpaper,
            showFrame = prefs.showCornerFrame
        )

        val applyResult = WallpaperHelper.applyWallpaper(
            context = applicationContext,
            bitmap = bitmap,
            target = prefs.wallpaperTarget
        )
        bitmap.recycle()

        return if (applyResult.isSuccess) {
            val timestamp = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date())
            prefs.lastUpdatedText = "Auto-applied $timestamp"
            Result.success()
        } else {
            Result.retry()
        }
    }
}
