package dev.zoltex.h2eau.ui.pixel

import dev.zoltex.h2eau.domain.economy.SkinId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MascotRendererTest {

    private fun List<Px>.at(row: Int, col: Int): PixelColor? = firstOrNull { it.row == row && it.col == col }?.color

    @Test
    fun gridsHaveTheExpectedSizes() {
        assertEquals(13, PixelSprites.BODY.size)
        assertTrue(PixelSprites.BODY.all { it.length == 12 })
        assertEquals(18, PixelSprites.CHEST_CLOSED.size)
        assertTrue(PixelSprites.CHEST_CLOSED.all { it.length == 22 })
        assertTrue(PixelSprites.CHEST_OPEN.all { it.length == 22 })
        assertTrue(PixelSprites.ICE.all { it.length == 8 })
        assertTrue(PixelSprites.DROP.all { it.length == 6 })
        assertTrue(PixelSprites.GEM.all { it.length == 5 })
    }

    @Test
    fun everySpriteRowHasTheSameWidth() {
        SkinId.entries.flatMap { MascotRenderer.accessories(it) }.forEach { sprite ->
            assertEquals(1, sprite.rows.map { it.length }.distinct().size)
        }
    }

    @Test
    fun everySkinFitsInTheCanvas() {
        SkinId.entries.forEach { skin ->
            MascotRenderer.render(MascotLook(skin, melt = true, sweatRow = 4)).forEach {
                assertTrue(it.row in PixelSprites.CANVAS_TOP..PixelSprites.CANVAS_BOTTOM)
                assertTrue(it.col in PixelSprites.CANVAS_LEFT..PixelSprites.CANVAS_RIGHT)
            }
        }
    }

    @Test
    fun normalEyesAreHoles() {
        val pixels = MascotRenderer.render(MascotLook())
        PixelSprites.EYES_NORMAL.forEach { (r, c) -> assertEquals(null, pixels.at(r, c)) }
        assertEquals(PixelColor.WHITE, pixels.at(4, 2))
        assertEquals(PixelColor.ACCENT, pixels.at(0, 5))
    }

    @Test
    fun glassesKeepTheEyes() {
        val pixels = MascotRenderer.render(MascotLook(SkinId.GLASSES))
        PixelSprites.EYES_NORMAL.forEach { (r, c) -> assertTrue(pixels.at(r, c) != null) }
    }

    @Test
    fun neonOnlyDrawsTheOutlineInAccent() {
        val pixels = MascotRenderer.render(MascotLook(SkinId.NEON))
        assertEquals(PixelColor.ACCENT, pixels.at(0, 5))
        assertEquals(PixelColor.BLACK, pixels.at(9, 5))
        assertEquals(PixelColor.ACCENT, pixels.at(6, 3))
    }

    @Test
    fun frostHasAWhiteBodyAndAccentReflection() {
        val pixels = MascotRenderer.render(MascotLook(SkinId.FROST))
        assertEquals(PixelColor.WHITE, pixels.at(9, 5))
        assertEquals(PixelColor.ACCENT, pixels.at(4, 2))
    }

    @Test
    fun lockedSkinIsGrey() {
        val pixels = MascotRenderer.render(MascotLook(SkinId.CAP, locked = true))
        assertFalse(pixels.any { it.color == PixelColor.ACCENT || it.color == PixelColor.WHITE })
    }

    @Test
    fun squashLowersTheTopByOnePixel() {
        val pixels = MascotRenderer.render(MascotLook(squash = true))
        assertEquals(null, pixels.at(0, 5))
        assertEquals(PixelColor.ACCENT, pixels.at(1, 5))
    }

    @Test
    fun meltSpreadsTheLastRows() {
        val pixels = MascotRenderer.render(MascotLook(melt = true, face = Face.KO))
        assertEquals(PixelColor.ACCENT, pixels.at(12, -2))
        assertEquals(PixelColor.ACCENT, pixels.at(12, 13))
    }
}
