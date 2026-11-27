package dev.zoltex.h2eau.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.zoltex.h2eau.R
import dev.zoltex.h2eau.data.repository.DayRecord
import dev.zoltex.h2eau.data.repository.TodaySnapshot
import dev.zoltex.h2eau.domain.Intake
import dev.zoltex.h2eau.domain.formatMl
import dev.zoltex.h2eau.domain.stats.WeekComparison
import dev.zoltex.h2eau.domain.streak.StreakEngine
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import dev.zoltex.h2eau.ui.MainViewModel
import dev.zoltex.h2eau.ui.components.AccentButton
import dev.zoltex.h2eau.ui.components.H2Dialog
import dev.zoltex.h2eau.ui.components.NumberField
import dev.zoltex.h2eau.ui.components.Segmented
import dev.zoltex.h2eau.ui.components.Stepper
import dev.zoltex.h2eau.ui.components.TopBar
import dev.zoltex.h2eau.ui.components.card
import dev.zoltex.h2eau.ui.components.dashedBorder
import dev.zoltex.h2eau.ui.components.pressable
import dev.zoltex.h2eau.ui.components.rememberHaptics
import dev.zoltex.h2eau.ui.pixel.PixelGrid
import dev.zoltex.h2eau.ui.pixel.PixelSprites
import dev.zoltex.h2eau.ui.theme.H2Colors
import dev.zoltex.h2eau.ui.theme.H2Type
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private enum class DayStatus { REACHED, TODAY, FROZEN, MISSED, FUTURE }

private val TIME = DateTimeFormatter.ofPattern("HH:mm")

private fun status(day: LocalDate, snapshot: TodaySnapshot, records: Map<LocalDate, DayRecord>): DayStatus = when {
    day == snapshot.date -> if (snapshot.reached) DayStatus.REACHED else DayStatus.TODAY
    day.isAfter(snapshot.date) -> DayStatus.FUTURE
    records[day]?.reached == true -> DayStatus.REACHED
    records[day]?.freezeUsed == true -> DayStatus.FROZEN
    else -> DayStatus.MISSED
}

