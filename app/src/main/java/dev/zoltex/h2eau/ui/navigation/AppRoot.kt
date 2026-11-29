package dev.zoltex.h2eau.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import dev.zoltex.h2eau.R
import dev.zoltex.h2eau.data.repository.TodaySnapshot
import dev.zoltex.h2eau.domain.economy.SkinId
import dev.zoltex.h2eau.domain.formatMl
import dev.zoltex.h2eau.ui.MainViewModel
import dev.zoltex.h2eau.ui.UiEffect
import dev.zoltex.h2eau.ui.components.card
import dev.zoltex.h2eau.ui.components.pressable
import dev.zoltex.h2eau.ui.components.rememberHaptics
import dev.zoltex.h2eau.ui.events.EventLayer
import dev.zoltex.h2eau.ui.pixel.Face
import dev.zoltex.h2eau.ui.pixel.MascotLook
import dev.zoltex.h2eau.ui.pixel.MascotStatic
import dev.zoltex.h2eau.ui.pixel.Reaction
import dev.zoltex.h2eau.ui.pixel.ReactionKind
import dev.zoltex.h2eau.ui.screens.DayScreen
import dev.zoltex.h2eau.ui.screens.OnboardingScreen
import dev.zoltex.h2eau.ui.screens.ProfileScreen
import dev.zoltex.h2eau.ui.screens.ShopScreen
import dev.zoltex.h2eau.ui.screens.SkinsScreen
import dev.zoltex.h2eau.ui.screens.StatsScreen
import dev.zoltex.h2eau.ui.screens.StreakScreen
import dev.zoltex.h2eau.ui.theme.H2Colors
import dev.zoltex.h2eau.ui.theme.H2Motion
import dev.zoltex.h2eau.ui.theme.H2Type
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow

object Routes {
    const val DAY = "day"
    const val STREAK = "streak"
    const val STATS = "stats"
    const val SHOP = "shop"
    const val SKINS = "skins"
    const val PROFILE = "profile"
}

data class Snack(val id: Long, val text: String, val undoIntakeId: Long?)

@Composable
fun H2eauRoot(viewModel: MainViewModel, dayRequests: StateFlow<Long>) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val today by viewModel.today.collectAsStateWithLifecycle()
    val events by viewModel.events.collectAsStateWithLifecycle()
    val chest by viewModel.chest.collectAsStateWithLifecycle()
    val wheel by viewModel.wheel.collectAsStateWithLifecycle()
    val dayRequest by dayRequests.collectAsStateWithLifecycle()
    var reaction by remember { mutableStateOf<Reaction?>(null) }
    var snack by remember { mutableStateOf<Snack?>(null) }
    val haptics = rememberHaptics()
    val resources = LocalResources.current

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is UiEffect.Added -> {
                    reaction = Reaction(effect.reaction, System.nanoTime())
                    when (effect.reaction) {
                        ReactionKind.SIP -> haptics.light()
                        ReactionKind.QUARTER -> haptics.confirm()
                        ReactionKind.GOAL, ReactionKind.OVERFLOW -> haptics.strong()
                    }
                    snack = Snack(System.nanoTime(), resources.getString(R.string.day_added, formatMl(effect.volumeMl)), effect.intakeId)
                }
                is UiEffect.Toast -> {
                    val text = effect.argument?.let { resources.getString(effect.message, it) } ?: resources.getString(effect.message)
                    snack = Snack(System.nanoTime(), text, null)
                }
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(H2Colors.Black),
    ) {
        val current = settings
        when {
            current == null -> Unit
            !current.onboardingDone -> OnboardingScreen(viewModel)
            else -> MainScaffold(viewModel, today, reaction, dayRequest)
        }
        SnackHost(
            snack = snack,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .systemBarsPadding()
                .padding(bottom = 76.dp, start = 16.dp, end = 16.dp),
            onUndo = { id ->
                viewModel.undo(id)
                snack = null
            },
            onTimeout = { id -> if (snack?.id == id) snack = null },
        )
        if (current?.onboardingDone == true) {
            EventLayer(
                event = events.firstOrNull(),
                chest = chest,
                wheel = wheel,
                today = today,
                onDismissEvent = viewModel::dismissEvent,
                onCloseChest = viewModel::closeChest,
                onCloseWheel = viewModel::closeWheel,
            )
        }
    }
}

