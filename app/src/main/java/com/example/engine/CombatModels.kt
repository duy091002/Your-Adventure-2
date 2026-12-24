package com.example.engine

import androidx.compose.ui.graphics.Color
import com.example.data.AmbushTriggerDef
import com.example.data.BossTheme
import com.example.data.ElementType
import com.example.data.MaterialType
import com.example.data.SavePointDef
import com.example.data.WorldPortalDef

enum class EnemyKind { IMP, RONIN, VANGUARD, BOSS }
enum class GamePhase { EXPLORING, BOSS_FIGHT, DEFEAT }
enum class TelegraphShape { CIRCLE, LINE, RING }

data class Vec2(val x: Float = 0f, val y: Float = 0f) {
    fun length(): Float = kotlin.math.sqrt(x * x + y * y)
    fun normalized(): Vec2 {
        val len = length()
        return if (len > 0.001f) Vec2(x / len, y / len) else Vec2(1f, 0f)
    }
}

data class PlayerState(
    val x: Float = 1200f,
    val y: Float = 5240f,
    val facingX: Float = 1f,
    val facingY: Float = 0f,
    val radius: Float = 24f,
    val hp: Float = 600f,
    val maxHp: Float = 600f,
    val energy: Float = 100f,
    val maxEnergy: Float = 100f,
    val shield: Float = 0f,
    val shieldTimer: Float = 0f,
    val isMoving: Boolean = false,
    val animTime: Float = 0f,
    val attackTimer: Float = 0f,
    val dashTimer: Float = 0f,
    val dashCooldown: Float = 0f,
    val dashDirX: Float = 1f,
    val dashDirY: Float = 0f,
    val hitFlashTimer: Float = 0f,
    val invulnTimer: Float = 0f,
    val comboCount: Int = 0,
    val comboResetTimer: Float = 0f,
    val swordComboStep: Int = 0,
    val swordComboResetTimer: Float = 0f,
    val isCharging: Boolean = false,
    val chargeTime: Float = 0f,
    val chargeRatio: Float = 0f,
    val isBreathingFire: Boolean = false,
    val fireBreathAngle: Float = 0f,
    val fireBreathRange: Float = 250f,
    val fireBreathHalfAngleRad: Float = 0.36f,
    val fireBreathHoldSec: Float = 0f,
    val isChargingWindSphere: Boolean = false,
    val windSphereChargeSec: Float = 0f,
    val windSphereChargeRatio: Float = 0f,
    val windSpherePullRadius: Float = 225f,
    val isWaterCharging: Boolean = false,
    val waterChargeMode: Int = 0, // 1 = Đại Hồng Thủy, 2 = Thủy Tinh Vũ
    val waterChargeSec: Float = 0f,
    val waterChargeRatio: Float = 0f,
    val waterAimAngle: Float = 0f,
    // Hệ Mộc: Giữ–Thả Rễ Trói & bộ đếm Hình Nhân
    val isMocChanneling: Boolean = false,
    val mocHoldSec: Float = 0f,
    val mocHoldRatio: Float = 0f,
    val mocAimAngle: Float = 0f,
    val mocSummonSmallCount: Int = 0,
    val mocSummonGiantCount: Int = 0,
    // Hệ Phong: Vòm Gió Hút (Hold–Release)
    val isWindVortexChanneling: Boolean = false,
    val windVortexHoldSec: Float = 0f,
    val windVortexRatio: Float = 0f,
    val windVortexRadius: Float = 145f,
    // Hệ Lôi: Tụ Sét & Lướt / Tốc Biến
    val isLoiCharging: Boolean = false,
    val loiChargeSec: Float = 0f,
    val loiChargeRatio: Float = 0f,
    // Hệ Thổ: Tụ Thần, Hóa Thần & Đánh Thường Cường Hóa
    val isThoCharging: Boolean = false,
    val thoChargeRatio: Float = 0f,
    val isHoaThan: Boolean = false,
    val hoaThanTimer: Float = 0f,
    val hoaThanMaxTimer: Float = 8f,
    val hoaThanAttackCd: Float = 0f,
    val hoaThanArmorBonus: Float = 0f
)

data class ShadowCloneEntity(
    val id: Int,
    var x: Float,
    var y: Float,
    var facingX: Float = 1f,
    var life: Float,
    val maxLife: Float,
    val damagePerHit: Float,
    var attackCooldown: Float = 0.2f,
    var attackAnimTimer: Float = 0f,
    var animTime: Float = 0f
)

/**
 * Poolable entity cho Hình Nhân Mộc (Nhỏ / Khổng Lồ).
 * Tái sử dụng qua ObjectPool<MocSummonEntity> để không giật lag khi đạt giới hạn mềm 50 hình nhân nhỏ.
 */
