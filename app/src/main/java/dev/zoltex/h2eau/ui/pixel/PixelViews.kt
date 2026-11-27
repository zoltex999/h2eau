package dev.zoltex.h2eau.ui.pixel

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import dev.zoltex.h2eau.domain.economy.SkinId
import dev.zoltex.h2eau.domain.mascotstate.MascotMood
import dev.zoltex.h2eau.ui.theme.H2Colors
import dev.zoltex.h2eau.ui.theme.LocalReduceMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

enum class ReactionKind { SIP, QUARTER, GOAL, OVERFLOW }

data class Reaction(val kind: ReactionKind, val id: Long)

fun PixelColor.compose(): Color = Color(argb)

fun DrawScope.drawPixels(
    pixels: List<Px>,
    cell: Float,
    left: Float,
    top: Float,
    originRow: Int,
    originCol: Int,
    alpha: Float = 1f,
) {
    pixels.forEach {
        drawRect(
            color = it.color.compose(),
            topLeft = Offset(left + (it.col - originCol) * cell, top + (it.row - originRow) * cell),
            size = Size(cell, cell),
            alpha = alpha,
        )
    }
}

private fun DrawScope.fitCell(columns: Int, rows: Int): Float =
    floor(min(size.width / columns, size.height / rows)).coerceAtLeast(1f)

@Composable
fun PixelGrid(rows: List<String>, modifier: Modifier = Modifier, locked: Boolean = false) {
    val pixels = remember(rows, locked) {
        MascotRenderer.grid(rows).map { if (locked) it.copy(color = MascotRenderer.locked(it.color)) else it }
    }
    val columns = rows.maxOf { it.length }
    Canvas(modifier) {
        val cell = fitCell(columns, rows.size)
        val left = ((size.width - cell * columns) / 2).roundToInt().toFloat()
        val top = ((size.height - cell * rows.size) / 2).roundToInt().toFloat()
        drawPixels(pixels, cell, left, top, 0, 0)
    }
}

@Composable
fun MascotStatic(look: MascotLook, modifier: Modifier = Modifier) {
    val pixels = remember(look) { MascotRenderer.render(look) }
    Canvas(modifier) {
        val cell = fitCell(MascotRenderer.COLUMNS, MascotRenderer.ROWS)
        val left = ((size.width - cell * MascotRenderer.COLUMNS) / 2).roundToInt().toFloat()
        val top = ((size.height - cell * MascotRenderer.ROWS) / 2).roundToInt().toFloat()
        drawPixels(pixels, cell, left, top, PixelSprites.CANVAS_TOP, PixelSprites.CANVAS_LEFT)
    }
}

private const val REACTION_FRESH_NANOS = 1_500_000_000L

private val SLEEP_Z = MascotRenderer.grid(PixelSprites.Z).map { it.copy(color = PixelColor.LIGHT) }

private fun emoteFor(mood: MascotMood): List<Px> {
    val choices = when (mood) {
        MascotMood.DONE -> listOf(PixelSprites.HEART, PixelSprites.NOTE)
        MascotMood.NORMAL -> listOf(PixelSprites.NOTE, PixelSprites.HEART, PixelSprites.QUESTION)
        else -> listOf(PixelSprites.ALERT, PixelSprites.QUESTION)
    }
    return MascotRenderer.grid(choices.random()).map { px ->
        if (px.color == PixelColor.DARK) px.copy(color = PixelColor.WHITE) else px
    }
}
private const val VIEW_TOP = -9
private const val VIEW_ROWS = 23
private const val VIEW_LEFT = -5
private const val VIEW_COLUMNS = 22

private val SPLASH_SPEEDS = listOf(-3f to -5f, -2f to -7f, -1f to -6f, 1f to -6f, 2f to -7f, 3f to -5f)

