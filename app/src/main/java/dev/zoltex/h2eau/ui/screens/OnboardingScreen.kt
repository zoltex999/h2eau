package dev.zoltex.h2eau.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import dev.zoltex.h2eau.R
import dev.zoltex.h2eau.domain.economy.SkinId
import dev.zoltex.h2eau.domain.formatMl
import dev.zoltex.h2eau.domain.goal.GoalCalculator
import dev.zoltex.h2eau.domain.goal.Limits
import dev.zoltex.h2eau.domain.mascotstate.MascotMood
import dev.zoltex.h2eau.domain.rhythm.DayWindow
import dev.zoltex.h2eau.ui.AppLanguage
import dev.zoltex.h2eau.ui.LanguagePicker
import dev.zoltex.h2eau.ui.MainViewModel
import dev.zoltex.h2eau.ui.components.AccentButton
import dev.zoltex.h2eau.ui.components.GhostButton
import dev.zoltex.h2eau.ui.components.NumberField
import dev.zoltex.h2eau.ui.components.Stepper
import dev.zoltex.h2eau.ui.components.card
import dev.zoltex.h2eau.ui.components.pressable
import dev.zoltex.h2eau.ui.components.rememberHaptics
import dev.zoltex.h2eau.ui.pixel.Mascot
import dev.zoltex.h2eau.ui.pixel.Reaction
import dev.zoltex.h2eau.ui.pixel.ReactionKind
import dev.zoltex.h2eau.ui.theme.H2Colors
import dev.zoltex.h2eau.ui.theme.H2Motion
import dev.zoltex.h2eau.ui.theme.H2Type

private const val STEPS = 6

