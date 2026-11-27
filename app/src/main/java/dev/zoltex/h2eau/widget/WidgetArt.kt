package dev.zoltex.h2eau.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import dev.zoltex.h2eau.domain.mascotstate.Emote
import dev.zoltex.h2eau.ui.pixel.Face
import dev.zoltex.h2eau.ui.pixel.MascotLook
import dev.zoltex.h2eau.ui.pixel.MascotRenderer
import dev.zoltex.h2eau.ui.pixel.PixelColor
import dev.zoltex.h2eau.ui.pixel.PixelSprites
import dev.zoltex.h2eau.ui.pixel.Px
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

object WidgetArt {
    private const val ACCENT = 0xFF6EC1FF.toInt()
    private const val ACCENT_LIGHT = 0xFFBFE6FF.toInt()
    private const val GLASS = 0xFF141414.toInt()
    private const val OUTLINE = 0x40FFFFFF
    private const val SHINE = 0x1FFFFFFF

    fun tank(level: Float, widthPx: Int, heightPx: Int, density: Float): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx.coerceAtLeast(1), heightPx.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val stroke = 2f * density
        val inset = stroke / 2f
        val width = widthPx - 2 * inset
        val height = heightPx - 2 * inset
        val radius = width / 2f
        val bottomRadius = width * 0.28f
        val shape = Path().apply {
            moveTo(inset, inset + radius)
            arcTo(RectF(inset, inset, inset + width, inset + 2 * radius), 180f, 180f, false)
            lineTo(inset + width, inset + height - bottomRadius)
            quadTo(inset + width, inset + height, inset + width - bottomRadius, inset + height)
            lineTo(inset + bottomRadius, inset + height)
            quadTo(inset, inset + height, inset, inset + height - bottomRadius)
            close()
        }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        fill.color = GLASS
        canvas.drawPath(shape, fill)

        val clamped = level.coerceIn(0f, 1f)
        if (clamped > 0f) {
            canvas.save()
            canvas.clipPath(shape)
            val surface = inset + height * (1f - clamped)
            val amplitude = if (clamped >= 0.995f) 0f else 3f * density
            val water = Path().apply {
                moveTo(0f, heightPx.toFloat())
                lineTo(0f, surface)
                val steps = 24
                for (step in 0..steps) {
                    val x = widthPx * step / steps.toFloat()
                    lineTo(x, surface + amplitude * sin(step / steps.toFloat() * 2 * PI).toFloat())
                }
                lineTo(widthPx.toFloat(), heightPx.toFloat())
                close()
            }
            fill.color = ACCENT
            canvas.drawPath(water, fill)
            val crest = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2f * density
                color = ACCENT_LIGHT
            }
            val line = Path().apply {
                val steps = 24
                for (step in 0..steps) {
                    val x = widthPx * step / steps.toFloat()
                    val y = surface + amplitude * sin(step / steps.toFloat() * 2 * PI).toFloat()
                    if (step == 0) moveTo(x, y) else lineTo(x, y)
                }
            }
            canvas.drawPath(line, crest)
            canvas.restore()
        }

        canvas.save()
        canvas.clipPath(shape)
        fill.color = SHINE
        canvas.drawRoundRect(RectF(inset + width * 0.16f, inset + radius * 0.7f, inset + width * 0.28f, inset + height * 0.8f), width, width, fill)
        canvas.restore()

        val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            color = OUTLINE
        }
        canvas.drawPath(shape, outline)
        return bitmap
    }

    fun mascot(look: MascotLook, emote: Emote?, flame: Boolean, widthPx: Int, heightPx: Int): Bitmap {
        val shown = if (emote == Emote.SLEEP) look.copy(face = Face.TIRED, sweatRow = null) else look
        val pixels = buildList {
            addAll(MascotRenderer.render(shown))
            if (flame) addAll(MascotRenderer.grid(PixelSprites.FLAME, 6, -9))
            val sprite = when (emote) {
                Emote.SLEEP -> PixelSprites.SLEEP
                Emote.HEART -> PixelSprites.HEART
                Emote.ALERT -> PixelSprites.ALERT
                null -> null
            }
            if (sprite != null) addAll(MascotRenderer.grid(sprite, -6, 13))
        }
        val top = pixels.minOf { it.row }
        val left = pixels.minOf { it.col }
        val rows = pixels.maxOf { it.row } - top + 1
        val columns = pixels.maxOf { it.col } - left + 1
        val cell = min(widthPx / columns, heightPx / rows).coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(columns * cell, rows * cell, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint().apply {
            isAntiAlias = false
            isFilterBitmap = false
            isDither = false
        }
        pixels.forEach { px: Px ->
            paint.color = px.color.argb
            val x = ((px.col - left) * cell).toFloat()
            val y = ((px.row - top) * cell).toFloat()
            canvas.drawRect(x, y, x + cell, y + cell, paint)
        }
        return bitmap
    }

    fun amount(value: String, unit: String, typeface: Typeface, widthPx: Int, heightPx: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx.coerceAtLeast(1), heightPx.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val number = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            fontVariationSettings = "'wght' 800"
            color = PixelColor.WHITE.argb
        }
        val suffix = Paint(number)
        var size = heightPx * 0.9f
        while (size > 8f) {
            number.textSize = size
            suffix.textSize = size * 0.42f
            val total = number.measureText(value) + suffix.measureText(" $unit")
            if (total <= widthPx) break
            size -= 1f
        }
        val total = number.measureText(value) + suffix.measureText(" $unit")
        val baseline = heightPx / 2f - (number.descent() + number.ascent()) / 2f
        val start = (widthPx - total) / 2f
        canvas.drawText(value, start, baseline, number)
        canvas.drawText(" $unit", start + number.measureText(value), baseline, suffix)
        return bitmap
    }
}
