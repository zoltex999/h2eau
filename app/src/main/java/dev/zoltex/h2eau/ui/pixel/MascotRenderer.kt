package dev.zoltex.h2eau.ui.pixel

import dev.zoltex.h2eau.domain.economy.SkinId
import dev.zoltex.h2eau.domain.mascotstate.MascotMood

enum class PixelColor(val argb: Int) {
    ACCENT(0xFF6EC1FF.toInt()),
    LIGHT(0xFFBFE6FF.toInt()),
    DARK(0xFF2B6A96.toInt()),
    METAL(0xFF9FB3C2.toInt()),
    WHITE(0xFFFFFFFF.toInt()),
    BLACK(0xFF000000.toInt()),
    LOCKED_BODY(0xFF2C2C2C.toInt()),
    LOCKED_DETAIL(0xFF4A4A4A.toInt()),
}

data class Px(val row: Int, val col: Int, val color: PixelColor)

enum class Face { NORMAL, HAPPY, TIRED, KO }

data class MascotLook(
    val skin: SkinId = SkinId.CLASSIC,
    val face: Face = Face.NORMAL,
    val cracks: Boolean = false,
    val melt: Boolean = false,
    val squash: Boolean = false,
    val sweatRow: Int? = null,
    val locked: Boolean = false,
) {
    companion object {
        fun forMood(skin: SkinId, mood: MascotMood): MascotLook = when (mood) {
            MascotMood.NORMAL -> MascotLook(skin)
            MascotMood.TIRED -> MascotLook(skin, Face.TIRED, sweatRow = 4)
            MascotMood.CRACKED -> MascotLook(skin, Face.TIRED, cracks = true, squash = true, sweatRow = 4)
            MascotMood.MELTING -> MascotLook(skin, Face.KO, cracks = true, melt = true)
            MascotMood.DONE -> MascotLook(skin, Face.HAPPY)
        }
    }
}

object MascotRenderer {

    const val COLUMNS = PixelSprites.CANVAS_RIGHT - PixelSprites.CANVAS_LEFT + 1
    const val ROWS = PixelSprites.CANVAS_BOTTOM - PixelSprites.CANVAS_TOP + 1

    fun codeColor(code: Char): PixelColor? = when (code) {
        'W' -> PixelColor.WHITE
        'A' -> PixelColor.ACCENT
        'L' -> PixelColor.LIGHT
        'D' -> PixelColor.DARK
        'G' -> PixelColor.METAL
        'K' -> PixelColor.BLACK
        else -> null
    }

    fun grid(rows: List<String>, originRow: Int = 0, originCol: Int = 0): List<Px> =
        rows.flatMapIndexed { r, line ->
            line.mapIndexedNotNull { c, code -> codeColor(code)?.let { Px(originRow + r, originCol + c, it) } }
        }

    fun eyes(face: Face): List<Pair<Int, Int>> = when (face) {
        Face.NORMAL -> PixelSprites.EYES_NORMAL
        Face.HAPPY -> PixelSprites.EYES_HAPPY
        Face.TIRED -> PixelSprites.EYES_TIRED
        Face.KO -> PixelSprites.EYES_KO
    }

    fun accessories(skin: SkinId): List<Sprite> = when (skin) {
        SkinId.CAP -> listOf(PixelSprites.CAP)
        SkinId.BEANIE -> listOf(PixelSprites.BEANIE)
        SkinId.BOWTIE -> listOf(PixelSprites.BOWTIE)
        SkinId.GLASSES -> listOf(PixelSprites.GLASSES)
        SkinId.HEADPHONES -> listOf(PixelSprites.HEADPHONES)
        SkinId.NINJA -> listOf(PixelSprites.NINJA)
        SkinId.PIRATE -> listOf(PixelSprites.PIRATE_BANDANA, PixelSprites.PIRATE_PATCH)
        SkinId.CROWN -> listOf(PixelSprites.CROWN)
        SkinId.ANGEL -> listOf(PixelSprites.ANGEL_HALO, PixelSprites.ANGEL_WING_LEFT, PixelSprites.ANGEL_WING_RIGHT)
        SkinId.FROST -> listOf(PixelSprites.FROST_CRYSTALS)
        SkinId.CLASSIC, SkinId.NEON -> emptyList()
    }

    fun render(look: MascotLook): List<Px> {
        val body = mutableSetOf<Pair<Int, Int>>()
        val reflect = mutableSetOf<Pair<Int, Int>>()
        PixelSprites.BODY.forEachIndexed { r, line ->
            line.forEachIndexed { c, code ->
                if (code != '.') body += r to c
                if (code == '3') reflect += r to c
            }
        }
        if (look.melt) {
            body.removeAll { it.first >= 11 }
            for (c in -1..12) body += 11 to c
            for (c in -2..13) body += 12 to c
        }
        val neon = look.skin == SkinId.NEON
        val bodyColor = if (look.skin == SkinId.FROST) PixelColor.WHITE else PixelColor.ACCENT
        val reflectColor = if (look.skin == SkinId.FROST) PixelColor.ACCENT else PixelColor.WHITE
        val pixels = LinkedHashMap<Pair<Int, Int>, PixelColor>()
        for (cell in body) {
            pixels[cell] = when {
                neon -> if (isEdge(cell, body)) PixelColor.ACCENT else PixelColor.BLACK
                cell in reflect -> reflectColor
                else -> bodyColor
            }
        }
        val eyeCells = eyes(look.face)
        if (look.skin != SkinId.GLASSES) {
            eyeCells.forEach { if (neon) pixels[it] = PixelColor.ACCENT else pixels.remove(it) }
        }
        if (look.cracks) {
            PixelSprites.CRACKS.forEach { if (it in pixels && it !in eyeCells) pixels[it] = PixelColor.WHITE }
        }
        look.sweatRow?.let {
            pixels[it to 12] = PixelColor.WHITE
            pixels[it + 1 to 12] = PixelColor.LIGHT
        }
        accessories(look.skin).forEach { sprite ->
            grid(sprite.rows, sprite.originRow, sprite.originCol).forEach { pixels[it.row to it.col] = it.color }
        }
        val shaped = if (look.squash) squash(pixels) else pixels
        return shaped.map { (cell, color) -> Px(cell.first, cell.second, if (look.locked) locked(color) else color) }
    }

    private fun isEdge(cell: Pair<Int, Int>, body: Set<Pair<Int, Int>>): Boolean =
        listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1).any { (dr, dc) -> (cell.first + dr to cell.second + dc) !in body }

    private fun squash(pixels: Map<Pair<Int, Int>, PixelColor>): Map<Pair<Int, Int>, PixelColor> {
        val result = LinkedHashMap<Pair<Int, Int>, PixelColor>()
        pixels.forEach { (cell, color) -> if (cell.first < 4) result[cell.first + 1 to cell.second] = color }
        pixels.forEach { (cell, color) -> if (cell.first >= 4) result[cell] = color }
        return result
    }

    fun locked(color: PixelColor): PixelColor = when (color) {
        PixelColor.BLACK -> PixelColor.BLACK
        PixelColor.WHITE -> PixelColor.LOCKED_DETAIL
        else -> PixelColor.LOCKED_BODY
    }
}
