package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.BattleScreen
import com.example.ui.screens.BlacksmithScreen
import com.example.ui.screens.SkillTreeScreen
import com.example.ui.screens.StageSelectScreen
import com.example.ui.screens.SupportScreen
import com.example.ui.screens.TitleScreen
import com.example.ui.theme.VoidNight
import com.example.ui.theme.YourAdventureTheme
import com.example.viewmodel.GameScreen
import com.example.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            YourAdventureTheme {
                val vm: GameViewModel = viewModel()
                val screen by vm.screen.collectAsStateWithLifecycle()
                val progress by vm.progress.collectAsStateWithLifecycle()
                val stats by vm.stats.collectAsStateWithLifecycle()
                val snapshot by vm.renderSnapshot.collectAsStateWithLifecycle()
                val isPaused by vm.isPaused.collectAsStateWithLifecycle()
                val toastMessage by vm.toastMessage.collectAsStateWithLifecycle()
                val worldLoading by vm.worldLoading.collectAsStateWithLifecycle()

                val snackbarHostState = remember { SnackbarHostState() }
                LaunchedEffect(toastMessage) {
                    toastMessage?.let {
                        snackbarHostState.showSnackbar(it)
                        vm.clearToast()
                    }
                }

                Scaffold(
                    containerColor = VoidNight,
                    snackbarHost = { SnackbarHost(snackbarHostState) }
                ) { _ ->
                    Box(modifier = Modifier.fillMaxSize()) {
                        when (screen) {
                            GameScreen.TITLE -> TitleScreen(
                                progress = progress,
                                stats = stats,
                                onPlayClick = { vm.enterOpenWorld() },
                                onStagesClick = { vm.navigateTo(GameScreen.STAGE_SELECT) },
                                onSkillTreeClick = { vm.navigateTo(GameScreen.SKILL_TREE) },
                                onSupportClick = { vm.navigateTo(GameScreen.SUPPORT) },
                                onBlacksmithClick = { vm.navigateTo(GameScreen.BLACKSMITH) }
                            )
                            GameScreen.STAGE_SELECT -> StageSelectScreen(
                                progress = progress,
                                activeWorldId = snapshot.worldId,
                                onBack = { vm.navigateTo(GameScreen.TITLE) },
                                onSelectWorld = { worldId, spId -> vm.travelToWorld(worldId, spId) }
                            )
                            GameScreen.SKILL_TREE -> SkillTreeScreen(
                                progress = progress,
                                onBack = { vm.returnFromSubmenu() },
                                onUpgrade = { vm.upgradeSkill(it) },
                                onEquip = { id, slot -> vm.equipActiveSkill(id, slot) },
                                onUnequip = { slot -> vm.unequipSlot(slot) },
                                onResetSkills = { vm.resetSkills() }
                            )
                            GameScreen.SUPPORT -> SupportScreen(
                                progress = progress,
                                onBack = { vm.returnFromSubmenu() },
                                onUpgradeSupport = { vm.upgradeSupport(it) },
                                onEquipSupport = { id, slot -> vm.equipSupport(id, slot) },
                                onUnequipSupport = { slot -> vm.unequipSupport(slot) },
                                onResetSupport = { vm.resetSupportSkills() }
                            )
                            GameScreen.BLACKSMITH -> BlacksmithScreen(
                                progress = progress,
                                onBack = { vm.returnFromSubmenu() },
                                onCraft = { vm.craftItem(it) },
                                onEnhance = { vm.enhanceItem(it) },
                                onEquip = { vm.equipItem(it) }
                            )
                            GameScreen.BATTLE -> BattleScreen(
                                viewModel = vm,
                                snapshot = snapshot,
                                progress = progress,
                                isPaused = isPaused,
                                onExitToHome = { vm.navigateTo(GameScreen.TITLE) },
                                onOpenWorldMap = { vm.navigateTo(GameScreen.STAGE_SELECT) },
                                onOpenSubmenu = { target -> vm.openSubmenuFromBattle(target) }
                            )
                        }

                        // World Transition Reload Overlay
                        worldLoading?.let { wl ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Brush.verticalGradient(listOf(Color(0xFF060B18), VoidNight))),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(Color(0xFF0E172A).copy(alpha = 0.94f))
                                        .border(2.dp, wl.accentColor, RoundedCornerShape(18.dp))
                                        .padding(horizontal = 36.dp, vertical = 28.dp)
                                ) {
                                    Text(
                                        text = "THẾ GIỚI ${wl.index} / 8",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = wl.accentColor,
                                        fontSize = 13.sp
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = wl.name.uppercase(),
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = Color.White,
                                        fontSize = 22.sp
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = wl.subtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color(0xFFB4C3D9),
                                        fontSize = 12.sp
                                    )
                                    if (wl.bossHpText.isNotEmpty()) {
                                        Spacer(Modifier.height(10.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(wl.accentColor.copy(alpha = 0.16f))
                                                .border(1.dp, wl.accentColor.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                                                .padding(horizontal = 12.dp, vertical = 4.dp)
                                        ) {
                                            Text(wl.bossHpText, style = MaterialTheme.typography.labelMedium, color = wl.accentColor, fontSize = 11.sp)
                                        }
                                    }
                                    Spacer(Modifier.height(18.dp))
                                    CircularProgressIndicator(
                                        color = wl.accentColor,
                                        strokeWidth = 3.dp,
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = "ĐANG TẢI BẢN ĐỒ (16000 × 9600)...",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF94A3B8),
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
