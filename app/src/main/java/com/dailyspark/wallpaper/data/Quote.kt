package com.dailyspark.wallpaper.data

enum class QuoteCategory(val label: String) {
    ALL("All"),
    HUSTLE("Hustle"),
    STRUGGLE("Struggle"),
    DISCIPLINE("Discipline"),
    FOCUS("Focus"),
    GRIT("Grit"),
    MINDSET("Mindset"),
    ACTION("Action"),
    CUSTOM("Custom")
}

data class Quote(
    val id: String,
    val text: String,
    val author: String,
    val category: QuoteCategory
)