@Composable
private fun MainScaffold(viewModel: MainViewModel, today: TodaySnapshot?, reaction: Reaction?, dayRequest: Long) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route ?: Routes.DAY
    val navigate: (String) -> Unit = { target ->
        nav.navigate(target) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    LaunchedEffect(dayRequest) {
        if (dayRequest > 0) navigate(Routes.DAY)
    }
    Column(
        Modifier
            .fillMaxSize()
            .systemBarsPadding(),
    ) {
        NavHost(
            navController = nav,
            startDestination = Routes.DAY,
            modifier = Modifier.weight(1f),
            enterTransition = { fadeIn(tween(H2Motion.FAST)) },
            exitTransition = { fadeOut(tween(H2Motion.FAST)) },
            popEnterTransition = { fadeIn(tween(H2Motion.FAST)) },
            popExitTransition = { fadeOut(tween(H2Motion.FAST)) },
        ) {
            composable(Routes.DAY) { DayScreen(viewModel, today, reaction) }
            composable(Routes.STREAK) { StreakScreen(viewModel, today) }
            composable(Routes.STATS) { StatsScreen(viewModel, today) }
            composable(Routes.SHOP) { ShopScreen(viewModel, today, onSeeAll = { nav.navigate(Routes.SKINS) }) }
            composable(Routes.SKINS) { SkinsScreen(viewModel, today) }
            composable(Routes.PROFILE) { ProfileScreen(viewModel, today) }
        }
        BottomNav(
            route = if (route == Routes.SKINS) Routes.SHOP else route,
            skin = today?.inventory?.equipped ?: SkinId.CLASSIC,
            onSelect = navigate,
        )
    }
}

private enum class Glyph { HOME, FLAME, BARS, BAG }

@Composable
private fun BottomNav(route: String, skin: SkinId, onSelect: (String) -> Unit) {
    val haptics = rememberHaptics()
    val items = listOf(
        Triple(Routes.DAY, Glyph.HOME, R.string.nav_day),
        Triple(Routes.STREAK, Glyph.FLAME, R.string.nav_streak),
        Triple(Routes.STATS, Glyph.BARS, R.string.nav_stats),
        Triple(Routes.SHOP, Glyph.BAG, R.string.nav_shop),
    )
    Column(Modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(H2Colors.BorderSoft),
        )
        Row(
            Modifier
                .fillMaxWidth()
                .height(62.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { (target, glyph, label) ->
                val active = route == target
                val description = stringResource(label)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .semantics {
                            contentDescription = description
                            selected = active
                            role = Role.Tab
                        }
                        .pressable {
                            haptics.light()
                            onSelect(target)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    NavGlyph(glyph, active, Modifier.size(26.dp))
                }
            }
            val profileActive = route == Routes.PROFILE
            val profileLabel = stringResource(R.string.nav_profile)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .semantics {
                        contentDescription = profileLabel
                        selected = profileActive
                        role = Role.Tab
                    }
                    .pressable {
                        haptics.light()
                        onSelect(Routes.PROFILE)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(H2Colors.Black)
                        .border(2.dp, if (profileActive) H2Colors.White else H2Colors.BorderStrong, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    MascotStatic(MascotLook(skin, Face.NORMAL), Modifier.size(24.dp))
                }
            }
        }
    }
}

