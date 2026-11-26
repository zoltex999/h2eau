package dev.zoltex.h2eau.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import dev.zoltex.h2eau.R
import dev.zoltex.h2eau.data.repository.TodaySnapshot
import dev.zoltex.h2eau.domain.DrinkType
import dev.zoltex.h2eau.domain.formatMl
import dev.zoltex.h2eau.ui.MainViewModel
import dev.zoltex.h2eau.ui.components.AccentButton
import dev.zoltex.h2eau.ui.components.NumberField
import dev.zoltex.h2eau.ui.components.TopBar
import dev.zoltex.h2eau.ui.components.card
import dev.zoltex.h2eau.ui.components.pressable
import dev.zoltex.h2eau.ui.components.rememberHaptics
import dev.zoltex.h2eau.ui.pixel.Mascot
import dev.zoltex.h2eau.ui.pixel.Reaction
import dev.zoltex.h2eau.ui.theme.H2Colors
import dev.zoltex.h2eau.ui.theme.H2Type
import dev.zoltex.h2eau.ui.theme.LocalReduceMotion
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

private val TIME = DateTimeFormatter.ofPattern("HH:mm")

@Composable
fun DayScreen(viewModel: MainViewModel, today: TodaySnapshot?, reaction: Reaction?) {
    val snapshot = today ?: return
    val context = LocalContext.current
    var notificationsAllowed by remember { mutableStateOf(SystemSettings.notificationsAllowed(context)) }
    var freeSheet by remember { mutableStateOf(false) }
    var typeSheetVolume by remember { mutableStateOf<Int?>(null) }
    LifecycleResumeEffect(Unit) {
        notificationsAllowed = SystemSettings.notificationsAllowed(context)
        onPauseOrDispose { }
    }

    Column(Modifier.fillMaxSize()) {
        TopBar(snapshot.streak, snapshot.wallet.gems)
        if (!notificationsAllowed && snapshot.settings.notificationsEnabled) {
            NotificationBanner { SystemSettings.openNotificationSettings(context) }
        }
        Row(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            Tank(snapshot, reaction, Modifier.fillMaxHeight())
            Spacer(Modifier.width(8.dp))
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.Bottom,
            ) {
                InfoPanel(snapshot)
            }
        }
        DrinkButtons(
            containers = snapshot.settings.containers,
            onAdd = { viewModel.add(it, DrinkType.WATER) },
            onLongPress = { typeSheetVolume = it },
            onFree = { freeSheet = true },
        )
    }

    if (freeSheet) {
        DrinkSheet(fixedVolume = null, onDismiss = { freeSheet = false }) { volume, type ->
            freeSheet = false
            viewModel.add(volume, type)
        }
    }
    typeSheetVolume?.let { volume ->
        DrinkSheet(fixedVolume = volume, onDismiss = { typeSheetVolume = null }) { chosen, type ->
            typeSheetVolume = null
            viewModel.add(chosen, type)
        }
    }
}

@Composable
private fun NotificationBanner(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .card(radius = 16.dp, border = H2Colors.BorderStrong)
            .padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.day_banner_notifications),
            style = H2Type.Small.copy(color = H2Colors.White),
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 12.dp),
        )
        Box(
            modifier = Modifier
                .heightIn(min = 44.dp)
                .pressable(onClick = onClick)
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(stringResource(R.string.day_banner_action), style = H2Type.BodyStrong.copy(color = H2Colors.Accent))
        }
    }
}

