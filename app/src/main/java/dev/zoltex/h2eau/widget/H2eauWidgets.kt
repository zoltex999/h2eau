package dev.zoltex.h2eau.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Typeface
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import dev.zoltex.h2eau.MainActivity
import dev.zoltex.h2eau.R
import dev.zoltex.h2eau.container
import dev.zoltex.h2eau.domain.formatMl
import dev.zoltex.h2eau.domain.mascotstate.Emote
import dev.zoltex.h2eau.domain.mascotstate.MascotEmotes
import dev.zoltex.h2eau.ui.pixel.MascotLook
import kotlin.math.roundToInt

private val Background = Color(0xFF000000)
private val Padding = 14.dp
private val CompactPadding = 8.dp
private val Gap = 12.dp
private val CompactHeight = 90.dp

private class WidgetScene(
    val level: Float,
    val look: MascotLook,
    val emote: Emote?,
    val flame: Boolean,
    val remaining: String,
    val unit: String,
    val typeface: Typeface,
    val density: Float,
) {
    fun px(value: Dp): Int = (value.value * density).roundToInt().coerceAtLeast(1)

    fun tank(width: Dp, height: Dp): Bitmap = WidgetArt.tank(level, px(width), px(height), density)

    fun mascot(width: Dp, height: Dp): Bitmap = WidgetArt.mascot(look, emote, flame, px(width), px(height))

    fun amount(width: Dp, height: Dp): Bitmap = WidgetArt.amount(remaining, unit, typeface, px(width), px(height))
}

class H2eauWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = context.container.repository.snapshot()
        val minute = snapshot.now.hour * 60 + snapshot.now.minute
        val scene = WidgetScene(
            level = snapshot.waterLevel,
            look = MascotLook.forMood(snapshot.inventory.equipped, snapshot.mood),
            emote = MascotEmotes.emote(snapshot.mood, snapshot.settings.window, minute),
            flame = MascotEmotes.hasFlame(snapshot.streak),
            remaining = formatMl(snapshot.remainingMl),
            unit = context.getString(R.string.unit_ml),
            typeface = ResourcesCompat.getFont(context, R.font.unbounded) ?: Typeface.DEFAULT_BOLD,
            density = context.resources.displayMetrics.density,
        )
        provideContent {
            val size = LocalSize.current
            if (size.height - Padding * 2 < CompactHeight) CompactContent(scene, size.width, size.height) else FullContent(scene, size.width, size.height)
        }
    }
}

private fun frame(padding: Dp) = GlanceModifier
    .fillMaxSize()
    .background(Background)
    .cornerRadius(24.dp)
    .padding(padding)
    .clickable(actionStartActivity<MainActivity>())

@Composable
private fun FullContent(scene: WidgetScene, width: Dp, height: Dp) {
    val innerHeight = height - Padding * 2
    val innerWidth = width - Padding * 2
    val tankWidth = minOf(innerHeight * 0.42f, innerWidth * 0.34f)
    val rightWidth = innerWidth - tankWidth - Gap
    val textHeight = minOf(innerHeight * 0.26f, 44.dp)
    val mascotHeight = innerHeight - textHeight
    Row(modifier = frame(Padding), verticalAlignment = Alignment.CenterVertically) {
        Image(
            provider = ImageProvider(scene.tank(tankWidth, innerHeight)),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = GlanceModifier.size(tankWidth, innerHeight),
        )
        Spacer(GlanceModifier.width(Gap))
        Column(
            modifier = GlanceModifier
                .width(rightWidth)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                provider = ImageProvider(scene.mascot(rightWidth, mascotHeight)),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = GlanceModifier.size(rightWidth, mascotHeight),
            )
            Image(
                provider = ImageProvider(scene.amount(rightWidth, textHeight)),
                contentDescription = "${scene.remaining} ${scene.unit}",
                contentScale = ContentScale.Fit,
                modifier = GlanceModifier
                    .width(rightWidth)
                    .height(textHeight),
            )
        }
    }
}

@Composable
private fun CompactContent(scene: WidgetScene, width: Dp, height: Dp) {
    val innerHeight = height - CompactPadding * 2
    val innerWidth = width - CompactPadding * 2
    val tankWidth = innerHeight * 0.42f
    val mascotWidth = minOf(innerHeight * 1.3f, innerWidth * 0.3f)
    val textWidth = innerWidth - tankWidth - mascotWidth - Gap
    Row(modifier = frame(CompactPadding), verticalAlignment = Alignment.CenterVertically) {
        Image(
            provider = ImageProvider(scene.tank(tankWidth, innerHeight)),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = GlanceModifier.size(tankWidth, innerHeight),
        )
        Spacer(GlanceModifier.width(Gap / 2))
        Image(
            provider = ImageProvider(scene.mascot(mascotWidth, innerHeight)),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = GlanceModifier.size(mascotWidth, innerHeight),
        )
        Spacer(GlanceModifier.width(Gap / 2))
        Image(
            provider = ImageProvider(scene.amount(textWidth, innerHeight * 0.7f)),
            contentDescription = "${scene.remaining} ${scene.unit}",
            contentScale = ContentScale.Fit,
            modifier = GlanceModifier.size(textWidth, innerHeight * 0.7f),
        )
    }
}

class SmallWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = H2eauWidget()
}

class LargeWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = H2eauWidget()
}

object WidgetUpdater {
    suspend fun updateAll(context: Context) {
        H2eauWidget().updateAll(context)
    }
}
