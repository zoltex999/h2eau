package dev.zoltex.h2eau.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.maxLengthReject
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.text.input.then
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import dev.zoltex.h2eau.R
import dev.zoltex.h2eau.domain.economy.SkinId
import dev.zoltex.h2eau.domain.formatMl
import dev.zoltex.h2eau.ui.pixel.Face
import dev.zoltex.h2eau.ui.pixel.MascotLook
import dev.zoltex.h2eau.ui.pixel.MascotStatic
import dev.zoltex.h2eau.ui.pixel.PixelGrid
import dev.zoltex.h2eau.ui.pixel.PixelSprites
import dev.zoltex.h2eau.ui.theme.H2Colors
import dev.zoltex.h2eau.ui.theme.H2Motion
import dev.zoltex.h2eau.ui.theme.H2Type

class Haptics(private val view: View) {
    fun light() {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    fun confirm() {
        view.performHapticFeedback(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY,
        )
    }

    fun strong() {
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }
}

@Composable
fun rememberHaptics(): Haptics {
    val view = LocalView.current
    return remember(view) { Haptics(view) }
}

fun Modifier.pressable(
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && enabled) 0.96f else 1f, H2Motion.press(), label = "press")
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }.combinedClickable(
        interactionSource = interaction,
        indication = null,
        enabled = enabled,
        onLongClick = onLongClick,
        onClick = onClick,
    )
}

fun Modifier.dashedBorder(color: Color, radius: Dp, width: Dp = 1.5.dp): Modifier = drawBehind {
    drawRoundRect(
        color = color,
        cornerRadius = CornerRadius(radius.toPx()),
        style = Stroke(width = width.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))),
    )
}

fun Modifier.card(radius: Dp = 18.dp, border: Color = H2Colors.Border, fill: Color = H2Colors.Black): Modifier =
    clip(RoundedCornerShape(radius))
        .background(fill)
        .border(1.dp, border, RoundedCornerShape(radius))

@Composable
fun TopBar(streak: Int, gems: Int, title: String = stringResource(R.string.brand)) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = H2Type.Brand, modifier = Modifier.weight(1f))
        CounterChip(PixelSprites.DROP, streak, stringResource(R.string.chip_streak, streak))
        Spacer(Modifier.width(8.dp))
        CounterChip(PixelSprites.GEM, gems, stringResource(R.string.chip_gems, gems))
    }
}

@Composable
fun CounterChip(icon: List<String>, value: Int, description: String) {
    Row(
        modifier = Modifier
            .card(radius = 14.dp)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .semantics(mergeDescendants = true) { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PixelGrid(icon, Modifier.size(14.dp))
        Spacer(Modifier.width(6.dp))
        Text(value.toString(), style = H2Type.BodyStrong.copy(fontSize = H2Type.Small.fontSize))
    }
}

@Composable
fun AccentButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val drop by animateDpAsState(if (pressed && enabled) 5.dp else 0.dp, tween(80), label = "drop")
    val fill by animateColorAsState(if (enabled) H2Colors.Accent else H2Colors.LockedBody, tween(H2Motion.FAST), label = "fill")
    Box(
        modifier = modifier
            .padding(bottom = 5.dp)
            .combinedClickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick),
    ) {
        Box(
            Modifier
                .matchParentSize()
                .offset(y = 5.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (enabled) H2Colors.AccentDark else H2Colors.Black),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(0, drop.roundToPx()) }
                .clip(RoundedCornerShape(14.dp))
                .background(fill)
                .padding(vertical = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text, style = H2Type.Button, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun GhostButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .card(radius = 14.dp)
            .pressable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = H2Type.BodyStrong, textAlign = TextAlign.Center)
    }
}

@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val haptics = rememberHaptics()
    Row(modifier.card(radius = 14.dp).padding(4.dp)) {
        options.forEachIndexed { index, label ->
            val active = index == selected
            val fill by animateColorAsState(if (active) H2Colors.White else H2Colors.Black, tween(H2Motion.FAST), label = "segment")
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(fill)
                    .pressable {
                        haptics.light()
                        onSelect(index)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = H2Type.BodyStrong.copy(color = if (active) H2Colors.Black else H2Colors.White))
            }
        }
    }
}

