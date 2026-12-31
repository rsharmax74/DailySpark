package com.dailyspark.wallpaper

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.dailyspark.wallpaper.data.AppPreferences
import com.dailyspark.wallpaper.ui.MainScreen
import com.dailyspark.wallpaper.ui.theme.DailySparkTheme
import com.dailyspark.wallpaper.worker.WallpaperScheduler

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val prefs = AppPreferences(this)
        if (prefs.autoChangeEnabled) {
            WallpaperScheduler.scheduleDaily(this, prefs.changeHour, prefs.changeMinute)
        }

        setContent {
            var accent by remember { mutableStateOf(prefs.accentTheme) }
            DailySparkTheme(accent = accent) {
                MainScreen(
                    prefs = prefs,
                    accent = accent,
                    onAccentChanged = { newAccent ->
                        accent = newAccent
                        prefs.accentTheme = newAccent
                    }
                )
            }
        }
    }
}