@Composable
fun Mascot(
    skin: SkinId,
    mood: MascotMood,
    modifier: Modifier = Modifier,
    reaction: Reaction? = null,
    locked: Boolean = false,
    sleepy: Boolean = false,
    emotes: Boolean = false,
) {
    val reduceMotion = LocalReduceMotion.current
    val infinite = rememberInfiniteTransition(label = "mascot")
    val zzz by infinite.animateFloat(
        initialValue = 0f,
        targetValue = if (reduceMotion) 0f else 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)),
        label = "zzz",
    )
    var bubble by remember { mutableStateOf<List<Px>?>(null) }
    LaunchedEffect(emotes, sleepy, mood) {
        bubble = null
        if (!emotes || sleepy) return@LaunchedEffect
        var wait = Random.nextLong(15_000, 45_000)
        while (true) {
            delay(wait)
            bubble = emoteFor(mood)
            delay(2_500)
            bubble = null
            wait = Random.nextLong(60_000, 180_000)
        }
    }
    val float by infinite.animateFloat(
        initialValue = 0f,
        targetValue = if (reduceMotion) 0f else 1f,
        animationSpec = infiniteRepeatable(tween(800, easing = LinearEasing), RepeatMode.Reverse),
        label = "float",
    )
    val sweat by infinite.animateFloat(
        initialValue = 3f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing)),
        label = "sweat",
    )
    var blink by remember { mutableStateOf(false) }
    var happyUntil by remember { mutableStateOf(0L) }
    var now by remember { mutableStateOf(0L) }
    val jump = remember { Animatable(0f) }
    val shake = remember { Animatable(0f) }
    val splash = remember { Animatable(1f) }

    LaunchedEffect(reduceMotion) {
        if (reduceMotion) return@LaunchedEffect
        while (true) {
            delay(Random.nextLong(3000, 6000))
            blink = true
            delay(140)
            blink = false
        }
    }

    LaunchedEffect(reaction?.id) {
        val current = reaction ?: return@LaunchedEffect
        if (System.nanoTime() - current.id > REACTION_FRESH_NANOS) return@LaunchedEffect
        now = System.currentTimeMillis()
        if (current.kind != ReactionKind.OVERFLOW) happyUntil = now + 2000
        if (reduceMotion) return@LaunchedEffect
        when (current.kind) {
            ReactionKind.SIP -> {
                launch {
                    splash.snapTo(0f)
                    splash.animateTo(1f, tween(700, easing = LinearEasing))
                }
                jump.animateTo(-4f, tween(140))
                jump.animateTo(0f, tween(260))
            }
            ReactionKind.QUARTER -> {
                jump.animateTo(-2f, tween(120))
                jump.animateTo(0f, tween(220))
            }
            ReactionKind.GOAL -> repeat(3) {
                jump.animateTo(-5f, tween(160))
                jump.animateTo(0f, tween(220))
            }
            ReactionKind.OVERFLOW -> {
                launch {
                    splash.snapTo(0f)
                    splash.animateTo(1f, tween(900, easing = LinearEasing))
                }
                repeat(6) {
                    shake.animateTo(1f, tween(50))
                    shake.animateTo(-1f, tween(50))
                }
                shake.animateTo(0f, tween(50))
            }
        }
    }

    LaunchedEffect(happyUntil) {
        val wait = happyUntil - System.currentTimeMillis()
        if (wait > 0) {
            delay(wait)
            now = System.currentTimeMillis()
        }
    }

    val happy = happyUntil > now && reaction?.kind != ReactionKind.OVERFLOW
    val base = MascotLook.forMood(skin, mood)
    val face = when {
        sleepy -> Face.TIRED
        happy -> Face.HAPPY
        blink && base.face != Face.KO -> Face.TIRED
        else -> base.face
    }
    val look = base.copy(
        face = face,
        sweatRow = base.sweatRow?.let { floor(sweat).toInt() }?.takeIf { !happy && !sleepy },
        locked = locked,
    )
    val pixels = remember(look) { MascotRenderer.render(look) }

    Canvas(modifier) {
        val cell = fitCell(VIEW_COLUMNS, VIEW_ROWS)
        val left = ((size.width - cell * VIEW_COLUMNS) / 2).roundToInt().toFloat()
        val top = ((size.height - cell * VIEW_ROWS) / 2).roundToInt().toFloat()
        val dy = (float.roundToInt() + jump.value.roundToInt()) * cell
        val dx = shake.value.roundToInt() * cell
        drawPixels(pixels, cell, left + dx, top + dy, VIEW_TOP, VIEW_LEFT)
        if (sleepy) {
            repeat(3) { index ->
                val phase = (zzz + index / 3f) % 1f
                drawPixels(SLEEP_Z, cell, left + (10 + index * 2 - VIEW_LEFT) * cell, top + (-2 - (phase * 6).toInt() - VIEW_TOP) * cell, 0, 0, alpha = 1f - phase)
            }
        }
        bubble?.let { drawPixels(it, cell, left + (10 - VIEW_LEFT) * cell, top + dy, 0, 0) }
        if (splash.value < 1f) {
            val t = splash.value * 3f
            SPLASH_SPEEDS.forEachIndexed { index, (vx, vy) ->
                val col = 5.5f + vx * t
                val row = -1f + vy * t + 4f * t * t
                val color = if (index % 2 == 0) H2Colors.Accent else H2Colors.AccentLight
                drawRect(
                    color = color,
                    topLeft = Offset(left + (col.roundToInt() - VIEW_LEFT) * cell, top + (row.roundToInt() - VIEW_TOP) * cell),
                    size = Size(cell, cell),
                )
            }
        }
    }
}

enum class ChestState { CLOSED, READY, OPEN }

private val OPEN_GEMS = listOf(-3 to -3, -2 to 18, 1 to 8, 9 to 23)