class MocSummonEntity {
    var active: Boolean = false
    var id: Int = 0
    var isGiant: Boolean = false
    var x: Float = 0f
    var y: Float = 0f
    var facingX: Float = 1f
    var radius: Float = 18f
    var hp: Float = 100f
    var maxHp: Float = 100f
    var atk: Float = 10f
    var attackCooldown: Float = 0.25f
    var attackAnimTimer: Float = 0f
    var hitFlashTimer: Float = 0f
    var animTime: Float = 0f
    var mergePulseTimer: Float = 0f
}

data class MocSummonSnapshot(
    val id: Int,
    val isGiant: Boolean,
    val x: Float,
    val y: Float,
    val facingX: Float,
    val radius: Float,
    val hp: Float,
    val maxHp: Float,
    val attackAnimTimer: Float,
    val hitFlashTimer: Float,
    val animTime: Float,
    val mergePulseTimer: Float
)

/**
 * Poolable entity cho Thiên Thạch (hệ Thổ — Tap).
 * Delay 0.5s rồi nổ AOE bán kính 2m (100px), gây 80% ATK và làm chậm 50% trong 2s.
 */
class MeteorEntity {
    var active: Boolean = false
    var id: Int = 0
    var targetX: Float = 0f
    var targetY: Float = 0f
    var delayRemaining: Float = 0.5f
    var maxDelay: Float = 0.5f
    var radius: Float = 100f
    var damage: Float = 40f
    var slowSec: Float = 2.0f
}

data class MeteorSnapshot(
    val id: Int,
    val targetX: Float,
    val targetY: Float,
    val delayRemaining: Float,
    val maxDelay: Float,
    val radius: Float
)

data class MocGreatTreeEntity(
    val id: Int,
    val x: Float,
    val y: Float,
    var life: Float,
    val maxLife: Float,
    val radius: Float,
    val rootSec: Float,
    val poisonSec: Float,
    var sproutTimer: Float = 0f,
    var animTime: Float = 0f,
    var boundEnemyIds: List<Int> = emptyList()
)

data class EnemyEntity(
    val id: Int,
    val kind: EnemyKind,
    val bossTheme: BossTheme = BossTheme.RAIN_VILLAGE,
    val name: String,
    var x: Float,
    var y: Float,
    val homeX: Float = x,
    val homeY: Float = y,
    val campId: String? = null,
    val triggerId: String? = null,
    val isElite: Boolean = false,
    val xpReward: Int = 25,
    val goldReward: Int = 18,
    var facingX: Float = -1f,
    var radius: Float,
    var hp: Float,
    val maxHp: Float,
    val hpBars: Int = 1,
    val damage: Float,
    val moveSpeed: Float,
    var attackCooldown: Float = 1.2f,
    var animTime: Float = 0f,
    var hitFlashTimer: Float = 0f,
    var stunTimer: Float = 0f,
    var rootTimer: Float = 0f,
    var slowTimer: Float = 0f,
    var blindTimer: Float = 0f,
    var airHeight: Float = 0f,
    var airVelY: Float = 0f,
    var freezeTimer: Float = 0f,
    // Debuff chuyên biệt hệ Mộc / Hỏa Bồi Rễ / Thổ Thiên Thạch
    var rootBindTimer: Float = 0f,          // "Bị Trói Bởi Rễ"
    var poisonDotTimer: Float = 0f,         // Độc 5% máu tối đa / giây trong 5s
    var poisonTickTimer: Float = 0f,
    var burningSpreadTimer: Float = 0f,     // "Đốt Cháy Lan" 5% ATK / giây trong 3s
    var burningSpreadTickTimer: Float = 0f,
    var earthSlowTimer: Float = 0f,         // Thiên Thạch làm chậm 50% trong 2s
    val marks: MutableList<ElementType> = mutableListOf(),
    var markTimer: Float = 0f,
    var loiDanTimer: Float = 0f,
    var loiDanGroupId: Int = 0,
    val chainElements: MutableSet<ElementType> = linkedSetOf(),
    var chainTimer: Float = 0f,
    var phase: Int = 1,
    var patternIndex: Int = 0
)

class ProjectileEntity {
    var active: Boolean = false
    var fromPlayer: Boolean = true
    var x: Float = 0f
    var y: Float = 0f
    var vx: Float = 0f
    var vy: Float = 0f
    var radius: Float = 10f
    var damage: Float = 20f
    var life: Float = 0f
    var color: Color = Color.Cyan
    var pierce: Boolean = false
    var hitIds: MutableSet<Int> = mutableSetOf()
    var isCrescent: Boolean = false
    var stunSec: Float = 0f
    var knockback: Float = 20f
    var slowSec: Float = 0f
    var blindSec: Float = 0f
    var element: ElementType? = null
    var isRootSnare: Boolean = false
    var rootBindSec: Float = 0f
    var poisonDurationSec: Float = 0f
}