@Composable
private fun InfoPanel(snapshot: TodaySnapshot) {
    val next = snapshot.nextReminderAt
        ?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDateTime() }
        ?.takeIf { it.toLocalDate() == snapshot.date && !snapshot.reached }
    Text(stringResource(R.string.day_left_label), style = H2Type.Label)
    Spacer(Modifier.height(6.dp))
    Row(verticalAlignment = Alignment.Bottom) {
        BasicText(
            text = formatMl(snapshot.remainingMl),
            style = H2Type.Hero,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 28.sp, maxFontSize = 58.sp),
            modifier = Modifier.weight(1f, fill = false),
        )
        Text(stringResource(R.string.unit_ml), style = H2Type.Body.copy(color = H2Colors.Grey), modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
    }
    Spacer(Modifier.height(10.dp))
    Text(stringResource(R.string.day_drunk_of, formatMl(snapshot.drunkMl), formatMl(snapshot.goal.totalMl)), style = H2Type.Body)
    Spacer(Modifier.height(4.dp))
    val percent = stringResource(R.string.day_percent, snapshot.percent)
    val reminder = next?.let { stringResource(R.string.day_next_reminder, it.format(TIME)) } ?: stringResource(R.string.day_no_reminder)
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(color = H2Colors.Accent)) { append(percent) }
            append(reminder)
        },
        style = H2Type.Small.copy(color = H2Colors.White),
    )
    Spacer(Modifier.height(22.dp))
    val goal = snapshot.goal
    Text(stringResource(if (goal.forced) R.string.day_goal_forced else R.string.day_goal_title), style = H2Type.Small)
    if (!goal.forced) {
        val parts = buildList {
            add(stringResource(R.string.day_goal_weight, snapshot.settings.weightKg))
            if (goal.sportMl > 0) add(stringResource(R.string.day_goal_sport, snapshot.settings.sportOn(snapshot.date)))
            if (goal.heatMl > 0) add(stringResource(R.string.day_goal_hot))
        }
        Text(parts.joinToString(" · "), style = H2Type.Small.copy(color = H2Colors.GreyDim))
    }
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun Tank(snapshot: TodaySnapshot, reaction: Reaction?, modifier: Modifier) {
    val reduceMotion = LocalReduceMotion.current
    val level by animateFloatAsState(snapshot.waterLevel, spring(dampingRatio = 0.55f, stiffness = 120f), label = "level")
    val wave by rememberInfiniteTransition(label = "wave").animateFloat(
        initialValue = 0f,
        targetValue = if (reduceMotion) 0f else 1f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing)),
        label = "phase",
    )
    val density = LocalDensity.current
    val tankWidth = 120.dp
    BoxWithConstraints(modifier) {
        val height = maxHeight
        Row(Modifier.fillMaxHeight()) {
            Box(
                Modifier
                    .width(tankWidth)
                    .fillMaxHeight()
                    .card(radius = 18.dp),
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val cell = 4.dp.toPx().roundToInt().toFloat()
                    val surface = size.height * (1f - level)
                    val columns = (size.width / cell).toInt() + 1
                    for (column in 0 until columns) {
                        val lift = (sin((wave * 2 * PI + column * 0.55).toFloat()) * 1.2f).roundToInt()
                        val top = ((surface / cell).roundToInt() - lift) * cell
                        if (level <= 0.001f) continue
                        drawRect(H2Colors.Accent, Offset(column * cell, top), Size(cell, size.height - top))
                        drawRect(H2Colors.AccentLight, Offset(column * cell, top), Size(cell, cell))
                    }
                }
                val mascotHeight = 100.dp
                val surfaceDp = height * (1f - level)
                val maxTop = height - mascotHeight * 0.98f
                val top = (surfaceDp - mascotHeight * 0.8f).coerceIn(0.dp, maxTop)
                Mascot(
                    skin = snapshot.inventory.equipped,
                    mood = snapshot.mood,
                    reaction = reaction,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset { IntOffset(0, with(density) { top.roundToPx() }) }
                        .size(width = tankWidth - 8.dp, height = mascotHeight),
                )
            }
            Graduations(snapshot, level, height)
        }
    }
}

@Composable
private fun Graduations(snapshot: TodaySnapshot, level: Float, height: Dp) {
    val density = LocalDensity.current
    Box(
        Modifier
            .width(48.dp)
            .fillMaxHeight()
            .padding(start = 6.dp),
    ) {
        Text(formatMl(snapshot.goal.totalMl), style = H2Type.Mono, modifier = Modifier.align(Alignment.TopStart))
        Text("0", style = H2Type.Mono, modifier = Modifier.align(Alignment.BottomStart))
        val y = (height * (1f - level) - 8.dp).coerceIn(18.dp, height - 34.dp)
        if (level in 0.04f..0.96f) {
            Text(
                formatMl(snapshot.remainingMl),
                style = H2Type.Mono.copy(color = H2Colors.Accent),
                modifier = Modifier.offset { IntOffset(0, with(density) { y.roundToPx() }) },
            )
        }
    }
}

