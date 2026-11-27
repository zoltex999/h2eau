package dev.zoltex.h2eau.widget

import android.content.Context
import android.graphics.Typeface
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
import dev.zoltex.h2eau.domain.mascotstate.MascotEmotes
import dev.zoltex.h2eau.ui.pixel.MascotLook
import kotlin.math.roundToInt

private val Background = Color(0xFF000000)
private val Padding = 14.dp
private val Gap = 12.dp

class H2eauWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = context.container.repository.snapshot()
        val minute = snapshot.now.hour * 60 + snapshot.now.minute
        val emote = MascotEmotes.emote(snapshot.mood, snapshot.settings.window, minute)
        val look = MascotLook.forMood(snapshot.inventory.equipped, snapshot.mood)
        val flame = MascotEmotes.hasFlame(snapshot.streak)
        val typeface = ResourcesCompat.getFont(context, R.font.unbounded) ?: Typeface.DEFAULT_BOLD
        val density = context.resources.displayMetrics.density
        val unit = context.getString(R.string.unit_ml)
        val remaining = formatMl(snapshot.remainingMl)
        fun px(value: Dp): Int = (value.value * density).roundToInt().coerceAtLeast(1)

        provideContent {
            val size = LocalSize.current
            val innerHeight = size.height - Padding * 2
            val innerWidth = size.width - Padding * 2
            val tankWidth = minOf(innerHeight * 0.42f, innerWidth * 0.34f)
            val rightWidth = innerWidth - tankWidth - Gap
            val textHeight = minOf(innerHeight * 0.26f, 44.dp)
            val mascotHeight = innerHeight - textHeight
            val tank = WidgetArt.tank(snapshot.waterLevel, px(tankWidth), px(innerHeight), density)
            val mascot = WidgetArt.mascot(look, emote, flame, px(rightWidth), px(mascotHeight))
            val amount = WidgetArt.amount(remaining, unit, typeface, px(rightWidth), px(textHeight))

            Row(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(Background)
                    .cornerRadius(24.dp)
                    .padding(Padding)
                    .clickable(actionStartActivity<MainActivity>()),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    provider = ImageProvider(tank),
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
                        provider = ImageProvider(mascot),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = GlanceModifier.size(rightWidth, mascotHeight),
                    )
                    Image(
                        provider = ImageProvider(amount),
                        contentDescription = "$remaining $unit",
                        contentScale = ContentScale.Fit,
                        modifier = GlanceModifier
                            .width(rightWidth)
                            .height(textHeight),
                    )
                }
            }
        }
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
