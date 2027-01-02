package com.dailyspark.wallpaper.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class DailyWallpaperWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    // Retired in v1.1.0: Daily rotation is now handled exclusively by AlarmManager
    // to prevent duplicate wallpaper changes on the same day.
    override suspend fun doWork(): Result = Result.success()
}