@Composable
fun Chest(state: ChestState, modifier: Modifier = Modifier, shake: Float = 0f) {
    val reduceMotion = LocalReduceMotion.current
    val infinite = rememberInfiniteTransition(label = "chest")
    val rotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = if (reduceMotion) 0f else 360f,
        animationSpec = infiniteRepeatable(tween(24_000, easing = LinearEasing)),
        label = "rays",
    )
    val sparkles = (0 until 6).map { index ->
        infinite.animateFloat(
            initialValue = 0.15f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse, StartOffset(index * 230)),
            label = "sparkle$index",
        )
    }
    val closed = remember { MascotRenderer.grid(PixelSprites.CHEST_CLOSED) }
    val open = remember { MascotRenderer.grid(PixelSprites.CHEST_OPEN, -1, 0) }
    val gem = remember { MascotRenderer.grid(PixelSprites.GEM) }
    val outline = remember {
        val cells = closed.map { it.row to it.col }.toSet()
        val ring1 = mutableSetOf<Pair<Int, Int>>()
        val ring2 = mutableSetOf<Pair<Int, Int>>()
        cells.forEach { (r, c) ->
            for (dr in -2..2) for (dc in -2..2) {
                val cell = r + dr to c + dc
                if (cell in cells) continue
                if (kotlin.math.abs(dr) <= 1 && kotlin.math.abs(dc) <= 1) ring1 += cell else ring2 += cell
            }
        }
        ring1 to (ring2 - ring1)
    }

    Canvas(modifier) {
        val columns = 30
        val rows = 26
        val cell = fitCell(columns, rows)
        val left = ((size.width - cell * columns) / 2).roundToInt().toFloat() + 4 * cell + shake.roundToInt() * cell
        val top = ((size.height - cell * rows) / 2).roundToInt().toFloat() + 5 * cell
        when (state) {
            ChestState.CLOSED -> drawPixels(closed, cell, left, top, 0, 0)
            ChestState.READY -> {
                outline.second.forEach { (r, c) ->
                    drawRect(H2Colors.Accent, Offset(left + c * cell, top + r * cell), Size(cell, cell), alpha = 0.12f)
                }
                outline.first.forEach { (r, c) ->
                    drawRect(H2Colors.Accent, Offset(left + c * cell, top + r * cell), Size(cell, cell), alpha = 0.28f)
                }
                drawPixels(closed, cell, left, top, 0, 0)
                PixelSprites.CHEST_SPARKLES.forEachIndexed { index, (r, c) ->
                    val alpha = sparkles[index].value
                    drawRect(H2Colors.White, Offset(left + c * cell, top + r * cell), Size(cell, cell), alpha = alpha)
                    listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1).forEach { (dr, dc) ->
                        drawRect(H2Colors.AccentLight, Offset(left + (c + dc) * cell, top + (r + dr) * cell), Size(cell, cell), alpha = alpha)
                    }
                }
            }
            ChestState.OPEN -> {
                val center = Offset(left + 11 * cell, top + 4 * cell)
                rotate(rotation, center) {
                    repeat(12) { index ->
                        rotate(index * 30f, center) {
                            val path = Path().apply {
                                moveTo(center.x, center.y)
                                lineTo(center.x - cell * 2.2f, center.y - cell * 22)
                                lineTo(center.x + cell * 2.2f, center.y - cell * 22)
                                close()
                            }
                            drawPath(path, H2Colors.Accent, alpha = 0.16f)
                        }
                    }
                }
                drawPixels(open, cell, left, top, 0, 0)
                OPEN_GEMS.forEach { (r, c) -> drawPixels(gem, cell, left + c * cell, top + r * cell, 0, 0) }
            }
        }
    }
}

@Composable
fun Confetti(trigger: Long, modifier: Modifier = Modifier, count: Int = 70) {
    val progress = remember { Animatable(1f) }
    val particles = remember(trigger) {
        val random = Random(trigger)
        List(count) {
            floatArrayOf(random.nextFloat(), -random.nextFloat() * 0.4f, 0.55f + random.nextFloat() * 0.7f, random.nextFloat() * 6.28f, if (random.nextBoolean()) 1f else 0f)
        }
    }
    LaunchedEffect(trigger) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(2600, easing = LinearEasing))
    }
    Canvas(modifier) {
        if (progress.value >= 1f) return@Canvas
        val cell = (size.minDimension / 70f).roundToInt().coerceAtLeast(4).toFloat()
        particles.forEach { p ->
            val y = (p[1] + progress.value * p[2] * 1.6f) * size.height
            val x = p[0] * size.width + kotlin.math.sin(p[3] + progress.value * 9f) * cell * 2
            val color = if (p[4] > 0.5f) H2Colors.Accent else H2Colors.White
            drawRect(color, Offset((x / cell).roundToInt() * cell, (y / cell).roundToInt() * cell), Size(cell, cell))
        }
    }
}
