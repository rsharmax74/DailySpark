package com.dailyspark.wallpaper.data

enum class AccentTheme(
    val id: String,
    val label: String,
    val colorHex: Long,
    val dimHex: Long
) {
    SOLAR_GOLD("gold", "Solar Gold", 0xFFFFD60A, 0xFF332B02),
    ELECTRIC_CYAN("cyan", "Electric Cyan", 0xFF00E5FF, 0xFF002E33),
    EMERALD_PULSE("emerald", "Emerald", 0xFF00E676, 0xFF002E17),
    CRIMSON_EMBER("crimson", "Crimson", 0xFFFF4D6D, 0xFF330F16),
    PURE_WHITE("white", "Pure White", 0xFFFFFFFF, 0xFF222222);

    companion object {
        fun fromId(id: String): AccentTheme =
            entries.firstOrNull { it.id == id } ?: SOLAR_GOLD
    }
}

enum class WallpaperTarget(val id: String, val label: String) {
    BOTH("both", "Both"),
    HOME("home", "Home"),
    LOCK("lock", "Lock");

    companion object {
        fun fromId(id: String): WallpaperTarget =
            entries.firstOrNull { it.id == id } ?: BOTH
    }
}
