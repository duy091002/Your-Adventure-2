package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GameCatalog
import com.example.data.PlayerProgress
import com.example.data.TriggerKind
import com.example.ui.theme.CrimsonHp
import com.example.ui.theme.EmberGold
import com.example.ui.theme.IceWhite
import com.example.ui.theme.JadeEnergy
import com.example.ui.theme.MistGray
import com.example.ui.theme.MysticViolet
import com.example.ui.theme.PanelBorder
import com.example.ui.theme.PanelSlate
import com.example.ui.theme.StormCyan
import com.example.ui.theme.VoidNight

/**
 * Bản đồ 8 Thế Giới độc lập (mỗi thế giới = 1 bản đồ cực rộng 16000 × 9600).
 * Khi chuyển qua thế giới khác, hệ thống sẽ tải lại toàn bộ bản đồ mới.
 */
@Composable
fun StageSelectScreen(
    progress: PlayerProgress,
    activeWorldId: String,
    onBack: () -> Unit,
    onSelectWorld: (worldId: String, savePointId: String?) -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedWorldId by remember(activeWorldId) { mutableStateOf(activeWorldId) }
    val selectedWorld = GameCatalog.getWorldById(selectedWorldId)
    val selectedBoss = selectedWorld.ambushTriggers.firstOrNull { it.kind == TriggerKind.BOSS }
    val selectedElite = selectedWorld.ambushTriggers.firstOrNull { it.kind == TriggerKind.ELITE }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0C1426), VoidNight)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("stage_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại", tint = IceWhite)
                }
                Spacer(Modifier.width(4.dp))
                Column {
                    Text(
                        "8 THẾ GIỚI • 16000 × 9600 MỖI BẢN ĐỒ",
                        style = MaterialTheme.typography.headlineMedium,
                        color = IceWhite,
                        fontSize = 16.sp
                    )
                    Text(
                        "1 map = 1 thế giới • Qua thế giới mới tự tải lại • Boss ×10 HP cũ • Tinh Anh ×5 HP Boss cũ",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MistGray,
                        fontSize = 10.sp
                    )
                }
            }
            val clearedBossCount = GameCatalog.worlds.count { w ->
                w.ambushTriggers.any { it.kind == TriggerKind.BOSS && it.id in progress.defeatedTriggers }
            }
            Text(
                text = "ĐÃ HẠ BOSS: $clearedBossCount/8",
                style = MaterialTheme.typography.labelLarge,
                color = JadeEnergy,
                fontSize = 11.sp
            )
        }

        Spacer(Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // Left: Selected World Map Preview & Launch Panel
            Column(
                modifier = Modifier
                    .weight(1.3f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0B1324))
                    .border(1.5.dp, selectedWorld.accentColor.copy(alpha = 0.68f), RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            "THẾ GIỚI ${selectedWorld.index}/8 • ${selectedWorld.name.uppercase()}",
                            style = MaterialTheme.typography.titleMedium,
                            color = selectedWorld.accentColor,
                            fontSize = 14.sp
                        )
                        Text(selectedWorld.subtitle, style = MaterialTheme.typography.bodyMedium, color = MistGray, fontSize = 11.sp)
                    }
                    Text(
                        "LV.${selectedWorld.recommendedLevel}+",
                        style = MaterialTheme.typography.labelLarge,
                        color = EmberGold,
                        fontSize = 12.sp
                    )
                }

                // Map Canvas Preview
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF070C18))
                        .border(1.dp, selectedWorld.accentColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                        .padding(8.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val sx = size.width / GameCatalog.WORLD_WIDTH
                        val sy = size.height / GameCatalog.WORLD_HEIGHT

                        // Atmospheric tint background
                        drawRect(color = selectedWorld.overlayTint.copy(alpha = 0.55f))

                        // Connecting roads
                        val spMap = selectedWorld.savePoints.associateBy { it.id }
                        selectedWorld.roadLinks.forEach { (fromId, toId) ->
                            val a = spMap[fromId] ?: return@forEach
                            val b = spMap[toId] ?: return@forEach
                            drawLine(
                                color = selectedWorld.accentColor.copy(alpha = 0.35f),
                                start = Offset(a.x * sx, a.y * sy),
                                end = Offset(b.x * sx, b.y * sy),
                                strokeWidth = 2.dp.toPx()
                            )
                        }

                        // Monster camps (12)
                        selectedWorld.monsterCamps.forEach { camp ->
                            drawCircle(
                                color = CrimsonHp.copy(alpha = 0.65f),
                                radius = 4.5.dp.toPx(),
                                center = Offset(camp.x * sx, camp.y * sy)
                            )
                        }

                        // Elites & Boss
                        selectedWorld.ambushTriggers.forEach { tr ->
                            val c = if (tr.kind == TriggerKind.BOSS) MysticViolet else EmberGold
                            val r = if (tr.kind == TriggerKind.BOSS) 9.dp.toPx() else 6.5.dp.toPx()
                            drawCircle(color = c.copy(alpha = 0.35f), radius = r * 1.45f, center = Offset(tr.x * sx, tr.y * sy))
                            drawCircle(color = c, radius = r, center = Offset(tr.x * sx, tr.y * sy), style = Stroke(width = 2.dp.toPx()))
                        }

                        // Save Points (4)
                        selectedWorld.savePoints.forEach { sp ->
                            val unlocked = sp.id in progress.unlockedSavePoints
                            val active = sp.id == progress.lastSavePointId
                            val c = if (active) JadeEnergy else if (unlocked) StormCyan else Color.Gray
                            drawRect(
                                color = c,
                                topLeft = Offset(sp.x * sx - 5.dp.toPx(), sp.y * sy - 5.dp.toPx()),
                                size = Size(10.dp.toPx(), 10.dp.toPx())
                            )
                        }

                        // Portals
                        listOfNotNull(selectedWorld.prevPortal, selectedWorld.nextPortal).forEach { p ->
                            drawCircle(color = p.accentColor, radius = 6.dp.toPx(), center = Offset(p.x * sx, p.y * sy))
                            drawCircle(color = Color.White, radius = 2.6.dp.toPx(), center = Offset(p.x * sx, p.y * sy))
                        }
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .clip(RoundedCornerShape(8.dp))
                            .background(VoidNight.copy(alpha = 0.85f))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LegendDot("Lưu", JadeEnergy)
                        LegendDot("Quái", CrimsonHp)
                        LegendDot("Tinh Anh", EmberGold)
                        LegendDot("Boss", MysticViolet)
                        LegendDot("Cổng", selectedWorld.accentColor)
                    }
                }

                // Stats row showing rebalanced HP
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Tinh Anh (×2): ${selectedElite?.maxHp?.toInt() ?: 0} HP • Công ${selectedElite?.damage?.toInt() ?: 0}",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmberGold,
                        fontSize = 10.sp
                    )
                    Text(
                        text = "Boss: ${selectedBoss?.maxHp?.toInt() ?: 0} HP • Công ${selectedBoss?.damage?.toInt() ?: 0}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MysticViolet,
                        fontSize = 10.sp
                    )
                }

                // Quick shrine chips inside selected world
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(selectedWorld.savePoints, key = { it.id }) { sp ->
                        val unlocked = sp.id in progress.unlockedSavePoints || sp.id == selectedWorld.savePoints.first().id
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (unlocked) PanelSlate else Color(0xFF0E1420))
                                .border(1.dp, if (unlocked) StormCyan.copy(alpha = 0.55f) else PanelBorder, RoundedCornerShape(8.dp))
                                .clickable(enabled = unlocked) { onSelectWorld(selectedWorld.id, sp.id) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Filled.LocationOn, contentDescription = null, tint = if (unlocked) StormCyan else MistGray, modifier = Modifier.size(13.dp))
                                Text(sp.name, style = MaterialTheme.typography.labelSmall, color = if (unlocked) IceWhite else MistGray, fontSize = 9.sp)
                            }
                        }
                    }
                }

                Button(
                    onClick = { onSelectWorld(selectedWorld.id, selectedWorld.savePoints.first().id) },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = selectedWorld.accentColor, contentColor = VoidNight),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_enter_world_${selectedWorld.index}")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (selectedWorld.id == activeWorldId) "TẢI LẠI THẾ GIỚI ${selectedWorld.index}" else "VÀO THẾ GIỚI ${selectedWorld.index}: ${selectedWorld.name.uppercase()}",
                        style = MaterialTheme.typography.labelLarge,
                        fontSize = 12.sp
                    )
                }
            }

            // Right: All 8 Worlds Selector List
            LazyColumn(
                modifier = Modifier.weight(0.95f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                items(GameCatalog.worlds, key = { it.id }) { world ->
                    val isSelected = world.id == selectedWorld.id
                    val isActive = world.id == activeWorldId
                    val bossDef = world.ambushTriggers.firstOrNull { it.kind == TriggerKind.BOSS }
                    val bossCleared = bossDef != null && bossDef.id in progress.defeatedTriggers

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) Color(0xFF162238) else PanelSlate)
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) world.accentColor else if (isActive) JadeEnergy.copy(alpha = 0.7f) else PanelBorder,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { selectedWorldId = world.id }
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                            .testTag("world_card_${world.index}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(world.accentColor.copy(alpha = 0.22f))
                                        .border(1.dp, world.accentColor, RoundedCornerShape(6.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text("TG ${world.index}", style = MaterialTheme.typography.labelSmall, color = world.accentColor, fontSize = 9.sp)
                                }
                                Text(world.name, style = MaterialTheme.typography.titleMedium, color = IceWhite, fontSize = 13.sp)
                            }
                            if (bossCleared) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = "Đã hạ Boss", tint = JadeEnergy, modifier = Modifier.size(16.dp))
                            } else if (isActive) {
                                Text("ĐANG Ở", style = MaterialTheme.typography.labelSmall, color = JadeEnergy, fontSize = 8.sp)
                            } else {
                                Text("LV.${world.recommendedLevel}+", style = MaterialTheme.typography.labelSmall, color = EmberGold, fontSize = 9.sp)
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            "Boss: ${bossDef?.name ?: "-"} (${bossDef?.maxHp?.toInt() ?: 0} HP) • 12 bãi quái",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MistGray,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(7.dp).clip(RoundedCornerShape(2.dp)).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = IceWhite, fontSize = 8.sp)
    }
}
