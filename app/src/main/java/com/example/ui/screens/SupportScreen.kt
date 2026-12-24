package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DoubleArrow
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GameCatalog
import com.example.data.PlayerProgress
import com.example.data.SkillBranch
import com.example.data.SkillNodeData
import com.example.manager.SkillTreeManager
import com.example.ui.theme.CrimsonHp
import com.example.ui.theme.DeepSlate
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
 * Màn hình nhánh BỔ TRỢ (Võ Kỹ) tách biệt hoàn toàn với Cây Kỹ Năng:
 * - Mỗi 5 cấp (Lv.5, Lv.10, Lv.15...) nhận +1 Điểm Bổ Trợ.
 * - Trang bị tối đa 2 phép bổ trợ hiển thị ở gần giữa cạnh dưới màn hình chiến đấu.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SupportScreen(
    progress: PlayerProgress,
    onBack: () -> Unit,
    onUpgradeSupport: (String) -> Unit,
    onEquipSupport: (String, Int) -> Unit,
    onUnequipSupport: (Int) -> Unit,
    onResetSupport: () -> Unit
) {
    BackHandler(onBack = onBack)

    var detailNodeId by remember { mutableStateOf<String?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val supportNodes = remember {
        GameCatalog.skillNodes.filter { it.branch == SkillBranch.TECHNIQUE }
    }
    val detailNode = detailNodeId?.let { GameCatalog.getSkillById(it) }
    val spentPoints = remember(progress.supportLevels) { progress.supportLevels.values.sum() }
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidNight)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Header bar (warm gold/amber identity distinct from Skill Tree cyan)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(Color(0xFF1F180D), DeepSlate)))
                .border(1.dp, EmberGold.copy(alpha = 0.45f))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("support_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại", tint = IceWhite)
                }
                Column {
                    Text(
                        text = "PHÉP BỔ TRỢ (VÕ KỸ)",
                        style = MaterialTheme.typography.titleMedium,
                        color = EmberGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "Mỗi 5 cấp nhận +1 Điểm Bổ Trợ • Mốc kế: Lv.${progress.nextSupportPointLevel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MistGray,
                        fontSize = 10.sp
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(EmberGold.copy(alpha = 0.16f))
                        .border(1.2.dp, EmberGold.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "ĐIỂM BỔ TRỢ: ${progress.supportPoints}",
                        style = MaterialTheme.typography.labelLarge,
                        color = EmberGold,
                        fontSize = 11.sp
                    )
                }
                OutlinedButton(
                    onClick = { showResetConfirm = true },
                    enabled = spentPoints > 0,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("reset_support_button")
                ) {
                    Icon(
                        Icons.Filled.Refresh,
                        contentDescription = "Reset điểm bổ trợ",
                        modifier = Modifier.size(16.dp),
                        tint = if (spentPoints > 0) CrimsonHp else MistGray.copy(alpha = 0.4f)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "RESET ($spentPoints)",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (spentPoints > 0) CrimsonHp else MistGray.copy(alpha = 0.4f),
                        fontSize = 10.sp
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF141118), Color(0xFF0A0D18))))
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 2 Equipped Support Slots showcase
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(VoidNight.copy(alpha = 0.72f))
                    .border(1.4.dp, EmberGold.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
                    Text(
                        text = "2 Ô BỔ TRỢ ĐANG MANG",
                        style = MaterialTheme.typography.labelLarge,
                        color = EmberGold,
                        fontSize = 12.sp
                    )
                    Text(
                        text = "Hiển thị ở gần giữa màn hình chiến đấu (tách biệt với 4 ô kỹ năng Ngũ Hành ở góc phải).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MistGray,
                        fontSize = 11.sp
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (slot in 0..1) {
                        val equippedId = progress.equippedSupports[slot]
                        val node = equippedId?.let { GameCatalog.getSkillById(it) }
                        val accent = node?.let { supportColor(it) } ?: EmberGold.copy(alpha = 0.55f)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    if (node != null) detailNodeId = node.id
                                }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (node != null) accent.copy(alpha = 0.24f) else VoidNight.copy(alpha = 0.85f)
                                    )
                                    .border(
                                        width = 2.2.dp,
                                        color = if (node != null) accent else EmberGold.copy(alpha = 0.45f),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (node != null) supportIcon(node) else Icons.Filled.Add,
                                    contentDescription = node?.name ?: "Ô bổ trợ ${slot + 1} trống",
                                    tint = if (node != null) accent else MistGray.copy(alpha = 0.6f),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Text(
                                text = node?.shortLabel?.replace("\n", " ") ?: "Ô ${slot + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (node != null) IceWhite else MistGray.copy(alpha = 0.65f),
                                fontSize = 9.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // All 5 Võ Kỹ Support Spells
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(VoidNight.copy(alpha = 0.65f))
                    .border(1.dp, PanelBorder.copy(alpha = 0.8f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "KHO VÕ KỸ BỔ TRỢ",
                        style = MaterialTheme.typography.labelLarge,
                        color = EmberGold,
                        fontSize = 12.sp
                    )
                    Text(
                        text = "Cấp hiện tại: Lv.${progress.level}",
                        style = MaterialTheme.typography.labelSmall,
                        color = StormCyan,
                        fontSize = 10.sp
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    supportNodes.forEach { node ->
                        SupportSkillCard(
                            node = node,
                            progress = progress,
                            onClick = { detailNodeId = node.id }
                        )
                    }
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = PanelSlate,
            title = { Text("Reset điểm bổ trợ?", color = IceWhite, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Hoàn lại toàn bộ $spentPoints điểm bổ trợ đã dùng (không ảnh hưởng đến Cây Kỹ Năng).",
                    color = MistGray,
                    fontSize = 12.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetSupport()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonHp, contentColor = IceWhite),
                    modifier = Modifier.height(48.dp).testTag("confirm_reset_support_button")
                ) { Text("RESET NGAY") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("HỦY", color = MistGray) }
            }
        )
    }

    if (detailNode != null) {
        SupportDetailDialog(
            node = detailNode,
            progress = progress,
            onDismiss = { detailNodeId = null },
            onUpgrade = { onUpgradeSupport(detailNode.id) },
            onEquip = { slot -> onEquipSupport(detailNode.id, slot) },
            onUnequip = onUnequipSupport
        )
    }
}

@Composable
private fun SupportSkillCard(
    node: SkillNodeData,
    progress: PlayerProgress,
    onClick: () -> Unit
) {
    val lvl = progress.supportLevels[node.id] ?: 0
    val unlocked = lvl > 0
    val canUp = SkillTreeManager.canUpgradeSupport(progress, node)
    val accent = supportColor(node)
    val equippedSlot = progress.equippedSupports.entries.firstOrNull { it.value == node.id }?.key

    Column(
        modifier = Modifier
            .width(120.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (unlocked) DeepSlate else VoidNight.copy(alpha = 0.78f))
            .border(
                width = if (equippedSlot != null) 2.2.dp else 1.2.dp,
                color = when {
                    equippedSlot != null -> EmberGold
                    unlocked -> accent.copy(alpha = 0.8f)
                    canUp -> EmberGold.copy(alpha = 0.75f)
                    else -> PanelBorder
                },
                shape = RoundedCornerShape(14.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag("support_node_${node.id}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(modifier = Modifier.size(50.dp), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = if (unlocked) 0.28f else 0.12f))
                    .border(1.8.dp, accent.copy(alpha = if (unlocked) 0.96f else 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = supportIcon(node),
                    contentDescription = node.name,
                    tint = if (unlocked || canUp) accent else MistGray.copy(alpha = 0.5f),
                    modifier = Modifier.size(24.dp)
                )
            }
            if (equippedSlot != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(EmberGold),
                    contentAlignment = Alignment.Center
                ) {
                    Text("B${equippedSlot + 1}", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = VoidNight)
                }
            }
        }
        Text(
            text = node.name,
            style = MaterialTheme.typography.labelLarge,
            color = if (unlocked) IceWhite else MistGray,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = if (unlocked) "Lv.$lvl/${node.maxLevel} • CD ${node.cooldownSec}s" else "Chưa học • CD ${node.cooldownSec}s",
            style = MaterialTheme.typography.labelSmall,
            color = if (unlocked) EmberGold else MistGray.copy(alpha = 0.65f),
            fontSize = 9.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun SupportDetailDialog(
    node: SkillNodeData,
    progress: PlayerProgress,
    onDismiss: () -> Unit,
    onUpgrade: () -> Unit,
    onEquip: (Int) -> Unit,
    onUnequip: (Int) -> Unit
) {
    val curLvl = progress.supportLevels[node.id] ?: 0
    val unlocked = curLvl > 0
    val canUpgrade = SkillTreeManager.canUpgradeSupport(progress, node)
    val accent = supportColor(node)
    val equippedSlot = progress.equippedSupports.entries.firstOrNull { it.value == node.id }?.key

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PanelSlate,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.24f))
                        .border(1.6.dp, accent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(supportIcon(node), contentDescription = node.name, tint = accent, modifier = Modifier.size(22.dp))
                }
                Column {
                    Text(node.name, style = MaterialTheme.typography.titleMedium, color = IceWhite, fontWeight = FontWeight.Bold)
                    Text(
                        "Lv.$curLvl / ${node.maxLevel} • Phép Bổ Trợ",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (unlocked) EmberGold else MistGray,
                        fontSize = 10.sp
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(node.description, style = MaterialTheme.typography.bodyMedium, color = MistGray, fontSize = 12.sp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(VoidNight.copy(alpha = 0.65f))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Năng lượng: ${node.energyCost.toInt()}", style = MaterialTheme.typography.labelSmall, color = StormCyan, fontSize = 10.sp)
                    Text("Hồi chiêu: ${node.cooldownSec}s", style = MaterialTheme.typography.labelSmall, color = EmberGold, fontSize = 10.sp)
                }

                if (!unlocked && progress.supportPoints <= 0) {
                    Text(
                        "Cần đạt Lv.${progress.nextSupportPointLevel} để nhận thêm 1 Điểm Bổ Trợ.",
                        color = EmberGold,
                        fontSize = 10.sp
                    )
                }

                if (unlocked) {
                    Text("GẮN VÀO Ô BỔ TRỢ:", style = MaterialTheme.typography.labelSmall, color = EmberGold, fontSize = 9.sp)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (slot in 0..1) {
                            val isHere = equippedSlot == slot
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isHere) EmberGold.copy(alpha = 0.25f) else VoidNight.copy(alpha = 0.72f)
                                    )
                                    .border(
                                        width = if (isHere) 2.dp else 1.dp,
                                        color = if (isHere) EmberGold else PanelBorder,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable {
                                        if (isHere) onUnequip(slot) else onEquip(slot)
                                    }
                                    .testTag("equip_support_slot_$slot"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isHere) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Filled.Check, contentDescription = null, tint = EmberGold, modifier = Modifier.size(14.dp))
                                        Text("Bổ Trợ ${slot + 1}", fontSize = 11.sp, color = EmberGold, fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    Text("Ô Bổ Trợ ${slot + 1}", fontSize = 11.sp, color = IceWhite)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onUpgrade,
                enabled = canUpgrade,
                colors = ButtonDefaults.buttonColors(containerColor = EmberGold, contentColor = VoidNight),
                modifier = Modifier.height(48.dp).testTag("upgrade_support_button")
            ) {
                Text(
                    when {
                        curLvl >= node.maxLevel -> "ĐÃ TỐI ĐA"
                        unlocked -> "NÂNG CẤP (1 ĐBT)"
                        else -> "HỌC (1 ĐBT)"
                    },
                    fontSize = 11.sp
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ĐÓNG", color = MistGray) }
        }
    )
}

internal fun supportColor(node: SkillNodeData): Color = when (node.id) {
    "tech_shadow_clone" -> StormCyan
    "tech_crimson_wave" -> CrimsonHp
    "tech_jade_guard" -> JadeEnergy
    "tech_thunder_step" -> EmberGold
    "tech_blade_storm" -> MysticViolet
    else -> EmberGold
}

internal fun supportIcon(node: SkillNodeData): ImageVector = when (node.id) {
    "tech_shadow_clone" -> Icons.Filled.GroupAdd
    "tech_crimson_wave" -> Icons.Filled.FlashOn
    "tech_jade_guard" -> Icons.Filled.Shield
    "tech_thunder_step" -> Icons.Filled.DoubleArrow
    "tech_blade_storm" -> Icons.Filled.AutoAwesome
    else -> Icons.Filled.Bolt
}
