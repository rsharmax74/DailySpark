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

enum class QuoteFontStyle(val id: String, val label: String) {
    SANS("sans", "Sans"),
    SERIF("serif", "Serif"),
    MONO("mono", "Mono");

    companion object {
        fun fromId(id: String): QuoteFontStyle =
            entries.firstOrNull { it.id == id } ?: SANS
    }
}

enum class QuoteLayoutPosition(val id: String, val label: String, val centerRatio: Float) {
    TOP("top", "Top", 0.37f),
    CENTER("center", "Center", 0.49f),
    BOTTOM("bottom", "Bottom", 0.62f);

    companion object {
        fun fromId(id: String): QuoteLayoutPosition =
            entries.firstOrNull { it.id == id } ?: CENTER
    }
}
