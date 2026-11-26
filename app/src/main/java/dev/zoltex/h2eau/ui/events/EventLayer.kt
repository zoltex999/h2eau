package dev.zoltex.h2eau.ui.events

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.zoltex.h2eau.R
import dev.zoltex.h2eau.data.repository.AppEvent
import dev.zoltex.h2eau.data.repository.OpenedChest
import dev.zoltex.h2eau.data.repository.TodaySnapshot
import dev.zoltex.h2eau.domain.economy.ChestKind
import dev.zoltex.h2eau.domain.economy.SkinId
import dev.zoltex.h2eau.domain.mascotstate.MascotMood
import dev.zoltex.h2eau.ui.components.AccentButton
import dev.zoltex.h2eau.ui.components.card
import dev.zoltex.h2eau.ui.components.rememberHaptics
import dev.zoltex.h2eau.ui.pixel.Chest
import dev.zoltex.h2eau.ui.pixel.ChestState
import dev.zoltex.h2eau.ui.pixel.Confetti
import dev.zoltex.h2eau.ui.pixel.Face
import dev.zoltex.h2eau.ui.pixel.Mascot
import dev.zoltex.h2eau.ui.pixel.MascotLook
import dev.zoltex.h2eau.ui.pixel.MascotStatic
import dev.zoltex.h2eau.ui.pixel.PixelGrid
import dev.zoltex.h2eau.ui.pixel.PixelSprites
import dev.zoltex.h2eau.ui.pixel.Reaction
import dev.zoltex.h2eau.ui.pixel.ReactionKind
import dev.zoltex.h2eau.ui.theme.H2Colors
import dev.zoltex.h2eau.ui.theme.H2Motion
import dev.zoltex.h2eau.ui.theme.H2Type
import kotlinx.coroutines.delay

private const val GOAL_SETTLE_MILLIS = 1_400L

@Composable
fun EventLayer(
    event: AppEvent?,
    chest: OpenedChest?,
    today: TodaySnapshot?,
    onDismissEvent: (AppEvent) -> Unit,
    onCloseChest: () -> Unit,
) {
    val skin = today?.inventory?.equipped ?: SkinId.CLASSIC
    when {
        chest != null -> key(chest) { ChestEvent(chest, onCloseChest) }
        event != null -> key(event.encode()) {
            var visible by remember { mutableStateOf(event !is AppEvent.GoalReached) }
            LaunchedEffect(Unit) {
                if (!visible) {
                    delay(GOAL_SETTLE_MILLIS)
                    visible = true
                }
            }
            if (visible) StandardEvent(event, skin) { onDismissEvent(event) }
        }
    }
}

@Composable
private fun EventFrame(onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val haptics = rememberHaptics()
    val enter = remember { Animatable(0f) }
    val trigger = remember { System.nanoTime() }
    LaunchedEffect(Unit) {
        haptics.strong()
        enter.animateTo(1f, tween(H2Motion.ENTER, easing = FastOutSlowInEasing))
    }
    BackHandler(onBack = onBack)
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = enter.value }
            .background(H2Colors.Black)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(24.dp)
                .graphicsLayer {
                    val scale = 0.92f + 0.08f * enter.value
                    scaleX = scale
                    scaleY = scale
                    translationY = (1f - enter.value) * 40f
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            content()
        }
        Confetti(trigger, Modifier.fillMaxSize())
    }
}

@Composable
private fun StandardEvent(event: AppEvent, skin: SkinId, onDismiss: () -> Unit) {
    EventFrame(onBack = onDismiss) {
        Spacer(Modifier.weight(1f))
        when (event) {
            is AppEvent.GoalReached -> {
                Mascot(skin, MascotMood.DONE, Modifier.size(200.dp), reaction = remember { Reaction(ReactionKind.GOAL, System.nanoTime()) })
                Title(stringResource(R.string.event_goal_title))
                Body(stringResource(R.string.event_goal_body, pluralStringResource(R.plurals.days, event.streak, event.streak)))
            }
            is AppEvent.Milestone -> {
                Mascot(skin, MascotMood.DONE, Modifier.size(180.dp), reaction = remember { Reaction(ReactionKind.GOAL, System.nanoTime()) })
                Title(stringResource(R.string.event_milestone_title, event.days))
                Body(stringResource(R.string.event_milestone_body))
            }
            is AppEvent.FreezeSaved -> {
                PixelGrid(PixelSprites.ICE, Modifier.size(150.dp))
                Spacer(Modifier.height(16.dp))
                Title(stringResource(R.string.event_freeze_title))
                Body(stringResource(R.string.event_freeze_body, pluralStringResource(R.plurals.days, event.streak, event.streak)))
            }
            is AppEvent.StreakLost -> {
                val counter = remember { Animatable(event.previous.toFloat()) }
                LaunchedEffect(Unit) {
                    delay(500)
                    counter.animateTo(0f, tween(1200, easing = FastOutSlowInEasing))
                }
                Mascot(skin, MascotMood.MELTING, Modifier.size(180.dp))
                Text(counter.value.toInt().toString(), style = H2Type.Hero.copy(fontSize = 92.sp, lineHeight = 92.sp, color = H2Colors.Accent))
                Title(stringResource(R.string.event_lost_title))
                Body(stringResource(R.string.event_lost_body, pluralStringResource(R.plurals.days, event.previous, event.previous)))
            }
        }
        Spacer(Modifier.weight(1f))
        AccentButton(stringResource(R.string.continue_label), Modifier.fillMaxWidth(), onClick = onDismiss)
    }
}