@Composable
private fun NavGlyph(glyph: Glyph, active: Boolean, modifier: Modifier) {
    Canvas(modifier) {
        val unit = size.minDimension / 24f
        val strokeWidth = 2.dp.toPx() / unit
        scale(unit, pivot = Offset.Zero) {
            when (glyph) {
                Glyph.HOME -> {
                    val house = Path().apply {
                        moveTo(3.5f, 10.5f)
                        lineTo(12f, 3.5f)
                        lineTo(20.5f, 10.5f)
                        lineTo(20.5f, 20.5f)
                        lineTo(3.5f, 20.5f)
                        close()
                    }
                    drawGlyph(house, active, strokeWidth)
                    if (active) drawRect(H2Colors.Black, Offset(10f, 14f), Size(4f, 6.5f))
                }
                Glyph.FLAME -> {
                    val flame = Path().apply {
                        moveTo(12f, 2.5f)
                        cubicTo(13.5f, 6.5f, 19f, 9f, 19f, 14.5f)
                        cubicTo(19f, 18.6f, 15.9f, 21.5f, 12f, 21.5f)
                        cubicTo(8.1f, 21.5f, 5f, 18.6f, 5f, 14.5f)
                        cubicTo(5f, 11.2f, 7f, 9.2f, 8.6f, 7.6f)
                        cubicTo(8.8f, 9.6f, 9.8f, 10.8f, 11f, 11.2f)
                        cubicTo(10.6f, 8f, 11f, 5f, 12f, 2.5f)
                        close()
                    }
                    drawGlyph(flame, active, strokeWidth)
                }
                Glyph.BARS -> listOf(Rect(4f, 12f, 7.5f, 20.5f), Rect(10.25f, 4.5f, 13.75f, 20.5f), Rect(16.5f, 8.5f, 20f, 20.5f)).forEach {
                    drawGlyph(Path().apply { addRect(it) }, active, strokeWidth)
                }
                Glyph.BAG -> {
                    val body = Path().apply {
                        moveTo(4.5f, 8f)
                        lineTo(19.5f, 8f)
                        lineTo(18.5f, 21f)
                        lineTo(5.5f, 21f)
                        close()
                    }
                    drawGlyph(body, active, strokeWidth)
                    val handle = Path().apply {
                        moveTo(8.5f, 8f)
                        lineTo(8.5f, 6.5f)
                        arcTo(Rect(8.5f, 3f, 15.5f, 10f), 180f, 180f, false)
                        lineTo(15.5f, 8f)
                    }
                    drawPath(handle, H2Colors.White, style = Stroke(width = strokeWidth))
                }
            }
        }
    }
}

private fun DrawScope.drawGlyph(path: Path, active: Boolean, strokeWidth: Float) {
    if (active) drawPath(path, H2Colors.White) else drawPath(path, H2Colors.White, style = Stroke(width = strokeWidth))
}

@Composable
private fun SnackHost(snack: Snack?, modifier: Modifier, onUndo: (Long) -> Unit, onTimeout: (Long) -> Unit) {
    var shown by remember { mutableStateOf<Snack?>(null) }
    if (snack != null) shown = snack
    LaunchedEffect(snack?.id) {
        val current = snack ?: return@LaunchedEffect
        delay(if (current.undoIntakeId != null) 5_000 else 3_000)
        onTimeout(current.id)
    }
    AnimatedVisibility(
        visible = snack != null,
        modifier = modifier,
        enter = fadeIn(tween(H2Motion.NORMAL)) + slideInVertically(tween(H2Motion.NORMAL)) { it / 2 },
        exit = fadeOut(tween(H2Motion.FAST)) + slideOutVertically(tween(H2Motion.FAST)) { it / 3 },
    ) {
        val content = shown ?: return@AnimatedVisibility
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .card(radius = 16.dp, border = H2Colors.BorderStrong)
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(content.text, style = H2Type.Body, modifier = Modifier.weight(1f).padding(vertical = 12.dp))
            val undoId = content.undoIntakeId
            if (undoId != null) {
                Spacer(Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .height(44.dp)
                        .pressable { onUndo(undoId) }
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(R.string.day_undo), style = H2Type.BodyStrong.copy(color = H2Colors.Accent))
                }
            }
        }
    }
}