@Composable
fun StreakScreen(viewModel: MainViewModel, today: TodaySnapshot?) {
    val snapshot = today ?: return
    val date = snapshot.date
    val monthStart = date.withDayOfMonth(1)
    val weekStart = date.with(DayOfWeek.MONDAY)
    val from = minOf(monthStart, weekStart)
    val records by remember(from, date) { viewModel.records(from, date) }.collectAsStateWithLifecycle(emptyList())
    val byDate = records.associateBy { it.date }
    val next = StreakEngine.nextMilestone(snapshot.streak)
    val initials = stringArrayResource(R.array.weekday_initials)

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        TopBar(snapshot.streak, snapshot.wallet.gems)
        Row(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                snapshot.streak.toString(),
                style = H2Type.Hero.copy(fontSize = 92.sp, lineHeight = 92.sp, color = H2Colors.Accent),
            )
            Spacer(Modifier.width(16.dp))
            Column {
                Text(stringResource(R.string.streak_days_label), style = H2Type.Number)
                Spacer(Modifier.height(6.dp))
                if (next != null) {
                    val chest = next % StreakEngine.CHEST_DAYS == 0 || next == 30 || next == 100
                    Text(
                        buildAnnotatedString {
                            append(stringResource(R.string.streak_next_prefix))
                            withStyle(SpanStyle(color = H2Colors.Accent)) { append(stringResource(R.string.streak_days_short, next)) }
                            if (chest) withStyle(SpanStyle(color = H2Colors.Accent)) { append(stringResource(R.string.streak_next_chest)) }
                        },
                        style = H2Type.Small,
                    )
                } else {
                    Text(stringResource(R.string.streak_all_caps), style = H2Type.Small)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier
                .padding(horizontal = 20.dp)
                .fillMaxWidth()
                .card()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            (0 until 7).forEach { offset ->
                val day = weekStart.plusDays(offset.toLong())
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(initials[offset], style = H2Type.Small)
                    Spacer(Modifier.height(8.dp))
                    WeekCell(status(day, snapshot, byDate))
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Column(
            Modifier
                .padding(horizontal = 20.dp)
                .fillMaxWidth()
                .card()
                .padding(14.dp),
        ) {
            val locale = Locale.forLanguageTag(stringResource(R.string.app_locale))
            Text(date.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale)).replaceFirstChar { it.titlecase(locale) }, style = H2Type.BodyStrong)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth()) {
                initials.forEach { Text(it, style = H2Type.Small, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)) }
            }
            Spacer(Modifier.height(6.dp))
            val leading = monthStart.dayOfWeek.value - 1
            val cells = leading + date.lengthOfMonth()
            (0 until (cells + 6) / 7).forEach { week ->
                Row(Modifier.fillMaxWidth()) {
                    (0 until 7).forEach { column ->
                        val index = week * 7 + column - leading
                        Box(
                            Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .padding(3.dp),
                        ) {
                            if (index in 0 until date.lengthOfMonth()) {
                                val day = monthStart.plusDays(index.toLong())
                                MonthCell(day.dayOfMonth, status(day, snapshot, byDate))
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.padding(horizontal = 20.dp)) {
            Text(stringResource(R.string.streak_best, maxOf(snapshot.wallet.bestStreak, snapshot.streak)), style = H2Type.BodyStrong, modifier = Modifier.weight(1f))
            Text(stringResource(R.string.streak_freezes, snapshot.wallet.freezes), style = H2Type.Small)
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun WeekCell(status: DayStatus) {
    val base = Modifier.size(36.dp)
    when (status) {
        DayStatus.REACHED -> Box(base.card(radius = 10.dp, border = H2Colors.Accent), contentAlignment = Alignment.Center) {
            PixelGrid(PixelSprites.DROP, Modifier.size(18.dp))
        }
        DayStatus.FROZEN -> Box(base.card(radius = 10.dp, border = H2Colors.AccentLight), contentAlignment = Alignment.Center) {
            PixelGrid(PixelSprites.ICE, Modifier.size(22.dp))
        }
        DayStatus.TODAY -> Box(base.dashedBorder(H2Colors.Accent, 10.dp))
        DayStatus.MISSED -> Box(base.card(radius = 10.dp, border = H2Colors.Border))
        DayStatus.FUTURE -> Box(base.card(radius = 10.dp, border = H2Colors.BorderSoft))
    }
}

@Composable
private fun MonthCell(day: Int, status: DayStatus) {
    val modifier = Modifier.fillMaxSize()
    val (box, color) = when (status) {
        DayStatus.REACHED -> modifier.clip(RoundedCornerShape(8.dp)).background(H2Colors.Accent) to H2Colors.Black
        DayStatus.FROZEN -> modifier.clip(RoundedCornerShape(8.dp)).background(H2Colors.AccentLight) to H2Colors.Black
        DayStatus.TODAY -> modifier.dashedBorder(H2Colors.Accent, 8.dp) to H2Colors.White
        DayStatus.MISSED -> modifier to H2Colors.GreyDim
        DayStatus.FUTURE -> modifier to H2Colors.LockedDetail
    }
    Box(box, contentAlignment = Alignment.Center) {
        Text(day.toString(), style = H2Type.Small.copy(color = color))
    }
}

@Composable
fun StatsScreen(viewModel: MainViewModel, today: TodaySnapshot?) {
    val snapshot = today ?: return
    var mode by rememberSaveable { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf<Intake?>(null) }
    val date = snapshot.date
    val from = if (mode == 0) date.with(DayOfWeek.MONDAY) else date.withDayOfMonth(1)
    val to = if (mode == 0) from.plusDays(6) else date.withDayOfMonth(date.lengthOfMonth())
    val previousFrom = from.minusDays(7)
    val previous by remember(previousFrom) { viewModel.records(previousFrom, previousFrom.plusDays(6)) }.collectAsStateWithLifecycle(emptyList())
    val records by remember(from, date) { viewModel.records(from, date) }.collectAsStateWithLifecycle(emptyList())
    val byDate = records.associateBy { it.date }
    val days = generateSequence(from) { it.plusDays(1) }.takeWhile { !it.isAfter(to) }.toList()
    val totals = days.map { day -> if (day == date) snapshot.drunkMl else byDate[day]?.effectiveTotalMl ?: 0 }
    val reached = days.map { day -> if (day == date) snapshot.reached else byDate[day]?.reached == true }
    val elapsed = days.count { !it.isAfter(date) }
    val average = if (elapsed == 0) 0 else totals.take(elapsed).sum() / elapsed
    val initials = stringArrayResource(R.array.weekday_initials)
    val drinkNames = stringArrayResource(R.array.drink_names)

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        TopBar(snapshot.streak, snapshot.wallet.gems)
        Segmented(
            options = listOf(stringResource(R.string.stats_week), stringResource(R.string.stats_month)),
            selected = mode,
            onSelect = { mode = it },
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .fillMaxWidth(),
        )
        Spacer(Modifier.height(18.dp))
        Row(Modifier.padding(horizontal = 20.dp)) {
            Text(stringResource(if (mode == 0) R.string.stats_this_week else R.string.stats_this_month), style = H2Type.Body, modifier = Modifier.weight(1f))
            Text(stringResource(R.string.stats_average, formatMl(average)), style = H2Type.Body.copy(color = H2Colors.Accent))
        }
        Spacer(Modifier.height(12.dp))
        Bars(
            totals = totals,
            reached = reached,
            goal = snapshot.goal.totalMl,
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .fillMaxWidth()
                .height(170.dp),
        )
        Row(
            Modifier
                .padding(horizontal = 20.dp)
                .fillMaxWidth(),
        ) {
            days.forEachIndexed { index, day ->
                val label = if (mode == 0) initials[index] else if (day.dayOfMonth == 1 || day.dayOfMonth % 5 == 0) day.dayOfMonth.toString() else ""
                Text(label, style = H2Type.Mono.copy(fontSize = 10.sp), textAlign = TextAlign.Center, modifier = Modifier.weight(1f), maxLines = 1, softWrap = false)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(R.string.stats_success, reached.take(elapsed).count { it }, elapsed),
            style = H2Type.Small,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        if (mode == 0) {
            val previousAverage = previous.sumOf { it.effectiveTotalMl } / 7
            val change = WeekComparison.change(average, previousAverage)
            Spacer(Modifier.height(10.dp))
            Column(
                Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth()
                    .card(radius = 16.dp)
                    .padding(14.dp),
            ) {
                if (change == null) {
                    Text(stringResource(R.string.stats_no_last_week), style = H2Type.Small)
                } else {
                    val label = (if (change > 0) "+" else "") + "$change %"
                    Text(
                        stringResource(R.string.stats_vs_last_week, label),
                        style = H2Type.BodyStrong.copy(color = if (change >= 0) H2Colors.Accent else H2Colors.White),
                    )
                    Text(stringResource(R.string.stats_days_vs, reached.take(elapsed).count { it }, previous.count { it.reached }), style = H2Type.Small)
                }
            }
        }
        Spacer(Modifier.height(22.dp))
        Text(stringResource(R.string.stats_rhythm_title), style = H2Type.Body, modifier = Modifier.padding(horizontal = 20.dp))
        Spacer(Modifier.height(6.dp))
        Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(width = 14.dp, height = 2.dp)
                    .background(H2Colors.White.copy(alpha = 0.45f)),
            )
            Text(" " + stringResource(R.string.stats_rhythm_ideal), style = H2Type.Small)
            Spacer(Modifier.width(14.dp))
            Box(
                Modifier
                    .size(width = 14.dp, height = 3.dp)
                    .background(H2Colors.Accent),
            )
            Text(" " + stringResource(R.string.stats_rhythm_you), style = H2Type.Small.copy(color = H2Colors.Accent))
        }
        Spacer(Modifier.height(8.dp))
        RhythmChart(
            snapshot = snapshot,
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .fillMaxWidth()
                .height(150.dp),
        )
        Spacer(Modifier.height(22.dp))
        Text(stringResource(R.string.stats_today), style = H2Type.Body, modifier = Modifier.padding(horizontal = 20.dp))
        Spacer(Modifier.height(6.dp))
        if (snapshot.intakes.isEmpty()) {
            Text(stringResource(R.string.stats_empty), style = H2Type.Small, modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
        }
        snapshot.intakes.forEach { intake ->
            SwipeRow(
                key = intake.id,
                onDelete = { viewModel.delete(intake.id) },
                onClick = { editing = intake },
            ) {
                val time = Instant.ofEpochMilli(intake.timestamp).atZone(ZoneId.systemDefault()).toLocalTime()
                val type = drinkNames[intake.drinkType.ordinal] + if (intake.drinkType.percent < 100) " · ${intake.drinkType.percent} %" else ""
                Text(time.format(TIME), style = H2Type.Mono, modifier = Modifier.width(62.dp))
                Text(type, style = H2Type.Body, modifier = Modifier.weight(1f))
                Text("+${formatMl(intake.effectiveMl)} ml", style = H2Type.Body.copy(color = H2Colors.Accent))
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    editing?.let { intake ->
        EditIntakeDialog(intake, onDismiss = { editing = null }) { timestamp, volume ->
            editing = null
            viewModel.update(intake.id, timestamp, volume)
        }
    }
}

@Composable
private fun Bars(totals: List<Int>, reached: List<Boolean>, goal: Int, modifier: Modifier) {
    Canvas(modifier) {
        val top = maxOf(goal, totals.maxOrNull() ?: 0) * 1.15f
        if (top <= 0f) return@Canvas
        val slot = size.width / totals.size
        val gap = (slot * 0.18f).coerceAtLeast(2.dp.toPx())
        totals.forEachIndexed { index, total ->
            val height = size.height * (total / top)
            drawRoundRect(
                color = if (reached[index]) H2Colors.Accent else H2Colors.LockedBody,
                topLeft = Offset(index * slot + gap / 2, size.height - height),
                size = Size(slot - gap, height),
                cornerRadius = CornerRadius(3.dp.toPx()),
            )
        }
        val goalY = size.height * (1f - goal / top)
        drawLine(
            color = H2Colors.White.copy(alpha = 0.45f),
            start = Offset(0f, goalY),
            end = Offset(size.width, goalY),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())),
        )
    }
}

@Composable
private fun RhythmChart(snapshot: TodaySnapshot, modifier: Modifier) {
    val window = snapshot.settings.window
    val zone = ZoneId.systemDefault()
    Canvas(modifier) {
        val awake = window.awakeMinutes.toFloat()
        val goal = snapshot.goal.totalMl
        val top = maxOf(goal, snapshot.drunkMl) * 1.1f
        if (top <= 0f) return@Canvas
        fun offsetOf(minuteOfDay: Int) = Math.floorMod(minuteOfDay - window.wakeMinute, 1440).toFloat().coerceAtMost(awake)
        fun x(minutes: Float) = size.width * minutes / awake
        fun y(volume: Int) = size.height - size.height * volume / top
        drawLine(H2Colors.BorderSoft, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 1.dp.toPx())
        drawLine(
            color = H2Colors.White.copy(alpha = 0.45f),
            start = Offset(0f, y(0)),
            end = Offset(size.width, y(goal)),
            strokeWidth = 2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 5.dp.toPx())),
        )
        val intakes = snapshot.intakes.sortedBy { it.timestamp }
        val path = Path().apply { moveTo(0f, y(0)) }
        var total = 0
        intakes.forEach { intake ->
            val time = Instant.ofEpochMilli(intake.timestamp).atZone(zone).toLocalTime()
            val px = x(offsetOf(time.hour * 60 + time.minute))
            path.lineTo(px, y(total))
            total += intake.effectiveMl
            path.lineTo(px, y(total))
        }
        val nowX = x(offsetOf(snapshot.now.hour * 60 + snapshot.now.minute))
        path.lineTo(nowX, y(total))
        drawPath(path, H2Colors.Accent, style = Stroke(width = 3.dp.toPx()))
        drawCircle(H2Colors.Accent, 5.dp.toPx(), Offset(nowX, y(total)))
    }
}

@Composable
private fun SwipeRow(key: Long, onDelete: () -> Unit, onClick: () -> Unit, content: @Composable () -> Unit) {
    val offset = remember(key) { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
    ) {
        Box(
            Modifier
                .matchParentSize()
                .padding(vertical = 4.dp)
                .card(radius = 14.dp, border = H2Colors.BorderStrong),
            contentAlignment = Alignment.CenterEnd,
        ) {
            Text(stringResource(R.string.stats_delete), style = H2Type.BodyStrong, modifier = Modifier.padding(end = 18.dp))
        }
        Row(
            modifier = Modifier
                .offset { IntOffset(offset.value.roundToInt(), 0) }
                .fillMaxWidth()
                .background(H2Colors.Black)
                .pointerInput(key) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                if (offset.value < -size.width * 0.35f) {
                                    haptics.confirm()
                                    offset.animateTo(-size.width.toFloat())
                                    onDelete()
                                } else {
                                    offset.animateTo(0f)
                                }
                            }
                        },
                        onDragCancel = { scope.launch { offset.animateTo(0f) } },
                    ) { change, amount ->
                        change.consume()
                        scope.launch { offset.snapTo((offset.value + amount).coerceAtMost(0f)) }
                    }
                }
                .pressable(onClick = onClick)
                .padding(vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            content()
        }
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(1.dp)
                .background(H2Colors.BorderSoft),
        )
    }
}

@Composable
private fun EditIntakeDialog(intake: Intake, onDismiss: () -> Unit, onSave: (Long, Int) -> Unit) {
    val zone = ZoneId.systemDefault()
    val original = Instant.ofEpochMilli(intake.timestamp).atZone(zone).toLocalDateTime()
    var minutes by remember { mutableIntStateOf(original.hour * 60 + original.minute) }
    var volume by remember { mutableStateOf(intake.volumeMl.toString()) }
    H2Dialog(onDismiss) {
        Text(stringResource(R.string.stats_edit_title), style = H2Type.Title)
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.stats_edit_time), style = H2Type.Label)
        Spacer(Modifier.height(8.dp))
        Stepper(
            value = "%02d:%02d".format(minutes / 60, minutes % 60),
            onMinus = { minutes = (minutes - 5).coerceAtLeast(0) },
            onPlus = { minutes = (minutes + 5).coerceAtMost(23 * 60 + 59) },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.stats_edit_volume), style = H2Type.Label)
        Spacer(Modifier.height(8.dp))
        NumberField(volume, { volume = it }, Modifier.fillMaxWidth(), suffix = stringResource(R.string.unit_ml))
        Spacer(Modifier.height(20.dp))
        AccentButton(stringResource(R.string.save), Modifier.fillMaxWidth()) {
            val time = original.toLocalDate().atStartOfDay().plusMinutes(minutes.toLong()).withSecond(original.second)
            onSave(time.atZone(zone).toInstant().toEpochMilli(), volume.toIntOrNull() ?: 0)
        }
    }
}
