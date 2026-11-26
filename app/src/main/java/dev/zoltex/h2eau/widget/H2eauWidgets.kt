package dev.zoltex.h2eau.widget

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import dev.zoltex.h2eau.MainActivity
import dev.zoltex.h2eau.R
import dev.zoltex.h2eau.container
import dev.zoltex.h2eau.data.repository.TodaySnapshot
import dev.zoltex.h2eau.domain.formatMl
import dev.zoltex.h2eau.notif.QuickAdd
import dev.zoltex.h2eau.notif.builder.MascotBitmap
import dev.zoltex.h2eau.ui.pixel.MascotLook

private val Black = Color(0xFF000000)
private val White = Color(0xFFFFFFFF)
private val Accent = Color(0xFF6EC1FF)
private val Grey = Color(0xFF8A8A8A)
private val Card = Color(0xFF1A1A1A)

abstract class H2eauWidget(private val large: Boolean) : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = context.container.repository.snapshot()
        val mascot = MascotBitmap.render(MascotLook.forMood(snapshot.inventory.equipped, snapshot.mood), 192, background = false)
        val meta = context.getString(R.string.widget_meta, snapshot.percent, snapshot.streak)
        val labels = snapshot.settings.containers.take(2).map { context.getString(R.string.notif_action_add, formatMl(it)) }
        provideContent {
            WidgetContent(large, snapshot, mascot, meta, labels)
        }
    }
}

class SmallWidget : H2eauWidget(large = false)

class LargeWidget : H2eauWidget(large = true)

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

class AddIntakeCallback : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val volume = parameters[VolumeKey] ?: return
        QuickAdd.record(context, volume)
    }

    companion object {
        val VolumeKey = ActionParameters.Key<Int>("volume")
    }
}

@Composable
private fun WidgetContent(large: Boolean, snapshot: TodaySnapshot, mascot: Bitmap, meta: String, labels: List<String>) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(Black)
            .cornerRadius(18.dp)
            .padding(12.dp)
            .clickable(actionStartActivity<MainActivity>()),
    ) {
        if (large) {
            Row(modifier = GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                Image(ImageProvider(mascot), contentDescription = null, modifier = GlanceModifier.size(84.dp))
                Spacer(GlanceModifier.width(10.dp))
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Remaining(snapshot, 30)
                    Text(meta, style = TextStyle(color = ColorProvider(Grey), fontSize = 12.sp))
                    Spacer(GlanceModifier.height(8.dp))
                    Row(modifier = GlanceModifier.fillMaxWidth()) {
                        AddButton(labels[0], snapshot.settings.containers[0], Accent, Black)
                        Spacer(GlanceModifier.width(8.dp))
                        AddButton(labels[1], snapshot.settings.containers[1], Card, White)
                    }
                }
            }
        } else {
            Column(modifier = GlanceModifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalAlignment = Alignment.CenterVertically) {
                Image(ImageProvider(mascot), contentDescription = null, modifier = GlanceModifier.size(64.dp))
                Remaining(snapshot, 24)
            }
        }
    }
}

@Composable
private fun Remaining(snapshot: TodaySnapshot, size: Int) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(formatMl(snapshot.remainingMl), style = TextStyle(color = ColorProvider(White), fontSize = size.sp, fontWeight = FontWeight.Bold))
        Text(" ml", style = TextStyle(color = ColorProvider(Grey), fontSize = 12.sp))
    }
}

@Composable
private fun AddButton(label: String, volume: Int, background: Color, content: Color) {
    Box(
        modifier = GlanceModifier
            .height(36.dp)
            .width(76.dp)
            .background(background)
            .cornerRadius(14.dp)
            .clickable(actionRunCallback<AddIntakeCallback>(actionParametersOf(AddIntakeCallback.VolumeKey to volume))),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = TextStyle(color = ColorProvider(content), fontSize = 13.sp, fontWeight = FontWeight.Bold))
    }
}