@Composable
private fun DrinkButtons(containers: List<Int>, onAdd: (Int) -> Unit, onLongPress: (Int) -> Unit, onFree: () -> Unit) {
    val names = stringArrayResource(R.array.container_names)
    val haptics = rememberHaptics()
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        containers.forEachIndexed { index, volume ->
            val primary = index == 0
            DrinkButton(
                title = "+${formatMl(volume)}",
                subtitle = names[index],
                fill = if (primary) H2Colors.Accent else H2Colors.Fill,
                content = if (primary) H2Colors.Black else H2Colors.White,
                onClick = { onAdd(volume) },
                onLongClick = {
                    haptics.strong()
                    onLongPress(volume)
                },
            )
        }
        DrinkButton("+", stringResource(R.string.day_free), H2Colors.Black, H2Colors.White, onFree, null, bordered = true)
    }
}

@Composable
private fun RowScope.DrinkButton(
    title: String,
    subtitle: String,
    fill: Color,
    content: Color,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    bordered: Boolean = false,
) {
    Column(
        modifier = Modifier
            .weight(1f)
            .height(74.dp)
            .card(radius = 14.dp, border = if (bordered) H2Colors.Border else Color.Transparent, fill = fill)
            .pressable(onLongClick = onLongClick, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        BasicText(
            title,
            style = H2Type.Number.copy(color = content),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = 18.sp),
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Spacer(Modifier.height(4.dp))
        Text(subtitle, style = H2Type.Label.copy(fontSize = 9.sp, letterSpacing = 0.8.sp, color = content.copy(alpha = 0.75f)), maxLines = 1)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun DrinkSheet(fixedVolume: Int?, onDismiss: () -> Unit, onConfirm: (Int, DrinkType) -> Unit) {
    val sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))
    val slider = remember { SliderState((fixedVolume ?: 250).toFloat(), 0, 50f..1000f) }
    val names = stringArrayResource(R.array.drink_names)
    var volume by remember { mutableIntStateOf(fixedVolume ?: 250) }
    var text by remember { mutableStateOf((fixedVolume ?: 250).toString()) }
    var type by remember { mutableStateOf(DrinkType.WATER) }
    val haptics = rememberHaptics()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = H2Colors.Black,
        contentColor = H2Colors.White,
        scrimColor = H2Colors.Black.copy(alpha = 0.7f),
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(H2Colors.BorderStrong),
            )
        },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            if (fixedVolume == null) {
                Text(stringResource(R.string.sheet_free_title), style = H2Type.Title)
                Spacer(Modifier.height(16.dp))
                NumberField(
                    value = text,
                    onValueChange = {
                        text = it
                        it.toIntOrNull()?.let { value ->
                            volume = value
                            slider.value = value.coerceIn(50, 1000).toFloat()
                        }
                    },
                    suffix = stringResource(R.string.unit_ml),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Slider(
                    state = slider,
                    onValueChange = {
                        val stepped = (it / 10f).roundToInt() * 10
                        if (stepped != volume) haptics.light()
                        slider.value = stepped.toFloat()
                        volume = stepped
                        text = stepped.toString()
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = H2Colors.White,
                        activeTrackColor = H2Colors.Accent,
                        inactiveTrackColor = H2Colors.Fill,
                        activeTickColor = Color.Transparent,
                        inactiveTickColor = Color.Transparent,
                    ),
                )
            } else {
                Text(stringResource(R.string.sheet_long_title, formatMl(fixedVolume)), style = H2Type.Title)
            }
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.sheet_type_title), style = H2Type.Label)
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DrinkType.entries.forEach { drink ->
                    val selected = drink == type
                    Box(
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .card(radius = 14.dp, border = if (selected) H2Colors.Accent else H2Colors.Border, fill = if (selected) H2Colors.Accent else H2Colors.Black)
                            .pressable {
                                haptics.light()
                                type = drink
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(names[drink.ordinal], style = H2Type.BodyStrong.copy(color = if (selected) H2Colors.Black else H2Colors.White))
                    }
                }
            }
            if (type.percent < 100) {
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.sheet_effective, type.percent), style = H2Type.Small)
            }
            Spacer(Modifier.height(20.dp))
            AccentButton(stringResource(R.string.sheet_add), Modifier.fillMaxWidth()) {
                onConfirm(text.toIntOrNull() ?: 0, type)
            }
        }
    }
}