@Composable
fun OnboardingScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val haptics = rememberHaptics()
    var step by rememberSaveable { mutableIntStateOf(0) }
    var language by remember { mutableStateOf(AppLanguage.current(context)) }
    var weight by rememberSaveable { mutableStateOf("70") }
    var wake by rememberSaveable { mutableIntStateOf(7 * 60) }
    var bed by rememberSaveable { mutableIntStateOf(23 * 60) }
    var first by rememberSaveable { mutableIntStateOf(250) }
    var second by rememberSaveable { mutableIntStateOf(500) }
    var third by rememberSaveable { mutableIntStateOf(750) }
    var error by remember { mutableStateOf<Int?>(null) }
    var reaction by remember { mutableStateOf<Reaction?>(null) }
    var notificationsAllowed by remember { mutableStateOf(SystemSettings.notificationsAllowed(context)) }
    var exact by remember { mutableStateOf(viewModel.canScheduleExact()) }
    LifecycleResumeEffect(Unit) {
        notificationsAllowed = SystemSettings.notificationsAllowed(context)
        exact = viewModel.canScheduleExact()
        onPauseOrDispose { }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationsAllowed = granted
        if (granted) reaction = Reaction(ReactionKind.QUARTER, System.nanoTime())
    }

    fun goTo(next: Int) {
        error = null
        step = next
        haptics.light()
        reaction = Reaction(if (next == STEPS - 1) ReactionKind.GOAL else ReactionKind.SIP, System.nanoTime())
    }

    BackHandler(enabled = step > 0) { goTo(step - 1) }

    Column(
        Modifier
            .fillMaxSize()
            .background(H2Colors.Black)
            .systemBarsPadding()
            .padding(horizontal = 24.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            repeat(STEPS) { index ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (index <= step) H2Colors.Accent else H2Colors.LockedBody),
                )
            }
        }
        Mascot(
            skin = SkinId.CLASSIC,
            mood = if (step == STEPS - 1) MascotMood.DONE else MascotMood.NORMAL,
            reaction = reaction,
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .padding(vertical = 12.dp),
        )
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                (fadeIn(tween(H2Motion.NORMAL)) + slideInHorizontally(tween(H2Motion.NORMAL)) { it / 8 })
                    .togetherWith(fadeOut(tween(H2Motion.FAST)))
            },
            modifier = Modifier.weight(1f),
            label = "onboarding",
        ) { current ->
            Column(Modifier.verticalScroll(rememberScrollState())) {
                when (current) {
                    0 -> {
                        Heading(R.string.onb_language_title, R.string.onb_language_body)
                        LanguagePicker(language) { tag ->
                            language = tag
                            activity?.let { AppLanguage.select(it, tag) }
                        }
                    }
                    1 -> {
                        Heading(R.string.onb_weight_title, R.string.onb_weight_body)
                        NumberField(weight, { weight = it }, Modifier.fillMaxWidth(), suffix = stringResource(R.string.unit_kg))
                        weight.toIntOrNull()?.takeIf(Limits::isWeightValid)?.let {
                            Spacer(Modifier.height(10.dp))
                            Text(stringResource(R.string.onb_goal_preview, formatMl(GoalCalculator.baseMl(it))), style = H2Type.Small.copy(color = H2Colors.Accent))
                        }
                    }
                    2 -> {
                        Heading(R.string.onb_sleep_title, R.string.onb_sleep_body)
                        Text(stringResource(R.string.settings_wake), style = H2Type.Label)
                        Spacer(Modifier.height(8.dp))
                        Stepper(formatMinutes(wake), { wake = Math.floorMod(wake - 15, 1440) }, { wake = Math.floorMod(wake + 15, 1440) }, Modifier.fillMaxWidth())
                        Spacer(Modifier.height(18.dp))
                        Text(stringResource(R.string.settings_bed), style = H2Type.Label)
                        Spacer(Modifier.height(8.dp))
                        Stepper(formatMinutes(bed), { bed = Math.floorMod(bed - 15, 1440) }, { bed = Math.floorMod(bed + 15, 1440) }, Modifier.fillMaxWidth())
                    }
                    3 -> {
                        Heading(R.string.onb_containers_title, R.string.onb_containers_body)
                        val names = stringArrayResource(R.array.container_names)
                        listOf(first to { v: Int -> first = v }, second to { v: Int -> second = v }, third to { v: Int -> third = v })
                            .forEachIndexed { index, (value, set) ->
                                Text(names[index], style = H2Type.Label)
                                Spacer(Modifier.height(6.dp))
                                Stepper(
                                    "${formatMl(value)} ml",
                                    { set(Limits.previousContainer(value)) },
                                    { set(Limits.nextContainer(value)) },
                                    Modifier.fillMaxWidth(),
                                )
                                Spacer(Modifier.height(12.dp))
                            }
                    }
                    4 -> {
                        Heading(R.string.onb_permissions_title, R.string.onb_permissions_body)
                        PermissionButton(
                            done = notificationsAllowed,
                            label = R.string.onb_notif_button,
                            doneLabel = R.string.onb_notif_done,
                        ) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                SystemSettings.openNotificationSettings(context)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        PermissionButton(
                            done = exact,
                            label = R.string.onb_exact_button,
                            doneLabel = R.string.onb_exact_done,
                        ) { SystemSettings.openExactAlarmSettings(context) }
                    }
                    else -> {
                        Heading(R.string.onb_samsung_title, R.string.onb_samsung_body)
                        GhostButton(stringResource(R.string.onb_samsung_button), Modifier.fillMaxWidth()) {
                            SystemSettings.openAppDetails(context)
                        }
                    }
                }
                error?.let {
                    Spacer(Modifier.height(12.dp))
                    Text(stringResource(it), style = H2Type.Small.copy(color = H2Colors.White))
                }
            }
        }
        AccentButton(
            text = stringResource(if (step == STEPS - 1) R.string.onb_start else R.string.onb_next),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
        ) {
            when (step) {
                1 -> if (weight.toIntOrNull()?.let(Limits::isWeightValid) == true) goTo(2) else error = R.string.error_weight
                2 -> if (DayWindow(wake, bed).awakeMinutes >= Limits.MIN_AWAKE_MINUTES) goTo(3) else error = R.string.error_window
                STEPS - 1 -> {
                    haptics.strong()
                    viewModel.completeOnboarding(weight.toInt(), wake, bed, listOf(first, second, third))
                }
                else -> goTo(step + 1)
            }
        }
    }
}

@Composable
private fun Heading(title: Int, body: Int) {
    Text(stringResource(title), style = H2Type.Title)
    Spacer(Modifier.height(8.dp))
    Text(stringResource(body), style = H2Type.Body.copy(color = H2Colors.Grey))
    Spacer(Modifier.height(20.dp))
}

@Composable
private fun PermissionButton(done: Boolean, label: Int, doneLabel: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .card(radius = 14.dp, border = if (done) H2Colors.Accent else H2Colors.BorderStrong)
            .pressable(enabled = !done, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(if (done) doneLabel else label),
            style = H2Type.BodyStrong.copy(color = if (done) H2Colors.Accent else H2Colors.White),
            modifier = Modifier.weight(1f),
        )
        if (done) {
            Box(
                Modifier
                    .size(10.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(H2Colors.Accent),
            )
        }
    }
}
