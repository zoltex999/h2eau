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
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import dev.zoltex.h2eau.MainActivity
import dev.zoltex.h2eau.R
import dev.zoltex.h2eau.container
import dev.zoltex.h2eau.data.repository.TodaySnapshot
import dev.zoltex.h2eau.domain.formatMl
import dev.zoltex.h2eau.domain.mascotstate.Emote
import dev.zoltex.h2eau.domain.mascotstate.MascotEmotes
import dev.zoltex.h2eau.domain.mascotstate.MascotMood
import dev.zoltex.h2eau.notif.QuickAdd
import dev.zoltex.h2eau.ui.pixel.MascotLook

private val Water = Color(0xFF6EC1FF)
private val Ink = Color(0xFF000000)
private val InkSoft = Color(0xB3000000)
private val White = Color(0xFFFFFFFF)
private val Track = Color(0x80FFFFFF)

private data class WidgetState(
    val streak: Int,
    val percent: String,
    val progress: Float,
    val remaining: String,
    val reached: Boolean,
    val message: String,
    val countdown: String?,
    val containers: List<Int>,
    val art: Bitmap,
    val flame: Bitmap,
)

private fun loadState(context: Context, snapshot: TodaySnapshot): WidgetState {
    val minute = snapshot.now.hour * 60 + snapshot.now.minute
    val emote = MascotEmotes.emote(snapshot.mood, snapshot.settings.window, minute)
    val message = context.getString(
        when {
            emote == Emote.SLEEP -> R.string.widget_msg_sleep
            snapshot.mood == MascotMood.DONE -> R.string.widget_msg_done
            snapshot.mood == MascotMood.TIRED -> R.string.widget_msg_tired
            snapshot.mood == MascotMood.CRACKED -> R.string.widget_msg_cracked
            snapshot.mood == MascotMood.MELTING -> R.string.widget_msg_melting
            else -> R.string.widget_msg_ok
        },
    )
    val countdown = MascotEmotes.minutesBeforeMidnight(minute, snapshot.streak, snapshot.reached)?.let { left ->
        val duration = if (left >= 60) context.getString(R.string.widget_hours, left / 60, left % 60)
        else context.getString(R.string.widget_minutes, left)
        context.getString(R.string.widget_countdown, duration)
    }
    return WidgetState(
        streak = snapshot.streak,
        percent = context.getString(R.string.widget_percent, snapshot.percent),
        progress = snapshot.percent / 100f,
        remaining = formatMl(snapshot.remainingMl),
        reached = snapshot.reached,
        message = message,
        countdown = countdown,
        containers = snapshot.settings.containers,
        art = WidgetArt.mascot(MascotLook.forMood(snapshot.inventory.equipped, snapshot.mood), emote, MascotEmotes.hasFlame(snapshot.streak)),
        flame = WidgetArt.flame(lit = snapshot.reached),
    )
}

abstract class H2eauWidget(private val large: Boolean) : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val state = loadState(context, context.container.repository.snapshot())
        val leftLabel = context.getString(R.string.widget_left)
        val doneLabel = context.getString(R.string.widget_done)
        provideContent {
            if (large) LargeContent(state, leftLabel, doneLabel) else SmallContent(state, leftLabel, doneLabel)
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

private fun frame() = GlanceModifier
    .fillMaxSize()
    .background(Water)
    .cornerRadius(24.dp)
    .clickable(actionStartActivity<MainActivity>())

@Composable
private fun SmallContent(state: WidgetState, leftLabel: String, doneLabel: String) {
    Column(modifier = frame().padding(10.dp)) {
        Header(state)
        Image(
            provider = ImageProvider(state.art),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = GlanceModifier
                .fillMaxWidth()
                .defaultWeight()
                .padding(vertical = 4.dp),
        )
        Text(
            if (state.reached) doneLabel else "${state.remaining} $leftLabel",
            maxLines = 1,
            style = TextStyle(color = ColorProvider(Ink), fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
            modifier = GlanceModifier.fillMaxWidth(),
        )
        state.countdown?.let {
            Text(
                it,
                maxLines = 1,
                style = TextStyle(color = ColorProvider(InkSoft), fontSize = 11.sp, textAlign = TextAlign.Center),
                modifier = GlanceModifier.fillMaxWidth(),
            )
        }
        Spacer(GlanceModifier.height(6.dp))
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            AddButton(state.containers[0], primary = true)
            Spacer(GlanceModifier.width(6.dp))
            AddButton(state.containers[1], primary = false)
        }
    }
}

@Composable
private fun LargeContent(state: WidgetState, leftLabel: String, doneLabel: String) {
    Row(modifier = frame().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Image(
            provider = ImageProvider(state.art),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = GlanceModifier
                .width(128.dp)
                .fillMaxHeight(),
        )
        Spacer(GlanceModifier.width(12.dp))
        Column(modifier = GlanceModifier.defaultWeight().fillMaxHeight()) {
            Header(state)
            if (state.reached) {
                Text(doneLabel, maxLines = 1, style = TextStyle(color = ColorProvider(Ink), fontSize = 22.sp, fontWeight = FontWeight.Bold))
            } else {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(state.remaining, maxLines = 1, style = TextStyle(color = ColorProvider(Ink), fontSize = 26.sp, fontWeight = FontWeight.Bold))
                    Text(" $leftLabel", maxLines = 1, style = TextStyle(color = ColorProvider(InkSoft), fontSize = 12.sp))
                }
            }
            Text(
                state.countdown ?: state.message,
                maxLines = 2,
                style = TextStyle(color = ColorProvider(InkSoft), fontSize = 12.sp, fontWeight = if (state.countdown != null) FontWeight.Bold else FontWeight.Normal),
            )
            Spacer(GlanceModifier.height(6.dp))
            LinearProgressIndicator(
                progress = state.progress,
                color = ColorProvider(Ink),
                backgroundColor = ColorProvider(Track),
                modifier = GlanceModifier.fillMaxWidth().height(6.dp).cornerRadius(3.dp),
            )
            Spacer(GlanceModifier.defaultWeight())
            Row(modifier = GlanceModifier.fillMaxWidth()) {
                state.containers.forEachIndexed { index, volume ->
                    if (index > 0) Spacer(GlanceModifier.width(6.dp))
                    AddButton(volume, primary = index == 0)
                }
            }
        }
    }
}

@Composable
private fun Header(state: WidgetState) {
    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Image(ImageProvider(state.flame), contentDescription = null, modifier = GlanceModifier.size(width = 14.dp, height = 16.dp))
        Spacer(GlanceModifier.width(4.dp))
        Text(state.streak.toString(), style = TextStyle(color = ColorProvider(Ink), fontSize = 15.sp, fontWeight = FontWeight.Bold))
        Spacer(GlanceModifier.defaultWeight())
        Text(state.percent, style = TextStyle(color = ColorProvider(Ink), fontSize = 13.sp, fontWeight = FontWeight.Bold))
    }
}

@Composable
private fun RowScope.AddButton(volume: Int, primary: Boolean) {
    Box(
        modifier = GlanceModifier
            .defaultWeight()
            .height(34.dp)
            .background(if (primary) Ink else White)
            .cornerRadius(14.dp)
            .clickable(actionRunCallback<AddIntakeCallback>(actionParametersOf(AddIntakeCallback.VolumeKey to volume))),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "+${formatMl(volume)}",
            maxLines = 1,
            style = TextStyle(color = ColorProvider(if (primary) White else Ink), fontSize = 13.sp, fontWeight = FontWeight.Bold),
        )
    }
}
