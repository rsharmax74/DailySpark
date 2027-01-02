package com.dailyspark.wallpaper.ui

import android.app.TimePickerDialog
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dailyspark.wallpaper.data.AccentTheme
import com.dailyspark.wallpaper.data.AppPreferences
import com.dailyspark.wallpaper.data.QuoteCategory
import com.dailyspark.wallpaper.data.QuoteLayoutPosition
import com.dailyspark.wallpaper.data.QuoteFontStyle
import com.dailyspark.wallpaper.data.WallpaperTarget
import com.dailyspark.wallpaper.data.WallpaperHistoryEntry
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.rounded.History
import com.dailyspark.wallpaper.wallpaper.WallpaperHelper
import com.dailyspark.wallpaper.wallpaper.WallpaperRenderer
import com.dailyspark.wallpaper.worker.WallpaperScheduler
import com.dailyspark.wallpaper.worker.PermissionHelper
import com.dailyspark.wallpaper.update.UpdateInfo
import com.dailyspark.wallpaper.update.AppUpdater
import androidx.compose.material3.LinearProgressIndicator
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.Lifecycle
import androidx.compose.runtime.DisposableEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MainScreen(
    prefs: AppPreferences,
    accent: AccentTheme,
    onAccentChanged: (AccentTheme) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var currentQuote by remember { mutableStateOf(prefs.getCurrentQuote()) }
    var autoChange by remember { mutableStateOf(prefs.autoChangeEnabled) }
    var target by remember { mutableStateOf(prefs.wallpaperTarget) }
    var category by remember { mutableStateOf(prefs.selectedCategory) }
    var changeHour by remember { mutableIntStateOf(prefs.changeHour) }
    var changeMinute by remember { mutableIntStateOf(prefs.changeMinute) }
    var showDate by remember { mutableStateOf(prefs.showDateOnWallpaper) }
    var showAuthor by remember { mutableStateOf(prefs.showAuthorOnWallpaper) }
    var showFrame by remember { mutableStateOf(prefs.showCornerFrame) }
    var fontStyle by remember { mutableStateOf(prefs.fontStyle) }
    var layoutPosition by remember { mutableStateOf(prefs.layoutPosition) }
    var lastUpdated by remember { mutableStateOf(prefs.lastUpdatedText) }
    var wallpaperHistory by remember { mutableStateOf(prefs.getWallpaperHistory()) }
    var selectedHistoryEntry by remember { mutableStateOf<WallpaperHistoryEntry?>(null) }
    var isApplying by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var exactAlarmAllowed by remember { mutableStateOf(PermissionHelper.canScheduleExactAlarms(context)) }
    var batteryIgnored by remember { mutableStateOf(PermissionHelper.isBatteryOptimizationIgnored(context)) }
    var availableUpdate by remember { mutableStateOf<UpdateInfo?>(null) }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateStatus by remember { mutableStateOf("Installed: v${AppUpdater.getCurrentVersionName(context)}") }
    var isDownloadingUpdate by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableStateOf(0f) }

    // Silently check GitHub Releases for a newer version when app opens
    LaunchedEffect(Unit) {
        val check = AppUpdater.checkForUpdate(context)
        val found = check.getOrNull()
        if (found != null) {
            availableUpdate = found
            updateStatus = "Update available: ${found.versionName}"
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                exactAlarmAllowed = PermissionHelper.canScheduleExactAlarms(context)
                batteryIgnored = PermissionHelper.isBatteryOptimizationIgnored(context)
                wallpaperHistory = prefs.getWallpaperHistory()
                lastUpdated = prefs.lastUpdatedText
                if (autoChange && exactAlarmAllowed) {
                    WallpaperScheduler.scheduleDaily(context, changeHour, changeMinute)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val accentColor = Color(accent.colorHex)

    // Render crisp preview whenever quote or style changes
    LaunchedEffect(currentQuote, accent, showDate, showAuthor, showFrame, fontStyle, layoutPosition) {
        previewBitmap = withContext(Dispatchers.Default) {
            WallpaperRenderer.renderToSize(
                width = 540,
                height = 1200,
                quote = currentQuote,
                accent = accent,
                showDate = showDate,
                showAuthor = showAuthor,
                showFrame = showFrame,
                fontStyle = fontStyle,
                layoutPosition = layoutPosition
            )
        }
    }

    Scaffold(
        containerColor = Color.Black
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "DAILYSPARK",
                        color = accentColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.5.sp
                    )
                    Text(
                        text = "AMOLED Wallpaper",
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF121212))
                        .border(1.dp, accentColor.copy(alpha = 0.45f), CircleShape)
                        .clickable { showAddDialog = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add custom quote",
                        tint = accentColor
                    )
                }
            }

            // Live Phone Preview Card
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth(0.66f)
                        .aspectRatio(9f / 20f),
                    shape = RoundedCornerShape(26.dp),
                    border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.4f)),
                    colors = CardDefaults.cardColors(containerColor = Color.Black)
                ) {
                    previewBitmap?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Today's wallpaper preview",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }

            // Status Line
            Text(
                text = "Status: $lastUpdated",
                color = Color(0xFF9E9E9E),
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            // Primary Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        if (isApplying) return@Button
                        isApplying = true
                        scope.launch {
                            val result = withContext(Dispatchers.Default) {
                                val fullBmp = WallpaperRenderer.render(
                                    context = context,
                                    quote = currentQuote,
                                    accent = accent,
                                    showDate = showDate,
                                    showAuthor = showAuthor,
                                    showFrame = showFrame,
                                    fontStyle = fontStyle,
                                    layoutPosition = layoutPosition
                                )
                                val applied = WallpaperHelper.applyWallpaper(context, fullBmp, target)
                                fullBmp.recycle()
                                applied
                            }
                            isApplying = false
                            if (result.isSuccess) {
                                val ts = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date())
                                lastUpdated = "Applied to ${target.label} ($ts)"
                                prefs.lastUpdatedText = lastUpdated
                                prefs.addHistoryEntry(currentQuote, accent, showDate, showAuthor, showFrame, fontStyle, layoutPosition)
                                wallpaperHistory = prefs.getWallpaperHistory()
                                Toast.makeText(context, "Wallpaper updated!", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Failed: ${result.exceptionOrNull()?.message}", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = Color.Black
                    )
                ) {
                    Icon(Icons.Rounded.Wallpaper, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isApplying) "Applying..." else "Apply Now", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = { currentQuote = prefs.advanceQuote() },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0xFF2D2D2D))
                ) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = null, tint = Color.White)
                    Spacer(Modifier.width(4.dp))
                    Text("Next", color = Color.White)
                }
            }

            // Secondary Save Button
            OutlinedButton(
                onClick = {
                    scope.launch {
                        val saveResult = withContext(Dispatchers.Default) {
                            val fullBmp = WallpaperRenderer.render(
                                context = context,
                                quote = currentQuote,
                                accent = accent,
                                showDate = showDate,
                                showAuthor = showAuthor,
                                showFrame = showFrame,
                                fontStyle = fontStyle,
                                layoutPosition = layoutPosition
                            )
                            val res = WallpaperHelper.saveToGallery(context, fullBmp)
                            fullBmp.recycle()
                            res
                        }
                        val msg = saveResult.getOrElse { "Error: ${it.message}" }
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0xFF262626))
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Save PNG to Gallery", color = Color.White, fontSize = 13.sp)
            }

            // Permissions Card (shows clear status + one-tap Allow buttons)
            SectionCard(title = "PERMISSIONS", accentColor = accentColor) {
                PermissionRow(
                    title = "Exact Daily Alarm",
                    subtitle = if (exactAlarmAllowed) "Allowed — fires at exact time" else "Tap Allow for on-time wallpaper change",
                    granted = exactAlarmAllowed,
                    accentColor = accentColor,
                    onClick = { PermissionHelper.requestExactAlarmPermission(context) }
                )
                Spacer(Modifier.height(10.dp))
                PermissionRow(
                    title = "Unrestricted Battery",
                    subtitle = if (batteryIgnored) "Allowed — won't stop in background" else "Tap Allow so system doesn't stop auto-change",
                    granted = batteryIgnored,
                    accentColor = accentColor,
                    onClick = { PermissionHelper.requestIgnoreBatteryOptimization(context) }
                )
            }

            // Daily Auto-Change Settings Card
            SectionCard(title = "DAILY SCHEDULE", accentColor = accentColor) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-change every day", color = Color.White, fontWeight = FontWeight.SemiBold)
                        val nextText = if (autoChange) {
                            "Next: ${WallpaperScheduler.formatNextRun(changeHour, changeMinute)}"
                        } else {
                            "Paused"
                        }
                        Text(
                            nextText,
                            color = Color(0xFF8E8E8E),
                            fontSize = 12.sp
                        )
                    }
                    Switch(
                        checked = autoChange,
                        onCheckedChange = { enabled ->
                            autoChange = enabled
                            prefs.autoChangeEnabled = enabled
                            if (enabled) {
                                WallpaperScheduler.scheduleDaily(context, changeHour, changeMinute)
                            } else {
                                WallpaperScheduler.cancel(context)
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.Black,
                            checkedTrackColor = accentColor,
                            uncheckedThumbColor = Color(0xFF888888),
                            uncheckedTrackColor = Color(0xFF1E1E1E)
                        )
                    )
                }

                Spacer(Modifier.height(12.dp))

                // Time Picker Row
                val formattedTime = String.format(
                    Locale.getDefault(),
                    "%02d:%02d %s",
                    if (changeHour % 12 == 0) 12 else changeHour % 12,
                    changeMinute,
                    if (changeHour < 12) "AM" else "PM"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF121212))
                        .clickable {
                            TimePickerDialog(
                                context,
                                { _, h, m ->
                                    changeHour = h
                                    changeMinute = m
                                    prefs.changeHour = h
                                    prefs.changeMinute = m
                                    if (autoChange) {
                                        WallpaperScheduler.scheduleDaily(context, h, m)
                                    }
                                },
                                changeHour,
                                changeMinute,
                                false
                            ).show()
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Change Time", color = Color.White, fontSize = 14.sp)
                    }
                    Text(formattedTime, color = accentColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }

                Spacer(Modifier.height(12.dp))

                // Target Screen Chips
                Text("Apply To", color = Color(0xFFB3B3B3), fontSize = 12.sp)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WallpaperTarget.entries.forEach { option ->
                        val selected = target == option
                        FilterChip(
                            selected = selected,
                            onClick = {
                                target = option
                                prefs.wallpaperTarget = option
                            },
                            label = { Text(option.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accentColor,
                                selectedLabelColor = Color.Black,
                                containerColor = Color(0xFF141414),
                                labelColor = Color.White
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = Color(0xFF292929),
                                selectedBorderColor = accentColor
                            )
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                OutlinedButton(
                    onClick = {
                        WallpaperScheduler.scheduleTestInSeconds(context, 5)
                        Toast.makeText(
                            context,
                            "Auto-change test in 5 sec (lock or minimize app now)",
                            Toast.LENGTH_LONG
                        ).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
                ) {
                    Text("Test Auto-Change in 5s", color = accentColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            // Style & Accent Theme Card
            SectionCard(title = "AMOLED STYLE", accentColor = accentColor) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    AccentTheme.entries.forEach { theme ->
                        val selected = theme == accent
                        val swatchColor = Color(theme.colorHex)
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) Color.White else Color(0xFF333333),
                                    shape = CircleShape
                                )
                                .clickable { onAccentChanged(theme) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = theme.label,
                                    tint = Color.Black,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Show today's date", color = Color.White, fontSize = 14.sp)
                    Switch(
                        checked = showDate,
                        onCheckedChange = {
                            showDate = it
                            prefs.showDateOnWallpaper = it
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.Black,
                            checkedTrackColor = accentColor
                        )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Show author name", color = Color.White, fontSize = 14.sp)
                    Switch(
                        checked = showAuthor,
                        onCheckedChange = {
                            showAuthor = it
                            prefs.showAuthorOnWallpaper = it
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.Black,
                            checkedTrackColor = accentColor
                        )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Show corner frame bars", color = Color.White, fontSize = 14.sp)
                    Switch(
                        checked = showFrame,
                        onCheckedChange = {
                            showFrame = it
                            prefs.showCornerFrame = it
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.Black,
                            checkedTrackColor = accentColor
                        )
                    )
                }

                Spacer(Modifier.height(10.dp))
                Text("Font Style", color = Color(0xFFB3B3B3), fontSize = 12.sp)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuoteFontStyle.entries.forEach { option ->
                        val selected = fontStyle == option
                        FilterChip(
                            selected = selected,
                            onClick = {
                                fontStyle = option
                                prefs.fontStyle = option
                            },
                            label = { Text(option.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accentColor,
                                selectedLabelColor = Color.Black,
                                containerColor = Color(0xFF141414),
                                labelColor = Color.White
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = Color(0xFF292929),
                                selectedBorderColor = accentColor
                            )
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text("Text Position", color = Color(0xFFB3B3B3), fontSize = 12.sp)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuoteLayoutPosition.entries.forEach { pos ->
                        val selected = layoutPosition == pos
                        FilterChip(
                            selected = selected,
                            onClick = {
                                layoutPosition = pos
                                prefs.layoutPosition = pos
                            },
                            label = { Text(pos.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accentColor,
                                selectedLabelColor = Color.Black,
                                containerColor = Color(0xFF141414),
                                labelColor = Color.White
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = Color(0xFF292929),
                                selectedBorderColor = accentColor
                            )
                        )
                    }
                }
            }

            // Quote Category Filter Card
            SectionCard(title = "QUOTE CATEGORY", accentColor = accentColor) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuoteCategory.entries.forEach { cat ->
                        val selected = category == cat
                        FilterChip(
                            selected = selected,
                            onClick = {
                                category = cat
                                prefs.selectedCategory = cat
                                prefs.currentQuoteIndex = 0
                                currentQuote = prefs.getCurrentQuote()
                            },
                            label = { Text(cat.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accentColor,
                                selectedLabelColor = Color.Black,
                                containerColor = Color(0xFF141414),
                                labelColor = Color.White
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = Color(0xFF292929),
                                selectedBorderColor = accentColor
                            )
                        )
                    }
                }
            }

            // Recent Wallpapers History Card (view, save, or re-apply previous wallpapers)
            SectionCard(title = "RECENT WALLPAPERS", accentColor = accentColor) {
                if (wallpaperHistory.isEmpty()) {
                    Text(
                        text = "Your applied and daily wallpapers will appear here so you can view or save them anytime.",
                        color = Color(0xFF8E8E8E),
                        fontSize = 12.sp
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        wallpaperHistory.take(10).forEach { entry ->
                            val dotColor = Color(entry.toAccent().colorHex)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF121212))
                                    .clickable { selectedHistoryEntry = entry }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = entry.quoteText,
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${entry.author} • ${entry.appliedAtLabel}",
                                            color = Color(0xFF8E8E8E),
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = "Open wallpaper",
                                    tint = accentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // App Updates Card
            SectionCard(title = "APP UPDATES", accentColor = accentColor) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = "DailySpark v${AppUpdater.getCurrentVersionName(context)}",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = updateStatus,
                            color = if (availableUpdate != null) accentColor else Color(0xFF8E8E8E),
                            fontSize = 12.sp
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            if (isCheckingUpdate) return@OutlinedButton
                            isCheckingUpdate = true
                            scope.launch {
                                val res = AppUpdater.checkForUpdate(context)
                                isCheckingUpdate = false
                                res.onSuccess { info ->
                                    if (info != null) {
                                        availableUpdate = info
                                        updateStatus = "Update available: ${info.versionName}"
                                    } else if (AppUpdater.GITHUB_OWNER == "YOUR_GITHUB_USERNAME") {
                                        updateStatus = "Set GITHUB_OWNER in AppUpdater.kt"
                                        Toast.makeText(
                                            context,
                                            "Add your GitHub username in AppUpdater.kt",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    } else {
                                        updateStatus = "You are on the latest version"
                                        Toast.makeText(context, "You are up to date!", Toast.LENGTH_SHORT).show()
                                    }
                                }.onFailure { err ->
                                    updateStatus = "Check failed"
                                    Toast.makeText(context, "Error: ${err.message}", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = if (isCheckingUpdate) "Checking..." else "Check",
                            color = accentColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }

    availableUpdate?.let { update ->
        UpdateAvailableDialog(
            update = update,
            accentColor = accentColor,
            isDownloading = isDownloadingUpdate,
            progress = downloadProgress,
            onDismiss = {
                if (!isDownloadingUpdate) {
                    availableUpdate = null
                }
            },
            onDownloadAndInstall = {
                if (isDownloadingUpdate) return@UpdateAvailableDialog
                isDownloadingUpdate = true
                downloadProgress = 0f
                scope.launch {
                    val res = AppUpdater.downloadApk(
                        context = context,
                        downloadUrl = update.apkDownloadUrl,
                        onProgress = { pct -> downloadProgress = pct }
                    )
                    isDownloadingUpdate = false
                    res.onSuccess { apkFile ->
                        val launched = AppUpdater.installApk(context, apkFile)
                        if (!launched) {
                            Toast.makeText(
                                context,
                                "Allow 'Install unknown apps' then tap Download again",
                                Toast.LENGTH_LONG
                            ).show()
                        } else {
                            availableUpdate = null
                        }
                    }.onFailure { err ->
                        Toast.makeText(context, "Download failed: ${err.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        )
    }

    selectedHistoryEntry?.let { entry ->
        HistoryWallpaperDialog(
            entry = entry,
            accentColor = accentColor,
            onDismiss = { selectedHistoryEntry = null },
            onSave = {
                scope.launch {
                    val saveResult = withContext(Dispatchers.Default) {
                        val bmp = WallpaperRenderer.render(
                            context = context,
                            quote = entry.toQuote(),
                            accent = entry.toAccent(),
                            showDate = entry.showDate,
                            showAuthor = entry.showAuthor,
                            showFrame = entry.showFrame,
                            fontStyle = entry.toFontStyle(),
                            layoutPosition = entry.toLayoutPosition()
                        )
                        val res = WallpaperHelper.saveToGallery(context, bmp)
                        bmp.recycle()
                        res
                    }
                    Toast.makeText(
                        context,
                        saveResult.getOrElse { "Error: ${it.message}" },
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            onReapply = {
                scope.launch {
                    val applyResult = withContext(Dispatchers.Default) {
                        val bmp = WallpaperRenderer.render(
                            context = context,
                            quote = entry.toQuote(),
                            accent = entry.toAccent(),
                            showDate = entry.showDate,
                            showAuthor = entry.showAuthor,
                            showFrame = entry.showFrame,
                            fontStyle = entry.toFontStyle(),
                            layoutPosition = entry.toLayoutPosition()
                        )
                        val res = WallpaperHelper.applyWallpaper(context, bmp, target)
                        bmp.recycle()
                        res
                    }
                    if (applyResult.isSuccess) {
                        val ts = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date())
                        lastUpdated = "Restored (${entry.appliedAtLabel})"
                        prefs.lastUpdatedText = lastUpdated
                        currentQuote = entry.toQuote()
                        selectedHistoryEntry = null
                        Toast.makeText(context, "Old wallpaper applied!", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(
                            context,
                            "Failed: ${applyResult.exceptionOrNull()?.message}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        )
    }

    if (showAddDialog) {
        AddQuoteDialog(
            accentColor = accentColor,
            onDismiss = { showAddDialog = false },
            onSave = { text, author ->
                val saved = prefs.addCustomQuote(text, author)
                currentQuote = saved
                showAddDialog = false
                Toast.makeText(context, "Custom quote added!", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

@Composable
private fun SectionCard(
    title: String,
    accentColor: Color,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0A0A0A)),
        border = BorderStroke(1.dp, Color(0xFF1F1F1F))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = title,
                    color = accentColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp
                )
            }
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun AddQuoteDialog(
    accentColor: Color,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var quoteText by remember { mutableStateOf("") }
    var authorText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0D0D0D),
        title = { Text("Add Custom Quote", color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = quoteText,
                    onValueChange = { quoteText = it },
                    label = { Text("Motivational Quote") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = authorText,
                    onValueChange = { authorText = it },
                    label = { Text("Author (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (quoteText.isNotBlank()) {
                        onSave(quoteText, authorText)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = Color.Black
                )
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color(0xFFB3B3B3))
            }
        }
    )
}

@Composable
private fun PermissionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF121212))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(
                subtitle,
                color = if (granted) Color(0xFF00E676) else Color(0xFFB3B3B3),
                fontSize = 11.sp
            )
        }
        if (granted) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF00E676).copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Allowed",
                    tint = Color(0xFF00E676),
                    modifier = Modifier.size(18.dp)
                )
            }
        } else {
            Button(
                onClick = onClick,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = Color.Black
                ),
                modifier = Modifier.height(34.dp)
            ) {
                Text("Allow", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun UpdateAvailableDialog(
    update: UpdateInfo,
    accentColor: Color,
    isDownloading: Boolean,
    progress: Float,
    onDismiss: () -> Unit,
    onDownloadAndInstall: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0D0D0D),
        title = {
            Text(
                text = "Update Available (${update.versionName})",
                color = accentColor,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = update.releaseNotes,
                    color = Color.White,
                    fontSize = 13.sp
                )
                if (isDownloading) {
                    val pct = (progress * 100).toInt()
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                            color = accentColor,
                            trackColor = Color(0xFF262626)
                        )
                        Text(
                            text = "Downloading update... $pct%",
                            color = Color(0xFFB3B3B3),
                            fontSize = 12.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDownloadAndInstall,
                enabled = !isDownloading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = Color.Black
                )
            ) {
                Text(if (isDownloading) "Downloading..." else "Download & Install", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            if (!isDownloading) {
                TextButton(onClick = onDismiss) {
                    Text("Later", color = Color(0xFFB3B3B3))
                }
            }
        }
    )
}

@Composable
private fun HistoryWallpaperDialog(
    entry: WallpaperHistoryEntry,
    accentColor: Color,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    onReapply: () -> Unit
) {
    var preview by remember(entry.id) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(entry.id) {
        preview = withContext(Dispatchers.Default) {
            WallpaperRenderer.renderToSize(
                width = 450,
                height = 1000,
                quote = entry.toQuote(),
                accent = entry.toAccent(),
                showDate = entry.showDate,
                showAuthor = entry.showAuthor,
                showFrame = entry.showFrame,
                fontStyle = entry.toFontStyle(),
                layoutPosition = entry.toLayoutPosition()
            )
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0D0D0D),
        title = {
            Text(
                text = entry.appliedAtLabel,
                color = accentColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.72f)
                        .aspectRatio(9f / 20f)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, Color(entry.toAccent().colorHex).copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    preview?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Saved wallpaper preview",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
                OutlinedButton(
                    onClick = onSave,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f))
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save PNG to Gallery", color = Color.White, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onReapply,
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = Color.Black
                )
            ) {
                Text("Apply Again", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = Color(0xFFB3B3B3))
            }
        }
    )
}
