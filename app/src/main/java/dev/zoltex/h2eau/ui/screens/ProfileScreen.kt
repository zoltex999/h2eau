package dev.zoltex.h2eau.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import dev.zoltex.h2eau.R
import dev.zoltex.h2eau.data.datastore.UserSettings
import dev.zoltex.h2eau.data.repository.TodaySnapshot
import dev.zoltex.h2eau.domain.formatMl
import dev.zoltex.h2eau.domain.goal.Limits
import dev.zoltex.h2eau.domain.mascotstate.MascotEmotes
import dev.zoltex.h2eau.domain.rhythm.DayWindow
import dev.zoltex.h2eau.ui.MainViewModel
import dev.zoltex.h2eau.ui.components.AccentButton
import dev.zoltex.h2eau.ui.components.ConfirmDialog
import dev.zoltex.h2eau.ui.components.H2Dialog
import dev.zoltex.h2eau.ui.components.NumberField
import dev.zoltex.h2eau.ui.components.Segmented
import dev.zoltex.h2eau.ui.components.Stepper
import dev.zoltex.h2eau.ui.components.Toggle
import dev.zoltex.h2eau.ui.components.TopBar
import dev.zoltex.h2eau.ui.components.card
import dev.zoltex.h2eau.ui.components.pressable
import dev.zoltex.h2eau.ui.components.rememberHaptics
import dev.zoltex.h2eau.ui.pixel.Mascot
import dev.zoltex.h2eau.ui.theme.H2Colors
import dev.zoltex.h2eau.ui.theme.H2Type
import java.time.LocalDate

private enum class EditTarget { WEIGHT, WAKE, BED, CONTAINERS, GOAL, SPORT }

fun formatMinutes(minutes: Int): String = "%02d:%02d".format(minutes / 60 % 24, minutes % 60)