data class ElementZone(
    val id: Int,
    val name: String,
    val x: Float,
    val y: Float,
    val radius: Float,
    val color: Color,
    var life: Float,
    val maxLife: Float,
    val dotDamage: Float,
    var tickTimer: Float = 0.25f,
    val slowSec: Float = 0f,
    val rootSec: Float = 0f,
    val elements: Set<ElementType> = emptySet()
)

data class TornadoEntity(
    val id: Int,
    var x: Float,
    var y: Float,
    val vx: Float,
    val vy: Float,
    var radius: Float,
    var pullRadius: Float,
    var tickDamage: Float,
    var life: Float,
    val maxLife: Float,
    var tickTimer: Float = 0.08f,
    var dustTimer: Float = 0.05f,
    var absorbedElement: ElementType? = null,
    var isFireSwirl: Boolean = false,
    var isWaterSwirl: Boolean = false,
    var isLightningSwirl: Boolean = false,
    var isMeteorSwirl: Boolean = false,
    var visualScale: Float = 1.0f,
    var age: Float = 0f,
    var extraEffectTimer: Float = 0.35f
)

data class TsunamiWaveEntity(
    val id: Int,
    var x: Float,
    var y: Float,
    val dirX: Float,
    val dirY: Float,
    val speed: Float,
    val width: Float,
    val depth: Float,
    val damage: Float,
    val knockbackSpeed: Float,
    val launchVel: Float,
    var life: Float,
    val maxLife: Float,
    val chargeRatio: Float,
    val hitIds: MutableSet<Int> = mutableSetOf(),
    var splashTimer: Float = 0f
)

data class RainZoneEntity(
    val id: Int,
    val x: Float,
    val y: Float,
    val radius: Float,
    var life: Float,
    val maxLife: Float,
    val tickDamage: Float,
    var tickTimer: Float = 0.25f,
    var dropletTimer: Float = 0.08f,
    var isFrozenRain: Boolean = false,
    var launchPhase: Float = 0.52f
)

enum class ElementBurstKind {
    FIRE_JET,
    WATER_WAVE,
    WATER_CONE_BLAST,
    WATER_CRYSTAL_LAUNCH,
    TSUNAMI_CRASH,
    WIND_SWIRL,
    VINE_SNARE,
    EARTH_SPIKES,
    LAVA_PILLAR,
    STONE_PILLAR,
    CRACKLING_ORB,
    STEAM_BILLOW,
    MUD_ERUPTION,
    TORNADO_CYCLONE,
    STORM_TEMPEST,
    WIND_SPHERE_BLAST,
    HOA_BOI_RE,
    MOC_MERGE,
    METEOR_IMPACT,
    HOA_THAN_SLAM,
    WIND_VORTEX_BLAST,
    LOI_OVERLOAD,
    LOI_ELECTROCUTE,
    LOI_CANCEL
}

data class ElementSpellBurst(
    val kind: ElementBurstKind,
    val x: Float,
    val y: Float,
    val angleRad: Float,
    val radius: Float,
    val primaryColor: Color,
    val secondaryColor: Color,
    var life: Float,
    val maxLife: Float,
    val seed: Int
)

data class TelegraphZone(
    val id: Int,
    val shape: TelegraphShape,
    val x: Float,
    val y: Float,
    val endX: Float = x,
    val endY: Float = y,
    val radius: Float,
    val innerRadius: Float = 0f,
    var elapsed: Float = 0f,
    val duration: Float,
    val damage: Float,
    val color: Color,
    var triggered: Boolean = false
)

data class SlashArc(
    val x: Float,
    val y: Float,
    val angleRad: Float,
    val radius: Float,
    val color: Color,
    var life: Float,
    val maxLife: Float,
    val sweepDeg: Float = 110f,
    val thicknessScale: Float = 1f
)

data class ThrustBeam(
    val x: Float,
    val y: Float,
    val angleRad: Float,
    val length: Float,
    val width: Float,
    val color: Color,
    var life: Float,
    val maxLife: Float
)

class ParticleEntity {
    var active: Boolean = false
    var x: Float = 0f; var y: Float = 0f
    var vx: Float = 0f; var vy: Float = 0f
    var size: Float = 4f; var life: Float = 0f; var maxLife: Float = 0.4f
    var color: Color = Color.White
}

