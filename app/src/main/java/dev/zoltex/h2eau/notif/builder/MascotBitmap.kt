package dev.zoltex.h2eau.notif.builder

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import dev.zoltex.h2eau.ui.pixel.MascotLook
import dev.zoltex.h2eau.ui.pixel.MascotRenderer
import dev.zoltex.h2eau.ui.pixel.PixelSprites

object MascotBitmap {

    fun render(look: MascotLook, size: Int = 192, background: Boolean = true): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        if (background) {
            val radius = size * 0.22f
            canvas.drawRoundRect(0f, 0f, size.toFloat(), size.toFloat(), radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF000000.toInt() })
        }
        val cell = (size * 0.8f / MascotRenderer.ROWS).toInt().coerceAtLeast(1)
        val left = (size - cell * MascotRenderer.COLUMNS) / 2
        val top = (size - cell * MascotRenderer.ROWS) / 2
        val paint = Paint().apply {
            isAntiAlias = false
            isFilterBitmap = false
            isDither = false
        }
        MascotRenderer.render(look).forEach { px ->
            paint.color = px.color.argb
            val x = left + (px.col - PixelSprites.CANVAS_LEFT) * cell
            val y = top + (px.row - PixelSprites.CANVAS_TOP) * cell
            canvas.drawRect(x.toFloat(), y.toFloat(), (x + cell).toFloat(), (y + cell).toFloat(), paint)
        }
        return bitmap
    }
}