@Composable
fun ProfileScreen(viewModel: MainViewModel, today: TodaySnapshot?) {
    val snapshot = today ?: return
    val settings = snapshot.settings
    val context = LocalContext.current
    val haptics = rememberHaptics()
    var editing by remember { mutableStateOf<EditTarget?>(null) }
    var confirmReset by remember { mutableStateOf(false) }
    var versionTaps by remember { mutableIntStateOf(0) }
    var exact by remember { mutableStateOf(viewModel.canScheduleExact()) }
    var notificationsAllowed by remember { mutableStateOf(SystemSettings.notificationsAllowed(context)) }
    LifecycleResumeEffect(Unit) {
        exact = viewModel.canScheduleExact()
        notificationsAllowed = SystemSettings.notificationsAllowed(context)
        onPauseOrDispose { }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationsAllowed = granted
        if (!granted) SystemSettings.openNotificationSettings(context)
    }
    val version = remember {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0"
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        TopBar(snapshot.streak, snapshot.wallet.gems)
        Mascot(
            skin = snapshot.inventory.equipped,
            mood = snapshot.mood,
            sleepy = MascotEmotes.isSleepy(snapshot.settings.window, snapshot.now.hour * 60 + snapshot.now.minute),
            emotes = true,
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp),
        )
        Spacer(Modifier.height(12.dp))
        SkinCollection(viewModel, snapshot)
        Spacer(Modifier.height(28.dp))
        Text(stringResource(R.string.profile_settings), style = H2Type.Title, modifier = Modifier.padding(horizontal = 20.dp))
        Spacer(Modifier.height(10.dp))
        Column(
            Modifier
                .padding(horizontal = 20.dp)
                .card(),
        ) {
            SettingRow(stringResource(R.string.settings_weight), value = stringResource(R.string.settings_kg, settings.weightKg), onClick = { editing = EditTarget.WEIGHT })
            SettingRow(stringResource(R.string.settings_wake), value = formatMinutes(settings.wakeMinute), onClick = { editing = EditTarget.WAKE })
            SettingRow(stringResource(R.string.settings_bed), value = formatMinutes(settings.bedMinute), onClick = { editing = EditTarget.BED })
            SettingRow(
                stringResource(R.string.settings_containers),
                value = settings.containers.joinToString(" · ") { formatMl(it) },
                onClick = { editing = EditTarget.CONTAINERS },
            )
            val forcedGoal = settings.forcedGoalMl
            SettingRow(
                stringResource(R.string.settings_goal),
                value = if (forcedGoal != null) stringResource(R.string.settings_goal_forced, formatMl(forcedGoal))
                else stringResource(R.string.settings_goal_auto, formatMl(snapshot.goal.totalMl)),
                onClick = { editing = EditTarget.GOAL },
            )
            SettingRow(
                stringResource(R.string.settings_sport),
                value = stringResource(R.string.settings_minutes, settings.sportOn(snapshot.date)),
                onClick = { editing = EditTarget.SPORT },
            )
            SettingRow(stringResource(R.string.settings_hot), description = stringResource(R.string.settings_hot_desc)) {
                Toggle(settings.hotOn(snapshot.date)) { on ->
                    viewModel.updateSettings { it.copy(hotDayDate = if (on) snapshot.date.toString() else null) }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Column(
            Modifier
                .padding(horizontal = 20.dp)
                .card(),
        ) {
            SettingRow(stringResource(R.string.settings_notifications)) {
                Toggle(settings.notificationsEnabled && notificationsAllowed) { on ->
                    if (on && !notificationsAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else if (on && !notificationsAllowed) {
                        SystemSettings.openNotificationSettings(context)
                    }
                    viewModel.updateSettings { it.copy(notificationsEnabled = on) }
                }
            }
            SettingRow(stringResource(R.string.settings_sound)) {
                Toggle(settings.sound) { on -> viewModel.updateSettings { it.copy(sound = on) } }
            }
            SettingRow(stringResource(R.string.settings_vibration)) {
                Toggle(settings.vibration) { on -> viewModel.updateSettings { it.copy(vibration = on) } }
            }
            val progressAvailable = Build.VERSION.SDK_INT >= 36
            SettingRow(
                stringResource(R.string.settings_progress),
                description = stringResource(if (progressAvailable) R.string.settings_progress_desc else R.string.settings_progress_unavailable),
            ) {
                Toggle(settings.progressNotification && progressAvailable, enabled = progressAvailable) { on ->
                    viewModel.updateSettings { it.copy(progressNotification = on) }
                }
            }
            SettingRow(
                stringResource(R.string.settings_exact),
                description = stringResource(if (exact) R.string.settings_exact_on else R.string.settings_exact_off),
                onClick = if (exact) null else ({ SystemSettings.openExactAlarmSettings(context) }),
            )
            SettingRow(
                stringResource(R.string.settings_battery),
                description = stringResource(R.string.settings_battery_desc),
                onClick = { SystemSettings.openAppDetails(context) },
            )
            SettingRow(
                stringResource(R.string.settings_reset),
                description = stringResource(R.string.settings_reset_desc),
                onClick = { confirmReset = true },
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .pressable {
                    versionTaps++
                    if (versionTaps >= 7) {
                        versionTaps = 0
                        haptics.strong()
                        viewModel.sendTestNotifications()
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(stringResource(R.string.settings_version, version), style = H2Type.Small.copy(color = H2Colors.GreyDim))
        }
        Spacer(Modifier.height(12.dp))
    }

    editing?.let { target ->
        SettingDialog(target, settings, snapshot.goal.totalMl, snapshot.date, onDismiss = { editing = null }) { transform ->
            editing = null
            viewModel.updateSettings(transform)
        }
    }
    if (confirmReset) {
        ConfirmDialog(
            title = stringResource(R.string.reset_title),
            body = stringResource(R.string.reset_body),
            confirm = stringResource(R.string.reset_confirm),
            onConfirm = {
                confirmReset = false
                viewModel.reset()
            },
            onDismiss = { confirmReset = false },
        )
    }
}

@Composable
private fun SettingRow(
    title: String,
    value: String? = null,
    description: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .then(if (onClick != null) Modifier.pressable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = H2Type.Body)
            if (description != null) Text(description, style = H2Type.Small)
        }
        if (value != null) Text(value, style = H2Type.Body.copy(color = H2Colors.Accent))
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            trailing()
        }
    }
}

@Composable
private fun SettingDialog(
    target: EditTarget,
    settings: UserSettings,
    autoGoal: Int,
    today: LocalDate,
    onDismiss: () -> Unit,
    onSave: ((UserSettings) -> UserSettings) -> Unit,
) {
    var error by remember { mutableStateOf<Int?>(null) }
    H2Dialog(onDismiss) {
        when (target) {
            EditTarget.WEIGHT -> {
                var text by remember { mutableStateOf(settings.weightKg.toString()) }
                Text(stringResource(R.string.settings_weight), style = H2Type.Title)
                Spacer(Modifier.height(16.dp))
                NumberField(text, { text = it }, Modifier.fillMaxWidth(), suffix = stringResource(R.string.unit_kg))
                DialogFooter(error) {
                    val value = text.toIntOrNull() ?: 0
                    if (Limits.isWeightValid(value)) onSave { it.copy(weightKg = value) } else error = R.string.error_weight
                }
            }
            EditTarget.WAKE, EditTarget.BED -> {
                var minutes by remember { mutableIntStateOf(if (target == EditTarget.WAKE) settings.wakeMinute else settings.bedMinute) }
                Text(stringResource(if (target == EditTarget.WAKE) R.string.settings_wake else R.string.settings_bed), style = H2Type.Title)
                Spacer(Modifier.height(16.dp))
                Stepper(formatMinutes(minutes), { minutes = Math.floorMod(minutes - 15, 1440) }, { minutes = Math.floorMod(minutes + 15, 1440) }, Modifier.fillMaxWidth())
                DialogFooter(error) {
                    val window = if (target == EditTarget.WAKE) DayWindow(minutes, settings.bedMinute) else DayWindow(settings.wakeMinute, minutes)
                    when {
                        window.awakeMinutes < Limits.MIN_AWAKE_MINUTES -> error = R.string.error_window
                        target == EditTarget.WAKE -> onSave { it.copy(wakeMinute = minutes) }
                        else -> onSave { it.copy(bedMinute = minutes) }
                    }
                }
            }
            EditTarget.CONTAINERS -> {
                val values = remember { settings.containers.map { mutableStateOf(it.toString()) } }
                Text(stringResource(R.string.settings_containers), style = H2Type.Title)
                Spacer(Modifier.height(16.dp))
                values.forEach { state ->
                    NumberField(state.value, { state.value = it }, Modifier.fillMaxWidth(), suffix = stringResource(R.string.unit_ml))
                    Spacer(Modifier.height(8.dp))
                }
                DialogFooter(error) {
                    val parsed = values.map { it.value.toIntOrNull() ?: 0 }
                    if (parsed.all(Limits::isContainerValid)) onSave { it.copy(containers = parsed) } else error = R.string.error_container
                }
            }
            EditTarget.GOAL -> {
                var forced by remember { mutableStateOf(settings.forcedGoalMl != null) }
                var text by remember { mutableStateOf((settings.forcedGoalMl ?: autoGoal).toString()) }
                Text(stringResource(R.string.settings_goal), style = H2Type.Title)
                Spacer(Modifier.height(16.dp))
                Segmented(
                    options = listOf(stringResource(R.string.settings_goal_auto_button), stringResource(R.string.settings_goal_force_button)),
                    selected = if (forced) 1 else 0,
                    onSelect = { forced = it == 1 },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (forced) {
                    Spacer(Modifier.height(12.dp))
                    NumberField(text, { text = it }, Modifier.fillMaxWidth(), suffix = stringResource(R.string.unit_ml))
                } else {
                    Spacer(Modifier.height(12.dp))
                    Text(stringResource(R.string.settings_goal_auto, formatMl(autoGoal)), style = H2Type.Small)
                }
                DialogFooter(error) {
                    val value = text.toIntOrNull() ?: 0
                    when {
                        !forced -> onSave { it.copy(forcedGoalMl = null) }
                        Limits.isForcedGoalValid(value) -> onSave { it.copy(forcedGoalMl = value) }
                        else -> error = R.string.error_goal
                    }
                }
            }
            EditTarget.SPORT -> {
                var minutes by remember { mutableIntStateOf(settings.sportOn(today)) }
                Text(stringResource(R.string.settings_sport), style = H2Type.Title)
                Spacer(Modifier.height(16.dp))
                Stepper(
                    stringResource(R.string.settings_minutes, minutes),
                    { minutes = (minutes - 15).coerceAtLeast(0) },
                    { minutes = (minutes + 15).coerceAtMost(Limits.MAX_SPORT_MINUTES) },
                    Modifier.fillMaxWidth(),
                )
                DialogFooter(error) {
                    onSave { it.copy(sportMinutes = minutes, sportDate = today.toString()) }
                }
            }
        }
    }
}

@Composable
private fun DialogFooter(error: Int?, onSave: () -> Unit) {
    if (error != null) {
        Spacer(Modifier.height(10.dp))
        Text(stringResource(error), style = H2Type.Small.copy(color = H2Colors.White))
    }
    Spacer(Modifier.height(20.dp))
    AccentButton(stringResource(R.string.save), Modifier.fillMaxWidth(), onClick = onSave)
}
