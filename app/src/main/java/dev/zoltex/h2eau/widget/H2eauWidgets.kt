package dev.zoltex.h2eau.widget

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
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
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import dev.zoltex.h2eau.MainActivity
import dev.zoltex.h2eau.R
import dev.zoltex.h2eau.container
import dev.zoltex.h2eau.domain.formatMl
import dev.zoltex.h2eau.domain.mascotstate.MascotEmotes
import dev.zoltex.h2eau.ui.pixel.MascotLook

private val Water = Color(0xFF6EC1FF)
private val Ink = Color(0xFF000000)

abstract class H2eauWidget(private val tankWidth: Dp, private val textSize: Int) : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = context.container.repository.snapshot()
        val minute = snapshot.now.hour * 60 + snapshot.now.minute
        val emote = MascotEmotes.emote(snapshot.mood, snapshot.settings.window, minute)
        val mascot = WidgetArt.mascot(MascotLook.forMood(snapshot.inventory.equipped, snapshot.mood), emote, MascotEmotes.hasFlame(snapshot.streak))
        val tank = WidgetArt.tank(snapshot.waterLevel)
        val caption = if (snapshot.reached) context.getString(R.string.widget_done)
        else "${formatMl(snapshot.remainingMl)} ${context.getString(R.string.widget_left)}"
        provideContent {
            WidgetContent(tank, mascot, caption, tankWidth, textSize)
        }
    }
}

class SmallWidget : H2eauWidget(tankWidth = 44.dp, textSize = 12)

class LargeWidget : H2eauWidget(tankWidth = 64.dp, textSize = 14)

class SmallWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SmallWidget()
}

class LargeWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LargeWidget()
}

object WidgetUpdater {
    suspend fun updateAll(context: Context) {
        SmallWidget().updateAll(context)
        LargeWidget().updateAll(context)
    }
}

@Composable
private fun WidgetContent(tank: Bitmap, mascot: Bitmap, caption: String, tankWidth: Dp, textSize: Int) {
    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(Water)
            .cornerRadius(24.dp)
            .padding(12.dp)
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            provider = ImageProvider(tank),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = GlanceModifier
                .width(tankWidth)
                .fillMaxHeight(),
        )
        Spacer(GlanceModifier.width(10.dp))
        Column(
            modifier = GlanceModifier
                .defaultWeight()
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                provider = ImageProvider(mascot),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight(),
            )
            Spacer(GlanceModifier.height(4.dp))
            Text(
                caption,
                maxLines = 1,
                style = TextStyle(color = ColorProvider(Ink), fontSize = textSize.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
                modifier = GlanceModifier.fillMaxWidth(),
            )
        }
    }
}
