package com.dailyspark.wallpaper.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class WallpaperHistoryEntry(
    val id: String,
    val quoteText: String,
    val author: String,
    val categoryName: String,
    val accentId: String,
    val showDate: Boolean,
    val showAuthor: Boolean,
    val showFrame: Boolean,
    val fontStyleId: String = QuoteFontStyle.SANS.id,
    val layoutPositionId: String = QuoteLayoutPosition.CENTER.id,
    val appliedAtLabel: String
) {
    fun toQuote(): Quote {
        val cat = QuoteCategory.entries.firstOrNull { it.name == categoryName } ?: QuoteCategory.DISCIPLINE
        return Quote(id = id, text = quoteText, author = author, category = cat)
    }

    fun toAccent(): AccentTheme = AccentTheme.fromId(accentId)
    fun toFontStyle(): QuoteFontStyle = QuoteFontStyle.fromId(fontStyleId)
    fun toLayoutPosition(): QuoteLayoutPosition = QuoteLayoutPosition.fromId(layoutPositionId)
}

class AppPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var autoChangeEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_CHANGE, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_CHANGE, value).apply()

    var accentTheme: AccentTheme
        get() = AccentTheme.fromId(prefs.getString(KEY_ACCENT_THEME, AccentTheme.SOLAR_GOLD.id) ?: "gold")
        set(value) = prefs.edit().putString(KEY_ACCENT_THEME, value.id).apply()

    var wallpaperTarget: WallpaperTarget
        get() = WallpaperTarget.fromId(prefs.getString(KEY_TARGET, WallpaperTarget.BOTH.id) ?: "both")
        set(value) = prefs.edit().putString(KEY_TARGET, value.id).apply()

    var selectedCategory: QuoteCategory
        get() {
            val name = prefs.getString(KEY_CATEGORY, QuoteCategory.ALL.name)
            return QuoteCategory.entries.firstOrNull { it.name == name } ?: QuoteCategory.ALL
        }
        set(value) = prefs.edit().putString(KEY_CATEGORY, value.name).apply()

    var changeHour: Int
        get() = prefs.getInt(KEY_CHANGE_HOUR, 6)
        set(value) = prefs.edit().putInt(KEY_CHANGE_HOUR, value.coerceIn(0, 23)).apply()

    var changeMinute: Int
        get() = prefs.getInt(KEY_CHANGE_MINUTE, 0)
        set(value) = prefs.edit().putInt(KEY_CHANGE_MINUTE, value.coerceIn(0, 59)).apply()

    var currentQuoteIndex: Int
        get() = prefs.getInt(KEY_QUOTE_INDEX, 0)
        set(value) = prefs.edit().putInt(KEY_QUOTE_INDEX, value).apply()

    var showDateOnWallpaper: Boolean
        get() = prefs.getBoolean(KEY_SHOW_DATE, true)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_DATE, value).apply()

    var showAuthorOnWallpaper: Boolean
        get() = prefs.getBoolean(KEY_SHOW_AUTHOR, true)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_AUTHOR, value).apply()

    var showCornerFrame: Boolean
        get() = prefs.getBoolean(KEY_SHOW_CORNER_FRAME, true)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_CORNER_FRAME, value).apply()

    var fontStyle: QuoteFontStyle
        get() = QuoteFontStyle.fromId(prefs.getString(KEY_FONT_STYLE, QuoteFontStyle.SANS.id) ?: "sans")
        set(value) = prefs.edit().putString(KEY_FONT_STYLE, value.id).apply()

    var layoutPosition: QuoteLayoutPosition
        get() = QuoteLayoutPosition.fromId(prefs.getString(KEY_LAYOUT_POSITION, QuoteLayoutPosition.CENTER.id) ?: "center")
        set(value) = prefs.edit().putString(KEY_LAYOUT_POSITION, value.id).apply()

    var lastUpdatedText: String
        get() = prefs.getString(KEY_LAST_UPDATED, "Not applied yet") ?: "Not applied yet"
        set(value) = prefs.edit().putString(KEY_LAST_UPDATED, value).apply()

    // Prevents duplicate auto-change on the exact same calendar date (yyyy-MM-dd)
    var lastAutoChangeDate: String
        get() = prefs.getString(KEY_LAST_AUTO_DATE, "") ?: ""
        set(value) = prefs.edit().putString(KEY_LAST_AUTO_DATE, value).apply()

    fun getCustomQuotes(): List<Quote> {
        val raw = prefs.getString(KEY_CUSTOM_QUOTES, "[]") ?: "[]"
        val result = mutableListOf<Quote>()
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                result.add(
                    Quote(
                        id = obj.getString("id"),
                        text = obj.getString("text"),
                        author = obj.optString("author", "You"),
                        category = QuoteCategory.CUSTOM
                    )
                )
            }
        }
        return result
    }

    fun addCustomQuote(text: String, author: String): Quote {
        val current = getCustomQuotes().toMutableList()
        val newQuote = Quote(
            id = "c_${System.currentTimeMillis()}",
            text = text.trim(),
            author = author.trim().ifEmpty { "You" },
            category = QuoteCategory.CUSTOM
        )
        current.add(newQuote)
        saveCustomQuotes(current)
        return newQuote
    }

    fun deleteCustomQuote(id: String) {
        val updated = getCustomQuotes().filterNot { it.id == id }
        saveCustomQuotes(updated)
    }

    private fun saveCustomQuotes(list: List<Quote>) {
        val arr = JSONArray()
        list.forEach { quote ->
            arr.put(
                JSONObject().apply {
                    put("id", quote.id)
                    put("text", quote.text)
                    put("author", quote.author)
                }
            )
        }
        prefs.edit().putString(KEY_CUSTOM_QUOTES, arr.toString()).apply()
    }

    fun getWallpaperHistory(): List<WallpaperHistoryEntry> {
        val raw = prefs.getString(KEY_HISTORY, "[]") ?: "[]"
        val result = mutableListOf<WallpaperHistoryEntry>()
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                result.add(
                    WallpaperHistoryEntry(
                        id = obj.optString("id", "h_$i"),
                        quoteText = obj.getString("quoteText"),
                        author = obj.optString("author", "Unknown"),
                        categoryName = obj.optString("categoryName", QuoteCategory.DISCIPLINE.name),
                        accentId = obj.optString("accentId", AccentTheme.SOLAR_GOLD.id),
                        showDate = obj.optBoolean("showDate", true),
                        showAuthor = obj.optBoolean("showAuthor", true),
                        showFrame = obj.optBoolean("showFrame", true),
                        fontStyleId = obj.optString("fontStyleId", QuoteFontStyle.SANS.id),
                        layoutPositionId = obj.optString("layoutPositionId", QuoteLayoutPosition.CENTER.id),
                        appliedAtLabel = obj.optString("appliedAtLabel", "")
                    )
                )
            }
        }
        return result
    }

    fun addHistoryEntry(
        quote: Quote,
        accent: AccentTheme,
        showDate: Boolean,
        showAuthor: Boolean,
        showFrame: Boolean,
        fontStyle: QuoteFontStyle = QuoteFontStyle.SANS,
        layoutPosition: QuoteLayoutPosition = QuoteLayoutPosition.CENTER
    ) {
        val timestamp = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date())
        val current = getWallpaperHistory().toMutableList()
        // Avoid adding exact same quote twice right at the top
        if (current.firstOrNull()?.quoteText == quote.text && current.firstOrNull()?.accentId == accent.id) {
            current.removeAt(0)
        }
        val entry = WallpaperHistoryEntry(
            id = "hist_${System.currentTimeMillis()}",
            quoteText = quote.text,
            author = quote.author,
            categoryName = quote.category.name,
            accentId = accent.id,
            showDate = showDate,
            showAuthor = showAuthor,
            showFrame = showFrame,
            fontStyleId = fontStyle.id,
            layoutPositionId = layoutPosition.id,
            appliedAtLabel = timestamp
        )
        current.add(0, entry)
        val trimmed = current.take(MAX_HISTORY)
        val arr = JSONArray()
        trimmed.forEach { h ->
            arr.put(
                JSONObject().apply {
                    put("id", h.id)
                    put("quoteText", h.quoteText)
                    put("author", h.author)
                    put("categoryName", h.categoryName)
                    put("accentId", h.accentId)
                    put("showDate", h.showDate)
                    put("showAuthor", h.showAuthor)
                    put("showFrame", h.showFrame)
                    put("fontStyleId", h.fontStyleId)
                    put("layoutPositionId", h.layoutPositionId)
                    put("appliedAtLabel", h.appliedAtLabel)
                }
            )
        }
        prefs.edit().putString(KEY_HISTORY, arr.toString()).apply()
    }

    fun getCurrentQuote(): Quote {
        val pool = QuoteRepository.getAllQuotes(getCustomQuotes(), selectedCategory)
        val safeIndex = ((currentQuoteIndex % pool.size) + pool.size) % pool.size
        return pool[safeIndex]
    }

    fun advanceQuote(): Quote {
        val pool = QuoteRepository.getAllQuotes(getCustomQuotes(), selectedCategory)
        val nextIndex = (currentQuoteIndex + 1) % pool.size
        currentQuoteIndex = nextIndex
        return pool[nextIndex]
    }

    companion object {
        private const val PREFS_NAME = "dailyspark_prefs"
        private const val MAX_HISTORY = 30
        private const val KEY_AUTO_CHANGE = "auto_change"
        private const val KEY_ACCENT_THEME = "accent_theme"
        private const val KEY_TARGET = "wallpaper_target"
        private const val KEY_CATEGORY = "selected_category"
        private const val KEY_CHANGE_HOUR = "change_hour"
        private const val KEY_CHANGE_MINUTE = "change_minute"
        private const val KEY_QUOTE_INDEX = "quote_index"
        private const val KEY_SHOW_DATE = "show_date"
        private const val KEY_SHOW_AUTHOR = "show_author"
        private const val KEY_SHOW_CORNER_FRAME = "show_corner_frame"
        private const val KEY_FONT_STYLE = "font_style"
        private const val KEY_LAYOUT_POSITION = "layout_position"
        private const val KEY_LAST_UPDATED = "last_updated"
        private const val KEY_LAST_AUTO_DATE = "last_auto_date"
        private const val KEY_CUSTOM_QUOTES = "custom_quotes"
        private const val KEY_HISTORY = "wallpaper_history"
    }
}
