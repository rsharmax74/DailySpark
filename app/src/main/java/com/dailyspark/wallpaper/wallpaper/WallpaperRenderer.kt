package com.dailyspark.wallpaper.wallpaper

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.dailyspark.wallpaper.data.AccentTheme
import com.dailyspark.wallpaper.data.Quote
import com.dailyspark.wallpaper.data.QuoteFontStyle
import com.dailyspark.wallpaper.data.QuoteLayoutPosition
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object WallpaperRenderer {

    fun render(
        context: Context,
        quote: Quote,
        accent: AccentTheme,
        showDate: Boolean = true,
        showAuthor: Boolean = true,
        showFrame: Boolean = true,
        fontStyle: QuoteFontStyle = QuoteFontStyle.SANS,
        layoutPosition: QuoteLayoutPosition = QuoteLayoutPosition.CENTER
    ): Bitmap {
        val dm = context.resources.displayMetrics
        val width = dm.widthPixels.coerceAtLeast(1080)
        val height = dm.heightPixels.coerceAtLeast(2400)
        return renderToSize(width, height, quote, accent, showDate, showAuthor, showFrame, fontStyle, layoutPosition)
    }

    fun renderToSize(
        width: Int,
        height: Int,
        quote: Quote,
        accent: AccentTheme,
        showDate: Boolean,
        showAuthor: Boolean,
        showFrame: Boolean = true,
        fontStyle: QuoteFontStyle = QuoteFontStyle.SANS,
        layoutPosition: QuoteLayoutPosition = QuoteLayoutPosition.CENTER
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 1. Pure deep black AMOLED base (#000000)
        canvas.drawColor(Color.BLACK)

        val accentColor = accent.colorHex.toInt()
        val accentR = Color.red(accentColor)
        val accentG = Color.green(accentColor)
        val accentB = Color.blue(accentColor)

        val centerRatio = layoutPosition.centerRatio
        val quoteCenterY = height * centerRatio

        // 2. Ultra-subtle radial accent glow centered behind the quote block
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                width * 0.5f,
                quoteCenterY,
                width * 0.65f,
                Color.argb(26, accentR, accentG, accentB),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(width * 0.5f, quoteCenterY, width * 0.65f, glowPaint)

        // 3. Optional minimalist corner bracket accents (toggleable in AMOLED Style)
        if (showFrame) {
            val bracketPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(80, accentR, accentG, accentB)
                strokeWidth = (width * 0.0045f).coerceAtLeast(3f)
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
            }
            val pad = width * 0.10f
            val arm = width * 0.055f
            val topY = height * 0.16f
            val botY = height * 0.84f

            // Top-left
            canvas.drawLine(pad, topY, pad + arm, topY, bracketPaint)
            canvas.drawLine(pad, topY, pad, topY + arm, bracketPaint)
            // Bottom-right
            canvas.drawLine(width - pad, botY, width - pad - arm, botY, bracketPaint)
            canvas.drawLine(width - pad, botY, width - pad, botY - arm, bracketPaint)
        }

        // 4. Small top date header
        if (showDate) {
            val dateStr = SimpleDateFormat("EEEE, MMM d", Locale.getDefault())
                .format(Date())
                .uppercase(Locale.getDefault())
            val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(190, accentR, accentG, accentB)
                textSize = width * 0.030f
                letterSpacing = 0.22f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            canvas.drawText(dateStr, width * 0.5f, height * 0.22f, datePaint)
        }

        // 5. Quote text with chosen Font Style and adaptive size
        val textMaxWidth = (width * 0.78f).toInt()
        val baseScale = when {
            quote.text.length <= 45 -> 0.072f
            quote.text.length <= 85 -> 0.058f
            quote.text.length <= 130 -> 0.049f
            else -> 0.042f
        }
        val fontSize = width * when (fontStyle) {
            QuoteFontStyle.SANS -> baseScale
            QuoteFontStyle.SERIF -> baseScale * 1.03f
            QuoteFontStyle.MONO -> baseScale * 0.84f
        }

        val chosenTypeface = when (fontStyle) {
            QuoteFontStyle.SANS -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            QuoteFontStyle.SERIF -> Typeface.create(Typeface.SERIF, Typeface.BOLD)
            QuoteFontStyle.MONO -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }

        val quotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = fontSize
            typeface = chosenTypeface
        }

        val layout = StaticLayout.Builder
            .obtain(quote.text, 0, quote.text.length, quotePaint, textMaxWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(0f, 1.30f)
            .setIncludePad(false)
            .build()

        val quoteStartY = quoteCenterY - (layout.height * 0.5f)

        // 6. Accent quote mark ornament positioned neatly above the quote block
        val markPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = width * 0.14f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        canvas.drawText("“", width * 0.5f, quoteStartY - height * 0.015f, markPaint)

        canvas.save()
        canvas.translate((width - textMaxWidth) * 0.5f, quoteStartY)
        layout.draw(canvas)
        canvas.restore()

        // 7. Short horizontal accent divider bar
        val dividerY = quoteStartY + layout.height + height * 0.036f
        val dividerHalf = width * 0.08f
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            strokeWidth = (width * 0.005f).coerceAtLeast(4f)
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(
            width * 0.5f - dividerHalf,
            dividerY,
            width * 0.5f + dividerHalf,
            dividerY,
            dividerPaint
        )

        // 8. Author name below divider
        if (showAuthor) {
            val authorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(215, 255, 255, 255)
                textSize = width * 0.033f
                letterSpacing = 0.14f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            canvas.drawText(
                quote.author.uppercase(Locale.getDefault()),
                width * 0.5f,
                dividerY + height * 0.036f,
                authorPaint
            )
        }

        // 9. Category badge at bottom
        val catPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(120, accentR, accentG, accentB)
            textSize = width * 0.024f
            letterSpacing = 0.25f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(
            quote.category.label.uppercase(Locale.getDefault()),
            width * 0.5f,
            height * 0.80f,
            catPaint
        )

        return bitmap
    }
}