@Composable
private fun Title(text: String) {
    Spacer(Modifier.height(12.dp))
    Text(text, style = H2Type.Title.copy(fontSize = 40.sp, lineHeight = 44.sp, color = H2Colors.Accent), textAlign = TextAlign.Center)
}

@Composable
private fun Body(text: String) {
    Spacer(Modifier.height(12.dp))
    Text(text, style = H2Type.Body.copy(color = H2Colors.Grey), textAlign = TextAlign.Center)
}

private fun ChestKind.days(): Int = skin?.streakDays ?: 7

@Composable
private fun ChestEvent(opened: OpenedChest, onClose: () -> Unit) {
    val haptics = rememberHaptics()
    val names = stringArrayResource(R.array.skin_names)
    val rarities = stringArrayResource(R.array.rarity_names)
    var open by remember { mutableStateOf(false) }
    var revealed by remember { mutableIntStateOf(0) }
    val shake = remember { Animatable(0f) }
    val rewards = 1 + if (opened.reward.skin != null) 1 else 0

    LaunchedEffect(Unit) {
        delay(H2Motion.ENTER.toLong())
        repeat(7) {
            shake.animateTo(1f, tween(45))
            shake.animateTo(-1f, tween(45))
        }
        shake.animateTo(0f, tween(45))
        haptics.strong()
        open = true
        repeat(rewards) {
            delay(450)
            haptics.confirm()
            revealed++
        }
    }

    EventFrame(onBack = { if (revealed >= rewards) onClose() }) {
        Text(stringResource(R.string.event_chest_label, opened.kind.days()), style = H2Type.Label)
        Spacer(Modifier.height(8.dp))
        Text(
            if (open) stringResource(R.string.event_chest_open) else stringResource(R.string.event_chest_closed),
            style = H2Type.Title.copy(fontSize = 44.sp, lineHeight = 48.sp, color = H2Colors.Accent),
        )
        Chest(
            state = if (open) ChestState.OPEN else ChestState.READY,
            shake = shake.value,
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp),
        )
        Spacer(Modifier.height(8.dp))
        AnimatedVisibility(revealed >= 1, enter = fadeIn(tween(H2Motion.NORMAL)) + slideInVertically(tween(H2Motion.NORMAL)) { it / 2 }) {
            RewardRow(icon = { PixelGrid(PixelSprites.GEM, Modifier.size(28.dp)) }, title = "+${opened.reward.gems}", subtitle = stringResource(R.string.event_gems))
        }
        val skin = opened.reward.skin
        if (skin != null) {
            Spacer(Modifier.height(10.dp))
            AnimatedVisibility(revealed >= 2, enter = fadeIn(tween(H2Motion.NORMAL)) + slideInVertically(tween(H2Motion.NORMAL)) { it / 2 }) {
                RewardRow(
                    icon = { MascotStatic(MascotLook(skin, Face.HAPPY), Modifier.size(36.dp)) },
                    title = names[skin.ordinal],
                    subtitle = stringResource(R.string.event_skin_new, rarities[skin.rarity.ordinal]),
                )
            }
        }
        Spacer(Modifier.weight(1f))
        AnimatedVisibility(revealed >= rewards, enter = fadeIn(tween(H2Motion.NORMAL)) + slideInVertically(tween(H2Motion.NORMAL)) { it }) {
            AccentButton(stringResource(R.string.claim), Modifier.fillMaxWidth()) {
                haptics.confirm()
                onClose()
            }
        }
    }
}

@Composable
private fun RewardRow(icon: @Composable () -> Unit, title: String, subtitle: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .card(radius = 16.dp)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon()
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, style = H2Type.Title)
            Text(subtitle, style = H2Type.Small)
        }
    }
}
