# DailySpark — AMOLED Daily Motivational Wallpaper App (Android)

A native Kotlin + Jetpack Compose Android app that automatically generates and applies a fresh, pure-black AMOLED (`#000000`) motivational wallpaper every day using `WorkManager` and `WallpaperManager`. Works 100% offline.

## Features
- **Pure AMOLED `#000000` Renderer**: Generates crisp full-screen wallpapers directly on-device with subtle radial glow, corner bracket framing, adaptive typography, date header, and author attribution.
- **Automatic Daily Rotation**: `WorkManager` schedules a 24-hour job at your chosen time of day (default: 6:00 AM) and persists across device reboots.
- **Target Control**: Apply to **Home Screen**, **Lock Screen**, or **Both**.
- **5 AMOLED Accent Themes**: Solar Gold (`#FFD60A`), Electric Cyan (`#00E5FF`), Emerald (`#00E676`), Crimson (`#FF4D6D`), and Pure White (`#FFFFFF`).
- **400 Built-In Quotes & Punch Lines + Custom Quotes**: Organized across *Hustle & Grind*, *Struggle*, *Discipline*, *Focus*, *Grit*, *Mindset*, and *Action*, plus a built-in dialog to add your own quotes.
- **Save to Gallery**: Export any generated wallpaper as a lossless PNG to `Pictures/DailySpark/`.

## How to Open & Build in Android Studio
1. Extract `DailySpark-Android.zip`.
2. Open Android Studio (Ladybug / 2024.2+ recommended) and select **Open** → choose the extracted `DailySpark` folder.
3. Let Gradle sync (requires internet once to fetch AndroidX/Compose/WorkManager dependencies and generate the Gradle wrapper if prompted).
4. Connect an Android device (Android 8.0 / API 26+) or start an emulator, then click **Run (▶)**.
5. To build an installable APK: **Build → Build Bundle(s) / APK(s) → Build APK(s)**.

## Note on Battery Optimization
On some OEM Android skins (MIUI/HyperOS, ColorOS, OneUI, FuntouchOS), disabling battery optimization for **DailySpark** helps ensure the daily `WorkManager` task fires reliably right around your selected time.

## Build APK with GitHub Actions (No Android Studio Needed)
1. Extract `DailySpark-Android.zip` and upload **all contents inside `DailySpark/`** (including `.github/workflows/build-apk.yml`) to a new GitHub repository (`main` branch).
2. Open your repo on GitHub → go to the **Actions** tab.
3. The **Build Android APK** workflow runs automatically on push (or click **Run workflow** manually).
4. Once green, click the completed workflow run → scroll to **Artifacts** → download **DailySpark-debug-apk**.
5. Extract the downloaded zip to get `app-debug.apk` and install it on your Android phone (enable *Install unknown apps* if prompted).
