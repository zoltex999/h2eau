package dev.zoltex.h2eau.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.zoltex.h2eau.R
import dev.zoltex.h2eau.data.repository.TodaySnapshot
import dev.zoltex.h2eau.domain.economy.Economy
import dev.zoltex.h2eau.domain.economy.SkinId
import dev.zoltex.h2eau.domain.formatMl
import dev.zoltex.h2eau.domain.streak.StreakEngine
import dev.zoltex.h2eau.ui.MainViewModel
import dev.zoltex.h2eau.ui.components.ConfirmDialog
import dev.zoltex.h2eau.ui.components.SkinTile
import dev.zoltex.h2eau.ui.components.TopBar
import dev.zoltex.h2eau.ui.components.card
import dev.zoltex.h2eau.ui.components.pressable
import dev.zoltex.h2eau.ui.components.rememberHaptics
import dev.zoltex.h2eau.ui.pixel.Chest
import dev.zoltex.h2eau.ui.pixel.ChestState
import dev.zoltex.h2eau.ui.pixel.PixelGrid
import dev.zoltex.h2eau.ui.pixel.PixelSprites
import dev.zoltex.h2eau.ui.theme.H2Colors
import dev.zoltex.h2eau.ui.theme.H2Type

private val SHOP_SKINS = SkinId.entries.filter { it.price != null }

@Composable
fun ShopScreen(viewModel: MainViewModel, today: TodaySnapshot?, onSeeAll: () -> Unit) {
    val snapshot = today ?: return
    val haptics = rememberHaptics()
    val wallet = snapshot.wallet
    val ready = wallet.pendingChests.isNotEmpty()
    val wheelAvailable by viewModel.wheelAvailable.collectAsStateWithLifecycle()
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        TopBar(snapshot.streak, wallet.gems)
        WheelCard(wheelAvailable) {
            haptics.strong()
            viewModel.spinWheel()
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .fillMaxWidth()
                .card(border = if (ready) H2Colors.Accent else H2Colors.BorderStrong)
                .pressable(enabled = ready) {
                    haptics.strong()
                    viewModel.openChest()
                }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.shop_chest_title), style = H2Type.Label)
                Spacer(Modifier.height(6.dp))
                Text(
                    if (ready) stringResource(R.string.shop_chest_ready) else stringResource(R.string.shop_chest_progress, wallet.chestProgress),
                    style = H2Type.Title,
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(StreakEngine.CHEST_DAYS) { index ->
                        Box(
                            Modifier
                                .size(width = 22.dp, height = 6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (ready || index < wallet.chestProgress) H2Colors.Accent else H2Colors.LockedBody),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(stringResource(if (ready) R.string.shop_chest_ready_hint else R.string.shop_chest_hint), style = H2Type.Small)
            }
            Chest(if (ready) ChestState.READY else ChestState.CLOSED, Modifier.size(104.dp))
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .fillMaxWidth()
                .card()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PixelGrid(PixelSprites.ICE, Modifier.size(40.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.shop_freeze_title), style = H2Type.Number.copy(fontSize = H2Type.Body.fontSize))
                Text(stringResource(R.string.shop_freeze_desc, wallet.freezes), style = H2Type.Small)
            }
            Row(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(H2Colors.White)
                    .pressable {
                        haptics.confirm()
                        viewModel.buyFreeze()
                    }
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PixelGrid(PixelSprites.GEM, Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text(Economy.FREEZE_PRICE.toString(), style = H2Type.BodyStrong.copy(color = H2Colors.Black))
            }
        }
        Spacer(Modifier.height(20.dp))
        Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.shop_skins), style = H2Type.Body, modifier = Modifier.weight(1f))
            Box(
                Modifier
                    .heightIn(min = 44.dp)
                    .pressable(onClick = onSeeAll),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.shop_see_all, snapshot.inventory.owned.size), style = H2Type.Small)
            }
        }
        Spacer(Modifier.height(8.dp))
        SkinGrid(viewModel, snapshot, SHOP_SKINS)
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun WheelCard(available: Boolean, onSpin: () -> Unit) {
    Row(
        modifier = Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth()
            .card(border = if (available) H2Colors.Accent else H2Colors.Border)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.shop_wheel_title), style = H2Type.Label)
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.shop_wheel_desc), style = H2Type.Small)
        }
        if (available) {
            Box(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(H2Colors.Accent)
                    .pressable(onClick = onSpin)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.shop_wheel_spin), style = H2Type.Button.copy(fontSize = H2Type.Small.fontSize))
            }
        } else {
            Text(stringResource(R.string.shop_wheel_done), style = H2Type.Small)
        }
    }
}

@Composable
fun SkinsScreen(viewModel: MainViewModel, today: TodaySnapshot?) {
    val snapshot = today ?: return
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        TopBar(snapshot.streak, snapshot.wallet.gems, title = stringResource(R.string.skins_title))
        SkinCollection(viewModel, snapshot)
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun SkinCollection(viewModel: MainViewModel, snapshot: TodaySnapshot) {
    Row(Modifier.padding(horizontal = 20.dp)) {
        Text(stringResource(R.string.skins_collection), style = H2Type.Body, modifier = Modifier.weight(1f))
        Text(stringResource(R.string.skins_count, snapshot.inventory.owned.size), style = H2Type.Small)
    }
    Spacer(Modifier.height(8.dp))
    SkinGrid(viewModel, snapshot, SkinId.entries)
}

@Composable
private fun SkinGrid(viewModel: MainViewModel, snapshot: TodaySnapshot, skins: List<SkinId>) {
    val haptics = rememberHaptics()
    val names = stringArrayResource(R.array.skin_names)
    var buying by remember { mutableStateOf<SkinId?>(null) }
    Column(
        Modifier.padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        skins.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { skin ->
                    val owned = skin in snapshot.inventory.owned
                    SkinTile(
                        skin = skin,
                        owned = owned,
                        equipped = skin == snapshot.inventory.equipped,
                        modifier = Modifier.weight(1f),
                    ) {
                        when {
                            owned -> {
                                haptics.confirm()
                                viewModel.equip(skin)
                            }
                            skin.price != null -> buying = skin
                            else -> haptics.light()
                        }
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
    buying?.let { skin ->
        ConfirmDialog(
            title = names[skin.ordinal],
            body = stringResource(R.string.chip_gems, skin.price ?: 0),
            confirm = "${formatMl(skin.price ?: 0)} ◆",
            onConfirm = {
                buying = null
                haptics.strong()
                viewModel.buySkin(skin)
            },
            onDismiss = { buying = null },
        )
    }
}