@Composable
fun Toggle(checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    val haptics = rememberHaptics()
    val knob by animateDpAsState(if (checked) 20.dp else 0.dp, H2Motion.snappy(), label = "knob")
    val track by animateColorAsState(if (checked && enabled) H2Colors.Accent else H2Colors.Fill, tween(H2Motion.FAST), label = "track")
    Box(
        modifier = Modifier
            .size(width = 48.dp, height = 28.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(track)
            .pressable(enabled = enabled) {
                haptics.light()
                onChange(!checked)
            }
            .padding(4.dp),
    ) {
        Box(
            Modifier
                .offset { IntOffset(knob.roundToPx(), 0) }
                .size(20.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (enabled) H2Colors.White else H2Colors.GreyDim),
        )
    }
}

@Composable
fun Stepper(value: String, onMinus: () -> Unit, onPlus: () -> Unit, modifier: Modifier = Modifier) {
    val haptics = rememberHaptics()
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        RoundIcon("−") {
            haptics.light()
            onMinus()
        }
        Text(value, style = H2Type.Title, textAlign = TextAlign.Center, modifier = Modifier.width(150.dp))
        RoundIcon("+") {
            haptics.light()
            onPlus()
        }
    }
}

@Composable
fun RoundIcon(symbol: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .card(radius = 14.dp)
            .pressable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(symbol, style = H2Type.Title)
    }
}

@Composable
fun NumberField(value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier, suffix: String? = null) {
    Row(
        modifier = modifier
            .card(radius = 14.dp)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val state = rememberTextFieldState(value)
        val latest by rememberUpdatedState(onValueChange)
        LaunchedEffect(value) {
            if (state.text.toString() != value) state.setTextAndPlaceCursorAtEnd(value)
        }
        LaunchedEffect(state) {
            snapshotFlow { state.text.toString() }.collect { latest(it) }
        }
        BasicTextField(
            state = state,
            inputTransformation = InputTransformation.maxLengthReject(5).then {
                if (!asCharSequence().all { it.isDigit() }) revertAllChanges()
            },
            lineLimits = TextFieldLineLimits.SingleLine,
            textStyle = H2Type.Number,
            cursorBrush = SolidColor(H2Colors.Accent),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
        )
        if (suffix != null) Text(suffix, style = H2Type.Small)
    }
}

@Composable
fun H2Dialog(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .card(radius = 18.dp, border = H2Colors.BorderStrong)
                .padding(20.dp),
        ) {
            content()
        }
    }
}

@Composable
fun ConfirmDialog(title: String, body: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    H2Dialog(onDismiss) {
        Text(title, style = H2Type.Title)
        Spacer(Modifier.height(10.dp))
        Text(body, style = H2Type.Body.copy(color = H2Colors.Grey))
        Spacer(Modifier.height(20.dp))
        AccentButton(confirm, Modifier.fillMaxWidth(), onClick = onConfirm)
        Spacer(Modifier.height(10.dp))
        GhostButton(stringResource(R.string.cancel), Modifier.fillMaxWidth(), onClick = onDismiss)
    }
}

@Composable
fun RarityDots(dots: Int, color: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(4) { index ->
            Box(
                Modifier
                    .size(4.dp)
                    .background(if (index < dots) color else H2Colors.LockedBody),
            )
        }
    }
}

@Composable
fun SkinTile(
    skin: SkinId,
    owned: Boolean,
    equipped: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val names = stringArrayResource(R.array.skin_names)
    val price = skin.price
    val streakDays = skin.streakDays
    val status = when {
        equipped -> stringResource(R.string.skin_equipped)
        owned -> stringResource(R.string.skin_owned)
        price != null -> "${formatMl(price)} ◆"
        skin == SkinId.ANGEL && streakDays != null -> stringResource(R.string.skin_streak, streakDays)
        streakDays != null -> stringResource(R.string.skin_streak_chest, streakDays)
        else -> stringResource(R.string.skin_chest)
    }
    Column(
        modifier = modifier
            .card(radius = 16.dp, border = if (equipped) H2Colors.Accent else H2Colors.Border)
            .pressable(onClick = onClick)
            .padding(PaddingValues(top = 10.dp, bottom = 12.dp, start = 6.dp, end = 6.dp)),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        RarityDots(skin.rarity.dots, if (owned) H2Colors.Accent else H2Colors.LockedDetail)
        Spacer(Modifier.height(6.dp))
        MascotStatic(MascotLook(skin, Face.NORMAL, locked = !owned), Modifier.size(64.dp))
        Spacer(Modifier.height(6.dp))
        Text(names[skin.ordinal], style = H2Type.BodyStrong.copy(fontSize = H2Type.Small.fontSize, color = if (owned) H2Colors.White else H2Colors.Grey))
        Text(status, style = H2Type.Small.copy(color = if (equipped) H2Colors.Accent else H2Colors.GreyDim))
    }
}