class DamageNumber {
    var active: Boolean = false
    var x: Float = 0f; var y: Float = 0f; var vy: Float = -55f
    var text: String = ""; var color: Color = Color.White
    var isCrit: Boolean = false; var life: Float = 0f; var maxLife: Float = 0.75f
}

data class GhostAfterimage(val x: Float, val y: Float, val facingX: Float, var alpha: Float)

data class ImpactRing(
    val x: Float,
    val y: Float,
    var life: Float,
    val maxLife: Float,
    val maxRadius: Float,
    val color: Color,
    val withSpikes: Boolean = true,
    val isDarkFlame: Boolean = false
)

data class CutInEvent(
    val title: String,
    val subtitle: String,
    val accentColor: Color,
    var life: Float,
    val maxLife: Float
)

data class LightningBolt(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val color: Color,
    var life: Float,
    val maxLife: Float,
    val seed: Int,
    val thickness: Float = 4.5f
)

data class DiagonalFlashLine(
    val x: Float,
    val y: Float,
    val angleRad: Float,
    val length: Float,
    val color: Color,
    var life: Float,
    val maxLife: Float
)

data class GroundCrack(
    val x: Float,
    val y: Float,
    val radius: Float,
    val color: Color,
    var life: Float,
    val maxLife: Float,
    val seed: Int
)

data class TriggerRuntimeState(val def: AmbushTriggerDef, val isActive: Boolean, val respawnCooldown: Float)

data class KillRewardEvent(
    val xpGained: Int,
    val goldGained: Int,
    val materials: Map<MaterialType, Int>,
    val triggerIdCompleted: String? = null,
    val bannerText: String? = null
)

data class WorldRenderSnapshot(
    val worldWidth: Float,
    val worldHeight: Float,
    val worldId: String = "world_1",
    val worldIndex: Int = 1,
    val worldName: String = "Thung Lũng Mưa Ngàn",
    val worldAccentColor: Color = Color(0xFF38BDF8),
    val worldOverlayTint: Color = Color.Transparent,
    val roadLinks: List<Pair<String, String>> = emptyList(),
    val prevPortal: WorldPortalDef? = null,
    val nextPortal: WorldPortalDef? = null,
    val nearbyPortal: WorldPortalDef? = null,
    val cameraX: Float,
    val cameraY: Float,
    val cameraZoom: Float,
    val regionName: String,
    val regionSubtitle: String,
    val theme: BossTheme,
    val phase: GamePhase,
    val alertBannerText: String,
    val elapsedSec: Float,
    val shakeIntensity: Float,
    val impactFrameTimer: Float,
    val screenFlashAlpha: Float,
    val screenFlashColor: Color,
    val screenSpeedlineAlpha: Float,
    val player: PlayerState,
    val clones: List<ShadowCloneEntity>,
    val mocSummons: List<MocSummonSnapshot> = emptyList(),
    val mocGreatTrees: List<MocGreatTreeEntity> = emptyList(),
    val meteors: List<MeteorSnapshot> = emptyList(),
    val playerLevel: Int,
    val playerXp: Int,
    val playerXpToNext: Int,
    val playerGold: Int,
    val unlockedSkillSlots: Int,
    val equippedSkillIds: Map<Int, String>,
    val enemies: List<EnemyEntity>,
    val focusedBoss: EnemyEntity?,
    val savePoints: List<SavePointDef>,
    val unlockedSavePoints: Set<String>,
    val activeSavePointId: String,
    val nearbySavePoint: SavePointDef?,
    val triggers: List<TriggerRuntimeState>,
    val elementZones: List<ElementZone>,
    val tornadoes: List<TornadoEntity>,
    val tsunamiWaves: List<TsunamiWaveEntity>,
    val rainZones: List<RainZoneEntity>,
    val spellBursts: List<ElementSpellBurst>,
    val projectiles: List<ProjectileEntity>,
    val telegraphs: List<TelegraphZone>,
    val slashes: List<SlashArc>,
    val thrustBeams: List<ThrustBeam>,
    val impactRings: List<ImpactRing>,
    val lightningBolts: List<LightningBolt>,
    val flashLines: List<DiagonalFlashLine>,
    val groundCracks: List<GroundCrack>,
    val activeCutIn: CutInEvent?,
    val particles: List<ParticleEntity>,
    val damageNumbers: List<DamageNumber>,
    val afterimages: List<GhostAfterimage>,
    val skillCooldowns: Map<Int, Float>,
    val skillMaxCooldowns: Map<Int, Float>,
    val activeSkillNames: Map<Int, String>,
    val equippedSupportIds: Map<Int, String> = emptyMap(),
    val supportCooldowns: Map<Int, Float> = emptyMap(),
    val supportMaxCooldowns: Map<Int, Float> = emptyMap(),
    val renderTick: Long = 0L
)
