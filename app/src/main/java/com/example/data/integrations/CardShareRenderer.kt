package com.example.data.integrations

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.domain.model.CardAspectRatio
import com.example.domain.model.CardFontPairing
import com.example.domain.model.CardTemplateStyle
import com.example.domain.model.MotivationMode
import com.example.domain.model.QuoteItem
import java.io.File
import java.io.FileOutputStream

object CardShareRenderer {

    fun renderAndShareCard(
        context: Context,
        quote: QuoteItem,
        template: CardTemplateStyle,
        aspectRatio: CardAspectRatio,
        fontPairing: CardFontPairing,
        showWatermark: Boolean
    ) {
        val width = 1080
        val height = when (aspectRatio) {
            CardAspectRatio.SQUARE -> 1080
            CardAspectRatio.PORTRAIT -> 1350
            CardAspectRatio.STORY -> 1920
        }

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        drawCardBackground(context, canvas, width, height, template, quote.mode)
        drawCardTypography(context, canvas, width, height, quote, template, fontPairing, showWatermark)

        val cacheDir = File(context.cacheDir, "cards").apply { mkdirs() }
        val file = File(cacheDir, "duality_card_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "\"${quote.text}\" — ${quote.author} via Duality")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Duality Quote Card"))
    }

    fun shareQuoteAsText(context: Context, quote: QuoteItem) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_TEXT,
                "\"${quote.text}\"\n— ${quote.author}\n[${quote.mode.label} • ${quote.category.label}]"
            )
        }
        context.startActivity(Intent.createChooser(intent, "Share Quote"))
    }

    private fun drawCardBackground(
        context: Context,
        canvas: Canvas,
        width: Int,
        height: Int,
        template: CardTemplateStyle,
        mode: MotivationMode
    ) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        when (template) {
            CardTemplateStyle.MINIMAL_DARK -> {
                bgPaint.color = android.graphics.Color.parseColor("#0D1017")
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)
            }
            CardTemplateStyle.MINIMAL_LIGHT -> {
                bgPaint.color = android.graphics.Color.parseColor("#F6F3EC")
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)
            }
            CardTemplateStyle.HERO_MARBLE -> {
                val tex = BitmapFactory.decodeResource(context.resources, R.drawable.img_hero_card_bg)
                canvas.drawBitmap(tex, null, Rect(0, 0, width, height), bgPaint)
                tex.recycle()
                val veil = Paint().apply { color = android.graphics.Color.argb(65, 246, 243, 236) }
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), veil)
            }
            CardTemplateStyle.VILLAIN_OBSIDIAN -> {
                val tex = BitmapFactory.decodeResource(context.resources, R.drawable.img_villain_card_bg)
                canvas.drawBitmap(tex, null, Rect(0, 0, width, height), bgPaint)
                tex.recycle()
                val veil = Paint().apply { color = android.graphics.Color.argb(90, 10, 12, 16) }
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), veil)
            }
            CardTemplateStyle.BRUTALIST_MONO -> {
                bgPaint.color = android.graphics.Color.parseColor("#111318")
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)
                val gridPaint = Paint().apply {
                    color = android.graphics.Color.argb(40, 255, 255, 255)
                    strokeWidth = 2f
                }
                canvas.drawLine(84f, 0f, 84f, height.toFloat(), gridPaint)
                canvas.drawLine(width - 84f, 0f, width - 84f, height.toFloat(), gridPaint)
            }
            CardTemplateStyle.GEOMETRIC_SPLIT -> {
                bgPaint.shader = LinearGradient(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    android.graphics.Color.parseColor("#14161A"),
                    if (mode == MotivationMode.HERO) android.graphics.Color.parseColor("#2A2213")
                    else android.graphics.Color.parseColor("#310D13"),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)
            }
        }
    }

    private fun drawCardTypography(
        context: Context,
        canvas: Canvas,
        width: Int,
        height: Int,
        quote: QuoteItem,
        template: CardTemplateStyle,
        fontPairing: CardFontPairing,
        showWatermark: Boolean
    ) {
        val isLight = template == CardTemplateStyle.MINIMAL_LIGHT || template == CardTemplateStyle.HERO_MARBLE
        val textColor = if (isLight) android.graphics.Color.parseColor("#14161A")
        else android.graphics.Color.parseColor("#F5F2EB")
        val accentColor = when {
            quote.mode == MotivationMode.HERO && isLight -> android.graphics.Color.parseColor("#B88E2F")
            quote.mode == MotivationMode.HERO -> android.graphics.Color.parseColor("#E0B95B")
            else -> android.graphics.Color.parseColor("#E63946")
        }
        val mutedColor = if (isLight) android.graphics.Color.parseColor("#5A5E66")
        else android.graphics.Color.parseColor("#9BA3B4")

        val quoteTypeface = when (fontPairing) {
            CardFontPairing.EDITORIAL_SERIF -> ResourcesCompat.getFont(context, R.font.playfair_display)
            CardFontPairing.LUXURY_GARAMOND -> ResourcesCompat.getFont(context, R.font.cormorant_garamond)
            CardFontPairing.SHARP_GROTESK -> ResourcesCompat.getFont(context, R.font.space_grotesk)
            CardFontPairing.MONOSPACE_TYPE -> ResourcesCompat.getFont(context, R.font.jetbrains_mono)
        } ?: Typeface.SERIF

        val sansTypeface = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.SANS_SERIF
        val monoTypeface = ResourcesCompat.getFont(context, R.font.jetbrains_mono) ?: Typeface.MONOSPACE

        val horizontalPad = 112
        val contentWidth = width - (horizontalPad * 2)

        val tagPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 30f
            typeface = monoTypeface
            letterSpacing = 0.14f
        }
        canvas.drawText(
            "${quote.mode.label.uppercase()} • ${quote.category.label.uppercase()}",
            horizontalPad.toFloat(),
            160f,
            tagPaint
        )

        val quotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = if (quote.text.length > 130) 56f else 68f
            typeface = quoteTypeface
        }
        val layout = StaticLayout.Builder.obtain(quote.text, 0, quote.text.length, quotePaint, contentWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(14f, 1.0f)
            .build()

        val quoteTop = ((height - layout.height) / 2f).coerceAtLeast(240f)
        canvas.save()
        canvas.translate(horizontalPad.toFloat(), quoteTop)
        layout.draw(canvas)
        canvas.restore()

        val authorPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedColor
            textSize = 36f
            typeface = sansTypeface
        }
        canvas.drawText("— ${quote.author}", horizontalPad.toFloat(), quoteTop + layout.height + 72f, authorPaint)

        if (showWatermark) {
            val wmPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedColor
                textSize = 26f
                typeface = monoTypeface
                letterSpacing = 0.2f
            }
            canvas.drawText("DUALITY", horizontalPad.toFloat(), height - 108f, wmPaint)
        }
    }
}
