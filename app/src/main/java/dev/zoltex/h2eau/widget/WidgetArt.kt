package dev.zoltex.h2eau.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import dev.zoltex.h2eau.domain.mascotstate.Emote
import dev.zoltex.h2eau.ui.pixel.Face
import dev.zoltex.h2eau.ui.pixel.MascotLook
import dev.zoltex.h2eau.ui.pixel.MascotRenderer
import dev.zoltex.h2eau.ui.pixel.PixelColor
import dev.zoltex.h2eau.ui.pixel.PixelSprites
import dev.zoltex.h2eau.ui.pixel.Px

object WidgetArt {
    private const val COLUMNS = 31
    private const val ROWS = 20
    private const val MASCOT_ROW = 3
    private const val MASCOT_COL = 7
    private const val EMOTE_COL = 23
    private const val FLAME_ROW = 13

    private val pixelPaint = Paint().apply {
        isAntiAlias = false
        isFilterBitmap = false
        isDither = false
    }

    fun mascot(look: MascotLook, emote: Emote?, flame: Boolean, cell: Int = 12): Bitmap {
        val bitmap = Bitmap.createBitmap(COLUMNS * cell, ROWS * cell, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val radius = cell * 3f
        canvas.drawRoundRect(0f, 0f, bitmap.width.toFloat(), bitmap.height.toFloat(), radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PixelColor.WHITE.argb })
        val shown = if (emote == Emote.SLEEP) look.copy(face = Face.TIRED, sweatRow = null) else look
        draw(canvas, MascotRenderer.render(shown), cell, MASCOT_ROW - PixelSprites.CANVAS_TOP, MASCOT_COL - PixelSprites.CANVAS_LEFT)
        if (flame) draw(canvas, MascotRenderer.grid(PixelSprites.FLAME), cell, FLAME_ROW, 0)
        val sprite = when (emote) {
            Emote.SLEEP -> PixelSprites.SLEEP
            Emote.HEART -> PixelSprites.HEART
            Emote.ALERT -> PixelSprites.ALERT
            null -> null
        }
        if (sprite != null) draw(canvas, MascotRenderer.grid(sprite), cell, 0, EMOTE_COL + (8 - sprite[0].length) / 2)
        return bitmap
    }

    fun tank(level: Float, cell: Int = 12): Bitmap {
        val columns = 9
        val rows = 20
        val bitmap = Bitmap.createBitmap(columns * cell, rows * cell, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val radius = cell * 3f
        canvas.drawRoundRect(0f, 0f, bitmap.width.toFloat(), bitmap.height.toFloat(), radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PixelColor.WHITE.argb })
        val inner = 1 until columns - 1
        val bottom = rows - 2
        val surface = 1 + kotlin.math.round((bottom - 1) * (1f - level.coerceIn(0f, 1f))).toInt()
        if (level <= 0f) return bitmap
        val water = buildList {
            for (col in inner) {
                val crest = if (col % 3 == 0) surface + 1 else surface
                add(Px(crest, col, PixelColor.LIGHT))
                for (row in crest + 1..bottom) add(Px(row, col, PixelColor.ACCENT))
            }
        }
        draw(canvas, water, cell, 0, 0)
        return bitmap
    }

    private fun draw(canvas: Canvas, pixels: List<Px>, cell: Int, rowOffset: Int, colOffset: Int) {
        pixels.forEach { px ->
            pixelPaint.color = px.color.argb
            val x = (px.col + colOffset) * cell
            val y = (px.row + rowOffset) * cell
            canvas.drawRect(x.toFloat(), y.toFloat(), (x + cell).toFloat(), (y + cell).toFloat(), pixelPaint)
        }
    }
}
