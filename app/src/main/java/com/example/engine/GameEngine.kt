package com.example.engine

import androidx.compose.ui.graphics.Color
import com.example.data.AmbushTriggerDef
import com.example.data.BossTheme
import com.example.data.ElementSystem
import com.example.data.ElementType
import com.example.data.ElementalReaction
import com.example.data.GameCatalog
import com.example.data.MaterialType
import com.example.data.MonsterCampDef
import com.example.data.PlayerProgress
import com.example.data.PlayerStats
import com.example.data.SavePointDef
import com.example.data.TriggerKind
import com.example.data.WorldDef
import com.example.data.WorldPortalDef
import com.example.manager.SkillTreeManager
import com.example.ui.theme.CrimsonHp
import com.example.ui.theme.EmberGold
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.IceWhite
import com.example.ui.theme.JadeEnergy
import com.example.ui.theme.MysticViolet
import com.example.ui.theme.StormCyan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Engine 8 Thế Giới Độc Lập "Your Adventure" (mỗi thế giới rộng 16000 x 9600):
 * - 1 bản đồ = 1 thế giới; khi qua cổng/chọn thế giới mới sẽ tải lại toàn bộ map.
 * - Boss HP = x10 máu Boss cũ, Tinh Anh HP = x5 máu Boss cũ.
 * - Kỹ năng Ngũ Hành + Phân Thân Ảnh + Võ Kỹ cân bằng + Zoom +/- (0.40x → 1.45x).
 */
class GameEngine {

    val worldWidth = GameCatalog.WORLD_WIDTH
    val worldHeight = GameCatalog.WORLD_HEIGHT

    private val playerController = PlayerController()
    private val skillSystem = SkillSystem()
    private val bossAI = BossAI()

    private val projectilePool = ObjectPool(160) { ProjectileEntity() }
    private val particlePool = ObjectPool(200) { ParticleEntity() }
    private val damagePool = ObjectPool(64) { DamageNumber() }
    private val mocSummonPool = ObjectPool(64) { MocSummonEntity() }
    private val meteorPool = ObjectPool(24) { MeteorEntity() }

    private val activeProjectiles = mutableListOf<ProjectileEntity>()
    private val activeParticles = mutableListOf<ParticleEntity>()
    private val activeDamageNumbers = mutableListOf<DamageNumber>()
    private val activeEnemies = mutableListOf<EnemyEntity>()
    private val activeClones = mutableListOf<ShadowCloneEntity>()
    private val activeMocSummons = mutableListOf<MocSummonEntity>()
    private val activeMocGreatTrees = mutableListOf<MocGreatTreeEntity>()
    private val activeMeteors = mutableListOf<MeteorEntity>()
    private val activeTelegraphs = mutableListOf<TelegraphZone>()
    private val activeSlashes = mutableListOf<SlashArc>()
    private val activeThrustBeams = mutableListOf<ThrustBeam>()
    private val activeAfterimages = mutableListOf<GhostAfterimage>()
    private val activeElementZones = mutableListOf<ElementZone>()
    private val activeTornadoes = mutableListOf<TornadoEntity>()
    private val activeTsunamiWaves = mutableListOf<TsunamiWaveEntity>()
    private val activeRainZones = mutableListOf<RainZoneEntity>()
    private val activeSpellBursts = mutableListOf<ElementSpellBurst>()
    private val activeImpactRings = mutableListOf<ImpactRing>()
    private val activeLightningBolts = mutableListOf<LightningBolt>()
    private val activeFlashLines = mutableListOf<DiagonalFlashLine>()
    private val activeGroundCracks = mutableListOf<GroundCrack>()
    private var activeCutIn: CutInEvent? = null
    private var hitstopTimer = 0f
    private var impactFrameTimer = 0f
    private var screenFlashAlpha = 0f
    private var screenFlashColor: Color = Color.White
    private var screenSpeedlineAlpha = 0f
    private var auraBoltTimer = 0f
    private var nextVfxSeed = 1
    private var chargeParticleTimer = 0f
    private var chargeTierReached = 0
    private var fireBreathSlot: Int? = null
    private var fireBreathReleaseRequested = false
    private var fireBreathMinTimer = 0f
    private var fireBreathDmgTimer = 0f
    private var fireBreathZoneTimer = 0f
    private var fireBreathSparkTimer = 0f
    private var fireBreathHoldSec = 0f
    private var fireBreathPower = 1.65f
    private val fireBreathManaPerSec = 24f
    private var windSphereSlot: Int? = null
    private var windSphereReleaseRequested = false
    private var windSphereMinTimer = 0f
    private var windSphereChargeSec = 0f
    private var windSphereTickTimer = 0f
    private var windSpherePower = 1.75f
    private var waterSkillSlot: Int? = null
    private var waterBranchMode: Int = 0 // 0 = tap only, 1 = Đại Hồng Thủy, 2 = Thủy Tinh Vũ
    private var waterHoldSec = 0f
    private var waterChargeStarted = false
    private var waterReleaseRequested = false
    private var waterTapPower = 1.55f
    private var waterTier2Power = 1.95f
    private var nextTsunamiId = 1
    private var nextRainZoneId = 1
    // Hệ Mộc: Giữ–Thả Rễ Trói & Triệu Hồi Hình Nhân
    private var mocHoldSlot: Int? = null
    private var mocReleaseRequested = false
    private var mocChargeStarted = false
    private var mocHoldSec = 0f
    private var mocSkillLevel = 1
    private var nextMocSummonId = 1
    // Hệ Thổ: Giữ–Thả Hóa Thần & Thiên Thạch
    private var thoHoldSlot: Int? = null
    private var thoReleaseRequested = false
    private var thoHoldSec = 0f
    private var thoSkillLevel = 1
    private var hoaThanActive = false
    private var hoaThanTimer = 0f
    private var hoaThanMaxTimer = SkillSystem.THO_HOA_THAN_MAX_SEC
    private var hoaThanAttackCd = 0f
    private var hoaThanHpBonusAdded = 0f
    private var hoaThanSlot: Int? = null
    private var nextMeteorId = 1
    private var nextMocTreeId = 1
    // Hệ Phong: Giữ–Thả Vòm Gió Hút
    private var kimHoldSlot: Int? = null
    private var kimHoldSec = 0f
    private var kimVortexStarted = false
    private var kimReleaseRequested = false
    private var kimVortexTickTimer = 0f
    private var kimSkillLevel = 1
    // Hệ Lôi: Tốc Độ Tia Chớp (Ấn) / Tụ Sét & Lôi Dẫn (Giữ–Thả)
    private var loiHoldSlot: Int? = null
    private var loiHoldSec = 0f
    private var loiChargeStarted = false
    private var loiReleaseRequested = false
    private var loiSkillLevel = 1
    private var nextLoiDanGroupId = 1
    private var propagatingLoiDan = false

    private val campRespawnTimers = mutableMapOf<String, Float>()
    private val triggerCooldowns = mutableMapOf<String, Float>()
    private val activeTriggerIds = mutableSetOf<String>()
    private val shownIntroTriggerIds = mutableSetOf<String>()

    private var currentProgress: PlayerProgress = PlayerProgress()
    private var currentStats: PlayerStats = SkillTreeManager.computeTotalStats(currentProgress)

    private var player = PlayerState()
    private var cameraX = 1200f
    private var cameraY = 5240f
    private var targetZoom = 1.0f
    private var cameraZoom = 1.0f

    private var currentWorld: WorldDef = GameCatalog.worlds.first()
    private var activeSavePointId = "w1_sp_entry"
    private var unlockedSavePoints = mutableSetOf("w1_sp_entry")
    private var lastRegionId = ""

    private var phase: GamePhase = GamePhase.EXPLORING
    private var alertBannerText = ""
    private var bannerTimer = 0f
    private var elapsedSec = 0f
    private var shakeIntensity = 0f
    private var basicAttackCd = 0f
    private var nextEnemyId = 1
    private var nextCloneId = 1
    private var nextZoneId = 1
    private var nextTornadoId = 1
    private var renderTick = 0L
    private var afterimageTimer = 0f
    private var saveHealTick = 0f

    @Volatile
    var moveInput: Vec2 = Vec2()

    @Volatile
    var manualAimInput: Vec2? = null

    var onKillReward: ((KillRewardEvent) -> Unit)? = null
    var onSavePointActivated: ((SavePointDef, Boolean) -> Unit)? = null

    fun zoomIn() {
        targetZoom = (targetZoom + 0.18f).coerceIn(0.40f, 1.45f)
    }

    fun zoomOut() {
        targetZoom = (targetZoom - 0.18f).coerceIn(0.40f, 1.45f)
    }

    fun getCurrentWorld(): WorldDef = currentWorld

    fun enterWorld(worldId: String, progress: PlayerProgress, spawnSavePointId: String? = null) {
        val targetWorld = GameCatalog.getWorldById(worldId)
        val spId = spawnSavePointId?.takeIf { sid -> targetWorld.savePoints.any { it.id == sid } }
            ?: targetWorld.savePoints.first().id
        enterOpenWorld(progress, spId, explicitWorld = targetWorld)
    }

    fun enterOpenWorld(
        progress: PlayerProgress,
        spawnSavePointId: String = progress.lastSavePointId,
        explicitWorld: WorldDef? = null
    ) {
        val targetWorld = explicitWorld ?: GameCatalog.getWorldForSavePoint(spawnSavePointId)
        val resolvedSp = targetWorld.savePoints.find { it.id == spawnSavePointId } ?: targetWorld.savePoints.first()

        currentWorld = targetWorld
        currentProgress = progress
        currentStats = SkillTreeManager.computeTotalStats(progress)
        activeSavePointId = resolvedSp.id
        unlockedSavePoints = progress.unlockedSavePoints.toMutableSet().apply {
            add("w1_sp_entry")
            add(resolvedSp.id)
        }

        clearPools()
        activeEnemies.clear()
        activeClones.clear()
        activeMocGreatTrees.clear()
        activeTelegraphs.clear()
        activeSlashes.clear()
        activeThrustBeams.clear()
        activeAfterimages.clear()
        activeElementZones.clear()
        activeTornadoes.clear()
        activeTsunamiWaves.clear()
        activeRainZones.clear()
        activeSpellBursts.clear()
        activeImpactRings.clear()
        activeLightningBolts.clear()
        activeFlashLines.clear()
        activeGroundCracks.clear()
        activeCutIn = null
        hitstopTimer = 0f
        impactFrameTimer = 0f
        screenFlashAlpha = 0f
        screenSpeedlineAlpha = 0f
        auraBoltTimer = 0f
        chargeParticleTimer = 0f
        chargeTierReached = 0
        fireBreathSlot = null
        fireBreathReleaseRequested = false
        fireBreathMinTimer = 0f
        fireBreathDmgTimer = 0f
        fireBreathZoneTimer = 0f
        fireBreathSparkTimer = 0f
        fireBreathHoldSec = 0f
        windSphereSlot = null
        windSphereReleaseRequested = false
        windSphereMinTimer = 0f
        windSphereChargeSec = 0f
        windSphereTickTimer = 0f
        waterSkillSlot = null
        waterBranchMode = 0
        waterHoldSec = 0f
        waterChargeStarted = false
        waterReleaseRequested = false
        mocHoldSlot = null
        mocReleaseRequested = false
        mocChargeStarted = false
        mocHoldSec = 0f
        thoHoldSlot = null
        thoReleaseRequested = false
        thoHoldSec = 0f
        hoaThanActive = false
        hoaThanTimer = 0f
        hoaThanAttackCd = 0f
        hoaThanHpBonusAdded = 0f
        hoaThanSlot = null
        kimHoldSlot = null
        kimHoldSec = 0f
        kimVortexStarted = false
        kimReleaseRequested = false
        kimVortexTickTimer = 0f
        loiHoldSlot = null
        loiHoldSec = 0f
        loiChargeStarted = false
        loiReleaseRequested = false
        propagatingLoiDan = false
        campRespawnTimers.clear()
        triggerCooldowns.clear()
        activeTriggerIds.clear()
        shownIntroTriggerIds.addAll(progress.defeatedTriggers)

        skillSystem.resetCooldowns()
        skillSystem.syncFromProgress(progress, currentStats)

        player = PlayerState(
            x = resolvedSp.x, y = resolvedSp.y + 52f,
            hp = currentStats.maxHp, maxHp = currentStats.maxHp,
            energy = currentStats.maxEnergy, maxEnergy = currentStats.maxEnergy
        )
        cameraX = player.x; cameraY = player.y
        phase = GamePhase.EXPLORING
        lastRegionId = currentWorld.id
        elapsedSec = 0f; shakeIntensity = 0f; basicAttackCd = 0f

        currentWorld.monsterCamps.forEach { spawnCamp(it) }
        val welcomeMsg = if (currentWorld.index == 1 && progress.level == 1 && progress.skillLevels.isEmpty()) {
            "TG 1/8 • ĐÁNH QUÁI PHÍA ĐÔNG ĐỂ LÊN LV.2!"
        } else {
            "THẾ GIỚI ${currentWorld.index}/8 • ${currentWorld.name.uppercase()}"
        }
        showBanner(welcomeMsg, 3.2f)
    }

    fun syncProgress(progress: PlayerProgress) {
        val prevLevel = currentProgress.level
        currentProgress = progress
        shownIntroTriggerIds.addAll(progress.defeatedTriggers)
        currentStats = SkillTreeManager.computeTotalStats(progress)
        skillSystem.syncFromProgress(progress, currentStats)
        val hpRatio = if (player.maxHp > 0f) (player.hp / player.maxHp).coerceIn(0f, 1f) else 1f
        val effectiveMaxHp = currentStats.maxHp + if (hoaThanActive) hoaThanHpBonusAdded else 0f
        player = player.copy(
            maxHp = effectiveMaxHp,
            hp = if (progress.level > prevLevel) effectiveMaxHp else (effectiveMaxHp * hpRatio).coerceAtLeast(1f),
            maxEnergy = currentStats.maxEnergy,
            energy = if (progress.level > prevLevel) currentStats.maxEnergy else player.energy.coerceAtMost(currentStats.maxEnergy)
        )
        if (progress.level > prevLevel) {
            burstParticles(player.x, player.y, 36, EmberGold, 300f)
            spawnImpactRing(player.x, player.y, 195f, EmberGold, 0.52f, withSpikes = true)
            spawnGroundCrack(player.x, player.y, 130f, EmberGold, 2.2f)
            spawnLightning(player.x - 45f, player.y - 380f, player.x - 10f, player.y + 10f, EmberGold, 0.30f, 5.5f)
            spawnLightning(player.x + 48f, player.y - 390f, player.x + 12f, player.y + 8f, IceWhite, 0.28f, 4.5f)
            triggerScreenFlash(EmberGold, 0.42f)
            triggerSpeedlines(0.68f)
            spawnDamageNumber(player.x, player.y - 52f, "LEVEL UP! LV.${progress.level}", EmberGold, true)
            val unlockNote = if (progress.level in 2..5) " + MỞ Ô KN ${progress.level - 1}!" else ""
            val gainedSup = (progress.level / 5) - (prevLevel / 5)
            val supNote = if (gainedSup > 0) " +$gainedSup ĐIỂM BỔ TRỢ!" else ""
            showBanner("LÊN CẤP LV.${progress.level}! (+2 ĐIỂM KN$unlockNote$supNote)", 3.2f)
            shakeIntensity = 6f
        }
    }

    fun respawnAtSavePoint() {
        val sp = GameCatalog.getSavePointById(activeSavePointId)
        activeTelegraphs.clear()
        activeElementZones.clear()
        activeTornadoes.clear()
        activeTsunamiWaves.clear()
        activeRainZones.clear()
        activeClones.clear()
        activeMocGreatTrees.clear()
        clearMocAndThoPools()
        activeThrustBeams.clear()
        activeProjectiles.forEach { it.active = false; it.hitIds.clear(); projectilePool.release(it) }
        activeProjectiles.clear()
        val iter = activeEnemies.iterator()
        while (iter.hasNext()) {
            val e = iter.next()
            if (e.triggerId != null) { activeTriggerIds.remove(e.triggerId); iter.remove() }
        }
        player = player.copy(
            x = sp.x, y = sp.y + 42f,
            hp = currentStats.maxHp, maxHp = currentStats.maxHp,
            energy = currentStats.maxEnergy, maxEnergy = currentStats.maxEnergy,
            invulnTimer = 1.4f, shield = 0f, shieldTimer = 0f,
            swordComboStep = 0, swordComboResetTimer = 0f,
            isCharging = false, chargeTime = 0f, chargeRatio = 0f,
            isBreathingFire = false, fireBreathHoldSec = 0f,
            isChargingWindSphere = false, windSphereChargeSec = 0f, windSphereChargeRatio = 0f,
            isWaterCharging = false, waterChargeMode = 0, waterChargeSec = 0f, waterChargeRatio = 0f,
            isMocChanneling = false, mocHoldSec = 0f, mocHoldRatio = 0f, mocSummonSmallCount = 0, mocSummonGiantCount = 0,
            isWindVortexChanneling = false, windVortexHoldSec = 0f, windVortexRatio = 0f, windVortexRadius = SkillSystem.KIM_VORTEX_MIN_RADIUS_PX,
            isLoiCharging = false, loiChargeSec = 0f, loiChargeRatio = 0f,
            isThoCharging = false, thoChargeRatio = 0f,
            isHoaThan = false, hoaThanTimer = 0f, hoaThanAttackCd = 0f, hoaThanArmorBonus = 0f
        )
        chargeTierReached = 0
        fireBreathSlot = null
        fireBreathReleaseRequested = false
        fireBreathMinTimer = 0f
        fireBreathHoldSec = 0f
        windSphereSlot = null
        windSphereReleaseRequested = false
        windSphereMinTimer = 0f
        windSphereChargeSec = 0f
        windSphereTickTimer = 0f
        waterSkillSlot = null
        waterBranchMode = 0
        waterHoldSec = 0f
        waterChargeStarted = false
        waterReleaseRequested = false
        mocHoldSlot = null
        mocReleaseRequested = false
        mocChargeStarted = false
        mocHoldSec = 0f
        thoHoldSlot = null
        thoReleaseRequested = false
        thoHoldSec = 0f
        hoaThanActive = false
        hoaThanTimer = 0f
        hoaThanAttackCd = 0f
        hoaThanHpBonusAdded = 0f
        hoaThanSlot = null
        kimHoldSlot = null
        kimHoldSec = 0f
        kimVortexStarted = false
        kimReleaseRequested = false
        kimVortexTickTimer = 0f
        loiHoldSlot = null
        loiHoldSec = 0f
        loiChargeStarted = false
        loiReleaseRequested = false
        propagatingLoiDan = false
        cameraX = player.x; cameraY = player.y
        phase = GamePhase.EXPLORING
        showBanner("ĐÃ HỒI SINH TẠI ${sp.name.uppercase()}", 2.2f)
    }

    fun saveAtNearbyCheckpoint(): SavePointDef? {
        val sp = findNearbySavePoint() ?: return null
        val isNew = unlockedSavePoints.add(sp.id)
        activeSavePointId = sp.id
        player = player.copy(hp = player.maxHp, energy = player.maxEnergy)
        burstParticles(sp.x, sp.y, 24, JadeEnergy, 220f)
        spawnDamageNumber(player.x, player.y - 48f, "ĐÃ LƯU & HỒI FULL!", JadeEnergy, true)
        showBanner("ĐÃ LƯU TẠI ${sp.name.uppercase()}", 2.0f)
        onSavePointActivated?.invoke(sp, isNew)
        return sp
    }

    private fun findNearbySavePoint(): SavePointDef? =
        currentWorld.savePoints.firstOrNull { hypot(player.x - it.x, player.y - it.y) <= 165f }

    private fun findNearbyPortal(): WorldPortalDef? {
        val portals = listOfNotNull(currentWorld.prevPortal, currentWorld.nextPortal)
        return portals.firstOrNull { hypot(player.x - it.x, player.y - it.y) <= it.radius + 30f }
    }

    private fun spawnCamp(camp: MonsterCampDef) {
        repeat(camp.count) { idx ->
            val angle = (idx.toFloat() / camp.count) * (Math.PI * 2f).toFloat() + Random.nextFloat() * 0.4f
            val dist = 55f + Random.nextFloat() * (camp.radius - 60f)
            val ex = (camp.x + cos(angle) * dist).coerceIn(90f, worldWidth - 90f)
            val ey = (camp.y + sin(angle) * dist).coerceIn(90f, worldHeight - 90f)
            val isRonin = idx % 2 == 1
            val s = camp.levelScale
            activeEnemies.add(
                EnemyEntity(
                    id = nextEnemyId++,
                    kind = if (isRonin) EnemyKind.RONIN else EnemyKind.IMP,
                    bossTheme = camp.theme,
                    name = if (isRonin) "Đao Khách Tro" else "Bóng Đêm",
                    x = ex, y = ey, homeX = camp.x, homeY = camp.y, campId = camp.id,
                    xpReward = ((if (isRonin) 36 else 28) * s).toInt().coerceAtLeast(22),
                    goldReward = ((if (isRonin) 22 else 15) * s).toInt(),
                    radius = if (isRonin) 26f else 21f,
                    hp = (if (isRonin) 190f else 125f) * s,
                    maxHp = (if (isRonin) 190f else 125f) * s,
                    damage = (if (isRonin) 16f else 11f) * s,
                    moveSpeed = if (isRonin) 126f else 144f,
                    attackCooldown = 0.8f + idx * 0.2f
                )
            )
        }
    }

    private fun activateAmbushTrigger(def: AmbushTriggerDef) {
        activeTriggerIds.add(def.id)
        val isBoss = def.kind == TriggerKind.BOSS
        activeEnemies.add(
            EnemyEntity(
                id = nextEnemyId++,
                kind = if (isBoss) EnemyKind.BOSS else EnemyKind.VANGUARD,
                bossTheme = def.theme, name = def.name,
                x = def.x, y = def.y, homeX = def.x, homeY = def.y,
                triggerId = def.id, isElite = !isBoss,
                xpReward = def.xpReward, goldReward = def.goldReward,
                radius = def.enemyRadius, hp = def.maxHp, maxHp = def.maxHp,
                hpBars = def.hpBars, damage = def.damage, moveSpeed = def.moveSpeed,
                attackCooldown = 1.0f, phase = 1
            )
        )
        val showIntro = shownIntroTriggerIds.add(def.id)
        if (showIntro) {
            burstParticles(def.x, def.y, if (isBoss) 38 else 22, def.primaryColor, 290f)
            spawnImpactRing(def.x, def.y, if (isBoss) 225f else 140f, def.primaryColor, if (isBoss) 0.58f else 0.40f, true, isBoss)
            spawnGroundCrack(def.x, def.y, if (isBoss) 180f else 115f, def.primaryColor, if (isBoss) 3.4f else 2.2f)
            spawnLightning(def.x - 40f, def.y - 440f, def.x, def.y, def.primaryColor, 0.34f, if (isBoss) 6.5f else 4.8f)
            if (isBoss) {
                spawnLightning(def.x + 56f, def.y - 420f, def.x + 14f, def.y + 8f, IceWhite, 0.30f, 5.0f)
                spawnFlashLine(def.x, def.y, -0.52f, 360f, def.primaryColor, 0.26f)
                spawnFlashLine(def.x, def.y, 0.52f, 340f, IceWhite, 0.24f)
                triggerImpactFrame(0.065f)
                triggerScreenFlash(def.primaryColor, 0.50f)
                triggerSpeedlines(0.82f)
                triggerCutIn(def.name.uppercase(), def.title.uppercase(), def.primaryColor, 0.92f)
            } else {
                triggerScreenFlash(def.primaryColor, 0.28f)
                triggerSpeedlines(0.50f)
            }
            shakeIntensity = maxOf(shakeIntensity, if (isBoss) 12f else 7f)
            showBanner(
                if (isBoss) "ĐẠI BOSS XUẤT HIỆN: ${def.name.uppercase()}!"
                else "PHỤC KÍCH TINH ANH: ${def.name.uppercase()}!",
                3.0f
            )
        } else {
            burstParticles(def.x, def.y, if (isBoss) 16 else 10, def.primaryColor, 180f)
        }
    }

    private fun spawnImpactRing(
        x: Float, y: Float, maxRadius: Float, color: Color,
        duration: Float = 0.38f, withSpikes: Boolean = true, isDarkFlame: Boolean = false
    ) {
        if (activeImpactRings.size < 18) {
            activeImpactRings.add(ImpactRing(x, y, duration, duration, maxRadius, color, withSpikes, isDarkFlame))
        }
    }

    private fun triggerCutIn(title: String, subtitle: String, accent: Color, duration: Float = 0.72f) {
        activeCutIn = CutInEvent(title, subtitle, accent, duration, duration)
    }

    private fun spawnLightning(
        x1: Float, y1: Float, x2: Float, y2: Float, color: Color,
        duration: Float = 0.22f, thickness: Float = 4.5f
    ) {
        if (activeLightningBolts.size < 22) {
            activeLightningBolts.add(LightningBolt(x1, y1, x2, y2, color, duration, duration, nextVfxSeed++, thickness))
        }
    }

    private fun spawnFlashLine(
        x: Float, y: Float, angleRad: Float, length: Float, color: Color, duration: Float = 0.20f
    ) {
        if (activeFlashLines.size < 20) {
            activeFlashLines.add(DiagonalFlashLine(x, y, angleRad, length, color, duration, duration))
        }
    }

    private fun spawnGroundCrack(
        x: Float, y: Float, radius: Float, color: Color, duration: Float = 2.4f
    ) {
        if (activeGroundCracks.size >= 10) {
            activeGroundCracks.removeAt(0)
        }
        activeGroundCracks.add(GroundCrack(x, y, radius, color, duration, duration, nextVfxSeed++))
    }

    private fun triggerScreenFlash(color: Color, alpha: Float = 0.42f) {
        screenFlashColor = color
        screenFlashAlpha = maxOf(screenFlashAlpha, alpha.coerceIn(0f, 0.85f))
    }

    private fun triggerImpactFrame(duration: Float = 0.06f) {
        impactFrameTimer = maxOf(impactFrameTimer, duration)
    }

    private fun triggerSpeedlines(alpha: Float = 0.72f) {
        screenSpeedlineAlpha = maxOf(screenSpeedlineAlpha, alpha.coerceIn(0f, 1f))
    }

    private fun triggerHitstop(duration: Float = 0.038f) {
        hitstopTimer = maxOf(hitstopTimer, duration)
    }

    private fun spawnSpellBurst(
        kind: ElementBurstKind,
        x: Float, y: Float,
        angleRad: Float,
        radius: Float,
        primaryColor: Color,
        secondaryColor: Color = Color.White,
        duration: Float = 0.62f
    ) {
        if (activeSpellBursts.size >= 24) {
            activeSpellBursts.removeAt(0)
        }
        activeSpellBursts.add(
            ElementSpellBurst(kind, x, y, angleRad, radius, primaryColor, secondaryColor, duration, duration, nextVfxSeed++)
        )
    }

    private fun spawnShadowClones(count: Int, durationSec: Float, damagePerHit: Float) {
        // Keep max 3 active clones for crisp performance & readability
        while (activeClones.size + count > 3) {
            activeClones.removeAt(0)
        }
        repeat(count) { i ->
            val angle = (i * 2.1f) + Random.nextFloat() * 0.6f
            val cx = (player.x + cos(angle) * 58f).coerceIn(70f, worldWidth - 70f)
            val cy = (player.y + sin(angle) * 58f).coerceIn(80f, worldHeight - 70f)
            activeClones.add(
                ShadowCloneEntity(
                    id = nextCloneId++,
                    x = cx, y = cy,
                    facingX = player.facingX,
                    life = durationSec,
                    maxLife = durationSec,
                    damagePerHit = damagePerHit
                )
            )
            burstParticles(cx, cy, 14, StormCyan, 180f)
            spawnImpactRing(cx, cy, 102f, StormCyan, 0.36f, withSpikes = true)
            spawnLightning(player.x, player.y - 10f, cx, cy - 10f, StormCyan, 0.28f, 4.2f)
        }
        spawnGroundCrack(player.x, player.y + 10f, 96f, StormCyan, 1.8f)
        triggerScreenFlash(StormCyan, 0.32f)
        triggerSpeedlines(0.68f)
        triggerCutIn("PHÂN THÂN ẢNH!", "TRIỆU HỒI x$count BÓNG ẢNH", StormCyan, 0.65f)
        spawnDamageNumber(player.x, player.y - 44f, "PHÂN THÂN x$count!", StormCyan, true)
    }

    private fun clearPools() {
        activeProjectiles.forEach { it.active = false; it.hitIds.clear(); projectilePool.release(it) }
        activeProjectiles.clear()
        activeParticles.forEach { it.active = false; particlePool.release(it) }
        activeParticles.clear()
        activeDamageNumbers.forEach { it.active = false; damagePool.release(it) }
        activeDamageNumbers.clear()
        clearMocAndThoPools()
    }

    private fun clearMocAndThoPools() {
        activeMocSummons.forEach {
            it.active = false
            mocSummonPool.release(it)
        }
        activeMocSummons.clear()
        activeMeteors.forEach {
            it.active = false
            meteorPool.release(it)
        }
        activeMeteors.clear()
    }

    private fun showBanner(text: String, duration: Float) {
        alertBannerText = text
        bannerTimer = duration
    }

    fun triggerBasicAttack() {
        if (hoaThanActive) {
            executeHoaThanSlam()
        } else {
            executeSwordComboHit()
        }
    }

    fun triggerEmpoweredEarthAttack() {
        if (hoaThanActive) {
            executeHoaThanSlam()
        }
    }

    fun beginBasicAttackHold() {
        if (phase == GamePhase.DEFEAT) return
        if (hoaThanActive) {
            executeHoaThanSlam()
            return
        }
        if (!player.isCharging) {
            chargeTierReached = 0
            chargeParticleTimer = 0f
            player = player.copy(isCharging = true, chargeTime = 0f, chargeRatio = 0f)
        }
    }

    fun releaseBasicAttack() {
        if (phase == GamePhase.DEFEAT) {
            player = player.copy(isCharging = false, chargeTime = 0f, chargeRatio = 0f)
            chargeTierReached = 0
            return
        }
        if (hoaThanActive) {
            player = player.copy(isCharging = false, chargeTime = 0f, chargeRatio = 0f)
            chargeTierReached = 0
            return
        }
        val held = player.chargeTime
        val wasCharging = player.isCharging
        player = player.copy(isCharging = false, chargeTime = 0f, chargeRatio = 0f)
        chargeTierReached = 0
        if (wasCharging && held >= 0.22f) {
            executeChargedThrust(held)
        } else {
            executeSwordComboHit()
        }
    }

    /**
     * Combo kiếm chém 7 đòn liên hoàn (thay thế hoàn toàn đòn bắn cầu cũ):
     * 1: Khởi Trảm -> 2: Phản Trảm -> 3: Hoành Tảo -> 4: Song Trảm (X)
     * 5: Toàn Phong (360°) -> 6: Phá Thiên Trảm -> 7: Thất Tuyệt Kiếm!
     */
    private fun executeSwordComboHit() {
        if (phase == GamePhase.DEFEAT || basicAttackCd > 0f) return
        val aim = resolveAimDirection()
        val angle = atan2(aim.y, aim.x)
        val nextStep = if (player.swordComboResetTimer > 0f) {
            if (player.swordComboStep >= 7) 1 else player.swordComboStep + 1
        } else 1

        val stepLen = when (nextStep) {
            1, 2 -> 20f
            3 -> 26f
            4 -> 28f
            5 -> 16f
            6 -> 32f
            else -> 46f
        }
        val nx = (player.x + aim.x * stepLen).coerceIn(70f, worldWidth - 70f)
        val ny = (player.y + aim.y * stepLen).coerceIn(80f, worldHeight - 70f)
        val baseAtk = currentStats.attack

        player = player.copy(
            x = nx, y = ny,
            facingX = aim.x, facingY = aim.y,
            attackTimer = if (nextStep >= 6) 0.30f else 0.22f,
            swordComboStep = nextStep,
            swordComboResetTimer = 1.20f,
            energy = (player.energy + if (nextStep == 7) 14f else 6f).coerceAtMost(player.maxEnergy)
        )

        when (nextStep) {
            1 -> {
                // Đòn 1: Khởi Trảm (chéo xuống nhanh)
                basicAttackCd = 0.19f
                activeSlashes.add(SlashArc(nx + aim.x * 28f, ny + aim.y * 28f, angle - 0.32f, 108f, IceWhite, 0.20f, 0.20f, sweepDeg = 115f, thicknessScale = 0.95f))
                spawnFlashLine(nx + aim.x * 58f, ny + aim.y * 58f, angle + 0.52f, 145f, IceWhite, 0.14f)
                applyAreaDamage(nx + aim.x * 56f, ny + aim.y * 56f, 106f, baseAtk * 0.95f, 26f, IceWhite, 0f, null)
            }
            2 -> {
                // Đòn 2: Phản Trảm (hất ngược lên)
                basicAttackCd = 0.19f
                activeSlashes.add(SlashArc(nx + aim.x * 30f, ny + aim.y * 30f, angle + 0.36f, 114f, StormCyan, 0.21f, 0.21f, sweepDeg = 122f, thicknessScale = 1.0f))
                spawnFlashLine(nx + aim.x * 62f, ny + aim.y * 62f, angle - 0.55f, 155f, StormCyan, 0.14f)
                applyAreaDamage(nx + aim.x * 58f, ny + aim.y * 58f, 110f, baseAtk * 1.02f, 28f, StormCyan, 0f, null)
            }
            3 -> {
                // Đòn 3: Hoành Tảo (chém ngang rộng)
                basicAttackCd = 0.22f
                activeSlashes.add(SlashArc(nx + aim.x * 26f, ny + aim.y * 26f, angle, 130f, IceWhite, 0.24f, 0.24f, sweepDeg = 165f, thicknessScale = 1.18f))
                spawnFlashLine(nx + aim.x * 66f, ny + aim.y * 66f, angle, 190f, StormCyan, 0.16f)
                applyAreaDamage(nx + aim.x * 62f, ny + aim.y * 62f, 128f, baseAtk * 1.18f, 44f, StormCyan, 0f, null)
                shakeIntensity = maxOf(shakeIntensity, 2.5f)
            }
            4 -> {
                // Đòn 4: Song Trảm (chém chữ X kép!)
                basicAttackCd = 0.23f
                activeSlashes.add(SlashArc(nx + aim.x * 30f, ny + aim.y * 30f, angle - 0.45f, 122f, StormCyan, 0.24f, 0.24f, sweepDeg = 125f, thicknessScale = 1.12f))
                activeSlashes.add(SlashArc(nx + aim.x * 30f, ny + aim.y * 30f, angle + 0.45f, 122f, IceWhite, 0.24f, 0.24f, sweepDeg = 125f, thicknessScale = 1.12f))
                spawnFlashLine(nx + aim.x * 66f, ny + aim.y * 66f, angle + 0.65f, 210f, StormCyan, 0.18f)
                spawnFlashLine(nx + aim.x * 66f, ny + aim.y * 66f, angle - 0.65f, 210f, IceWhite, 0.18f)
                applyAreaDamage(nx + aim.x * 62f, ny + aim.y * 62f, 126f, baseAtk * 1.32f, 38f, StormCyan, 0f, null)
                shakeIntensity = maxOf(shakeIntensity, 3.8f)
            }
            5 -> {
                // Đòn 5: Toàn Phong (xoay kiếm 360°)
                basicAttackCd = 0.25f
                activeSlashes.add(SlashArc(nx, ny, angle, 142f, StormCyan, 0.28f, 0.28f, sweepDeg = 320f, thicknessScale = 1.25f))
                spawnImpactRing(nx, ny, 146f, StormCyan, 0.30f, withSpikes = false)
                burstParticles(nx, ny, 14, StormCyan, 210f)
                applyAreaDamage(nx, ny, 144f, baseAtk * 1.42f, 58f, StormCyan, 0f, null)
                shakeIntensity = maxOf(shakeIntensity, 4.8f)
            }
            6 -> {
                // Đòn 6: Phá Thiên Trảm (trọng kích bổ dọc nứt đất)
                basicAttackCd = 0.28f
                val hx = nx + aim.x * 72f; val hy = ny + aim.y * 72f
                activeSlashes.add(SlashArc(nx + aim.x * 26f, ny + aim.y * 26f, angle, 148f, EmberGold, 0.30f, 0.30f, sweepDeg = 148f, thicknessScale = 1.50f))
                spawnGroundCrack(hx, hy, 108f, EmberGold, 2.0f)
                spawnImpactRing(hx, hy, 122f, EmberGold, 0.32f, withSpikes = true)
                spawnFlashLine(hx, hy, angle, 240f, EmberGold, 0.18f)
                triggerHitstop(0.024f)
                applyAreaDamage(hx, hy, 134f, baseAtk * 1.68f, 75f, EmberGold, 0f, null)
                shakeIntensity = maxOf(shakeIntensity, 6.5f)
            }
            else -> {
                // Đòn 7: THẤT TUYỆT KIẾM (kết thúc 7 đòn cực uy lực!)
                basicAttackCd = 0.34f
                val hx = nx + aim.x * 78f; val hy = ny + aim.y * 78f
                activeSlashes.add(SlashArc(nx, ny, angle, 168f, EmberGold, 0.36f, 0.36f, sweepDeg = 350f, thicknessScale = 1.70f))
                activeSlashes.add(SlashArc(nx + aim.x * 24f, ny + aim.y * 24f, angle - 0.55f, 156f, IceWhite, 0.30f, 0.30f, sweepDeg = 160f, thicknessScale = 1.45f))
                activeSlashes.add(SlashArc(nx + aim.x * 24f, ny + aim.y * 24f, angle + 0.55f, 156f, MysticViolet, 0.30f, 0.30f, sweepDeg = 160f, thicknessScale = 1.45f))
                spawnImpactRing(hx, hy, 198f, EmberGold, 0.44f, withSpikes = true, isDarkFlame = true)
                spawnGroundCrack(hx, hy, 152f, EmberGold, 2.8f)
                spawnFlashLine(hx, hy, angle + 0.45f, 340f, EmberGold, 0.24f)
                spawnFlashLine(hx, hy, angle - 0.45f, 340f, IceWhite, 0.22f)
                spawnLightning(hx - 24f, hy - 320f, hx, hy, EmberGold, 0.24f, 5.0f)
                burstParticles(hx, hy, 28, EmberGold, 290f)
                triggerImpactFrame(0.052f)
                triggerHitstop(0.046f)
                triggerScreenFlash(EmberGold, 0.34f)
                triggerSpeedlines(0.76f)
                spawnDamageNumber(nx, ny - 54f, "★ THẤT TUYỆT!", EmberGold, true)
                applyAreaDamage(hx, hy, 168f, baseAtk * 2.30f, 130f, EmberGold, 0f, null)
                // Brief stun on finisher
                activeEnemies.forEach { e ->
                    if (e.hp > 0f && hypot(e.x - hx, e.y - hy) <= 168f + e.radius) {
                        e.stunTimer = maxOf(e.stunTimer, if (e.kind == EnemyKind.BOSS) 0.25f else 0.48f)
                    }
                }
                shakeIntensity = maxOf(shakeIntensity, 10.5f)
            }
        }
    }

    /**
     * Đòn đâm tụ lực (nhấn giữ nút ĐÁNH):
     * - Cấp 1 (0.22s–0.65s): Phá Giáp Thứ (x1.95 ATK, xuyên 240px)
     * - Cấp 2 (0.65s–1.10s): Kim Phong Thứ (x2.80 ATK, xuyên 305px, choáng 0.4s)
     * - Cấp 3 (>=1.10s MAX): THIÊN XUYÊN NHẤT KÍCH (x3.95 ATK, xuyên 385px, i-frame + Impact Frame!)
     */
    private fun executeChargedThrust(heldSec: Float) {
        val tier = when {
            heldSec >= 1.10f -> 3
            heldSec >= 0.65f -> 2
            else -> 1
        }
        val aim = resolveAimDirection()
        val angle = atan2(aim.y, aim.x)
        val startX = player.x
        val startY = player.y

        val lungeDist = when (tier) { 3 -> 215f; 2 -> 170f; else -> 130f }
        val beamLen = when (tier) { 3 -> 385f; 2 -> 305f; else -> 240f }
        val beamWidth = when (tier) { 3 -> 68f; 2 -> 52f; else -> 38f }
        val dmgMult = when (tier) { 3 -> 3.95f; 2 -> 2.80f; else -> 1.95f }
        val kb = when (tier) { 3 -> 175f; 2 -> 125f; else -> 82f }
        val stunSec = when (tier) { 3 -> 0.72f; 2 -> 0.42f; else -> 0.2f }
        val accent = when (tier) { 3 -> EmberGold; 2 -> StormCyan; else -> IceWhite }

        val endX = (startX + aim.x * lungeDist).coerceIn(70f, worldWidth - 70f)
        val endY = (startY + aim.y * lungeDist).coerceIn(80f, worldHeight - 70f)
        val tipX = (startX + aim.x * beamLen).coerceIn(70f, worldWidth - 70f)
        val tipY = (startY + aim.y * beamLen).coerceIn(80f, worldHeight - 70f)

        // Ghost trail along thrust lunge
        for (i in 1..3) {
            val f = i / 4f
            activeAfterimages.add(GhostAfterimage(startX + (endX - startX) * f, startY + (endY - startY) * f, aim.x, 0.78f - f * 0.2f))
        }

        player = player.copy(
            x = endX, y = endY,
            facingX = aim.x, facingY = aim.y,
            attackTimer = 0.34f,
            invulnTimer = maxOf(player.invulnTimer, if (tier == 3) 0.42f else 0.26f),
            swordComboStep = 0, swordComboResetTimer = 0f,
            energy = (player.energy + 10f * tier).coerceAtMost(player.maxEnergy)
        )
        basicAttackCd = 0.26f

        activeThrustBeams.add(ThrustBeam(startX, startY, angle, beamLen, beamWidth, accent, 0.34f, 0.34f))
        spawnFlashLine(startX + aim.x * (beamLen * 0.5f), startY + aim.y * (beamLen * 0.5f), angle, beamLen * 1.15f, accent, 0.24f)
        spawnLightning(startX, startY, tipX, tipY, accent, 0.24f, if (tier == 3) 6.2f else 4.2f)
        burstParticles(endX, endY, 16 + tier * 8, accent, 220f + tier * 40f)
        spawnImpactRing(endX + aim.x * 40f, endY + aim.y * 40f, 110f + tier * 42f, accent, 0.38f + tier * 0.05f, withSpikes = true, isDarkFlame = tier == 3)

        // Pierce damage to every enemy inside the thrust corridor
        val damage = currentStats.attack * dmgMult
        for (enemy in activeEnemies) {
            if (enemy.hp <= 0f) continue
            val dist = distPointToSegment(enemy.x, enemy.y, startX, startY, tipX, tipY)
            if (dist <= beamWidth * 0.78f + enemy.radius) {
                damageEnemy(enemy, damage, accent, kb, stunSec, null)
            }
        }

        if (tier == 3) {
            spawnGroundCrack(tipX, tipY, 155f, EmberGold, 3.0f)
            triggerHitstop(0.054f)
            triggerSpeedlines(0.92f)
            spawnDamageNumber(endX, endY - 56f, "★ THIÊN XUYÊN!", EmberGold, true)
            shakeIntensity = maxOf(shakeIntensity, 12.5f)
        } else if (tier == 2) {
            spawnGroundCrack(endX + aim.x * 60f, endY + aim.y * 60f, 108f, StormCyan, 2.2f)
            triggerHitstop(0.032f)
            triggerSpeedlines(0.68f)
            spawnDamageNumber(endX, endY - 50f, "KIM PHONG THỨ!", StormCyan, true)
            shakeIntensity = maxOf(shakeIntensity, 7.5f)
        } else {
            triggerSpeedlines(0.45f)
            spawnDamageNumber(endX, endY - 46f, "PHÁ GIÁP THỨ!", IceWhite, false)
            shakeIntensity = maxOf(shakeIntensity, 4.5f)
        }
    }

    fun triggerDash() {
        if (phase == GamePhase.DEFEAT) return
        val startX = player.x; val startY = player.y
        val dashed = playerController.startDash(player, moveInput) ?: return
        player = dashed
        burstParticles(player.x, player.y, 12, IceWhite, 170f)
        spawnLightning(startX, startY, startX + player.dashDirX * 125f, startY + player.dashDirY * 125f, StormCyan, 0.20f, 3.8f)
        triggerSpeedlines(0.45f)
    }

    fun triggerSkill(slot: Int) {
        if (phase == GamePhase.DEFEAT) return
        val equippedId = currentProgress.equippedSkills[slot]
        if (equippedId == "elem_hoa") {
            startFireBreath(slot)
            return
        }
        if (equippedId == "elem_kim_sphere") {
            startWindSphere(slot)
            return
        }
        if (equippedId == "elem_thuy") {
            startWaterSkill(slot)
            return
        }
        if (equippedId == "elem_kim") {
            startKimSkill(slot)
            return
        }
        if (equippedId == "elem_moc") {
            startMocSkill(slot)
            return
        }
        if (equippedId == "elem_tho") {
            startThoSkill(slot)
            return
        }
        if (equippedId == "elem_loi") {
            startLoiSkill(slot)
            return
        }
        val aim = resolveAimDirection()
        val updated = skillSystem.tryCastSkill(
            slot = slot, progress = currentProgress, stats = currentStats, player = player, aimDir = aim,
            spawnProjectile = { x, y, vx, vy, r, dmg, life, color, pierce, crescent, stun, kb, slow, blind, elem ->
                spawnProjectile(true, x, y, vx, vy, r, dmg, life, color, pierce, crescent, stun, kb, slow, blind, elem)
            },
            spawnSlash = { x, y, angle, r, color ->
                activeSlashes.add(SlashArc(x, y, angle, r, color, 0.28f, 0.28f))
            },
            onAreaDamage = { cx, cy, r, dmg, kb, color, heal, elem, rootSec, slowSec, blindSec ->
                applyAreaDamage(cx, cy, r, dmg, kb, color, heal, elem, rootSec, slowSec, blindSec)
            },
            onSpawnZone = { name, x, y, radius, color, life, dotDmg, slowSec, rootSec, elements ->
                if (activeElementZones.size < 12) {
                    activeElementZones.add(ElementZone(nextZoneId++, name, x, y, radius, color, life, life, dotDmg, 0.35f, slowSec, rootSec, elements))
                }
            },
            onSpawnTornado = { x, y, vx, vy, radius, pullRadius, tickDmg, duration ->
                if (activeTornadoes.size >= 4) activeTornadoes.removeAt(0)
                activeTornadoes.add(
                    TornadoEntity(
                        id = nextTornadoId++,
                        x = x, y = y, vx = vx, vy = vy,
                        radius = radius, pullRadius = pullRadius,
                        tickDamage = tickDmg, life = duration, maxLife = duration
                    )
                )
            },
            onSpawnClones = { count, dur, dmg -> spawnShadowClones(count, dur, dmg) },
            onBurstParticles = { x, y, count, color, speed -> burstParticles(x, y, count, color, speed) },
            onScreenShake = { shakeIntensity = maxOf(shakeIntensity, it) }
        )
        if (updated != null) {
            player = updated
            val skillId = currentProgress.equippedSkills[slot]
            val node = skillId?.let { GameCatalog.getSkillById(it) }
            val accent = node?.element?.color ?: StormCyan
            val aimAngle = atan2(aim.y, aim.x)
            when (skillId) {
                "elem_hoa" -> {
                    spawnSpellBurst(ElementBurstKind.FIRE_JET, player.x + aim.x * 36f, player.y + aim.y * 36f, aimAngle, 155f, EmberOrange, EmberGold, 0.56f)
                    spawnGroundCrack(player.x + aim.x * 95f, player.y + aim.y * 95f, 105f, EmberOrange, 2.3f)
                    spawnFlashLine(player.x + aim.x * 90f, player.y + aim.y * 90f, aimAngle, 220f, EmberOrange, 0.22f)
                    triggerScreenFlash(EmberOrange, 0.30f)
                    triggerSpeedlines(0.56f)
                    spawnImpactRing(player.x + aim.x * 65f, player.y + aim.y * 65f, 138f, EmberOrange, 0.36f, true, false)
                }
                "elem_thuy" -> {
                    spawnSpellBurst(ElementBurstKind.WATER_WAVE, player.x + aim.x * 86f, player.y + aim.y * 86f, aimAngle, 148f, StormCyan, IceWhite, 0.64f)
                    spawnFlashLine(player.x + aim.x * 95f, player.y + aim.y * 95f, aimAngle + 0.12f, 240f, StormCyan, 0.22f)
                    triggerScreenFlash(StormCyan, 0.28f)
                    triggerSpeedlines(0.54f)
                    spawnImpactRing(player.x + aim.x * 60f, player.y + aim.y * 60f, 132f, StormCyan, 0.36f, true, false)
                }
                "elem_kim" -> {
                    spawnSpellBurst(ElementBurstKind.WIND_SWIRL, player.x + aim.x * 58f, player.y + aim.y * 58f, aimAngle, 148f, Color(0xFF4EFFD6), IceWhite, 0.50f)
                    triggerSpeedlines(0.46f)
                    spawnImpactRing(player.x + aim.x * 48f, player.y + aim.y * 48f, 134f, Color(0xFF00E5FF), 0.34f, withSpikes = false)
                }
                "elem_moc" -> {
                    spawnSpellBurst(ElementBurstKind.VINE_SNARE, player.x + aim.x * 135f, player.y + aim.y * 135f, aimAngle, 142f, ElementType.MOC.color, JadeEnergy, 0.68f)
                    spawnGroundCrack(player.x + aim.x * 105f, player.y + aim.y * 105f, 118f, JadeEnergy, 2.5f)
                    triggerScreenFlash(JadeEnergy, 0.24f)
                    spawnImpactRing(player.x + aim.x * 80f, player.y + aim.y * 80f, 138f, JadeEnergy, 0.36f, withSpikes = true)
                }
                "elem_tho" -> {
                    spawnSpellBurst(ElementBurstKind.EARTH_SPIKES, player.x + aim.x * 105f, player.y + aim.y * 105f, aimAngle, 165f, ElementType.THO.color, EmberGold, 0.72f)
                    spawnSpellBurst(ElementBurstKind.STONE_PILLAR, player.x + aim.x * 105f, player.y + aim.y * 105f, 0f, 145f, ElementType.THO.color, IceWhite, 0.60f)
                    spawnGroundCrack(player.x, player.y + 8f, 165f, EmberGold, 3.2f)
                    spawnImpactRing(player.x, player.y, 175f, EmberGold, 0.42f, true, false)
                    triggerHitstop(0.036f)
                    triggerScreenFlash(EmberGold, 0.34f)
                    triggerSpeedlines(0.62f)
                }
                "tech_crimson_wave" -> {
                    spawnFlashLine(player.x + aim.x * 115f, player.y + aim.y * 115f, aimAngle, 320f, CrimsonHp, 0.25f)
                    spawnImpactRing(player.x, player.y, 150f, CrimsonHp, 0.38f, true, true)
                    triggerScreenFlash(CrimsonHp, 0.26f)
                    triggerSpeedlines(0.58f)
                }
                "tech_jade_guard" -> {
                    spawnSpellBurst(ElementBurstKind.VINE_SNARE, player.x, player.y, 0f, 118f, JadeEnergy, IceWhite, 0.56f)
                    spawnGroundCrack(player.x, player.y + 8f, 92f, JadeEnergy, 1.8f)
                    spawnImpactRing(player.x, player.y, 135f, JadeEnergy, 0.38f, withSpikes = true)
                    triggerScreenFlash(JadeEnergy, 0.22f)
                }
                "tech_thunder_step" -> {
                    spawnSpellBurst(ElementBurstKind.CRACKLING_ORB, player.x, player.y, 0f, 108f, StormCyan, EmberGold, 0.58f)
                    spawnLightning(player.x, player.y - 380f, player.x, player.y, StormCyan, 0.28f, 5.8f)
                    spawnLightning(player.x - aim.x * 180f, player.y - aim.y * 180f, player.x, player.y, IceWhite, 0.24f, 4.6f)
                    triggerSpeedlines(0.70f)
                    spawnImpactRing(player.x, player.y, 142f, StormCyan, 0.34f, withSpikes = true)
                }
                "tech_blade_storm" -> {
                    spawnImpactRing(player.x, player.y, 215f, MysticViolet, 0.48f, true, true)
                    spawnGroundCrack(player.x, player.y, 158f, MysticViolet, 2.8f)
                    spawnFlashLine(player.x, player.y, 0.45f, 390f, MysticViolet, 0.26f)
                    spawnFlashLine(player.x, player.y, -0.45f, 390f, IceWhite, 0.24f)
                    spawnFlashLine(player.x, player.y, 1.32f, 360f, StormCyan, 0.24f)
                    spawnFlashLine(player.x, player.y, -1.32f, 360f, MysticViolet, 0.24f)
                    spawnLightning(player.x - 50f, player.y - 380f, player.x, player.y, MysticViolet, 0.30f, 5.5f)
                    triggerImpactFrame(0.055f)
                    triggerHitstop(0.042f)
                    triggerScreenFlash(MysticViolet, 0.44f)
                    triggerSpeedlines(0.90f)
                    triggerCutIn("VẠN KIẾM QUY TÔNG!", "BÃO KIẾM 360°", MysticViolet, 0.72f)
                }
                "tech_shadow_clone" -> { /* emitted in spawnShadowClones */ }
                else -> spawnImpactRing(player.x, player.y, 128f, accent, 0.34f, withSpikes = true)
            }
        }
    }

    fun triggerSupportSkill(slot: Int) {
        if (phase == GamePhase.DEFEAT) return
        val aim = resolveAimDirection()
        val updated = skillSystem.tryCastSupport(
            slot = slot, progress = currentProgress, stats = currentStats, player = player, aimDir = aim,
            spawnProjectile = { x, y, vx, vy, r, dmg, life, color, pierce, crescent, stun, kb, slow, blind, elem ->
                spawnProjectile(true, x, y, vx, vy, r, dmg, life, color, pierce, crescent, stun, kb, slow, blind, elem)
            },
            spawnSlash = { x, y, angle, r, color ->
                activeSlashes.add(SlashArc(x, y, angle, r, color, 0.28f, 0.28f))
            },
            onAreaDamage = { cx, cy, r, dmg, kb, color, heal, elem, rootSec, slowSec, blindSec ->
                applyAreaDamage(cx, cy, r, dmg, kb, color, heal, elem, rootSec, slowSec, blindSec)
            },
            onSpawnClones = { count, dur, dmg -> spawnShadowClones(count, dur, dmg) },
            onBurstParticles = { x, y, count, color, speed -> burstParticles(x, y, count, color, speed) },
            onScreenShake = { shakeIntensity = maxOf(shakeIntensity, it) }
        )
        if (updated != null) {
            player = updated
            val skillId = currentProgress.equippedSupports[slot]
            val aimAngle = atan2(aim.y, aim.x)
            when (skillId) {
                "tech_crimson_wave" -> {
                    spawnFlashLine(player.x + aim.x * 115f, player.y + aim.y * 115f, aimAngle, 320f, CrimsonHp, 0.25f)
                    spawnImpactRing(player.x, player.y, 150f, CrimsonHp, 0.38f, true, true)
                    triggerScreenFlash(CrimsonHp, 0.26f)
                    triggerSpeedlines(0.58f)
                }
                "tech_jade_guard" -> {
                    spawnSpellBurst(ElementBurstKind.VINE_SNARE, player.x, player.y, 0f, 118f, JadeEnergy, IceWhite, 0.56f)
                    spawnGroundCrack(player.x, player.y + 8f, 92f, JadeEnergy, 1.8f)
                    spawnImpactRing(player.x, player.y, 135f, JadeEnergy, 0.38f, withSpikes = true)
                    triggerScreenFlash(JadeEnergy, 0.22f)
                }
                "tech_thunder_step" -> {
                    spawnSpellBurst(ElementBurstKind.CRACKLING_ORB, player.x, player.y, 0f, 108f, StormCyan, EmberGold, 0.58f)
                    spawnLightning(player.x, player.y - 380f, player.x, player.y, StormCyan, 0.28f, 5.8f)
                    spawnLightning(player.x - aim.x * 180f, player.y - aim.y * 180f, player.x, player.y, IceWhite, 0.24f, 4.6f)
                    triggerSpeedlines(0.70f)
                    spawnImpactRing(player.x, player.y, 142f, StormCyan, 0.34f, withSpikes = true)
                }
                "tech_blade_storm" -> {
                    spawnImpactRing(player.x, player.y, 215f, MysticViolet, 0.48f, true, true)
                    spawnGroundCrack(player.x, player.y, 158f, MysticViolet, 2.8f)
                    spawnFlashLine(player.x, player.y, 0.45f, 390f, MysticViolet, 0.26f)
                    spawnFlashLine(player.x, player.y, -0.45f, 390f, IceWhite, 0.24f)
                    spawnFlashLine(player.x, player.y, 1.32f, 360f, StormCyan, 0.24f)
                    spawnFlashLine(player.x, player.y, -1.32f, 360f, MysticViolet, 0.24f)
                    spawnLightning(player.x - 50f, player.y - 380f, player.x, player.y, MysticViolet, 0.30f, 5.5f)
                    triggerImpactFrame(0.055f)
                    triggerHitstop(0.042f)
                    triggerScreenFlash(MysticViolet, 0.44f)
                    triggerSpeedlines(0.90f)
                    triggerCutIn("VẠN KIẾM QUY TÔNG!", "BÃO KIẾM 360°", MysticViolet, 0.72f)
                }
                "tech_shadow_clone" -> { /* emitted in spawnShadowClones */ }
                else -> spawnImpactRing(player.x, player.y, 128f, EmberGold, 0.34f, withSpikes = true)
            }
        }
    }

    fun releaseSkill(slot: Int) {
        if (fireBreathSlot == slot) {
            if (fireBreathMinTimer <= 0f) {
                stopFireBreath(applyCooldown = true)
            } else {
                fireBreathReleaseRequested = true
            }
        }
        if (windSphereSlot == slot) {
            if (windSphereMinTimer <= 0f) {
                releaseWindSphereExplosion()
            } else {
                windSphereReleaseRequested = true
            }
        }
        if (waterSkillSlot == slot) {
            waterReleaseRequested = true
        }
        if (mocHoldSlot == slot) {
            mocReleaseRequested = true
        }
        if (thoHoldSlot == slot) {
            thoReleaseRequested = true
        }
        if (kimHoldSlot == slot) {
            kimReleaseRequested = true
        }
        if (loiHoldSlot == slot) {
            loiReleaseRequested = true
        }
    }

    private fun startFireBreath(slot: Int) {
        if (slot < 0 || slot >= currentProgress.unlockedSkillSlots) return
        if ((skillSystem.cooldowns[slot] ?: 0f) > 0f) return
        if (player.energy < 8f) return

        val aim = resolveAimDirection()
        val aimAngle = atan2(aim.y, aim.x)
        fireBreathSlot = slot
        fireBreathReleaseRequested = false
        fireBreathMinTimer = 0.28f
        fireBreathDmgTimer = 0f
        fireBreathZoneTimer = 0.05f
        fireBreathSparkTimer = 0f
        fireBreathHoldSec = 0f
        fireBreathPower = SkillTreeManager.getSkillPower(currentProgress, "elem_hoa")

        player = player.copy(
            energy = (player.energy - 8f).coerceAtLeast(0f),
            facingX = aim.x,
            facingY = aim.y,
            isBreathingFire = true,
            fireBreathAngle = aimAngle,
            fireBreathRange = 250f,
            fireBreathHalfAngleRad = 0.36f,
            fireBreathHoldSec = 0f,
            attackTimer = 0.22f
        )
        spawnImpactRing(player.x + aim.x * 46f, player.y + aim.y * 46f, 92f, EmberOrange, 0.26f, withSpikes = false)
        shakeIntensity = maxOf(shakeIntensity, 3.8f)
    }

    private fun stopFireBreath(applyCooldown: Boolean) {
        val slot = fireBreathSlot
        fireBreathSlot = null
        fireBreathReleaseRequested = false
        fireBreathMinTimer = 0f
        fireBreathHoldSec = 0f
        if (player.isBreathingFire) {
            player = player.copy(isBreathingFire = false, fireBreathHoldSec = 0f)
        }
        if (applyCooldown && slot != null) {
            val cdrMult = (1f - currentStats.cooldownReduction).coerceIn(0.5f, 1f)
            skillSystem.setCooldown(slot, 1.9f * cdrMult)
        }
    }

    private fun updateFireBreath(dt: Float) {
        val slot = fireBreathSlot ?: return
        if (currentProgress.equippedSkills[slot] != "elem_hoa" || phase == GamePhase.DEFEAT) {
            stopFireBreath(applyCooldown = false)
            return
        }

        fireBreathMinTimer = (fireBreathMinTimer - dt).coerceAtLeast(0f)
        if (fireBreathReleaseRequested && fireBreathMinTimer <= 0f) {
            stopFireBreath(applyCooldown = true)
            return
        }

        // Continuously consume mana while channeling (compensates passive regen so net drain is ~24/s)
        val newEnergy = (player.energy - (fireBreathManaPerSec + currentStats.energyRegen) * dt).coerceAtLeast(0f)
        if (newEnergy <= 0.1f) {
            player = player.copy(energy = 0f)
            stopFireBreath(applyCooldown = true)
            return
        }

        // Smoothly steer the flame cone toward active movement/manual aim or facing
        val steer = when {
            manualAimInput != null && (manualAimInput?.length() ?: 0f) > 0.15f -> manualAimInput!!.normalized()
            moveInput.length() > 0.18f -> moveInput.normalized()
            else -> Vec2(player.facingX, player.facingY).normalized()
        }
        val angle = atan2(steer.y, steer.x)
        fireBreathHoldSec += dt
        val grow = (fireBreathHoldSec / 2.6f).coerceIn(0f, 1f)
        val range = 250f + grow * 215f
        val halfAngle = 0.36f + grow * 0.40f

        player = player.copy(
            energy = newEnergy,
            facingX = steer.x,
            facingY = steer.y,
            fireBreathAngle = angle,
            fireBreathRange = range,
            fireBreathHalfAngleRad = halfAngle,
            fireBreathHoldSec = fireBreathHoldSec,
            isBreathingFire = true,
            attackTimer = 0.15f
        )

        // GIÓ + HỎA reaction: ignite any Tornado touching the flame cone into a GIANT FIRE TORNADO!
        for (t in activeTornadoes.toList()) {
            if (isPointInCone(t.x, t.y, t.radius * 0.85f, player.x, player.y, angle, range + 45f, halfAngle + 0.16f)) {
                igniteTornado(t)
            }
        }

        // Periodic rapid burn damage + ElementType.HOA marks inside the cone
        fireBreathDmgTimer -= dt
        if (fireBreathDmgTimer <= 0f) {
            fireBreathDmgTimer = 0.14f
            val dmg = currentStats.attack * fireBreathPower * (0.28f + grow * 0.12f)
            for (e in activeEnemies) {
                if (e.hp <= 0f) continue
                if (isPointInCone(e.x, e.y, e.radius, player.x, player.y, angle, range, halfAngle)) {
                    damageEnemy(e, dmg, EmberOrange, knockback = 12f + grow * 10f, stunSec = 0f, element = ElementType.HOA)
                }
            }
            shakeIntensity = maxOf(shakeIntensity, 1.6f + grow * 2.2f)
        }

        // Leave glowing cel-shaded grass fire patches expanding along the widening cone path
        fireBreathZoneTimer -= dt
        if (fireBreathZoneTimer <= 0f) {
            fireBreathZoneTimer = (0.34f - grow * 0.08f).coerceAtLeast(0.24f)
            val dist = (115f + Random.nextFloat() * (range * 0.56f))
            val spread = (Random.nextFloat() - 0.5f) * halfAngle * 1.15f
            val zx = (player.x + cos(angle + spread) * dist).coerceIn(85f, worldWidth - 85f)
            val zy = (player.y + sin(angle + spread) * dist).coerceIn(95f, worldHeight - 85f)
            if (activeElementZones.size >= 16) activeElementZones.removeAt(0)
            activeElementZones.add(
                ElementZone(
                    id = nextZoneId++,
                    name = "Lửa Cháy",
                    x = zx, y = zy,
                    radius = (74f + grow * 34f) + Random.nextFloat() * 18f,
                    color = EmberOrange,
                    life = 3.2f, maxLife = 3.2f,
                    dotDamage = currentStats.attack * (0.24f + grow * 0.08f),
                    tickTimer = 0.25f,
                    elements = setOf(ElementType.HOA)
                )
            )
        }

        // Continuous flickering ember sparks rushing out inside the widening flame cone
        fireBreathSparkTimer -= dt
        if (fireBreathSparkTimer <= 0f) {
            fireBreathSparkTimer = (0.055f - grow * 0.018f).coerceAtLeast(0.032f)
            val burstCount = if (grow > 0.55f) 2 else 1
            repeat(burstCount) {
                val a = angle + (Random.nextFloat() - 0.5f) * halfAngle * 1.85f
                val spd = (260f + grow * 140f) + Random.nextFloat() * 190f
                val p = particlePool.obtain()
                p.active = true
                p.x = player.x + cos(angle) * 28f
                p.y = player.y + sin(angle) * 28f - 4f
                p.vx = cos(a) * spd
                p.vy = sin(a) * spd - 20f
                p.size = (4.5f + grow * 3.8f) + Random.nextFloat() * 5.0f
                p.life = 0.38f + grow * 0.16f + Random.nextFloat() * 0.24f
                p.maxLife = p.life
                p.color = when (Random.nextInt(3)) {
                    0 -> Color(0xFFFFF4A3)
                    1 -> EmberGold
                    else -> Color(0xFFFF4500)
                }
                activeParticles.add(p)
            }
        }
    }

    private fun isPointInCone(
        px: Float, py: Float, entityRadius: Float,
        ox: Float, oy: Float, coneAngle: Float,
        range: Float, halfAngle: Float
    ): Boolean {
        val dx = px - ox
        val dy = py - oy
        val dist = hypot(dx, dy)
        if (dist > range + entityRadius) return false
        if (dist < entityRadius + 28f) return true
        var diff = atan2(dy, dx) - coneAngle
        while (diff > Math.PI) diff -= (Math.PI * 2.0).toFloat()
        while (diff < -Math.PI) diff += (Math.PI * 2.0).toFloat()
        val angPad = (entityRadius / dist.coerceAtLeast(1f)).coerceAtMost(0.42f)
        return kotlin.math.abs(diff) <= halfAngle + angPad
    }

    private fun isTornadoEvolved(t: TornadoEntity): Boolean =
        t.isFireSwirl || t.isWaterSwirl || t.isLightningSwirl || t.isMeteorSwirl

    private fun igniteTornado(t: TornadoEntity) {
        if (!t.isFireSwirl) {
            if (isTornadoEvolved(t)) return
            t.isFireSwirl = true
            t.absorbedElement = ElementType.HOA
            t.radius *= 1.46f
            t.pullRadius *= 1.38f
            t.tickDamage *= 1.85f
            t.life = (t.life + 1.8f).coerceAtMost(t.maxLife + 2.4f)
            spawnImpactRing(t.x, t.y, t.radius * 1.9f, Color(0xFFFF5500), 0.44f, withSpikes = true, isDarkFlame = false)
            spawnGroundCrack(t.x, t.y, t.radius * 1.35f, EmberGold, 2.8f)
            burstParticles(t.x, t.y - 24f, 28, EmberGold, 260f)
            burstParticles(t.x, t.y, 18, Color(0xFFFF3B00), 220f)
            spawnDamageNumber(t.x, t.y - 125f, "★ LỐC XOÁY LỬA!", EmberGold, true)
            shakeIntensity = maxOf(shakeIntensity, 9.5f)
        } else {
            // Fanning an already ignited Fire Tornado keeps it blazing longer!
            t.life = (t.life + 0.04f).coerceAtMost(t.maxLife + 2.4f)
        }
    }

    private fun waterizeTornado(t: TornadoEntity) {
        if (!t.isWaterSwirl) {
            if (isTornadoEvolved(t)) return
            t.isWaterSwirl = true
            t.absorbedElement = ElementType.THUY
            t.radius *= 1.38f
            t.pullRadius *= 1.34f
            t.tickDamage *= 1.55f
            t.life = (t.life + 1.8f).coerceAtMost(t.maxLife + 2.4f)
            t.extraEffectTimer = 0.25f
            spawnSpellBurst(ElementBurstKind.WATER_WAVE, t.x, t.y, 0f, t.radius * 1.35f, Color(0xFF00B8FF), IceWhite, 0.56f)
            spawnImpactRing(t.x, t.y, t.radius * 1.85f, Color(0xFF38BDF8), 0.44f, withSpikes = false)
            burstParticles(t.x, t.y - 20f, 28, Color(0xFF7CEEFF), 250f)
            burstParticles(t.x, t.y, 18, Color(0xFF0284C7), 210f)
            spawnDamageNumber(t.x, t.y - 125f, "★ LỐC NƯỚC!", Color(0xFF7CEEFF), true)
            shakeIntensity = maxOf(shakeIntensity, 7.8f)
        } else {
            t.life = (t.life + 0.04f).coerceAtMost(t.maxLife + 2.4f)
        }
    }

    private fun electrifyTornado(t: TornadoEntity) {
        if (!t.isLightningSwirl) {
            if (isTornadoEvolved(t)) return
            t.isLightningSwirl = true
            t.absorbedElement = ElementType.LOI
            t.radius *= 1.34f
            t.pullRadius *= 1.32f
            t.tickDamage *= 1.65f
            t.life = (t.life + 1.8f).coerceAtMost(t.maxLife + 2.4f)
            t.extraEffectTimer = 0.22f
            spawnImpactRing(t.x, t.y, t.radius * 1.85f, ElementType.LOI.color, 0.42f, withSpikes = true)
            spawnLightning(t.x - 36f, t.y - 360f, t.x, t.y, ElementType.LOI.color, 0.30f, 6.0f)
            spawnLightning(t.x + 42f, t.y - 320f, t.x + 10f, t.y - 16f, StormCyan, 0.26f, 4.2f)
            burstParticles(t.x, t.y - 24f, 26, ElementType.LOI.color, 270f)
            burstParticles(t.x, t.y, 16, Color(0xFF67E8F9), 230f)
            spawnDamageNumber(t.x, t.y - 125f, "★ LỐC LÔI!", ElementType.LOI.color, true)
            shakeIntensity = maxOf(shakeIntensity, 9.0f)
        } else {
            t.life = (t.life + 0.04f).coerceAtMost(t.maxLife + 2.4f)
        }
    }

    private fun meteorizeTornado(t: TornadoEntity) {
        if (!t.isMeteorSwirl) {
            if (isTornadoEvolved(t)) return
            t.isMeteorSwirl = true
            t.absorbedElement = ElementType.THO
            t.radius *= 1.48f
            t.pullRadius *= 1.40f
            t.tickDamage *= 1.90f
            t.life = (t.life + 2.0f).coerceAtMost(t.maxLife + 2.6f)
            t.extraEffectTimer = 0.45f
            spawnSpellBurst(ElementBurstKind.METEOR_IMPACT, t.x, t.y, 0f, t.radius * 1.32f, ElementType.THO.color, EmberOrange, 0.62f)
            spawnImpactRing(t.x, t.y, t.radius * 1.95f, EmberOrange, 0.46f, withSpikes = true)
            spawnGroundCrack(t.x, t.y, t.radius * 1.42f, EmberGold, 3.0f)
            burstParticles(t.x, t.y - 24f, 30, EmberOrange, 280f)
            burstParticles(t.x, t.y, 20, ElementType.THO.color, 230f)
            spawnDamageNumber(t.x, t.y - 130f, "★ LỐC THIÊN THẠCH!", EmberOrange, true)
            triggerHitstop(0.032f)
            shakeIntensity = maxOf(shakeIntensity, 11.0f)
            GameSfx.play(GameSfx.SfxId.THO_METEOR_HIT)
        } else {
            t.life = (t.life + 0.12f).coerceAtMost(t.maxLife + 2.6f)
        }
    }

    private fun startWindSphere(slot: Int) {
        if (slot < 0 || slot >= currentProgress.unlockedSkillSlots) return
        if ((skillSystem.cooldowns[slot] ?: 0f) > 0f) return
        if (player.energy < 22f) return
        // Cancel fire breath cleanly if active
        if (fireBreathSlot != null) stopFireBreath(applyCooldown = true)

        windSphereSlot = slot
        windSphereReleaseRequested = false
        windSphereMinTimer = 0.28f
        windSphereChargeSec = 0f
        windSphereTickTimer = 0.14f
        windSpherePower = SkillTreeManager.getSkillPower(currentProgress, "elem_kim_sphere")

        player = player.copy(
            energy = (player.energy - 22f).coerceAtLeast(0f),
            isChargingWindSphere = true,
            windSphereChargeSec = 0f,
            windSphereChargeRatio = 0f,
            windSpherePullRadius = 225f,
            attackTimer = 0.18f
        )
        spawnImpactRing(player.x, player.y, 128f, Color(0xFF3EF2E0), 0.30f, withSpikes = false)
        burstParticles(player.x, player.y - 8f, 12, Color(0xFFE63B1F), 150f)
        shakeIntensity = maxOf(shakeIntensity, 3.6f)
    }

    private fun stopWindSphere(applyCooldown: Boolean) {
        val slot = windSphereSlot
        windSphereSlot = null
        windSphereReleaseRequested = false
        windSphereMinTimer = 0f
        windSphereChargeSec = 0f
        windSphereTickTimer = 0f
        if (player.isChargingWindSphere) {
            player = player.copy(
                isChargingWindSphere = false,
                windSphereChargeSec = 0f,
                windSphereChargeRatio = 0f
            )
        }
        if (applyCooldown && slot != null) {
            val cdrMult = (1f - currentStats.cooldownReduction).coerceIn(0.5f, 1f)
            skillSystem.setCooldown(slot, 5.2f * cdrMult)
        }
    }

    private fun updateWindSphere(dt: Float) {
        val slot = windSphereSlot ?: return
        if (currentProgress.equippedSkills[slot] != "elem_kim_sphere" || phase == GamePhase.DEFEAT) {
            stopWindSphere(applyCooldown = false)
            return
        }

        windSphereMinTimer = (windSphereMinTimer - dt).coerceAtLeast(0f)
        if (windSphereReleaseRequested && windSphereMinTimer <= 0f) {
            releaseWindSphereExplosion()
            return
        }

        windSphereChargeSec = (windSphereChargeSec + dt).coerceAtMost(3.2f)
        val ratio = (windSphereChargeSec / 2.2f).coerceIn(0f, 1f)
        val pullRadius = 225f + ratio * 155f
        val pullSpeed = 240f + ratio * 290f
        val swirlSpeed = 175f + ratio * 155f

        player = player.copy(
            isChargingWindSphere = true,
            windSphereChargeSec = windSphereChargeSec,
            windSphereChargeRatio = ratio,
            windSpherePullRadius = pullRadius,
            attackTimer = 0.14f
        )

        // Continuously pull & swirl nearby enemies inward toward the player center
        for (e in activeEnemies) {
            if (e.hp <= 0f) continue
            val dx = player.x - e.x
            val dy = player.y - e.y
            val dist = hypot(dx, dy)
            if (dist <= pullRadius + e.radius) {
                val inv = 1f / dist.coerceAtLeast(1f)
                val nx = dx * inv
                val ny = dy * inv
                val tx = -ny
                val ty = nx
                val pullWeight = (1f - (dist / (pullRadius + e.radius)).coerceIn(0f, 1f)) * 0.55f + 0.45f
                val resist = when {
                    e.kind == EnemyKind.BOSS -> 0.24f
                    e.isElite -> 0.58f
                    else -> 1.0f
                }
                // Stop pulling once right in front/around hero so they bunch tightly inside the wind dome
                val radialStep = if (dist > 48f) pullSpeed * pullWeight * resist else 0f
                e.x = (e.x + (nx * radialStep + tx * swirlSpeed * pullWeight * resist) * dt)
                    .coerceIn(70f, worldWidth - 70f)
                e.y = (e.y + (ny * radialStep + ty * swirlSpeed * pullWeight * resist) * dt)
                    .coerceIn(80f, worldHeight - 70f)
            }
        }

        // Light periodic suction wind slice + KIM marks + crimson maple leaf sparks
        windSphereTickTimer -= dt
        if (windSphereTickTimer <= 0f) {
            windSphereTickTimer = (0.28f - ratio * 0.08f).coerceAtLeast(0.18f)
            val tickDmg = currentStats.attack * windSpherePower * (0.14f + ratio * 0.14f)
            for (e in activeEnemies) {
                if (e.hp <= 0f) continue
                if (hypot(e.x - player.x, e.y - player.y) <= pullRadius * 0.72f + e.radius) {
                    e.hp = (e.hp - tickDmg).coerceAtLeast(0f)
                    e.hitFlashTimer = 0.07f
                    spawnDamageNumber(e.x + (Random.nextFloat() - 0.5f) * 20f, e.y - e.radius - 10f, "${tickDmg.toInt()}", Color(0xFF4EFFD6), false)
                    if (e.hp > 0f) applyElementMark(e, ElementType.KIM)
                }
            }
            val sparkCol = if (Random.nextInt(3) == 0) Color(0xFFE63B1F) else Color(0xFF5CFFE6)
            burstParticles(player.x + (Random.nextFloat() - 0.5f) * 68f, player.y - 12f + (Random.nextFloat() - 0.5f) * 44f, 3, sparkCol, 130f)
            shakeIntensity = maxOf(shakeIntensity, 1.2f + ratio * 2.2f)
        }
    }

    private fun releaseWindSphereExplosion() {
        val ratio = (windSphereChargeSec / 2.2f).coerceIn(0f, 1f)
        val power = windSpherePower
        val pullRadius = player.windSpherePullRadius
        stopWindSphere(applyCooldown = true)

        val aim = resolveAimDirection()
        val angle = atan2(aim.y, aim.x)
        val bx = (player.x + aim.x * (68f + ratio * 65f)).coerceIn(70f, worldWidth - 70f)
        val by = (player.y + aim.y * (68f + ratio * 65f)).coerceIn(80f, worldHeight - 70f)
        val blastRadius = 172f + ratio * 185f
        val blastDmg = currentStats.attack * power * (1.35f + ratio * 2.25f)
        val launchVel = 430f + ratio * 330f
        val kbDist = 140f + ratio * 185f

        player = player.copy(
            facingX = aim.x,
            facingY = aim.y,
            attackTimer = 0.34f
        )

        // Blast every enemy in the forward spherical wind slash OR tightly pulled near the player
        for (e in activeEnemies) {
            if (e.hp <= 0f) continue
            val dBlast = hypot(e.x - bx, e.y - by)
            val dSelf = hypot(e.x - player.x, e.y - player.y)
            if (dBlast <= blastRadius + e.radius || dSelf <= pullRadius * 0.58f + e.radius) {
                val resist = when {
                    e.kind == EnemyKind.BOSS -> 0.36f
                    e.isElite -> 0.70f
                    else -> 1.0f
                }
                // Launch outward away from player with forward bias
                val pushDir = Vec2(e.x - player.x + aim.x * 90f, e.y - player.y + aim.y * 90f).normalized()
                damageEnemy(e, blastDmg, Color(0xFF44FFE4), knockback = kbDist * 0.5f, stunSec = (0.75f + ratio * 0.65f) * resist, element = ElementType.KIM)
                if (e.hp > 0f) {
                    e.x = (e.x + pushDir.x * kbDist * 0.55f * resist).coerceIn(70f, worldWidth - 70f)
                    e.y = (e.y + pushDir.y * kbDist * 0.55f * resist).coerceIn(80f, worldHeight - 70f)
                    // Dramatic airborne knock-up launch!
                    e.airVelY = maxOf(e.airVelY, launchVel * resist)
                    e.airHeight = maxOf(e.airHeight, 2f)
                }
            }
        }

        // Dramatic turquoise-white spherical wind slash explosion + crimson autumn maple leaf scatter
        spawnSpellBurst(
            ElementBurstKind.WIND_SPHERE_BLAST,
            bx, by, angle, blastRadius,
            Color(0xFF39FFE2), Color(0xFFE6391F),
            0.72f + ratio * 0.22f
        )
        spawnImpactRing(bx, by, blastRadius * 1.12f, Color(0xFF39FFE2), 0.42f + ratio * 0.1f, withSpikes = true, isDarkFlame = false)
        spawnGroundCrack(bx, by, blastRadius * 0.72f, Color(0xFF39FFE2), 2.4f)
        burstParticles(bx, by - 14f, 26 + (ratio * 16f).toInt(), Color(0xFF5CFFE8), 310f + ratio * 120f)
        burstParticles(bx, by - 18f, 18 + (ratio * 14f).toInt(), Color(0xFFE6391F), 280f + ratio * 110f)
        triggerHitstop(0.032f + ratio * 0.025f)
        triggerSpeedlines(0.55f + ratio * 0.35f)
        spawnDamageNumber(bx, by - 88f, if (ratio >= 0.85f) "★ PHONG CẦU CỰC ĐẠI!" else "PHONG CẦU!", Color(0xFF5CFFE8), true)
        shakeIntensity = maxOf(shakeIntensity, 7.5f + ratio * 7.5f)
    }

    // ── Hệ Thủy 2 Bậc: Phun Nước (Ấn) + Đại Hồng Thủy / Thủy Tinh Vũ (Ấn Giữ) ──

    private fun startWaterSkill(slot: Int) {
        if (slot < 0 || slot >= currentProgress.unlockedSkillSlots) return
        if ((skillSystem.cooldowns[slot] ?: 0f) > 0f) return
        if (player.energy < 18f) return
        if (fireBreathSlot != null) stopFireBreath(applyCooldown = true)
        if (windSphereSlot != null) stopWindSphere(applyCooldown = true)

        val floodLvl = currentProgress.skillLevels["elem_thuy_flood"] ?: 0
        val rainLvl = currentProgress.skillLevels["elem_thuy_rain"] ?: 0
        waterTapPower = SkillTreeManager.getSkillPower(currentProgress, "elem_thuy")
        waterBranchMode = when {
            floodLvl > 0 -> {
                waterTier2Power = SkillTreeManager.getSkillPower(currentProgress, "elem_thuy_flood")
                1
            }
            rainLvl > 0 -> {
                waterTier2Power = SkillTreeManager.getSkillPower(currentProgress, "elem_thuy_rain")
                2
            }
            else -> 0
        }

        // If no Tier 2 branch unlocked yet, fire Tier 1 cone blast immediately for zero-latency feel!
        if (waterBranchMode == 0) {
            fireWaterConeBlast(slot)
            return
        }

        waterSkillSlot = slot
        waterHoldSec = 0f
        waterChargeStarted = false
        waterReleaseRequested = false
    }

    private fun stopWaterSkill(applyCooldown: Boolean, cooldownBase: Float = 3.0f) {
        val slot = waterSkillSlot
        waterSkillSlot = null
        waterBranchMode = 0
        waterHoldSec = 0f
        waterChargeStarted = false
        waterReleaseRequested = false
        if (player.isWaterCharging) {
            player = player.copy(
                isWaterCharging = false,
                waterChargeMode = 0,
                waterChargeSec = 0f,
                waterChargeRatio = 0f
            )
        }
        if (applyCooldown && slot != null) {
            val cdrMult = (1f - currentStats.cooldownReduction).coerceIn(0.5f, 1f)
            skillSystem.setCooldown(slot, cooldownBase * cdrMult)
        }
    }

    private fun updateWaterSkill(dt: Float) {
        val slot = waterSkillSlot ?: return
        if (currentProgress.equippedSkills[slot] != "elem_thuy" || phase == GamePhase.DEFEAT) {
            stopWaterSkill(applyCooldown = false)
            return
        }

        val aim = when {
            manualAimInput != null && (manualAimInput?.length() ?: 0f) > 0.15f -> manualAimInput!!.normalized()
            moveInput.length() > 0.18f -> moveInput.normalized()
            else -> resolveAimDirection()
        }
        val aimAngle = atan2(aim.y, aim.x)
        waterHoldSec = (waterHoldSec + dt).coerceAtMost(3.2f)

        if (waterReleaseRequested) {
            if (!waterChargeStarted) {
                stopWaterSkill(applyCooldown = false)
                fireWaterConeBlast(slot)
            } else if (waterBranchMode == 1) {
                releaseTsunamiWave()
            } else if (waterBranchMode == 2) {
                releaseCrystalRain()
            } else {
                stopWaterSkill(applyCooldown = false)
                fireWaterConeBlast(slot)
            }
            return
        }

        // Cross hold threshold -> enter visible Tier 2 charging stance
        if (!waterChargeStarted && waterHoldSec >= 0.22f) {
            waterChargeStarted = true
            val accent = if (waterBranchMode == 1) Color(0xFF1F9DFF) else Color(0xFF66F0FF)
            spawnImpactRing(player.x, player.y, 118f, accent, 0.30f, withSpikes = false)
            burstParticles(player.x, player.y - 12f, 14, accent, 165f)
            shakeIntensity = maxOf(shakeIntensity, 3.0f)
        }

        if (waterChargeStarted) {
            val chargeDur = ((waterHoldSec - 0.22f).coerceAtLeast(0f))
            val ratio = (chargeDur / 1.85f).coerceIn(0f, 1f)
            player = player.copy(
                facingX = aim.x,
                facingY = aim.y,
                isWaterCharging = true,
                waterChargeMode = waterBranchMode,
                waterChargeSec = chargeDur,
                waterChargeRatio = ratio,
                waterAimAngle = aimAngle,
                attackTimer = 0.14f
            )
            // Gentle shimmering bubbles floating up while charging
            if (Random.nextFloat() < dt * (7f + ratio * 10f)) {
                val a = Random.nextFloat() * (Math.PI * 2f).toFloat()
                val dist = 36f + Random.nextFloat() * (44f + ratio * 38f)
                val pt = particlePool.obtain()
                pt.active = true
                pt.x = player.x + cos(a) * dist
                pt.y = player.y + sin(a) * dist * 0.72f
                pt.vx = cos(a) * -18f
                pt.vy = -55f - Random.nextFloat() * 65f
                pt.size = 4.5f + Random.nextFloat() * 4.5f
                pt.maxLife = 0.45f + Random.nextFloat() * 0.32f
                pt.life = pt.maxLife
                pt.color = if (Random.nextBoolean()) Color(0xFF8BF3FF) else Color(0xFF289AFF)
                activeParticles.add(pt)
            }
        }
    }

    private fun fireWaterConeBlast(slot: Int) {
        if (player.energy < 18f) return
        val aim = resolveAimDirection()
        val angle = atan2(aim.y, aim.x)
        val range = 305f
        val halfAngle = 0.46f
        val dmg = currentStats.attack * waterTapPower * 1.15f
        val cdrMult = (1f - currentStats.cooldownReduction).coerceIn(0.5f, 1f)
        skillSystem.setCooldown(slot, 3.0f * cdrMult)

        player = player.copy(
            energy = (player.energy - 18f).coerceAtLeast(0f),
            facingX = aim.x,
            facingY = aim.y,
            attackTimer = 0.24f
        )

        // Cone water jet damage matching fire-cone shape (fast, pushing & slowing!)
        for (e in activeEnemies) {
            if (e.hp <= 0f) continue
            if (isPointInCone(e.x, e.y, e.radius, player.x, player.y, angle, range, halfAngle)) {
                e.slowTimer = maxOf(e.slowTimer, 2.8f)
                damageEnemy(e, dmg, Color(0xFF39C6FF), knockback = 105f, stunSec = 0f, element = ElementType.THUY)
            }
        }

        // Also interact with nearby Rain Zone? No, Rain reacts with Wind!
        spawnSpellBurst(
            ElementBurstKind.WATER_CONE_BLAST,
            player.x + aim.x * 20f,
            player.y + aim.y * 20f - 6f,
            angle,
            range,
            Color(0xFF1F9DFF),
            Color(0xFFD8FBFF),
            0.46f
        )
        spawnImpactRing(player.x + aim.x * 65f, player.y + aim.y * 65f, 126f, Color(0xFF42D6FF), 0.30f, withSpikes = false)
        burstParticles(player.x + aim.x * 54f, player.y + aim.y * 54f, 18, Color(0xFF8EF4FF), 260f)
        triggerSpeedlines(0.32f)
        shakeIntensity = maxOf(shakeIntensity, 4.8f)
    }

    private fun releaseTsunamiWave() {
        val ratio = ((waterHoldSec - 0.22f) / 1.85f).coerceIn(0f, 1f)
        val power = waterTier2Power
        val cost = 34f
        val energyNow = (player.energy - cost).coerceAtLeast(0f)
        stopWaterSkill(applyCooldown = true, cooldownBase = 6.2f)

        val aim = Vec2(cos(player.waterAimAngle), sin(player.waterAimAngle)).normalized()
        val angle = atan2(aim.y, aim.x)
        val startX = (player.x + aim.x * 56f).coerceIn(85f, worldWidth - 85f)
        val startY = (player.y + aim.y * 56f).coerceIn(95f, worldHeight - 85f)
        val waveWidth = 240f + ratio * 150f
        val waveDepth = 86f + ratio * 38f
        val speed = 430f + ratio * 130f
        val duration = 1.25f + ratio * 0.42f
        val dmg = currentStats.attack * power * (1.28f + ratio * 1.15f)

        player = player.copy(
            energy = energyNow,
            facingX = aim.x,
            facingY = aim.y,
            attackTimer = 0.36f
        )

        if (activeTsunamiWaves.size >= 4) activeTsunamiWaves.removeAt(0)
        activeTsunamiWaves.add(
            TsunamiWaveEntity(
                id = nextTsunamiId++,
                x = startX, y = startY,
                dirX = aim.x, dirY = aim.y,
                speed = speed,
                width = waveWidth, depth = waveDepth,
                damage = dmg,
                knockbackSpeed = 410f + ratio * 190f,
                launchVel = 310f + ratio * 220f,
                life = duration, maxLife = duration,
                chargeRatio = ratio
            )
        )

        spawnSpellBurst(ElementBurstKind.TSUNAMI_CRASH, startX, startY, angle, waveWidth * 0.65f, Color(0xFF0E76FF), Color(0xFFD8FCFF), 0.56f)
        spawnImpactRing(startX, startY, waveWidth * 0.72f, Color(0xFF3BD5FF), 0.40f, withSpikes = true)
        burstParticles(startX, startY, 30, Color(0xFF7CEEFF), 320f)
        triggerHitstop(0.032f + ratio * 0.020f)
        triggerSpeedlines(0.64f + ratio * 0.25f)
        spawnDamageNumber(startX, startY - 92f, if (ratio >= 0.85f) "★ ĐẠI HỒNG THỦY!" else "HỒNG THỦY!", Color(0xFF66EEFF), true)
        shakeIntensity = maxOf(shakeIntensity, 8.5f + ratio * 6f)
    }

    private fun releaseCrystalRain() {
        val ratio = ((waterHoldSec - 0.22f) / 1.85f).coerceIn(0f, 1f)
        val power = waterTier2Power
        val cost = 32f
        val energyNow = (player.energy - cost).coerceAtLeast(0f)
        stopWaterSkill(applyCooldown = true, cooldownBase = 7.4f)

        val zoneX = player.x.coerceIn(120f, worldWidth - 120f)
        val zoneY = player.y.coerceIn(120f, worldHeight - 120f)
        val radius = 215f + ratio * 105f
        val duration = 6.5f + ratio * 3.0f
        val tickDmg = currentStats.attack * power * (0.42f + ratio * 0.22f)

        player = player.copy(energy = energyNow, attackTimer = 0.30f)

        if (activeRainZones.size >= 3) activeRainZones.removeAt(0)
        activeRainZones.add(
            RainZoneEntity(
                id = nextRainZoneId++,
                x = zoneX, y = zoneY,
                radius = radius,
                life = duration, maxLife = duration,
                tickDamage = tickDmg,
                tickTimer = 0.25f,
                launchPhase = 0.54f
            )
        )

        spawnSpellBurst(ElementBurstKind.WATER_CRYSTAL_LAUNCH, zoneX, zoneY, 0f, radius * 0.85f, Color(0xFF42D6FF), Color(0xFFEFFFFF), 0.72f)
        spawnImpactRing(zoneX, zoneY, radius * 0.88f, Color(0xFF56ECFF), 0.42f, withSpikes = false)
        burstParticles(zoneX, zoneY - 24f, 28, Color(0xFF9BF6FF), 270f)
        triggerSpeedlines(0.45f)
        spawnDamageNumber(zoneX, zoneY - 96f, "★ THỦY TINH VŨ!", Color(0xFF7CF6FF), true)
        shakeIntensity = maxOf(shakeIntensity, 6.2f + ratio * 3.2f)
    }

    private fun freezeRainZone(rz: RainZoneEntity) {
        if (rz.isFrozenRain) return
        rz.isFrozenRain = true
        rz.life = (rz.life + 1.5f).coerceAtMost(rz.maxLife + 2.5f)
        spawnImpactRing(rz.x, rz.y, rz.radius * 1.05f, Color(0xFFB8F8FF), 0.52f, withSpikes = true)
        burstParticles(rz.x, rz.y - 30f, 34, Color(0xFFD6FDFF), 310f)
        spawnDamageNumber(rz.x, rz.y - 108f, "★ MƯA BĂNG!", Color(0xFFB8F8FF), true)
        shakeIntensity = maxOf(shakeIntensity, 7.5f)
    }

    private fun updateTsunamiWaves(dt: Float) {
        val iter = activeTsunamiWaves.iterator()
        while (iter.hasNext()) {
            val w = iter.next()
            w.life -= dt
            if (w.life <= 0f) {
                burstParticles(w.x, w.y, 20, Color(0xFF7CEEFF), 210f)
                iter.remove()
                continue
            }
            w.x = (w.x + w.dirX * w.speed * dt).coerceIn(70f, worldWidth - 70f)
            w.y = (w.y + w.dirY * w.speed * dt).coerceIn(80f, worldHeight - 70f)

            val perpX = -w.dirY
            val perpY = w.dirX
            val halfW = w.width * 0.5f
            val halfD = w.depth * 0.55f

            for (e in activeEnemies) {
                if (e.hp <= 0f) continue
                val relX = e.x - w.x
                val relY = e.y - w.y
                val along = relX * w.dirX + relY * w.dirY
                val across = relX * perpX + relY * perpY
                if (kotlin.math.abs(along) <= halfD + e.radius && kotlin.math.abs(across) <= halfW + e.radius) {
                    val resist = when {
                        e.kind == EnemyKind.BOSS -> 0.25f
                        e.isElite -> 0.58f
                        else -> 1.0f
                    }
                    // Continuously sweep & carry enemies forward with the roaring tidal wave!
                    e.x = (e.x + w.dirX * w.knockbackSpeed * resist * dt).coerceIn(70f, worldWidth - 70f)
                    e.y = (e.y + w.dirY * w.knockbackSpeed * resist * dt).coerceIn(80f, worldHeight - 70f)
                    e.slowTimer = maxOf(e.slowTimer, 2.8f)

                    if (e.id !in w.hitIds) {
                        w.hitIds.add(e.id)
                        damageEnemy(e, w.damage, Color(0xFF3FD2FF), knockback = 70f * resist, stunSec = 0.65f * resist, element = ElementType.THUY)
                        if (e.hp > 0f) {
                            e.airVelY = maxOf(e.airVelY, w.launchVel * resist)
                            e.airHeight = maxOf(e.airHeight, 2f)
                        }
                    }
                }
            }

            // Tsunami wave sweeping into a tornado evolves it into LỐC NƯỚC!
            for (t in activeTornadoes.toList()) {
                if (!isTornadoEvolved(t)) {
                    val relX = t.x - w.x
                    val relY = t.y - w.y
                    val along = relX * w.dirX + relY * w.dirY
                    val across = relX * perpX + relY * perpY
                    if (kotlin.math.abs(along) <= halfD + t.radius * 0.85f && kotlin.math.abs(across) <= halfW + t.radius * 0.85f) {
                        waterizeTornado(t)
                    }
                }
            }

            // Spray rushing foam bubbles along the giant wave front
            w.splashTimer -= dt
            if (w.splashTimer <= 0f) {
                w.splashTimer = 0.045f
                val side = (Random.nextFloat() - 0.5f) * w.width * 0.92f
                val pt = particlePool.obtain()
                pt.active = true
                pt.x = w.x + perpX * side + w.dirX * 14f
                pt.y = w.y + perpY * side + w.dirY * 14f
                pt.vx = w.dirX * 80f + (Random.nextFloat() - 0.5f) * 90f
                pt.vy = w.dirY * 80f - 45f - Random.nextFloat() * 55f
                pt.size = 5f + Random.nextFloat() * 6f
                pt.maxLife = 0.34f + Random.nextFloat() * 0.22f
                pt.life = pt.maxLife
                pt.color = if (Random.nextBoolean()) Color(0xFFDFFBFF) else Color(0xFF2CBFFF)
                activeParticles.add(pt)
            }
        }
    }

    private fun updateRainZones(dt: Float) {
        val iter = activeRainZones.iterator()
        while (iter.hasNext()) {
            val rz = iter.next()
            if (rz.launchPhase > 0f) {
                rz.launchPhase = (rz.launchPhase - dt).coerceAtLeast(0f)
                if (rz.launchPhase <= 0f) {
                    // Crystals burst in sky -> heavy downpour begins!
                    spawnImpactRing(rz.x, rz.y, rz.radius, Color(0xFF42D6FF), 0.45f, withSpikes = false)
                    burstParticles(rz.x, rz.y - 60f, 22, Color(0xFFA9F6FF), 240f)
                }
                continue
            }

            rz.life -= dt
            if (rz.life <= 0f) {
                iter.remove()
                continue
            }

            // Interaction with existing Phong skills in game -> transforms into MƯA BĂNG (Freezing Ice Rain!)
            if (!rz.isFrozenRain) {
                val windTornadoTouch = activeTornadoes.any { t ->
                    !t.isFireSwirl && !t.isMeteorSwirl && hypot(t.x - rz.x, t.y - rz.y) <= rz.radius + t.radius * 0.85f
                }
                val windSphereTouch = player.isChargingWindSphere &&
                    hypot(player.x - rz.x, player.y - rz.y) <= rz.radius + player.windSpherePullRadius * 0.65f
                val windBurstTouch = activeSpellBursts.any { b ->
                    (b.kind == ElementBurstKind.WIND_SWIRL || b.kind == ElementBurstKind.WIND_SPHERE_BLAST || b.kind == ElementBurstKind.TORNADO_CYCLONE) &&
                        hypot(b.x - rz.x, b.y - rz.y) <= rz.radius + b.radius * 0.72f
                }
                val kimEnemyInside = activeEnemies.any { e ->
                    e.hp > 0f && ElementType.KIM in e.marks && hypot(e.x - rz.x, e.y - rz.y) <= rz.radius + e.radius
                }
                if (windTornadoTouch || windSphereTouch || windBurstTouch || kimEnemyInside) {
                    freezeRainZone(rz)
                }
            }

            rz.tickTimer -= dt
            if (rz.tickTimer <= 0f) {
                rz.tickTimer = 0.42f
                val dmg = rz.tickDamage * (if (rz.isFrozenRain) 1.35f else 1.0f)
                val numCol = if (rz.isFrozenRain) Color(0xFFCCF8FF) else Color(0xFF42D6FF)
                for (e in activeEnemies) {
                    if (e.hp <= 0f) continue
                    if (hypot(e.x - rz.x, e.y - rz.y) <= rz.radius + e.radius) {
                        e.hp = (e.hp - dmg).coerceAtLeast(0f)
                        e.hitFlashTimer = 0.08f
                        e.slowTimer = maxOf(e.slowTimer, 1.4f)
                        if (rz.isFrozenRain) {
                            val freezeDur = if (e.kind == EnemyKind.BOSS) 0.75f else 1.85f
                            e.freezeTimer = maxOf(e.freezeTimer, freezeDur)
                        }
                        spawnDamageNumber(
                            e.x + (Random.nextFloat() - 0.5f) * 26f,
                            e.y - e.radius - 12f,
                            "${dmg.toInt()}",
                            numCol,
                            false
                        )
                        if (e.hp > 0f) {
                            applyElementMark(e, ElementType.THUY)
                        }
                    }
                }
            }

            rz.dropletTimer -= dt
            if (rz.dropletTimer <= 0f) {
                rz.dropletTimer = 0.075f
                val a = Random.nextFloat() * (Math.PI * 2f).toFloat()
                val d = kotlin.math.sqrt(Random.nextFloat()) * rz.radius * 0.94f
                val pt = particlePool.obtain()
                pt.active = true
                pt.x = rz.x + cos(a) * d
                pt.y = rz.y + sin(a) * d * 0.85f
                pt.vx = (Random.nextFloat() - 0.5f) * 45f
                pt.vy = -30f - Random.nextFloat() * 35f
                pt.size = if (rz.isFrozenRain) 5.5f else 4.2f
                pt.maxLife = 0.28f
                pt.life = pt.maxLife
                pt.color = if (rz.isFrozenRain) Color(0xFFE0FCFF) else Color(0xFF8EF4FF)
                activeParticles.add(pt)
            }
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // HỆ MỘC — TAP: "SINH HÌNH NHÂN" / HOLD–RELEASE: "RỄ TRÓI"
    // ════════════════════════════════════════════════════════════════════════

    private fun startMocSkill(slot: Int) {
        if (slot < 0 || slot >= currentProgress.unlockedSkillSlots) return
        if ((skillSystem.cooldowns[slot] ?: 0f) > 0f) return
        if (player.energy < SkillSystem.MOC_TAP_COST) {
            spawnDamageNumber(player.x, player.y - 42f, "THIẾU NĂNG LƯỢNG", CrimsonHp, false)
            return
        }
        val aim = resolveAimDirection()
        val aimAngle = atan2(aim.y, aim.x)
        mocHoldSlot = slot
        mocReleaseRequested = false
        mocChargeStarted = false
        mocHoldSec = 0f
        mocSkillLevel = (currentProgress.skillLevels["elem_moc"] ?: 1).coerceAtLeast(1)
        player = player.copy(
            facingX = aim.x,
            facingY = aim.y,
            isMocChanneling = false,
            mocHoldSec = 0f,
            mocHoldRatio = 0f,
            mocAimAngle = aimAngle
        )
    }

    private fun stopMocSkill() {
        mocHoldSlot = null
        mocReleaseRequested = false
        mocChargeStarted = false
        mocHoldSec = 0f
        player = player.copy(
            isMocChanneling = false,
            mocHoldSec = 0f,
            mocHoldRatio = 0f
        )
    }

    private fun updateMocSkill(dt: Float) {
        val slot = mocHoldSlot ?: return
        if (currentProgress.equippedSkills[slot] != "elem_moc" || phase == GamePhase.DEFEAT) {
            stopMocSkill()
            return
        }
        mocHoldSec += dt
        val aim = resolveAimDirection()
        val aimAngle = atan2(aim.y, aim.x)

        if (!mocChargeStarted && mocHoldSec >= 0.15f) {
            mocChargeStarted = true
            spawnImpactRing(player.x, player.y, 92f, ElementType.MOC.color, 0.26f, withSpikes = false)
            burstParticles(player.x, player.y, 12, ElementType.MOC.color, 165f)
        }

        if (mocChargeStarted) {
            val ratio = (0.10f + ((mocHoldSec - 0.15f) / 0.55f) * 0.90f).coerceIn(0.10f, 1f)
            player = player.copy(
                facingX = aim.x,
                facingY = aim.y,
                isMocChanneling = true,
                mocHoldSec = mocHoldSec,
                mocHoldRatio = ratio,
                mocAimAngle = aimAngle
            )
            if (Random.nextFloat() < dt * 20f) {
                val a = Random.nextFloat() * (Math.PI * 2f).toFloat()
                burstParticles(player.x + cos(a) * 38f, player.y + sin(a) * 30f, 1, ElementType.MOC.color, 84f)
            }
        } else {
            player = player.copy(
                facingX = aim.x,
                facingY = aim.y,
                mocHoldSec = mocHoldSec,
                mocAimAngle = aimAngle
            )
            if (Random.nextFloat() < dt * 12f) {
                val a = Random.nextFloat() * (Math.PI * 2f).toFloat()
                burstParticles(player.x + cos(a) * 28f, player.y + sin(a) * 22f, 1, ElementType.MOC.color, 65f)
            }
        }

        if (mocReleaseRequested) {
            val wasHold = mocChargeStarted
            stopMocSkill()
            if (wasHold) {
                releaseMocRoot(slot)
            } else {
                castMocSummon(slot)
            }
        }
    }

    private fun castMocSummon(slot: Int) {
        if ((skillSystem.cooldowns[slot] ?: 0f) > 0f) return
        if (player.energy < SkillSystem.MOC_TAP_COST) {
            spawnDamageNumber(player.x, player.y - 42f, "THIẾU NĂNG LƯỢNG", CrimsonHp, false)
            return
        }
        val cdrMult = (1f - currentStats.cooldownReduction).coerceIn(0.5f, 1f)
        val count = SkillSystem.mocSummonCountForLevel(mocSkillLevel)
        skillSystem.setCooldown(slot, SkillSystem.MOC_TAP_COOLDOWN * cdrMult)
        player = player.copy(
            energy = (player.energy - SkillSystem.MOC_TAP_COST).coerceAtLeast(0f),
            attackTimer = 0.24f
        )
        spawnMocSummons(count)
        spawnDamageNumber(player.x, player.y - 48f, "+$count HÌNH NHÂN MỘC", ElementType.MOC.color, false)
        burstParticles(player.x, player.y, 16, ElementType.MOC.color, 185f)
        spawnImpactRing(player.x, player.y, 92f, ElementType.MOC.color, 0.28f, withSpikes = false)
        shakeIntensity = maxOf(shakeIntensity, 3.8f)
        GameSfx.play(GameSfx.SfxId.MOC_SUMMON)
    }

    private fun releaseMocRoot(slot: Int) {
        if ((skillSystem.cooldowns[slot] ?: 0f) > 0f) return
        if (player.energy < SkillSystem.MOC_HOLD_COST) {
            spawnDamageNumber(player.x, player.y - 42f, "CẦN 15 NL • HÌNH NHÂN!", ElementType.MOC.color, false)
            castMocSummon(slot)
            return
        }
        val cdrMult = (1f - currentStats.cooldownReduction).coerceIn(0.5f, 1f)
        val rootSec = SkillSystem.mocRootDurationForLevel(mocSkillLevel)
        skillSystem.setCooldown(slot, SkillSystem.MOC_HOLD_COOLDOWN * cdrMult)

        // Triệu hồi Cổ Thụ Khổng Lồ ngay gần kẻ địch trong màn hình (320px) hoặc phía trước mặt Kael
        val nearestInRange = activeEnemies
            .filter { it.hp > 0f && hypot(it.x - player.x, it.y - player.y) <= 320f }
            .minByOrNull { hypot(it.x - player.x, it.y - player.y) }
        val aim = if (nearestInRange != null) {
            Vec2(nearestInRange.x - player.x, nearestInRange.y - player.y).normalized()
        } else {
            resolveAimDirection()
        }
        val tx = (nearestInRange?.x ?: (player.x + aim.x * 165f)).coerceIn(90f, worldWidth - 90f)
        val ty = (nearestInRange?.y ?: (player.y + aim.y * 165f)).coerceIn(110f, worldHeight - 90f)

        player = player.copy(
            energy = (player.energy - SkillSystem.MOC_HOLD_COST).coerceAtLeast(0f),
            facingX = aim.x,
            facingY = aim.y,
            attackTimer = 0.32f
        )

        if (activeMocGreatTrees.size >= 3) activeMocGreatTrees.removeAt(0)
        val tree = MocGreatTreeEntity(
            id = nextMocTreeId++,
            x = tx,
            y = ty,
            life = SkillSystem.MOC_GREAT_TREE_DURATION_SEC,
            maxLife = SkillSystem.MOC_GREAT_TREE_DURATION_SEC,
            radius = SkillSystem.MOC_GREAT_TREE_RADIUS_PX,
            rootSec = rootSec,
            poisonSec = SkillSystem.MOC_POISON_DURATION_SEC,
            sproutTimer = 0f
        )
        activeMocGreatTrees.add(tree)
        // Sprout binding vines immediately on cast
        applyGreatTreeBindPulse(tree, isInitial = true)

        spawnSpellBurst(ElementBurstKind.VINE_SNARE, tx, ty, 0f, tree.radius * 0.78f, ElementType.MOC.color, JadeEnergy, 0.78f)
        spawnImpactRing(tx, ty, tree.radius, ElementType.MOC.color, 0.44f, withSpikes = true)
        spawnGroundCrack(tx, ty + 8f, 128f, ElementType.MOC.color, 2.8f)
        burstParticles(tx, ty, 28, ElementType.MOC.color, 240f)
        spawnDamageNumber(tx, ty - 110f, "★ CỔ THỤ TRÓI! (${String.format("%.1f", rootSec)}s)", ElementType.MOC.color, true)
        shakeIntensity = maxOf(shakeIntensity, 6.8f)
        GameSfx.play(GameSfx.SfxId.MOC_ROOT_CAST)
    }

    private fun applyGreatTreeBindPulse(tree: MocGreatTreeEntity, isInitial: Boolean) {
        val boundIds = mutableListOf<Int>()
        for (e in activeEnemies) {
            if (e.hp <= 0f) continue
            if (hypot(e.x - tree.x, e.y - tree.y) <= tree.radius + e.radius) {
                boundIds.add(e.id)
                val wasBound = e.rootBindTimer > 0.25f
                e.rootBindTimer = maxOf(e.rootBindTimer, tree.rootSec)
                e.poisonDotTimer = maxOf(e.poisonDotTimer, tree.poisonSec)
                if (e.poisonTickTimer <= 0f) e.poisonTickTimer = 1.0f
                if (isInitial || !wasBound) {
                    spawnDamageNumber(e.x, e.y - e.radius - 22f, "BỊ TRÓI BỞI RỄ!", ElementType.MOC.color, true)
                    burstParticles(e.x, e.y, 8, ElementType.MOC.color, 130f)
                    if (e.hp > 0f) applyElementMark(e, ElementType.MOC)
                }
            }
        }
        tree.boundEnemyIds = boundIds
    }

    private fun updateMocGreatTrees(dt: Float) {
        val iter = activeMocGreatTrees.iterator()
        while (iter.hasNext()) {
            val tree = iter.next()
            tree.life -= dt
            tree.animTime += dt
            if (tree.life <= 0f) {
                burstParticles(tree.x, tree.y - 36f, 20, ElementType.MOC.color, 190f)
                iter.remove()
                continue
            }
            tree.sproutTimer -= dt
            if (tree.sproutTimer <= 0f) {
                tree.sproutTimer = 0.65f
                applyGreatTreeBindPulse(tree, isInitial = false)
            } else {
                tree.boundEnemyIds = tree.boundEnemyIds.filter { id ->
                    activeEnemies.any { it.id == id && it.hp > 0f && hypot(it.x - tree.x, it.y - tree.y) <= tree.radius + 70f }
                }
            }
        }
    }

    private fun spawnMocSummons(count: Int) {
        val giantPassiveBonus = if ((currentProgress.skillLevels["elem_moc_giant"] ?: 0) > 0) {
            SkillTreeManager.getSkillPower(currentProgress, "elem_moc_giant")
        } else 0f
        val smallMaxHp = (player.maxHp - hoaThanHpBonusAdded).coerceAtLeast(100f) * 0.30f * (1f + giantPassiveBonus * 0.35f)
        val smallAtk = currentStats.attack * 0.20f

        repeat(count) { i ->
            val currentSmalls = activeMocSummons.count { !it.isGiant }
            if (currentSmalls >= SkillSystem.MOC_SMALL_SOFT_CAP) {
                val oldest = activeMocSummons.firstOrNull { !it.isGiant }
                if (oldest != null) {
                    activeMocSummons.remove(oldest)
                    oldest.active = false
                    mocSummonPool.release(oldest)
                }
            }
            val angle = Random.nextFloat() * (Math.PI * 2f).toFloat() + i * 1.1f
            val dist = 42f + Random.nextFloat() * 34f
            val s = mocSummonPool.obtain()
            s.active = true
            s.id = nextMocSummonId++
            s.isGiant = false
            s.x = (player.x + cos(angle) * dist).coerceIn(70f, worldWidth - 70f)
            s.y = (player.y + sin(angle) * dist).coerceIn(80f, worldHeight - 70f)
            s.facingX = player.facingX
            s.radius = 18f
            s.hp = smallMaxHp
            s.maxHp = smallMaxHp
            s.atk = smallAtk
            s.attackCooldown = 0.22f + Random.nextFloat() * 0.25f
            s.attackAnimTimer = 0f
            s.hitFlashTimer = 0f
            s.animTime = Random.nextFloat() * 6f
            s.mergePulseTimer = 0.45f
            activeMocSummons.add(s)

            // Auto-merge immediately whenever total small summons reaches 10
            tryMergeMocSummons()
        }
        syncMocSummonCounts()
    }

    private fun tryMergeMocSummons() {
        val giantPassiveBonus = if ((currentProgress.skillLevels["elem_moc_giant"] ?: 0) > 0) {
            SkillTreeManager.getSkillPower(currentProgress, "elem_moc_giant")
        } else 0f

        while (activeMocSummons.count { !it.isGiant } >= SkillSystem.MOC_GIANT_MERGE_THRESHOLD) {
            val toMerge = activeMocSummons.filter { !it.isGiant }.take(SkillSystem.MOC_GIANT_MERGE_THRESHOLD)
            val cx = toMerge.map { it.x }.average().toFloat()
            val cy = toMerge.map { it.y }.average().toFloat()
            toMerge.forEach { old ->
                burstParticles(old.x, old.y, 4, ElementType.MOC.color, 130f)
                old.active = false
                activeMocSummons.remove(old)
                mocSummonPool.release(old)
            }

            val baseMaxHp = (player.maxHp - hoaThanHpBonusAdded).coerceAtLeast(100f)
            val giantHp = baseMaxHp * (1.0f + giantPassiveBonus * 0.6f)
            val giantAtk = currentStats.attack * (0.50f + giantPassiveBonus * 0.4f)
            val g = mocSummonPool.obtain()
            g.active = true
            g.id = nextMocSummonId++
            g.isGiant = true
            g.x = cx.coerceIn(70f, worldWidth - 70f)
            g.y = cy.coerceIn(80f, worldHeight - 70f)
            g.facingX = player.facingX
            g.radius = 34f
            g.hp = giantHp
            g.maxHp = giantHp
            g.atk = giantAtk
            g.attackCooldown = 0.35f
            g.attackAnimTimer = 0f
            g.hitFlashTimer = 0f
            g.animTime = 0f
            g.mergePulseTimer = 0.90f
            activeMocSummons.add(g)

            spawnSpellBurst(ElementBurstKind.MOC_MERGE, g.x, g.y, 0f, SkillSystem.MOC_GIANT_AOE_RADIUS_PX, ElementType.MOC.color, EmberGold, 0.85f)
            spawnImpactRing(g.x, g.y, SkillSystem.MOC_GIANT_AOE_RADIUS_PX, ElementType.MOC.color, 0.48f, withSpikes = true)
            spawnGroundCrack(g.x, g.y + 8f, 120f, ElementType.MOC.color, 2.6f)
            burstParticles(g.x, g.y, 28, ElementType.MOC.color, 260f)
            burstParticles(g.x, g.y, 12, EmberGold, 220f)
            spawnDamageNumber(g.x, g.y - 62f, "★ MỘC NHÂN KHỔNG LỒ!", EmberGold, true)
            showBanner("HỢP NHẤT: MỘC NHÂN KHỔNG LỒ!", 1.8f)
            shakeIntensity = maxOf(shakeIntensity, 8.5f)
            GameSfx.play(GameSfx.SfxId.MOC_MERGE)
        }
    }

    private fun updateMocSummons(dt: Float) {
        val iter = activeMocSummons.iterator()
        while (iter.hasNext()) {
            val s = iter.next()
            if (!s.active || s.hp <= 0f) {
                burstParticles(s.x, s.y, if (s.isGiant) 24 else 9, ElementType.MOC.color, if (s.isGiant) 210f else 135f)
                s.active = false
                iter.remove()
                mocSummonPool.release(s)
                continue
            }

            s.animTime += dt * (if (s.isGiant) 4.2f else 6.8f)
            s.attackCooldown = (s.attackCooldown - dt).coerceAtLeast(0f)
            s.attackAnimTimer = (s.attackAnimTimer - dt).coerceAtLeast(0f)
            s.hitFlashTimer = (s.hitFlashTimer - dt).coerceAtLeast(0f)
            s.mergePulseTimer = (s.mergePulseTimer - dt).coerceAtLeast(0f)

            // Seek nearest alive enemy within 6m (300px) of the summon (or player)
            val target = activeEnemies
                .filter { e ->
                    e.hp > 0f && hypot(e.x - s.x, e.y - s.y) <= SkillSystem.MOC_SUMMON_RANGE_PX
                }
                .minByOrNull { hypot(it.x - s.x, it.y - s.y) }

            if (target != null) {
                val dx = target.x - s.x
                val dy = target.y - s.y
                val dist = hypot(dx, dy).coerceAtLeast(1f)
                s.facingX = if (dx >= 0f) 1f else -1f
                val attackRange = target.radius + s.radius + (if (s.isGiant) 38f else 22f)
                if (dist > attackRange) {
                    val spd = if (s.isGiant) 175f else 255f
                    s.x = (s.x + (dx / dist) * spd * dt).coerceIn(70f, worldWidth - 70f)
                    s.y = (s.y + (dy / dist) * spd * dt).coerceIn(80f, worldHeight - 70f)
                } else if (s.attackCooldown <= 0f) {
                    s.attackAnimTimer = 0.28f
                    if (s.isGiant) {
                        s.attackCooldown = 1.05f
                        val aoe = SkillSystem.MOC_GIANT_AOE_RADIUS_PX
                        spawnImpactRing(s.x, s.y, aoe, ElementType.MOC.color, 0.34f, withSpikes = true)
                        spawnGroundCrack(s.x, s.y + 8f, aoe * 0.65f, ElementType.MOC.color, 2.0f)
                        burstParticles(s.x, s.y, 14, ElementType.MOC.color, 195f)
                        shakeIntensity = maxOf(shakeIntensity, 4.5f)
                        for (e in activeEnemies) {
                            if (e.hp > 0f && hypot(e.x - s.x, e.y - s.y) <= aoe + e.radius) {
                                damageEnemy(e, s.atk, ElementType.MOC.color, 45f, 0.50f, ElementType.MOC)
                            }
                        }
                    } else {
                        s.attackCooldown = 0.78f
                        val angle = atan2(dy, dx)
                        activeSlashes.add(SlashArc(s.x + (dx / dist) * 14f, s.y + (dy / dist) * 14f, angle, 50f, ElementType.MOC.color, 0.16f, 0.16f))
                        damageEnemy(target, s.atk, ElementType.MOC.color, 14f, 0f, ElementType.MOC)
                    }
                }
            } else {
                // Orbit smoothly around player while waiting for enemies
                val angleOffset = s.id * 1.65f + elapsedSec * (if (s.isGiant) 0.45f else 0.75f)
                val orbitR = if (s.isGiant) 96f else 62f + (s.id % 3) * 18f
                val gx = player.x + cos(angleOffset) * orbitR
                val gy = player.y + sin(angleOffset) * orbitR
                val dx = gx - s.x; val dy = gy - s.y
                val dist = hypot(dx, dy)
                if (dist > 14f) {
                    val spd = if (s.isGiant) 190f else 245f
                    s.x = (s.x + (dx / dist) * spd * dt).coerceIn(70f, worldWidth - 70f)
                    s.y = (s.y + (dy / dist) * spd * dt).coerceIn(80f, worldHeight - 70f)
                    s.facingX = if (dx >= 0f) 1f else -1f
                }
            }
        }
        syncMocSummonCounts()
    }

    private fun syncMocSummonCounts() {
        var small = 0
        var giant = 0
        for (s in activeMocSummons) {
            if (!s.active || s.hp <= 0f) continue
            if (s.isGiant) giant++ else small++
        }
        if (player.mocSummonSmallCount != small || player.mocSummonGiantCount != giant) {
            player = player.copy(mocSummonSmallCount = small, mocSummonGiantCount = giant)
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // HỎA + MỘC ĐẶC BIỆT: "HỎA BỒI RỄ"
    // ════════════════════════════════════════════════════════════════════════

    private fun triggerHoaBoiRe(target: EnemyEntity) {
        val shouldEmitBigVfx = target.burningSpreadTimer <= 2.35f
        target.burningSpreadTimer = ElementSystem.HOA_BOI_RE_BURN_SEC
        if (target.burningSpreadTickTimer <= 0f) target.burningSpreadTickTimer = 1.0f

        val spreadRadius = ElementSystem.HOA_BOI_RE_SPREAD_RADIUS_PX
        for (other in activeEnemies) {
            if (other.hp <= 0f || other.id == target.id) continue
            if (hypot(other.x - target.x, other.y - target.y) <= spreadRadius + other.radius) {
                other.burningSpreadTimer = ElementSystem.HOA_BOI_RE_BURN_SEC
                if (other.burningSpreadTickTimer <= 0f) other.burningSpreadTickTimer = 1.0f
                if (shouldEmitBigVfx) {
                    burstParticles(other.x, other.y, 7, EmberOrange, 165f)
                }
            }
        }

        if (shouldEmitBigVfx) {
            spawnSpellBurst(ElementBurstKind.HOA_BOI_RE, target.x, target.y, 0f, spreadRadius, EmberOrange, ElementType.MOC.color, 0.78f)
            spawnImpactRing(target.x, target.y, spreadRadius, EmberOrange, 0.42f, withSpikes = true, isDarkFlame = false)
            spawnGroundCrack(target.x, target.y + 8f, spreadRadius * 0.78f, EmberOrange, 2.5f)
            burstParticles(target.x, target.y, 24, EmberOrange, 260f)
            burstParticles(target.x, target.y, 12, EmberGold, 210f)
            spawnDamageNumber(target.x, target.y - target.radius - 30f, "★ HỎA BỒI RỄ! +50%", EmberGold, true)
            shakeIntensity = maxOf(shakeIntensity, 7.0f)
            GameSfx.play(GameSfx.SfxId.HOA_BOI_RE)
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // HỆ THỔ — TAP: "THIÊN THẠCH" / HOLD–RELEASE: "HÓA THẦN"
    // ════════════════════════════════════════════════════════════════════════

    private fun startThoSkill(slot: Int) {
        if (slot < 0 || slot >= currentProgress.unlockedSkillSlots) return
        // Trong khi Hóa Thần: nút Thổ chuyển thành Đấm Thần (CD bằng đánh thường)
        if (hoaThanActive) {
            executeHoaThanSlam()
            return
        }
        if ((skillSystem.cooldowns[slot] ?: 0f) > 0f) return
        if (player.energy < SkillSystem.THO_TAP_COST) {
            spawnDamageNumber(player.x, player.y - 42f, "THIẾU NĂNG LƯỢNG", CrimsonHp, false)
            return
        }
        thoHoldSlot = slot
        thoReleaseRequested = false
        thoHoldSec = 0f
        thoSkillLevel = (currentProgress.skillLevels["elem_tho"] ?: 1).coerceAtLeast(1)
    }

    private fun stopThoSkill() {
        thoHoldSlot = null
        thoReleaseRequested = false
        thoHoldSec = 0f
        if (player.isThoCharging || player.thoChargeRatio != 0f) {
            player = player.copy(isThoCharging = false, thoChargeRatio = 0f)
        }
    }

    private fun updateThoSkill(dt: Float) {
        hoaThanAttackCd = (hoaThanAttackCd - dt).coerceAtLeast(0f)

        val slot = thoHoldSlot
        if (slot != null) {
            if (currentProgress.equippedSkills[slot] != "elem_tho" || phase == GamePhase.DEFEAT) {
                stopThoSkill()
                return
            }
            thoHoldSec += dt
            if (!hoaThanActive) {
                val ratio = (0.10f + (thoHoldSec / SkillSystem.THO_HOLD_THRESHOLD_SEC) * 0.90f).coerceIn(0.10f, 1f)
                player = player.copy(isThoCharging = true, thoChargeRatio = ratio)
                if (Random.nextFloat() < dt * 24f) {
                    val a = Random.nextFloat() * (Math.PI * 2f).toFloat()
                    burstParticles(player.x + cos(a) * 54f, player.y + sin(a) * 32f, 2, EmberGold, 90f)
                }
            }
            if (!hoaThanActive && thoHoldSec >= SkillSystem.THO_HOLD_THRESHOLD_SEC) {
                if (player.energy >= SkillSystem.THO_HOLD_COST) {
                    enterHoaThan(slot)
                } else {
                    spawnDamageNumber(player.x, player.y - 46f, "CẦN 20 NL • THIÊN THẠCH!", EmberGold, false)
                    stopThoSkill()
                    castThoMeteors(slot)
                    return
                }
            }
            if (thoReleaseRequested) {
                if (hoaThanActive) {
                    // Giữ đủ lâu đã Hóa Thần -> thả nút KHÔNG tắt Hóa Thần (duy trì đủ 8s!)
                    stopThoSkill()
                } else {
                    stopThoSkill()
                    castThoMeteors(slot)
                }
            }
        }

        if (hoaThanActive) {
            hoaThanTimer -= dt
            if (Random.nextFloat() < dt * 10f) {
                val a = Random.nextFloat() * (Math.PI * 2f).toFloat()
                burstParticles(player.x + cos(a) * 38f, player.y + sin(a) * 26f, 1, EmberGold, 75f)
            }
            if (hoaThanTimer <= 0f) {
                exitHoaThan(applyCooldown = true)
            } else {
                player = player.copy(
                    isHoaThan = true,
                    hoaThanTimer = hoaThanTimer,
                    hoaThanMaxTimer = hoaThanMaxTimer,
                    hoaThanAttackCd = hoaThanAttackCd
                )
            }
        } else if (player.hoaThanAttackCd != hoaThanAttackCd) {
            player = player.copy(hoaThanAttackCd = hoaThanAttackCd)
        }
    }

    private fun castThoMeteors(slot: Int) {
        if ((skillSystem.cooldowns[slot] ?: 0f) > 0f) return
        if (player.energy < SkillSystem.THO_TAP_COST) {
            spawnDamageNumber(player.x, player.y - 42f, "THIẾU NĂNG LƯỢNG", CrimsonHp, false)
            return
        }
        val cdrMult = (1f - currentStats.cooldownReduction).coerceIn(0.5f, 1f)
        val count = SkillSystem.thoMeteorCountForLevel(thoSkillLevel)
        skillSystem.setCooldown(slot, SkillSystem.THO_TAP_COOLDOWN * cdrMult)
        player = player.copy(
            energy = (player.energy - SkillSystem.THO_TAP_COST).coerceAtLeast(0f),
            attackTimer = 0.28f
        )

        val candidates = activeEnemies
            .filter { it.hp > 0f && hypot(it.x - player.x, it.y - player.y) <= SkillSystem.THO_METEOR_RANGE_PX }
            .sortedBy { hypot(it.x - player.x, it.y - player.y) }
            .take(3)

        val aim = resolveAimDirection()
        val meteorDmg = currentStats.attack * SkillSystem.THO_METEOR_ATK_MULT

        repeat(count) { i ->
            val tx: Float
            val ty: Float
            if (candidates.size >= 3) {
                val target = candidates[i % 3]
                val jitterAngle = (i / 3) * 2.1f + Random.nextFloat() * 0.5f
                val jitterR = if (i < 3) 0f else 28f
                tx = target.x + cos(jitterAngle) * jitterR
                ty = target.y + sin(jitterAngle) * jitterR
            } else if (candidates.isNotEmpty()) {
                // Fewer than 3 enemies -> stack all meteors onto the nearest target
                val nearest = candidates.first()
                val jitterAngle = i * 1.4f
                val jitterR = if (i == 0) 0f else 24f + (i % 3) * 14f
                tx = nearest.x + cos(jitterAngle) * jitterR
                ty = nearest.y + sin(jitterAngle) * jitterR
            } else {
                val dist = 190f + (i % 3) * 48f
                val spreadAngle = atan2(aim.y, aim.x) + (i - count / 2f) * 0.28f
                tx = player.x + cos(spreadAngle) * dist
                ty = player.y + sin(spreadAngle) * dist
            }

            val m = meteorPool.obtain()
            m.active = true
            m.id = nextMeteorId++
            m.targetX = tx.coerceIn(70f, worldWidth - 70f)
            m.targetY = ty.coerceIn(80f, worldHeight - 70f)
            m.delayRemaining = SkillSystem.THO_METEOR_DELAY_SEC
            m.maxDelay = SkillSystem.THO_METEOR_DELAY_SEC
            m.radius = SkillSystem.THO_METEOR_RADIUS_PX
            m.damage = meteorDmg
            m.slowSec = SkillSystem.THO_METEOR_SLOW_SEC
            activeMeteors.add(m)
        }

        spawnDamageNumber(player.x, player.y - 50f, "THIÊN THẠCH ×$count!", ElementType.THO.color, true)
        burstParticles(player.x, player.y, 16, ElementType.THO.color, 210f)
        shakeIntensity = maxOf(shakeIntensity, 5.2f)
        GameSfx.play(GameSfx.SfxId.THO_METEOR_CALL)
    }

    private fun enterHoaThan(slot: Int) {
        if (player.energy < SkillSystem.THO_HOLD_COST) {
            spawnDamageNumber(player.x, player.y - 42f, "CẦN 20 NĂNG LƯỢNG!", CrimsonHp, false)
            stopThoSkill()
            return
        }
        val titanBonus = if ((currentProgress.skillLevels["elem_tho_titan"] ?: 0) > 0) {
            SkillTreeManager.getSkillPower(currentProgress, "elem_tho_titan")
        } else 0f
        val armorBonus = SkillSystem.THO_HOA_THAN_ARMOR_BONUS + titanBonus * 0.5f
        val maxHpBonusPct = SkillSystem.THO_HOA_THAN_MAX_HP_BONUS + titanBonus * 0.5f
        val hpAdd = player.maxHp * maxHpBonusPct

        hoaThanActive = true
        hoaThanSlot = slot
        hoaThanMaxTimer = SkillSystem.THO_HOA_THAN_MAX_SEC + titanBonus * 2.0f
        hoaThanTimer = hoaThanMaxTimer
        hoaThanAttackCd = 0f
        hoaThanHpBonusAdded = hpAdd

        player = player.copy(
            energy = (player.energy - SkillSystem.THO_HOLD_COST).coerceAtLeast(0f),
            maxHp = player.maxHp + hpAdd,
            hp = (player.hp + hpAdd).coerceAtMost(player.maxHp + hpAdd),
            isThoCharging = false,
            thoChargeRatio = 0f,
            isHoaThan = true,
            hoaThanTimer = hoaThanTimer,
            hoaThanMaxTimer = hoaThanMaxTimer,
            hoaThanAttackCd = 0f,
            hoaThanArmorBonus = armorBonus
        )

        spawnImpactRing(player.x, player.y, 160f, EmberGold, 0.44f, withSpikes = true)
        spawnGroundCrack(player.x, player.y + 8f, 130f, ElementType.THO.color, 2.8f)
        burstParticles(player.x, player.y, 26, EmberGold, 250f)
        triggerScreenFlash(ElementType.THO.color, 0.28f)
        spawnDamageNumber(player.x, player.y - 56f, "★ HÓA THẦN! (+30% GIÁP)", EmberGold, true)
        showBanner("HÓA THẦN! +30% GIÁP • +20% MÁU • ĐÁNH CƯỜNG HÓA", 1.9f)
        shakeIntensity = maxOf(shakeIntensity, 8.0f)
        GameSfx.play(GameSfx.SfxId.THO_HOA_THAN_ON)
    }

    private fun exitHoaThan(applyCooldown: Boolean) {
        val slot = hoaThanSlot ?: thoHoldSlot
        val wasActive = hoaThanActive
        hoaThanActive = false
        hoaThanTimer = 0f
        hoaThanAttackCd = 0f
        val removeHp = hoaThanHpBonusAdded
        hoaThanHpBonusAdded = 0f
        hoaThanSlot = null
        stopThoSkill()

        val restoredMaxHp = (player.maxHp - removeHp).coerceAtLeast(100f)
        player = player.copy(
            maxHp = restoredMaxHp,
            hp = player.hp.coerceIn(if (phase == GamePhase.DEFEAT) 0f else 1f, restoredMaxHp),
            isHoaThan = false,
            hoaThanTimer = 0f,
            hoaThanAttackCd = 0f,
            hoaThanArmorBonus = 0f
        )

        if (wasActive && applyCooldown && slot != null) {
            val cdrMult = (1f - currentStats.cooldownReduction).coerceIn(0.5f, 1f)
            skillSystem.setCooldown(slot, SkillSystem.THO_HOLD_COOLDOWN * cdrMult)
            burstParticles(player.x, player.y, 12, ElementType.THO.color, 160f)
        }
    }

    private fun executeHoaThanSlam() {
        if (!hoaThanActive || hoaThanAttackCd > 0f) return
        val aim = resolveAimDirection()
        val cx = player.x + aim.x * 28f
        val cy = player.y + aim.y * 28f
        val radius = SkillSystem.THO_EMPOWERED_AOE_RADIUS_PX
        val dmg = currentStats.attack * SkillSystem.THO_EMPOWERED_ATK_MULT

        hoaThanAttackCd = SkillSystem.THO_EMPOWERED_COOLDOWN_SEC
        player = player.copy(
            facingX = aim.x,
            facingY = aim.y,
            attackTimer = 0.34f,
            hoaThanAttackCd = hoaThanAttackCd
        )

        spawnSpellBurst(ElementBurstKind.HOA_THAN_SLAM, cx, cy, 0f, radius, ElementType.THO.color, EmberGold, 0.62f)
        spawnImpactRing(cx, cy, radius, EmberGold, 0.38f, withSpikes = true)
        spawnGroundCrack(cx, cy + 8f, radius * 0.85f, ElementType.THO.color, 3.0f)
        burstParticles(cx, cy, 24, EmberGold, 270f)
        burstParticles(cx, cy, 12, ElementType.THO.color, 210f)
        triggerHitstop(0.032f)
        shakeIntensity = maxOf(shakeIntensity, 9.0f)
        spawnDamageNumber(cx, cy - 52f, "ĐÁNH CƯỜNG HÓA!", EmberGold, true)
        GameSfx.play(GameSfx.SfxId.THO_SLAM)

        for (e in activeEnemies) {
            if (e.hp > 0f && hypot(e.x - cx, e.y - cy) <= radius + e.radius) {
                // airVelY = 640f under 1280f/s² gravity gives exactly 1.0s airtime
                e.airHeight = maxOf(e.airHeight, 2f)
                e.airVelY = if (e.kind == EnemyKind.BOSS) 360f else 640f
                damageEnemy(e, dmg, EmberGold, 35f, if (e.kind == EnemyKind.BOSS) 0.25f else 0.65f, ElementType.THO)
            }
        }
    }

    private fun updateMeteors(dt: Float) {
        val iter = activeMeteors.iterator()
        while (iter.hasNext()) {
            val m = iter.next()
            m.delayRemaining -= dt
            if (m.delayRemaining <= 0f) {
                spawnSpellBurst(ElementBurstKind.METEOR_IMPACT, m.targetX, m.targetY, 0f, m.radius * 1.15f, ElementType.THO.color, EmberOrange, 0.64f)
                spawnImpactRing(m.targetX, m.targetY, m.radius, ElementType.THO.color, 0.38f, withSpikes = true)
                spawnGroundCrack(m.targetX, m.targetY + 6f, m.radius * 0.8f, ElementType.THO.color, 2.4f)
                burstParticles(m.targetX, m.targetY, 18, EmberOrange, 235f)
                burstParticles(m.targetX, m.targetY, 10, ElementType.THO.color, 185f)
                shakeIntensity = maxOf(shakeIntensity, 6.2f)
                GameSfx.play(GameSfx.SfxId.THO_METEOR_HIT)

                for (e in activeEnemies) {
                    if (e.hp > 0f && hypot(e.x - m.targetX, e.y - m.targetY) <= m.radius + e.radius) {
                        e.earthSlowTimer = maxOf(e.earthSlowTimer, m.slowSec)
                        e.slowTimer = maxOf(e.slowTimer, m.slowSec)
                        damageEnemy(e, m.damage, ElementType.THO.color, 38f, 0f, ElementType.THO)
                    }
                }
                // Meteor impacting near a tornado evolves it into LỐC THIÊN THẠCH!
                for (t in activeTornadoes.toList()) {
                    if (hypot(t.x - m.targetX, t.y - m.targetY) <= m.radius + t.radius * 0.95f) {
                        meteorizeTornado(t)
                    }
                }
                m.active = false
                iter.remove()
                meteorPool.release(m)
            }
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // HỆ PHONG (elem_kim) — TAP: LỐC XOÁY / HOLD–RELEASE: VÒM GIÓ HÚT & ĐẨY VĂNG
    // ════════════════════════════════════════════════════════════════════════

    private fun startKimSkill(slot: Int) {
        if (slot < 0 || slot >= currentProgress.unlockedSkillSlots) return
        if ((skillSystem.cooldowns[slot] ?: 0f) > 0f) return
        if (player.energy < 22f) {
            spawnDamageNumber(player.x, player.y - 42f, "THIẾU NĂNG LƯỢNG", CrimsonHp, false)
            return
        }
        kimHoldSlot = slot
        kimHoldSec = 0f
        kimVortexStarted = false
        kimReleaseRequested = false
        kimVortexTickTimer = 0f
        kimSkillLevel = (currentProgress.skillLevels["elem_kim"] ?: 1).coerceAtLeast(1)
    }

    private fun stopKimSkill() {
        kimHoldSlot = null
        kimHoldSec = 0f
        kimVortexStarted = false
        kimReleaseRequested = false
        kimVortexTickTimer = 0f
        if (player.isWindVortexChanneling) {
            player = player.copy(
                isWindVortexChanneling = false,
                windVortexHoldSec = 0f,
                windVortexRatio = 0f,
                windVortexRadius = SkillSystem.KIM_VORTEX_MIN_RADIUS_PX
            )
        }
    }

    private fun updateKimSkill(dt: Float) {
        val slot = kimHoldSlot ?: return
        if (currentProgress.equippedSkills[slot] != "elem_kim" || phase == GamePhase.DEFEAT) {
            stopKimSkill()
            return
        }
        kimHoldSec += dt

        if (!kimVortexStarted && kimHoldSec >= SkillSystem.KIM_HOLD_THRESHOLD_SEC) {
            kimVortexStarted = true
            kimVortexTickTimer = 0.14f
            spawnImpactRing(player.x, player.y, SkillSystem.KIM_VORTEX_MIN_RADIUS_PX, Color(0xFF2EE6A6), 0.28f, withSpikes = false)
            burstParticles(player.x, player.y, 14, Color(0xFF34D399), 170f)
            shakeIntensity = maxOf(shakeIntensity, 3.6f)
        }

        if (kimVortexStarted) {
            val holdDur = (kimHoldSec - SkillSystem.KIM_HOLD_THRESHOLD_SEC).coerceAtLeast(0f)
            val ratio = (holdDur / SkillSystem.KIM_VORTEX_MAX_HOLD_SEC).coerceIn(0f, 1f)
            val domeRadius = SkillSystem.KIM_VORTEX_MIN_RADIUS_PX +
                (SkillSystem.KIM_VORTEX_MAX_RADIUS_PX - SkillSystem.KIM_VORTEX_MIN_RADIUS_PX) * ratio
            val rimRadius = domeRadius * 0.84f

            player = player.copy(
                isWindVortexChanneling = true,
                windVortexHoldSec = holdDur,
                windVortexRatio = ratio,
                windVortexRadius = domeRadius,
                attackTimer = 0.14f
            )

            // Hút kẻ địch xung quanh vào và giữ chúng bị khống chế ở RÌA VÒM GIÓ
            for (e in activeEnemies) {
                if (e.hp <= 0f) continue
                val dx = e.x - player.x
                val dy = e.y - player.y
                val dist = hypot(dx, dy).coerceAtLeast(1f)
                val outerPull = domeRadius + 185f
                if (dist <= outerPull + e.radius) {
                    val nx = dx / dist
                    val ny = dy / dist
                    val tx = -ny
                    val ty = nx
                    val resist = when {
                        e.kind == EnemyKind.BOSS -> 0.28f
                        e.isElite -> 0.65f
                        else -> 1.0f
                    }
                    // Kéo về đúng rìa vòng (rimRadius) và xoay quanh rìa
                    val radialDelta = rimRadius - dist
                    val radialSpeed = (radialDelta * 5.2f).coerceIn(-460f, 240f) * resist
                    val swirlSpeed = (165f + ratio * 95f) * resist
                    e.x = (e.x + (nx * radialSpeed + tx * swirlSpeed) * dt).coerceIn(70f, worldWidth - 70f)
                    e.y = (e.y + (ny * radialSpeed + ty * swirlSpeed) * dt).coerceIn(80f, worldHeight - 70f)
                    if (dist <= domeRadius + 40f && e.kind != EnemyKind.BOSS) {
                        e.slowTimer = maxOf(e.slowTimer, 0.35f)
                        e.stunTimer = maxOf(e.stunTimer, 0.18f)
                    }
                }
            }

            kimVortexTickTimer -= dt
            if (kimVortexTickTimer <= 0f) {
                kimVortexTickTimer = 0.32f
                val power = SkillTreeManager.getSkillPower(currentProgress, "elem_kim")
                val tickDmg = currentStats.attack * power * (0.14f + ratio * 0.12f)
                for (e in activeEnemies) {
                    if (e.hp <= 0f) continue
                    if (hypot(e.x - player.x, e.y - player.y) <= domeRadius + 38f + e.radius) {
                        damageEnemy(e, tickDmg, Color(0xFF34D399), knockback = 0f, stunSec = 0f, element = ElementType.KIM)
                    }
                }
                burstParticles(
                    player.x + (Random.nextFloat() - 0.5f) * domeRadius * 0.8f,
                    player.y + (Random.nextFloat() - 0.5f) * domeRadius * 0.55f,
                    3, Color(0xFF6EE7B7), 120f
                )
            }
        }

        if (kimReleaseRequested) {
            val wasVortex = kimVortexStarted
            val ratio = player.windVortexRatio
            val domeRadius = player.windVortexRadius
            stopKimSkill()
            if (wasVortex) {
                releaseWindVortexBlast(slot, ratio, domeRadius)
            } else {
                castKimTapTornado(slot)
            }
        }
    }

    private fun castKimTapTornado(slot: Int) {
        if ((skillSystem.cooldowns[slot] ?: 0f) > 0f) return
        if (player.energy < 22f) return
        val cdrMult = (1f - currentStats.cooldownReduction).coerceIn(0.5f, 1f)
        val power = SkillTreeManager.getSkillPower(currentProgress, "elem_kim")
        val aim = resolveAimDirection()
        val angle = atan2(aim.y, aim.x)
        skillSystem.setCooldown(slot, 4.6f * cdrMult)
        player = player.copy(
            energy = (player.energy - 22f).coerceAtLeast(0f),
            facingX = aim.x, facingY = aim.y, attackTimer = 0.28f
        )
        val startX = player.x + aim.x * 58f
        val startY = player.y + aim.y * 58f
        val duration = 3.2f + (kimSkillLevel - 1) * 0.25f
        if (activeTornadoes.size >= 4) activeTornadoes.removeAt(0)
        activeTornadoes.add(
            TornadoEntity(
                id = nextTornadoId++,
                x = startX, y = startY,
                vx = aim.x * 235f, vy = aim.y * 235f,
                radius = 92f, pullRadius = 238f,
                tickDamage = currentStats.attack * power * 0.34f,
                life = duration, maxLife = duration
            )
        )
        activeSlashes.add(SlashArc(player.x, player.y, angle, 108f, ElementType.KIM.color, 0.28f, 0.28f))
        spawnSpellBurst(ElementBurstKind.WIND_SWIRL, startX, startY, angle, 148f, Color(0xFF4EFFD6), IceWhite, 0.50f)
        spawnImpactRing(player.x + aim.x * 48f, player.y + aim.y * 48f, 134f, ElementType.KIM.color, 0.34f, withSpikes = false)
        burstParticles(startX, startY, 20, ElementType.KIM.color, 240f)
        triggerSpeedlines(0.46f)
        shakeIntensity = maxOf(shakeIntensity, 6.5f)
    }

    private fun releaseWindVortexBlast(slot: Int, ratio: Float, domeRadius: Float) {
        val cdrMult = (1f - currentStats.cooldownReduction).coerceIn(0.5f, 1f)
        val power = SkillTreeManager.getSkillPower(currentProgress, "elem_kim")
        skillSystem.setCooldown(slot, SkillSystem.KIM_VORTEX_COOLDOWN * cdrMult)
        player = player.copy(
            energy = (player.energy - SkillSystem.KIM_VORTEX_COST).coerceAtLeast(0f),
            attackTimer = 0.34f
        )

        val blastRadius = domeRadius + 85f
        val blastDmg = currentStats.attack * power * (1.15f + ratio * 1.45f)
        val kbDist = 215f + ratio * 190f
        val launchVel = 560f + ratio * 240f

        for (e in activeEnemies) {
            if (e.hp <= 0f) continue
            val dx = e.x - player.x
            val dy = e.y - player.y
            val dist = hypot(dx, dy)
            if (dist <= blastRadius + e.radius) {
                val resist = when {
                    e.kind == EnemyKind.BOSS -> 0.32f
                    e.isElite -> 0.72f
                    else -> 1.0f
                }
                val dir = if (dist > 1f) Vec2(dx / dist, dy / dist) else Vec2(1f, 0f)
                damageEnemy(e, blastDmg, Color(0xFF34D399), knockback = kbDist * 0.45f, stunSec = (0.65f + ratio * 0.55f) * resist, element = ElementType.KIM)
                if (e.hp > 0f) {
                    e.x = (e.x + dir.x * kbDist * 0.65f * resist).coerceIn(70f, worldWidth - 70f)
                    e.y = (e.y + dir.y * kbDist * 0.65f * resist).coerceIn(80f, worldHeight - 70f)
                    e.airVelY = maxOf(e.airVelY, launchVel * resist)
                    e.airHeight = maxOf(e.airHeight, 2f)
                }
            }
        }

        spawnSpellBurst(ElementBurstKind.WIND_VORTEX_BLAST, player.x, player.y, 0f, blastRadius, Color(0xFF2EE6A6), IceWhite, 0.66f)
        spawnImpactRing(player.x, player.y, blastRadius, Color(0xFF34D399), 0.42f, withSpikes = true)
        burstParticles(player.x, player.y, 30, Color(0xFF6EE7B7), 330f)
        triggerHitstop(0.032f)
        triggerSpeedlines(0.68f)
        spawnDamageNumber(player.x, player.y - 64f, "★ BẠO PHONG!", Color(0xFF6EE7B7), true)
        shakeIntensity = maxOf(shakeIntensity, 8.5f + ratio * 5f)
        GameSfx.play(GameSfx.SfxId.WIND_VORTEX_BLAST)
    }

    // ════════════════════════════════════════════════════════════════════════
    // HỆ LÔI (elem_loi) — TAP: TỐC ĐỘ TIA CHỚP / HOLD–RELEASE: LÔI DẪN 6 MỤC TIÊU
    // ════════════════════════════════════════════════════════════════════════

    private fun startLoiSkill(slot: Int) {
        if (slot < 0 || slot >= currentProgress.unlockedSkillSlots) return
        if ((skillSystem.cooldowns[slot] ?: 0f) > 0f) return
        if (player.energy < SkillSystem.LOI_TAP_COST) {
            spawnDamageNumber(player.x, player.y - 42f, "THIẾU NĂNG LƯỢNG", CrimsonHp, false)
            return
        }
        loiHoldSlot = slot
        loiHoldSec = 0f
        loiChargeStarted = false
        loiReleaseRequested = false
        loiSkillLevel = (currentProgress.skillLevels["elem_loi"] ?: 1).coerceAtLeast(1)
    }

    private fun stopLoiSkill() {
        loiHoldSlot = null
        loiHoldSec = 0f
        loiChargeStarted = false
        loiReleaseRequested = false
        if (player.isLoiCharging) {
            player = player.copy(isLoiCharging = false, loiChargeSec = 0f, loiChargeRatio = 0f)
        }
    }

    private fun updateLoiSkill(dt: Float) {
        val slot = loiHoldSlot ?: return
        if (currentProgress.equippedSkills[slot] != "elem_loi" || phase == GamePhase.DEFEAT) {
            stopLoiSkill()
            return
        }
        loiHoldSec += dt

        if (!loiChargeStarted && loiHoldSec >= SkillSystem.LOI_HOLD_THRESHOLD_SEC) {
            loiChargeStarted = true
            spawnImpactRing(player.x, player.y, 92f, ElementType.LOI.color, 0.24f, withSpikes = false)
            burstParticles(player.x, player.y, 12, ElementType.LOI.color, 180f)
        }

        if (loiChargeStarted) {
            val chargeDur = (loiHoldSec - SkillSystem.LOI_HOLD_THRESHOLD_SEC).coerceAtLeast(0f)
            val ratio = (chargeDur / 1.25f).coerceIn(0f, 1f)
            player = player.copy(
                isLoiCharging = true,
                loiChargeSec = chargeDur,
                loiChargeRatio = ratio,
                attackTimer = 0.12f
            )
            // Tia sét giật xung quanh người khi tụ lực
            if (Random.nextFloat() < dt * (12f + ratio * 14f)) {
                val a1 = Random.nextFloat() * (Math.PI * 2f).toFloat()
                val a2 = a1 + 1.4f + Random.nextFloat() * 1.1f
                val r = 42f + ratio * 30f
                spawnLightning(
                    player.x + cos(a1) * r, player.y - 10f + sin(a1) * r * 0.72f,
                    player.x + cos(a2) * r, player.y - 10f + sin(a2) * r * 0.72f,
                    if (Random.nextBoolean()) ElementType.LOI.color else StormCyan, 0.14f, 3.6f
                )
            }
        }

        if (loiReleaseRequested) {
            val wasCharge = loiChargeStarted
            val ratio = player.loiChargeRatio
            stopLoiSkill()
            if (wasCharge) {
                releaseLoiChainBlink(slot, ratio)
            } else {
                castLoiTapDash(slot)
            }
        }
    }

    private fun castLoiTapDash(slot: Int) {
        if ((skillSystem.cooldowns[slot] ?: 0f) > 0f) return
        if (player.energy < SkillSystem.LOI_TAP_COST) return
        val cdrMult = (1f - currentStats.cooldownReduction).coerceIn(0.5f, 1f)
        val power = SkillTreeManager.getSkillPower(currentProgress, "elem_loi")
        skillSystem.setCooldown(slot, SkillSystem.LOI_TAP_COOLDOWN * cdrMult)

        // Lướt theo hướng joystick của nhân vật (nếu đứng yên lấy hướng mặt/aim)
        val dir = if (moveInput.length() > 0.12f) moveInput.normalized() else resolveAimDirection()
        val startX = player.x
        val startY = player.y
        val endX = (startX + dir.x * SkillSystem.LOI_DASH_DIST_PX).coerceIn(70f, worldWidth - 70f)
        val endY = (startY + dir.y * SkillSystem.LOI_DASH_DIST_PX).coerceIn(80f, worldHeight - 70f)

        for (i in 1..3) {
            val f = i / 4f
            activeAfterimages.add(GhostAfterimage(startX + (endX - startX) * f, startY + (endY - startY) * f, dir.x, 0.76f - f * 0.18f))
        }
        player = player.copy(
            x = endX, y = endY,
            facingX = dir.x, facingY = dir.y,
            energy = (player.energy - SkillSystem.LOI_TAP_COST).coerceAtLeast(0f),
            invulnTimer = maxOf(player.invulnTimer, 0.28f),
            attackTimer = 0.24f
        )

        val dashDmg = currentStats.attack * power
        for (e in activeEnemies) {
            if (e.hp <= 0f) continue
            if (distPointToSegment(e.x, e.y, startX, startY, endX, endY) <= 58f + e.radius) {
                damageEnemy(e, dashDmg, ElementType.LOI.color, knockback = 25f, stunSec = 0.18f, element = ElementType.LOI)
            }
        }
        // Lướt tia chớp xuyên qua lốc xoáy sẽ kích hoạt LỐC LÔI!
        for (t in activeTornadoes.toList()) {
            if (distPointToSegment(t.x, t.y, startX, startY, endX, endY) <= t.radius + 58f) {
                electrifyTornado(t)
            }
        }

        spawnLightning(startX, startY - 12f, endX, endY - 12f, ElementType.LOI.color, 0.26f, 5.8f)
        spawnLightning(startX, startY - 4f, endX, endY - 4f, IceWhite, 0.20f, 3.2f)
        spawnFlashLine((startX + endX) * 0.5f, (startY + endY) * 0.5f, atan2(dir.y, dir.x), SkillSystem.LOI_DASH_DIST_PX + 60f, ElementType.LOI.color, 0.22f)
        burstParticles(endX, endY, 16, ElementType.LOI.color, 250f)
        triggerSpeedlines(0.55f)
        shakeIntensity = maxOf(shakeIntensity, 5.2f)
        GameSfx.play(GameSfx.SfxId.LOI_DASH)
    }

    private fun releaseLoiChainBlink(slot: Int, chargeRatio: Float) {
        if ((skillSystem.cooldowns[slot] ?: 0f) > 0f) return
        if (player.energy < SkillSystem.LOI_HOLD_COST) {
            spawnDamageNumber(player.x, player.y - 42f, "CẦN 22 NL • TIA CHỚP!", StormCyan, false)
            castLoiTapDash(slot)
            return
        }
        val cdrMult = (1f - currentStats.cooldownReduction).coerceIn(0.5f, 1f)
        val power = SkillTreeManager.getSkillPower(currentProgress, "elem_loi")
        skillSystem.setCooldown(slot, SkillSystem.LOI_HOLD_COOLDOWN * cdrMult)

        val targets = activeEnemies
            .filter { it.hp > 0f && hypot(it.x - player.x, it.y - player.y) <= SkillSystem.LOI_CHAIN_RANGE_PX }
            .sortedBy { hypot(it.x - player.x, it.y - player.y) }
            .take(SkillSystem.LOI_CHAIN_MAX_TARGETS)

        player = player.copy(
            energy = (player.energy - SkillSystem.LOI_HOLD_COST).coerceAtLeast(0f),
            invulnTimer = maxOf(player.invulnTimer, 0.45f),
            attackTimer = 0.34f
        )

        val perHitDmg = currentStats.attack * power * (0.95f + chargeRatio * 0.55f)
        var prevX = player.x
        var prevY = player.y

        if (targets.isEmpty()) {
            val aim = resolveAimDirection()
            val endX = (player.x + aim.x * 260f).coerceIn(70f, worldWidth - 70f)
            val endY = (player.y + aim.y * 260f).coerceIn(80f, worldHeight - 70f)
            spawnLightning(prevX, prevY - 12f, endX, endY - 12f, ElementType.LOI.color, 0.30f, 6.0f)
            spawnImpactRing(endX, endY, 110f, ElementType.LOI.color, 0.32f, withSpikes = true)
            player = player.copy(x = endX, y = endY, facingX = aim.x, facingY = aim.y)
            GameSfx.play(GameSfx.SfxId.LOI_CHAIN)
            return
        }

        if (targets.size == 1) {
            // Quy tắc đơn mục tiêu: chia đôi 6 lần -> chém liên tục tại chỗ 3 lần!
            val target = targets.first()
            val tx = target.x.coerceIn(70f, worldWidth - 70f)
            val ty = target.y.coerceIn(80f, worldHeight - 70f)
            spawnLightning(prevX, prevY - 12f, tx, ty - 12f, ElementType.LOI.color, 0.32f, 6.4f)
            activeAfterimages.add(GhostAfterimage(prevX, prevY, if (tx >= prevX) 1f else -1f, 0.72f))
            player = player.copy(x = (tx - 24f).coerceIn(70f, worldWidth - 70f), y = ty, facingX = 1f)
            repeat(3) { i ->
                val slashAngle = -0.7f + i * 0.72f
                activeSlashes.add(SlashArc(tx, ty, slashAngle, 128f, if (i == 2) IceWhite else ElementType.LOI.color, 0.28f + i * 0.06f, 0.34f, sweepDeg = 165f, thicknessScale = 1.45f))
                spawnFlashLine(tx, ty, slashAngle, 260f, ElementType.LOI.color, 0.22f + i * 0.05f)
                spawnLightning(tx + (i - 1) * 44f, ty - 280f, tx, ty, if (i % 2 == 0) ElementType.LOI.color else StormCyan, 0.26f, 5.2f)
                if (target.hp > 0f) {
                    damageEnemy(target, perHitDmg * 0.85f, ElementType.LOI.color, knockback = 12f, stunSec = 0.25f, element = ElementType.LOI)
                }
            }
            spawnImpactRing(tx, ty, 152f, ElementType.LOI.color, 0.40f, withSpikes = true)
            burstParticles(tx, ty, 28, ElementType.LOI.color, 280f)
            spawnDamageNumber(tx, ty - target.radius - 36f, "★ TAM LIÊN LÔI!", ElementType.LOI.color, true)
            triggerHitstop(0.042f)
            triggerSpeedlines(0.82f)
            shakeIntensity = maxOf(shakeIntensity, 9.5f)
            GameSfx.play(GameSfx.SfxId.LOI_CHAIN)
            return
        }

        // Đa mục tiêu (2..6 địch): tốc biến liên hoàn, gắn ấn Lôi & liên kết Lôi Dẫn
        val groupId = nextLoiDanGroupId++
        for (target in targets) {
            val tx = target.x.coerceIn(70f, worldWidth - 70f)
            val ty = target.y.coerceIn(80f, worldHeight - 70f)
            activeAfterimages.add(GhostAfterimage(prevX, prevY, if (tx >= prevX) 1f else -1f, 0.72f))
            spawnLightning(prevX, prevY - 12f, tx, ty - 12f, ElementType.LOI.color, 0.34f, 6.2f)
            spawnLightning(prevX, prevY - 8f, tx, ty - 8f, StormCyan, 0.26f, 3.2f)
            spawnFlashLine((prevX + tx) * 0.5f, (prevY + ty) * 0.5f, atan2(ty - prevY, tx - prevX), hypot(tx - prevX, ty - prevY).coerceAtLeast(80f), ElementType.LOI.color, 0.22f)
            target.loiDanGroupId = groupId
            target.loiDanTimer = ElementSystem.LOI_DAN_DURATION_SEC
            damageEnemy(target, perHitDmg, ElementType.LOI.color, knockback = 18f, stunSec = 0.25f, element = ElementType.LOI)
            for (t in activeTornadoes.toList()) {
                if (distPointToSegment(t.x, t.y, prevX, prevY, tx, ty) <= t.radius + 56f) {
                    electrifyTornado(t)
                }
            }
            burstParticles(tx, ty, 12, ElementType.LOI.color, 230f)
            prevX = tx
            prevY = ty
        }

        player = player.copy(x = (prevX + 24f).coerceIn(70f, worldWidth - 70f), y = prevY)
        spawnImpactRing(prevX, prevY, 158f, ElementType.LOI.color, 0.42f, withSpikes = true)
        spawnDamageNumber(prevX, prevY - 62f, "★ LÔI DẪN ×${targets.size}!", ElementType.LOI.color, true)
        triggerHitstop(0.045f)
        triggerSpeedlines(0.86f)
        triggerScreenFlash(ElementType.LOI.color, 0.28f)
        shakeIntensity = maxOf(shakeIntensity, 10.5f)
        GameSfx.play(GameSfx.SfxId.LOI_CHAIN)
    }

    private fun propagateLoiDanDamage(source: EnemyEntity, rawDmg: Float) {
        if (propagatingLoiDan || source.loiDanTimer <= 0f || source.loiDanGroupId == 0) return
        val share = rawDmg * ElementSystem.LOI_DAN_SHARE_PCT
        if (share < 2f) return
        propagatingLoiDan = true
        try {
            val group = source.loiDanGroupId
            for (other in activeEnemies) {
                if (other.id == source.id || other.hp <= 0f) continue
                if (other.loiDanGroupId == group && other.loiDanTimer > 0f) {
                    other.hp = (other.hp - share).coerceAtLeast(0f)
                    other.hitFlashTimer = 0.08f
                    spawnLightning(source.x, source.y - 12f, other.x, other.y - 12f, ElementType.LOI.color, 0.20f, 3.8f)
                    spawnDamageNumber(other.x + (Random.nextFloat() - 0.5f) * 18f, other.y - other.radius - 16f, "${share.toInt()} ⚡", ElementType.LOI.color, false)
                }
            }
        } finally {
            propagatingLoiDan = false
        }
    }

    private fun resolveAimDirection(): Vec2 {
        val manual = manualAimInput
        if (manual != null && manual.length() > 0.15f) return manual.normalized()
        val nearest = playerController.findNearestEnemy(player, activeEnemies)
        if (nearest != null) return Vec2(nearest.x - player.x, nearest.y - player.y).normalized()
        return Vec2(player.facingX, player.facingY).normalized()
    }

    fun step(dtRaw: Float): WorldRenderSnapshot {
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        renderTick++

        if (phase == GamePhase.DEFEAT) {
            updateParticles(dt)
            updateDamageNumbers(dt)
            shakeIntensity = (shakeIntensity - dt * 24f).coerceAtLeast(0f)
            return snapshot()
        }

        elapsedSec += dt
        basicAttackCd = (basicAttackCd - dt).coerceAtLeast(0f)
        shakeIntensity = (shakeIntensity - dt * 28f).coerceAtLeast(0f)
        impactFrameTimer = (impactFrameTimer - dt).coerceAtLeast(0f)
        screenFlashAlpha = (screenFlashAlpha - dt * 2.1f).coerceAtLeast(0f)
        screenSpeedlineAlpha = (screenSpeedlineAlpha - dt * 1.9f).coerceAtLeast(0f)
        if (bannerTimer > 0f) {
            bannerTimer -= dt
            if (bannerTimer <= 0f) alertBannerText = ""
        }

        // Sakuga Hitstop freeze-frame: pauses movement/AI for crisp impact punch while VFX keep glowing
        if (hitstopTimer > 0f) {
            hitstopTimer = (hitstopTimer - dt).coerceAtLeast(0f)
            updateSlashes(dt * 0.35f)
            updateThrustBeams(dt * 0.40f)
            updateSpellBursts(dt * 0.45f)
            updateImpactRings(dt * 0.5f)
            updateLightningBolts(dt * 0.6f)
            updateFlashLines(dt * 0.5f)
            updateParticles(dt * 0.35f)
            activeCutIn?.let { ci -> ci.life -= dt; if (ci.life <= 0f) activeCutIn = null }
            return snapshot()
        }

        skillSystem.tick(dt)
        player = player.copy(energy = (player.energy + currentStats.energyRegen * dt).coerceAtMost(player.maxEnergy))
        if (player.isCharging) {
            val newChargeTime = (player.chargeTime + dt).coerceAtMost(1.8f)
            val ratio = ((newChargeTime - 0.18f) / 0.92f).coerceIn(0f, 1f)
            player = player.copy(chargeTime = newChargeTime, chargeRatio = ratio)
            if (newChargeTime >= 0.20f) {
                // Snap facing toward nearest target if player isn't actively steering
                if (moveInput.length() <= 0.1f) {
                    val aim = resolveAimDirection()
                    player = player.copy(facingX = aim.x, facingY = aim.y)
                }
                chargeParticleTimer -= dt
                if (chargeParticleTimer <= 0f) {
                    chargeParticleTimer = 0.08f
                    val col = when {
                        newChargeTime >= 1.10f -> EmberGold
                        newChargeTime >= 0.65f -> StormCyan
                        else -> IceWhite
                    }
                    burstParticles(player.x, player.y, 4, col, 95f)
                }
                val newTier = when {
                    newChargeTime >= 1.10f -> 3
                    newChargeTime >= 0.65f -> 2
                    else -> 1
                }
                if (newTier > chargeTierReached) {
                    chargeTierReached = newTier
                    if (newTier == 2) {
                        spawnImpactRing(player.x, player.y, 92f, StormCyan, 0.26f, withSpikes = false)
                        spawnDamageNumber(player.x, player.y - 44f, "TỤ CẤP 2!", StormCyan, false)
                    } else if (newTier == 3) {
                        spawnImpactRing(player.x, player.y, 134f, EmberGold, 0.34f, withSpikes = true)
                        burstParticles(player.x, player.y, 20, EmberGold, 220f)
                        spawnDamageNumber(player.x, player.y - 50f, "MAX TỤ LỰC!", EmberGold, true)
                        shakeIntensity = maxOf(shakeIntensity, 4f)
                    }
                }
            }
        }
        player = playerController.updateMovement(player, moveInput, currentStats.moveSpeed, dt, worldWidth, worldHeight)

        // Ambient crackling lightning arcs around Kael at high combo and enraged bosses
        auraBoltTimer -= dt
        if (auraBoltTimer <= 0f) {
            auraBoltTimer = 0.26f
            if (player.comboCount >= 10) {
                val a1 = Random.nextFloat() * (Math.PI * 2f).toFloat()
                val a2 = a1 + 1.8f + Random.nextFloat() * 0.9f
                val arcCol = if (player.comboCount >= 16) EmberGold else MysticViolet
                spawnLightning(
                    player.x + cos(a1) * 44f, player.y - 8f + sin(a1) * 32f,
                    player.x + cos(a2) * 46f, player.y - 10f + sin(a2) * 34f,
                    arcCol, 0.16f, 3.0f
                )
            }
            activeEnemies.firstOrNull { (it.kind == EnemyKind.BOSS && it.phase >= 2) && hypot(it.x - player.x, it.y - player.y) < 920f }?.let { b ->
                val a1 = Random.nextFloat() * (Math.PI * 2f).toFloat()
                val a2 = a1 + 2.1f
                val col = when (b.bossTheme) {
                    BossTheme.RAIN_VILLAGE -> MysticViolet
                    BossTheme.EMBER_TEMPLE -> EmberOrange
                    BossTheme.ASTRAL_CITADEL -> StormCyan
                }
                spawnLightning(
                    b.x + cos(a1) * 64f, b.y - 14f + sin(a1) * 46f,
                    b.x + cos(a2) * 68f, b.y - 18f + sin(a2) * 52f,
                    col, 0.18f, 3.4f
                )
            }
        }

        val lerp = (dt * 7.5f).coerceIn(0f, 1f)
        cameraX += (player.x - cameraX) * lerp
        cameraY += (player.y - cameraY) * lerp
        cameraZoom += (targetZoom - cameraZoom) * (dt * 9f).coerceIn(0f, 1f)

        if (currentWorld.id != lastRegionId) {
            lastRegionId = currentWorld.id
            showBanner("THẾ GIỚI ${currentWorld.index}/8 • ${currentWorld.name.uppercase()}", 2.2f)
        }

        if (player.dashTimer > 0f) {
            afterimageTimer -= dt
            if (afterimageTimer <= 0f) {
                afterimageTimer = 0.045f
                activeAfterimages.add(GhostAfterimage(player.x, player.y, player.facingX, 0.65f))
            }
        }
        val afterIter = activeAfterimages.iterator()
        while (afterIter.hasNext()) {
            val g = afterIter.next(); g.alpha -= dt * 2.6f
            if (g.alpha <= 0f) afterIter.remove()
        }

        val nearbySp = findNearbySavePoint()
        if (nearbySp != null) {
            if (unlockedSavePoints.add(nearbySp.id)) {
                activeSavePointId = nearbySp.id
                showBanner("ĐÃ MỞ ĐIỂM LƯU: ${nearbySp.name.uppercase()}", 2.2f)
                onSavePointActivated?.invoke(nearbySp, true)
            }
            saveHealTick += dt
            if (saveHealTick >= 0.45f) {
                saveHealTick = 0f
                if (player.hp < player.maxHp || player.energy < player.maxEnergy) {
                    player = player.copy(
                        hp = (player.hp + player.maxHp * 0.06f).coerceAtMost(player.maxHp),
                        energy = (player.energy + 12f).coerceAtMost(player.maxEnergy)
                    )
                }
            }
        }

        currentWorld.ambushTriggers.forEach { def ->
            val cd = ((triggerCooldowns[def.id] ?: 0f) - dt).coerceAtLeast(0f)
            triggerCooldowns[def.id] = cd
            if (cd <= 0f && def.id !in activeTriggerIds && hypot(player.x - def.x, player.y - def.y) <= def.triggerRadius) {
                activateAmbushTrigger(def)
            }
        }

        currentWorld.monsterCamps.forEach { camp ->
            if (activeEnemies.none { it.campId == camp.id && it.hp > 0f }) {
                val rem = (campRespawnTimers[camp.id] ?: 16f) - dt
                if (rem <= 0f) {
                    campRespawnTimers.remove(camp.id)
                    spawnCamp(camp)
                } else campRespawnTimers[camp.id] = rem
            } else campRespawnTimers.remove(camp.id)
        }

        updateClones(dt)
        updateFireBreath(dt)
        updateKimSkill(dt)
        updateWindSphere(dt)
        updateWaterSkill(dt)
        updateTsunamiWaves(dt)
        updateRainZones(dt)
        updateMocSkill(dt)
        updateMocGreatTrees(dt)
        updateMocSummons(dt)
        updateThoSkill(dt)
        updateLoiSkill(dt)
        updateMeteors(dt)
        updateElementZones(dt)
        updateTornadoes(dt)
        updateSpellBursts(dt)
        updateEnemies(dt)
        updateProjectiles(dt)
        updateTelegraphs(dt)
        updateSlashes(dt)
        updateThrustBeams(dt)
        updateImpactRings(dt)
        updateLightningBolts(dt)
        updateFlashLines(dt)
        updateGroundCracks(dt)
        updateParticles(dt)
        updateDamageNumbers(dt)
        activeCutIn?.let { ci ->
            ci.life -= dt
            if (ci.life <= 0f) activeCutIn = null
        }

        val activeBoss = activeEnemies.firstOrNull {
            (it.kind == EnemyKind.BOSS || it.isElite) && hypot(it.x - player.x, it.y - player.y) < 880f
        }
        phase = if (activeBoss != null) GamePhase.BOSS_FIGHT else GamePhase.EXPLORING
        return snapshot()
    }

    private fun updateClones(dt: Float) {
        val iter = activeClones.iterator()
        while (iter.hasNext()) {
            val c = iter.next()
            c.life -= dt
            c.animTime += dt * 7f
            c.attackCooldown = (c.attackCooldown - dt).coerceAtLeast(0f)
            c.attackAnimTimer = (c.attackAnimTimer - dt).coerceAtLeast(0f)
            if (c.life <= 0f) {
                burstParticles(c.x, c.y, 12, StormCyan, 160f)
                iter.remove()
                continue
            }

            // Seek nearest alive enemy near player or clone
            val target = activeEnemies
                .filter { it.hp > 0f && hypot(it.x - player.x, it.y - player.y) < 560f }
                .minByOrNull { hypot(it.x - c.x, it.y - c.y) }

            if (target != null) {
                val dx = target.x - c.x
                val dy = target.y - c.y
                val dist = hypot(dx, dy).coerceAtLeast(1f)
                c.facingX = if (dx >= 0f) 1f else -1f
                if (dist > target.radius + 36f) {
                    val spd = 290f
                    c.x = (c.x + (dx / dist) * spd * dt).coerceIn(70f, worldWidth - 70f)
                    c.y = (c.y + (dy / dist) * spd * dt).coerceIn(80f, worldHeight - 70f)
                } else if (c.attackCooldown <= 0f) {
                    c.attackCooldown = 0.58f
                    c.attackAnimTimer = 0.22f
                    val angle = atan2(dy, dx)
                    activeSlashes.add(SlashArc(c.x + (dx / dist) * 20f, c.y + (dy / dist) * 20f, angle, 68f, StormCyan, 0.18f, 0.18f))
                    damageEnemy(target, c.damagePerHit, StormCyan, 24f, 0f, null)
                }
            } else {
                // Orbit/follow smoothly near player
                val offsetAngle = c.id * 2.4f
                val gx = player.x + cos(offsetAngle) * 68f
                val gy = player.y + sin(offsetAngle) * 68f
                val dx = gx - c.x; val dy = gy - c.y
                val dist = hypot(dx, dy)
                if (dist > 14f) {
                    c.x += (dx / dist) * 240f * dt
                    c.y += (dy / dist) * 240f * dt
                    c.facingX = if (dx >= 0f) 1f else -1f
                }
            }
        }
    }

    /**
     * Phản ứng Ngũ Hành tự nhiên khi phối hợp bất kỳ chiêu nào:
     * - 2 Ấn khác hệ (hoặc Kim+Kim) -> Phản ứng 2 hệ ngay & giữ cộng hưởng 5.5s.
     * - Nếu thêm hệ thứ 3 khác biệt trong 5.5s -> Bùng nổ phản ứng 3 hệ cực mạnh!
     */
    private fun applyElementMark(enemy: EnemyEntity, element: ElementType) {
        if (enemy.chainTimer > 0f && enemy.chainElements.size >= 2 && element !in enemy.chainElements) {
            val trio = linkedSetOf<ElementType>().apply {
                addAll(enemy.chainElements)
                add(element)
            }
            val rx3 = ElementSystem.resolveReaction3(trio)
            enemy.marks.clear()
            enemy.markTimer = 0f
            enemy.chainElements.clear()
            enemy.chainTimer = 0f
            triggerReactionEffect(enemy, rx3, trio)
            return
        }

        if (enemy.marks.isEmpty()) {
            enemy.marks.add(element)
            enemy.markTimer = ElementSystem.ELEMENT_MARK_DURATION_SEC
            return
        }

        val existing = enemy.marks.first()
        val rx2 = ElementSystem.resolveReaction2(existing, element)
        if (rx2 != null) {
            enemy.marks.clear()
            enemy.markTimer = 0f
            if (rx2.isNeutralCancel) {
                // Thổ + Lôi: Triệt tiêu ấn còn lại, KHÔNG gây sát thương hay hiệu ứng gì
                enemy.chainElements.clear()
                enemy.chainTimer = 0f
                spawnSpellBurst(ElementBurstKind.LOI_CANCEL, enemy.x, enemy.y, 0f, 72f, Color(0xFF94A3B8), IceWhite, 0.36f)
                spawnDamageNumber(enemy.x, enemy.y - enemy.radius - 22f, "TRIỆT TIÊU", Color(0xFFCBD5E1), false)
                return
            }
            enemy.chainElements.clear()
            enemy.chainElements.add(existing)
            enemy.chainElements.add(element)
            enemy.chainTimer = ElementSystem.ELEMENT_MARK_DURATION_SEC
            triggerReactionEffect(enemy, rx2, setOf(existing, element))
        } else {
            if (enemy.marks.size >= 2) enemy.marks.removeAt(0)
            enemy.marks.add(element)
            enemy.markTimer = ElementSystem.ELEMENT_MARK_DURATION_SEC
        }
    }

    private fun triggerReactionEffect(enemy: EnemyEntity, rx: ElementalReaction, elements: Set<ElementType>) {
        if (rx.isNeutralCancel) return
        val dmg = currentStats.attack * rx.damageMult
        enemy.hp = (enemy.hp - dmg).coerceAtLeast(0f)
        enemy.hitFlashTimer = 0.14f
        if (rx.stunSec > 0f) enemy.stunTimer = maxOf(enemy.stunTimer, if (enemy.kind == EnemyKind.BOSS) rx.stunSec * 0.45f else rx.stunSec)
        if (rx.rootSec > 0f) enemy.rootTimer = maxOf(enemy.rootTimer, if (enemy.kind == EnemyKind.BOSS) rx.rootSec * 0.5f else rx.rootSec)
        if (rx.slowSec > 0f) enemy.slowTimer = maxOf(enemy.slowTimer, rx.slowSec)
        if (rx.blindSec > 0f) enemy.blindTimer = maxOf(enemy.blindTimer, rx.blindSec)
        propagateLoiDanDamage(enemy, dmg)

        // Lôi + Thủy: Điện Cảm — lan sát thương sang các kẻ địch chưa dính ấn trong phạm vi
        if (rx.name == "Điện Cảm") {
            val spreadDmg = currentStats.attack * 1.10f
            for (other in activeEnemies) {
                if (other.id == enemy.id || other.hp <= 0f) continue
                if (other.marks.isEmpty() && hypot(other.x - enemy.x, other.y - enemy.y) <= ElementSystem.LOI_THUY_SPREAD_RADIUS_PX + other.radius) {
                    other.hp = (other.hp - spreadDmg).coerceAtLeast(0f)
                    other.hitFlashTimer = 0.12f
                    spawnLightning(enemy.x, enemy.y - 12f, other.x, other.y - 12f, Color(0xFF67E8F9), 0.28f, 4.4f)
                    spawnDamageNumber(other.x, other.y - other.radius - 14f, "${spreadDmg.toInt()} ĐIỆN", Color(0xFF67E8F9), true)
                    burstParticles(other.x, other.y, 8, Color(0xFF67E8F9), 160f)
                    propagateLoiDanDamage(other, spreadDmg)
                }
            }
        }

        // Phong + Lôi: Lốc Xoáy Lôi
        if (rx.name == "Lốc Xoáy Lôi" && activeTornadoes.size < 4) {
            val aim = Vec2(enemy.x - player.x, enemy.y - player.y).normalized()
            activeTornadoes.add(
                TornadoEntity(
                    id = nextTornadoId++,
                    x = enemy.x, y = enemy.y,
                    vx = aim.x * 135f, vy = aim.y * 135f,
                    radius = 108f, pullRadius = 258f,
                    tickDamage = currentStats.attack * 0.42f,
                    life = 3.5f, maxLife = 3.5f,
                    absorbedElement = ElementType.LOI,
                    isLightningSwirl = true,
                    visualScale = 1.24f
                )
            )
        }

        if (rx.knockback > 0f) {
            val kb = if (enemy.kind == EnemyKind.BOSS) rx.knockback * 0.18f else rx.knockback
            val dir = Vec2(enemy.x - player.x, enemy.y - player.y).normalized()
            enemy.x = (enemy.x + dir.x * kb).coerceIn(70f, worldWidth - 70f)
            enemy.y = (enemy.y + dir.y * kb).coerceIn(80f, worldHeight - 70f)
        }

        if (rx.lifeStealPct > 0f) {
            val heal = dmg * rx.lifeStealPct
            player = player.copy(hp = (player.hp + heal).coerceAtMost(player.maxHp))
            spawnDamageNumber(player.x, player.y - 42f, "+${heal.toInt()}", JadeEnergy, false)
        }
        if (rx.name == "Lốc Xoáy") {
            player = player.copy(energy = (player.energy + 18f).coerceAtMost(player.maxEnergy))
        }

        if (rx.zoneRadius > 0f && activeElementZones.size < 12) {
            activeElementZones.add(
                ElementZone(
                    id = nextZoneId++, name = rx.name,
                    x = enemy.x, y = enemy.y, radius = rx.zoneRadius,
                    color = rx.color, life = rx.zoneDuration, maxLife = rx.zoneDuration,
                    dotDamage = currentStats.attack * rx.zoneDotMult,
                    slowSec = if (rx.slowSec > 0f) 0.9f else 0f,
                    rootSec = if (rx.rootSec > 0f) 0.5f else 0f,
                    elements = elements
                )
            )
        }

        spawnReaction2DBursts(enemy, rx, elements)

        burstParticles(enemy.x, enemy.y, if (rx.isUltimate3) 38 else 18, rx.color, if (rx.isUltimate3) 320f else 225f)
        spawnImpactRing(enemy.x, enemy.y, if (rx.isUltimate3) 248f else 142f, if (rx.isUltimate3) rx.color else EmberGold, if (rx.isUltimate3) 0.58f else 0.38f, true, rx.isUltimate3)
        spawnGroundCrack(enemy.x, enemy.y + 8f, if (rx.isUltimate3) 175f else 98f, rx.color, if (rx.isUltimate3) 3.4f else 2.0f)
        if (rx.isUltimate3) {
            spawnImpactRing(enemy.x, enemy.y, 175f, IceWhite, 0.44f, true, false)
            spawnLightning(enemy.x - 45f, enemy.y - 440f, enemy.x, enemy.y, rx.color, 0.32f, 6.2f)
            spawnLightning(enemy.x + 58f, enemy.y - 420f, enemy.x + 12f, enemy.y, IceWhite, 0.28f, 5.0f)
            spawnLightning(enemy.x - 10f, enemy.y - 460f, enemy.x - 18f, enemy.y + 10f, EmberGold, 0.26f, 4.4f)
            spawnFlashLine(enemy.x, enemy.y, -0.58f, 380f, rx.color, 0.28f)
            spawnFlashLine(enemy.x, enemy.y, 0.58f, 380f, IceWhite, 0.26f)
            triggerImpactFrame(0.065f)
            triggerHitstop(0.055f)
            triggerScreenFlash(rx.color, 0.56f)
            triggerSpeedlines(0.92f)
            triggerCutIn(rx.name.uppercase() + "!", "NGŨ HÀNH HỢP KÍCH 3 HỆ", rx.color, 0.88f)
        } else {
            spawnFlashLine(enemy.x, enemy.y, (Random.nextFloat() - 0.5f) * 1.4f, 220f, rx.color, 0.20f)
            if (rx.name == "Lốc Xoáy" || rx.name == "Bão Tố" || rx.name == "Phong Hỏa" || rx.name == "Hơi Nước" || rx.name == "Nham Thạch") {
                spawnLightning(enemy.x + (Random.nextFloat() - 0.5f) * 60f, enemy.y - 290f, enemy.x, enemy.y, rx.color, 0.24f, 4.8f)
            }
            triggerSpeedlines(0.60f)
            triggerScreenFlash(rx.color, 0.26f)
        }
        shakeIntensity = maxOf(shakeIntensity, if (rx.isUltimate3) 13f else 6f)
        spawnDamageNumber(
            enemy.x, enemy.y - enemy.radius - 26f,
            if (rx.isUltimate3) "★ ${rx.name.uppercase()}!" else rx.name.uppercase(),
            rx.color, true
        )
        if (rx.isUltimate3) {
            showBanner("HỢP KÍCH 3 HỆ: ${rx.name.uppercase()} (${rx.effectSummary})", 2.4f)
        }
    }

    /**
     * Phối hợp hoạt họa 2D đặc trưng cho toàn bộ 10 phản ứng 2 hệ & 10 phản ứng 3 hệ
     */
    private fun spawnReaction2DBursts(enemy: EnemyEntity, rx: ElementalReaction, elements: Set<ElementType>) {
        val x = enemy.x; val y = enemy.y
        val aimAngle = atan2(y - player.y, x - player.x)
        val c = rx.color
        when (rx.name) {
            // 10 Phản ứng 2 hệ
            "Phong Diệp" -> {
                spawnSpellBurst(ElementBurstKind.VINE_SNARE, x, y, 0f, 138f, ElementType.MOC.color, ElementType.KIM.color, 0.72f)
                spawnSpellBurst(ElementBurstKind.WIND_SWIRL, x, y, aimAngle, 148f, ElementType.KIM.color, IceWhite, 0.62f)
            }
            "Phong Hỏa" -> {
                spawnSpellBurst(ElementBurstKind.TORNADO_CYCLONE, x, y, 0f, 142f, EmberOrange, EmberGold, 0.68f)
                spawnSpellBurst(ElementBurstKind.FIRE_JET, x - 18f, y, aimAngle, 150f, EmberOrange, EmberGold, 0.58f)
            }
            "Bão Tố" -> {
                spawnSpellBurst(ElementBurstKind.STORM_TEMPEST, x, y, aimAngle, 155f, StormCyan, IceWhite, 0.72f)
            }
            "Sa Bão" -> {
                spawnSpellBurst(ElementBurstKind.TORNADO_CYCLONE, x, y, 0f, 148f, ElementType.THO.color, EmberGold, 0.70f)
                spawnSpellBurst(ElementBurstKind.EARTH_SPIKES, x, y + 10f, 0f, 135f, ElementType.THO.color, c, 0.66f)
            }
            "Lốc Xoáy" -> {
                spawnSpellBurst(ElementBurstKind.TORNADO_CYCLONE, x, y, 0f, 158f, ElementType.KIM.color, IceWhite, 0.70f)
                spawnSpellBurst(ElementBurstKind.WIND_SWIRL, x, y, aimAngle, 165f, c, IceWhite, 0.58f)
            }
            "Hỏa Lan" -> {
                spawnSpellBurst(ElementBurstKind.FIRE_JET, x, y, aimAngle, 148f, EmberOrange, EmberGold, 0.60f)
                spawnSpellBurst(ElementBurstKind.VINE_SNARE, x, y, 0f, 136f, ElementType.MOC.color, EmberOrange, 0.70f)
            }
            "Rễ Lụt" -> {
                spawnSpellBurst(ElementBurstKind.VINE_SNARE, x, y, 0f, 140f, ElementType.MOC.color, JadeEnergy, 0.74f)
                spawnSpellBurst(ElementBurstKind.WATER_WAVE, x, y, aimAngle, 145f, StormCyan, IceWhite, 0.66f)
            }
            "Hơi Nước" -> {
                spawnSpellBurst(ElementBurstKind.STEAM_BILLOW, x, y, 0f, 152f, IceWhite, StormCyan, 0.68f)
                spawnSpellBurst(ElementBurstKind.WATER_WAVE, x, y, aimAngle, 135f, StormCyan, IceWhite, 0.56f)
            }
            "Bùn" -> {
                spawnSpellBurst(ElementBurstKind.MUD_ERUPTION, x, y, 0f, 142f, ElementType.THO.color, StormCyan, 0.70f)
            }
            "Nham Thạch" -> {
                spawnSpellBurst(ElementBurstKind.LAVA_PILLAR, x, y + 6f, 0f, 158f, EmberOrange, EmberGold, 0.76f)
            }
            "Điện Cảm" -> {
                spawnSpellBurst(ElementBurstKind.LOI_ELECTROCUTE, x, y, 0f, 185f, Color(0xFF67E8F9), ElementType.LOI.color, 0.62f)
            }
            "Quá Tải" -> {
                spawnSpellBurst(ElementBurstKind.LOI_OVERLOAD, x, y, 0f, 195f, Color(0xFFFF6E9C), EmberGold, 0.68f)
                spawnLightning(x - 32f, y - 300f, x, y, Color(0xFFFF6E9C), 0.28f, 5.8f)
            }
            "Lốc Xoáy Lôi" -> {
                spawnSpellBurst(ElementBurstKind.TORNADO_CYCLONE, x, y, 0f, 165f, ElementType.LOI.color, StormCyan, 0.74f)
            }

            // 10 Phản ứng 3 hệ (Đại hợp kích!)
            "Hồng Thủy Lâm" -> {
                spawnSpellBurst(ElementBurstKind.WATER_WAVE, x, y, aimAngle, 188f, StormCyan, IceWhite, 0.78f)
                spawnSpellBurst(ElementBurstKind.VINE_SNARE, x, y, 0f, 182f, ElementType.MOC.color, StormCyan, 0.85f)
                spawnSpellBurst(ElementBurstKind.TORNADO_CYCLONE, x, y, 0f, 172f, c, IceWhite, 0.74f)
            }
            "Hỏa Lâm Phong" -> {
                spawnSpellBurst(ElementBurstKind.VINE_SNARE, x, y, 0f, 190f, ElementType.MOC.color, EmberOrange, 0.86f)
                spawnSpellBurst(ElementBurstKind.TORNADO_CYCLONE, x, y, 0f, 188f, EmberOrange, EmberGold, 0.78f)
                spawnSpellBurst(ElementBurstKind.FIRE_JET, x - 20f, y, aimAngle, 195f, EmberOrange, EmberGold, 0.72f)
            }
            "Sa Lâm Trận" -> {
                spawnSpellBurst(ElementBurstKind.VINE_SNARE, x, y, 0f, 184f, ElementType.MOC.color, EmberGold, 0.84f)
                spawnSpellBurst(ElementBurstKind.EARTH_SPIKES, x, y + 10f, 0f, 178f, ElementType.THO.color, EmberGold, 0.80f)
                spawnSpellBurst(ElementBurstKind.CRACKLING_ORB, x, y, 0f, 156f, EmberGold, StormCyan, 0.80f)
            }
            "Lôi Bão" -> {
                spawnSpellBurst(ElementBurstKind.STORM_TEMPEST, x, y, aimAngle, 198f, MysticViolet, StormCyan, 0.84f)
                spawnSpellBurst(ElementBurstKind.CRACKLING_ORB, x, y, 0f, 176f, MysticViolet, IceWhite, 0.82f)
                spawnSpellBurst(ElementBurstKind.LAVA_PILLAR, x, y + 8f, 0f, 168f, MysticViolet, EmberGold, 0.76f)
            }
            "Bão Bùn" -> {
                spawnSpellBurst(ElementBurstKind.MUD_ERUPTION, x, y, 0f, 192f, ElementType.THO.color, StormCyan, 0.84f)
                spawnSpellBurst(ElementBurstKind.TORNADO_CYCLONE, x, y, 0f, 188f, StormCyan, ElementType.THO.color, 0.80f)
                spawnSpellBurst(ElementBurstKind.STONE_PILLAR, x, y + 10f, 0f, 175f, ElementType.THO.color, IceWhite, 0.76f)
            }
            "Tro Lửa" -> {
                spawnSpellBurst(ElementBurstKind.LAVA_PILLAR, x, y + 8f, 0f, 195f, EmberOrange, EmberGold, 0.84f)
                spawnSpellBurst(ElementBurstKind.STEAM_BILLOW, x, y, 0f, 186f, IceWhite, EmberOrange, 0.80f)
                spawnSpellBurst(ElementBurstKind.WIND_SWIRL, x, y, aimAngle, 192f, EmberGold, IceWhite, 0.74f)
            }
            "Chưng Hơi Lâm" -> {
                spawnSpellBurst(ElementBurstKind.STEAM_BILLOW, x, y, 0f, 195f, IceWhite, EmberGold, 0.84f)
                spawnSpellBurst(ElementBurstKind.VINE_SNARE, x, y, 0f, 184f, ElementType.MOC.color, IceWhite, 0.82f)
                spawnSpellBurst(ElementBurstKind.WATER_WAVE, x, y, aimAngle, 180f, StormCyan, IceWhite, 0.78f)
            }
            "Đầm Lầy" -> {
                spawnSpellBurst(ElementBurstKind.MUD_ERUPTION, x, y, 0f, 190f, ElementType.THO.color, JadeEnergy, 0.84f)
                spawnSpellBurst(ElementBurstKind.VINE_SNARE, x, y, 0f, 192f, ElementType.MOC.color, JadeEnergy, 0.88f)
                spawnSpellBurst(ElementBurstKind.WATER_WAVE, x, y, aimAngle, 176f, StormCyan, JadeEnergy, 0.74f)
            }
            "Than Lâm" -> {
                spawnSpellBurst(ElementBurstKind.LAVA_PILLAR, x, y + 10f, 0f, 198f, CrimsonHp, EmberGold, 0.86f)
                spawnSpellBurst(ElementBurstKind.VINE_SNARE, x, y, 0f, 188f, ElementType.MOC.color, EmberOrange, 0.84f)
                spawnSpellBurst(ElementBurstKind.FIRE_JET, x - 20f, y, aimAngle, 192f, EmberOrange, EmberGold, 0.72f)
            }
            "Suối Lửa" -> {
                spawnSpellBurst(ElementBurstKind.LAVA_PILLAR, x, y + 8f, 0f, 198f, EmberOrange, EmberGold, 0.86f)
                spawnSpellBurst(ElementBurstKind.WATER_WAVE, x, y, aimAngle, 188f, StormCyan, IceWhite, 0.78f)
                spawnSpellBurst(ElementBurstKind.STEAM_BILLOW, x, y, 0f, 185f, IceWhite, EmberOrange, 0.82f)
            }
            else -> {
                if (ElementType.HOA in elements) spawnSpellBurst(ElementBurstKind.FIRE_JET, x, y, aimAngle, 150f, EmberOrange, EmberGold, 0.62f)
                if (ElementType.THUY in elements) spawnSpellBurst(ElementBurstKind.WATER_WAVE, x, y, aimAngle, 150f, StormCyan, IceWhite, 0.64f)
                if (ElementType.KIM in elements) spawnSpellBurst(ElementBurstKind.WIND_SWIRL, x, y, aimAngle, 150f, ElementType.KIM.color, IceWhite, 0.60f)
                if (ElementType.MOC in elements) spawnSpellBurst(ElementBurstKind.VINE_SNARE, x, y, 0f, 145f, ElementType.MOC.color, JadeEnergy, 0.68f)
                if (ElementType.THO in elements) spawnSpellBurst(ElementBurstKind.EARTH_SPIKES, x, y, 0f, 155f, ElementType.THO.color, EmberGold, 0.70f)
            }
        }
    }

    private fun updateElementZones(dt: Float) {
        val iter = activeElementZones.iterator()
        while (iter.hasNext()) {
            val z = iter.next()
            z.life -= dt
            z.tickTimer -= dt
            if (z.tickTimer <= 0f) {
                z.tickTimer = 0.5f
                activeEnemies.forEach { e ->
                    if (e.hp > 0f && hypot(e.x - z.x, e.y - z.y) <= z.radius + e.radius) {
                        val isHoaBoiRe = ElementType.HOA in z.elements && e.rootBindTimer > 0f
                        val dmg = z.dotDamage * (if (isHoaBoiRe) ElementSystem.HOA_BOI_RE_FIRE_MULT else 1f)
                        e.hp = (e.hp - dmg).coerceAtLeast(0f)
                        e.hitFlashTimer = 0.06f
                        if (z.slowSec > 0f) e.slowTimer = maxOf(e.slowTimer, z.slowSec)
                        if (z.rootSec > 0f && e.kind != EnemyKind.BOSS) e.rootTimer = maxOf(e.rootTimer, z.rootSec)
                        spawnDamageNumber(e.x + (Random.nextFloat() - 0.5f) * 20f, e.y - e.radius, "${dmg.toInt()}", if (isHoaBoiRe) EmberGold else z.color, isHoaBoiRe)
                        if (isHoaBoiRe && e.hp > 0f) {
                            triggerHoaBoiRe(e)
                        }
                    }
                }
            }
            if (z.life <= 0f) iter.remove()
        }
    }

    private fun updateTornadoes(dt: Float) {
        val expiredIds = mutableSetOf<Int>()
        for (t in activeTornadoes.toList()) {
            t.age += dt
            t.life -= dt
            if (t.life <= 0f) {
                burstParticles(t.x, t.y, 14, t.absorbedElement?.color ?: Color(0xFF4EFFD6), 190f)
                expiredIds.add(t.id)
                continue
            }

            // Straight-line travel clamped cleanly inside the world boundary
            val nextX = t.x + t.vx * dt
            val nextY = t.y + t.vy * dt
            if (nextX <= 85f || nextX >= worldWidth - 85f || nextY <= 95f || nextY >= worldHeight - 85f) {
                t.x = nextX.coerceIn(85f, worldWidth - 85f)
                t.y = nextY.coerceIn(95f, worldHeight - 85f)
            } else {
                t.x = nextX
                t.y = nextY
            }

            // Smoothly enlarge visual height & width when transformed into elemental tornadoes
            val targetScale = when {
                t.isMeteorSwirl -> 1.50f
                t.isFireSwirl -> 1.48f
                t.isWaterSwirl -> 1.38f
                t.isLightningSwirl -> 1.34f
                else -> 1.0f
            }
            t.visualScale += (targetScale - t.visualScale) * (dt * 4.5f).coerceIn(0f, 1f)

            // Evolve wind tornado upon sweeping over active elemental zones, rain, or projectiles
            if (!isTornadoEvolved(t)) {
                val touchedFireZone = activeElementZones.any { z ->
                    ElementType.HOA in z.elements && hypot(z.x - t.x, z.y - t.y) <= z.radius + t.radius * 0.72f
                }
                val touchedFireProj = activeProjectiles.any { p ->
                    p.active && p.element == ElementType.HOA && hypot(p.x - t.x, p.y - t.y) <= p.radius + t.radius * 0.8f
                }
                val touchedWaterZone = activeElementZones.any { z ->
                    ElementType.THUY in z.elements && hypot(z.x - t.x, z.y - t.y) <= z.radius + t.radius * 0.72f
                }
                val touchedWaterProj = activeProjectiles.any { p ->
                    p.active && p.element == ElementType.THUY && hypot(p.x - t.x, p.y - t.y) <= p.radius + t.radius * 0.8f
                }
                val touchedRainZone = activeRainZones.any { rz ->
                    rz.launchPhase <= 0f && hypot(rz.x - t.x, rz.y - t.y) <= rz.radius + t.radius * 0.78f
                }
                val touchedLoiZone = activeElementZones.any { z ->
                    ElementType.LOI in z.elements && hypot(z.x - t.x, z.y - t.y) <= z.radius + t.radius * 0.72f
                }
                val touchedLoiProj = activeProjectiles.any { p ->
                    p.active && p.element == ElementType.LOI && hypot(p.x - t.x, p.y - t.y) <= p.radius + t.radius * 0.8f
                }
                val touchedThoZone = activeElementZones.any { z ->
                    ElementType.THO in z.elements && hypot(z.x - t.x, z.y - t.y) <= z.radius + t.radius * 0.72f
                }
                val touchedThoProj = activeProjectiles.any { p ->
                    p.active && p.element == ElementType.THO && hypot(p.x - t.x, p.y - t.y) <= p.radius + t.radius * 0.8f
                }
                when {
                    touchedFireZone || touchedFireProj -> igniteTornado(t)
                    touchedWaterZone || touchedWaterProj || touchedRainZone -> waterizeTornado(t)
                    touchedLoiZone || touchedLoiProj -> electrifyTornado(t)
                    touchedThoZone || touchedThoProj -> meteorizeTornado(t)
                }
            }

            // Continuous inward suction + swirling orbital drag
            for (e in activeEnemies) {
                if (e.hp <= 0f) continue
                val dx = t.x - e.x
                val dy = t.y - e.y
                val dist = hypot(dx, dy)
                if (dist <= t.pullRadius + e.radius) {
                    // Absorb first non-KIM element from marked enemies inside the vortex
                    if (!isTornadoEvolved(t) && t.absorbedElement == null) {
                        val otherElem = e.marks.firstOrNull { it != ElementType.KIM }
                        when (otherElem) {
                            ElementType.HOA -> igniteTornado(t)
                            ElementType.THUY -> waterizeTornado(t)
                            ElementType.LOI -> electrifyTornado(t)
                            ElementType.THO -> meteorizeTornado(t)
                            null -> Unit
                            else -> {
                                t.absorbedElement = otherElem
                                spawnDamageNumber(t.x, t.y - 96f, "HẤP THỤ ${otherElem.shortName}!", otherElem.color, true)
                            }
                        }
                    }

                    val inv = 1f / dist.coerceAtLeast(1f)
                    val nx = dx * inv
                    val ny = dy * inv
                    // Tangent vector for swirling vortex spin around the funnel center
                    val tx = -ny
                    val ty = nx

                    val pullWeight = (1f - (dist / (t.pullRadius + e.radius)).coerceIn(0f, 1f)) * 0.65f + 0.35f
                    val resist = when {
                        e.kind == EnemyKind.BOSS -> 0.22f
                        e.isElite -> 0.56f
                        else -> 1.0f
                    }
                    val pullBoost = if (t.isWaterSwirl) 1.24f else 1.0f
                    val pullSpeed = 325f * pullWeight * resist * pullBoost
                    val swirlSpeed = (if (t.isWaterSwirl) 195f else 165f) * pullWeight * resist
                    // Also carry pulled enemies along with the moving funnel
                    val carryFactor = (if (dist < t.radius + e.radius) 0.88f else 0.32f) * resist

                    e.x = (e.x + (nx * pullSpeed + tx * swirlSpeed + t.vx * carryFactor) * dt)
                        .coerceIn(70f, worldWidth - 70f)
                    e.y = (e.y + (ny * pullSpeed + ty * swirlSpeed + t.vy * carryFactor) * dt)
                        .coerceIn(80f, worldHeight - 70f)

                    if (t.isWaterSwirl) {
                        e.slowTimer = maxOf(e.slowTimer, 1.8f)
                    }
                }
            }

            // Signature ongoing elemental effects for Lightning / Meteor / Water tornadoes
            t.extraEffectTimer -= dt
            if (t.extraEffectTimer <= 0f) {
                when {
                    t.isLightningSwirl -> {
                        t.extraEffectTimer = 0.34f
                        val ang = Random.nextFloat() * (Math.PI * 2f).toFloat()
                        val rx = t.x + cos(ang) * (t.radius * 0.9f)
                        val ry = t.y + sin(ang) * (t.radius * 0.5f)
                        spawnLightning(t.x, t.y - 190f * t.visualScale, rx, ry, ElementType.LOI.color, 0.20f, 3.8f)
                        val nearby = activeEnemies.filter { it.hp > 0f && hypot(it.x - t.x, it.y - t.y) <= t.pullRadius + it.radius }
                        nearby.take(3).forEach { target ->
                            val arcDmg = t.tickDamage * 0.75f
                            spawnLightning(t.x, t.y - 75f * t.visualScale, target.x, target.y - target.radius * 0.4f, Color(0xFF67E8F9), 0.16f, 3.0f)
                            target.hp = (target.hp - arcDmg).coerceAtLeast(0f)
                            target.hitFlashTimer = 0.08f
                            if (target.kind != EnemyKind.BOSS) {
                                target.stunTimer = maxOf(target.stunTimer, 0.22f)
                            }
                            spawnDamageNumber(target.x, target.y - target.radius - 18f, "${arcDmg.toInt()}", Color(0xFFD8B4FE), false)
                        }
                    }
                    t.isMeteorSwirl -> {
                        t.extraEffectTimer = 0.58f
                        val ang = Random.nextFloat() * (Math.PI * 2f).toFloat()
                        val r = 25f + Random.nextFloat() * (t.radius * 0.85f)
                        val mx = (t.x + cos(ang) * r).coerceIn(85f, worldWidth - 85f)
                        val my = (t.y + sin(ang) * r * 0.72f).coerceIn(95f, worldHeight - 85f)
                        val impactR = 92f
                        spawnSpellBurst(ElementBurstKind.METEOR_IMPACT, mx, my, 0f, impactR, ElementType.THO.color, EmberOrange, 0.42f)
                        spawnImpactRing(mx, my, impactR, EmberOrange, 0.30f, withSpikes = true)
                        burstParticles(mx, my, 10, EmberGold, 190f)
                        shakeIntensity = maxOf(shakeIntensity, 4.0f)
                        val meteorDmg = t.tickDamage * 1.45f
                        for (e in activeEnemies) {
                            if (e.hp > 0f && hypot(e.x - mx, e.y - my) <= impactR + e.radius) {
                                e.earthSlowTimer = maxOf(e.earthSlowTimer, 1.5f)
                                e.slowTimer = maxOf(e.slowTimer, 1.5f)
                                e.hp = (e.hp - meteorDmg).coerceAtLeast(0f)
                                e.hitFlashTimer = 0.10f
                                if (e.hp > 0f && e.kind != EnemyKind.BOSS) {
                                    e.airVelY = maxOf(e.airVelY, 170f)
                                    e.airHeight = maxOf(e.airHeight, 2f)
                                }
                                spawnDamageNumber(e.x, e.y - e.radius - 20f, "${meteorDmg.toInt()}", EmberOrange, true)
                            }
                        }
                    }
                    t.isWaterSwirl -> {
                        t.extraEffectTimer = 0.28f
                        spawnImpactRing(t.x, t.y, t.radius * 1.18f, Color(0xFF7CEEFF), 0.32f, withSpikes = false)
                        burstParticles(t.x, t.y - 12f, 8, Color(0xFFB3E5FC), 165f)
                    }
                    else -> t.extraEffectTimer = 0.4f
                }
            }

            // Periodic multi-hit wind damage + Element Mark (no hitstop spam or knockback out of funnel)
            t.tickTimer -= dt
            if (t.tickTimer <= 0f) {
                t.tickTimer = 0.22f
                val dmgColor = when {
                    t.isFireSwirl -> EmberGold
                    t.isWaterSwirl -> Color(0xFF7CEEFF)
                    t.isLightningSwirl -> Color(0xFFD8B4FE)
                    t.isMeteorSwirl -> EmberOrange
                    else -> t.absorbedElement?.color ?: Color(0xFF3EF2E8)
                }
                for (e in activeEnemies) {
                    if (e.hp <= 0f) continue
                    val dist = hypot(e.x - t.x, e.y - t.y)
                    if (dist <= t.radius + e.radius + 14f) {
                        val dmg = t.tickDamage * (0.92f + Random.nextFloat() * 0.16f)
                        e.hp = (e.hp - dmg).coerceAtLeast(0f)
                        e.hitFlashTimer = 0.08f
                        player = player.copy(comboCount = player.comboCount + 1, comboResetTimer = 3.0f)
                        spawnDamageNumber(
                            e.x + (Random.nextFloat() - 0.5f) * 26f,
                            e.y - e.radius - 14f,
                            "${dmg.toInt()}",
                            dmgColor,
                            false
                        )
                        if (e.hp > 0f) {
                            applyElementMark(e, ElementType.KIM)
                            t.absorbedElement?.let { absElem ->
                                if (e.hp > 0f && absElem != ElementType.KIM) {
                                    applyElementMark(e, absElem)
                                }
                            }
                        }
                    }
                }
            }

            // Trailing swirling dust puffs and glowing elemental motes
            t.dustTimer -= dt
            if (t.dustTimer <= 0f) {
                t.dustTimer = if (isTornadoEvolved(t)) 0.045f else 0.07f
                val dustCol = when {
                    t.isFireSwirl -> when (Random.nextInt(3)) {
                        0 -> Color(0xFFFFF09A)
                        1 -> EmberGold
                        else -> Color(0xFFFF4200)
                    }
                    t.isWaterSwirl -> when (Random.nextInt(3)) {
                        0 -> Color(0xFFE0F7FF)
                        1 -> Color(0xFF38BDF8)
                        else -> Color(0xFF0284C7)
                    }
                    t.isLightningSwirl -> when (Random.nextInt(3)) {
                        0 -> Color(0xFFF3E8FF)
                        1 -> ElementType.LOI.color
                        else -> Color(0xFF67E8F9)
                    }
                    t.isMeteorSwirl -> when (Random.nextInt(3)) {
                        0 -> EmberGold
                        1 -> EmberOrange
                        else -> Color(0xFF9A6A3A)
                    }
                    else -> if (Random.nextBoolean()) Color(0xFFAA8B73) else (t.absorbedElement?.color ?: Color(0xFF4EFFD6))
                }
                burstParticles(
                    t.x + (Random.nextFloat() - 0.5f) * (60f * t.visualScale),
                    t.y + 8f + (Random.nextFloat() - 0.5f) * 18f,
                    if (isTornadoEvolved(t)) 3 else 2,
                    dustCol,
                    if (isTornadoEvolved(t)) 145f else 90f
                )
            }
        }
        if (expiredIds.isNotEmpty()) {
            activeTornadoes.removeAll { it.id in expiredIds }
        }
    }

    private fun updateEnemies(dt: Float) {
        val iter = activeEnemies.iterator()
        while (iter.hasNext()) {
            val e = iter.next()
            if (e.hp <= 0f) {
                handleEnemyKilled(e)
                iter.remove()
                continue
            }

            // Skip distant regular enemies for crisp 60 FPS on the 10x map
            val dx = player.x - e.x; val dy = player.y - e.y
            val dist = hypot(dx, dy).coerceAtLeast(1f)
            val isImportant = e.kind == EnemyKind.BOSS || e.isElite
            if (!isImportant && dist > 1700f) continue

            e.animTime += dt * 4.5f
            e.hitFlashTimer = (e.hitFlashTimer - dt).coerceAtLeast(0f)
            e.rootTimer = (e.rootTimer - dt).coerceAtLeast(0f)
            e.rootBindTimer = (e.rootBindTimer - dt).coerceAtLeast(0f)
            e.slowTimer = (e.slowTimer - dt).coerceAtLeast(0f)
            e.earthSlowTimer = (e.earthSlowTimer - dt).coerceAtLeast(0f)
            e.blindTimer = (e.blindTimer - dt).coerceAtLeast(0f)
            e.freezeTimer = (e.freezeTimer - dt).coerceAtLeast(0f)

            // Độc từ "Rễ Trói": 5% máu tối đa / giây trong 5s
            if (e.poisonDotTimer > 0f) {
                e.poisonDotTimer = (e.poisonDotTimer - dt).coerceAtLeast(0f)
                e.poisonTickTimer -= dt
                if (e.poisonTickTimer <= 0f) {
                    e.poisonTickTimer = 1.0f
                    val poisonDmg = (e.maxHp * SkillSystem.MOC_POISON_MAX_HP_PCT_PER_SEC).coerceAtLeast(5f)
                    e.hp = (e.hp - poisonDmg).coerceAtLeast(0f)
                    spawnDamageNumber(e.x + (Random.nextFloat() - 0.5f) * 18f, e.y - e.radius - 6f, "${poisonDmg.toInt()} ĐỘC", ElementType.MOC.color, false)
                    burstParticles(e.x, e.y, 4, ElementType.MOC.color, 90f)
                }
            }

            // "Đốt Cháy Lan" từ Hỏa Bồi Rễ: 5% ATK / giây trong 3s
            if (e.burningSpreadTimer > 0f) {
                e.burningSpreadTimer = (e.burningSpreadTimer - dt).coerceAtLeast(0f)
                e.burningSpreadTickTimer -= dt
                if (e.burningSpreadTickTimer <= 0f) {
                    e.burningSpreadTickTimer = 1.0f
                    val burnDmg = (currentStats.attack * ElementSystem.HOA_BOI_RE_BURN_ATK_PCT).coerceAtLeast(4f)
                    e.hp = (e.hp - burnDmg).coerceAtLeast(0f)
                    spawnDamageNumber(e.x + (Random.nextFloat() - 0.5f) * 18f, e.y - e.radius - 18f, "${burnDmg.toInt()} CHÁY", EmberOrange, false)
                    burstParticles(e.x, e.y, 5, EmberOrange, 115f)
                }
            }

            if (e.hp <= 0f) {
                handleEnemyKilled(e)
                iter.remove()
                continue
            }

            if (e.airHeight > 0f || e.airVelY > 0f) {
                e.airHeight += e.airVelY * dt
                e.airVelY -= 1280f * dt
                if (e.airHeight <= 0f) {
                    e.airHeight = 0f
                    e.airVelY = 0f
                    burstParticles(e.x, e.y + 10f, 5, Color(0xFFAA8B73), 90f)
                }
            }
            if (e.markTimer > 0f) {
                e.markTimer = (e.markTimer - dt).coerceAtLeast(0f)
                if (e.markTimer <= 0f) e.marks.clear()
            }
            if (e.loiDanTimer > 0f) {
                e.loiDanTimer = (e.loiDanTimer - dt).coerceAtLeast(0f)
                if (e.loiDanTimer <= 0f) e.loiDanGroupId = 0
            }
            if (e.chainTimer > 0f) {
                e.chainTimer -= dt
                if (e.chainTimer <= 0f) e.chainElements.clear()
            }

            if (e.freezeTimer > 0f && !isImportant) continue
            val moveMult = when {
                e.freezeTimer > 0f -> 0f
                e.airHeight > 4f -> 0f
                e.rootTimer > 0f || e.rootBindTimer > 0f -> 0f
                e.earthSlowTimer > 0f -> 0.50f
                e.slowTimer > 0f -> 0.45f
                else -> 1f
            }

            if (isImportant) {
                bossAI.updateBoss(
                    boss = e, player = player, dt = dt * moveMult.coerceAtLeast(0.2f),
                    worldWidth = worldWidth, worldHeight = worldHeight,
                    onSpawnProjectile = { x, y, vx, vy, r, dmg, life, color ->
                        if (e.blindTimer <= 0f) spawnProjectile(false, x, y, vx, vy, r, dmg, life, color, false, false, 0f, 0f, 0f, 0f, null)
                    },
                    onSpawnTelegraph = { if (e.blindTimer <= 0f) activeTelegraphs.add(it) },
                    onBurstParticles = { x, y, cnt, color, speed -> burstParticles(x, y, cnt, color, speed) },
                    onPhaseChange = { newPhase ->
                        showBanner("${e.name.uppercase()} — PHASE $newPhase!", 2.2f)
                        spawnImpactRing(e.x, e.y, 225f, CrimsonHp, 0.54f, true, true)
                        spawnGroundCrack(e.x, e.y + 10f, 190f, CrimsonHp, 3.6f)
                        spawnLightning(e.x - 42f, e.y - 430f, e.x, e.y, CrimsonHp, 0.32f, 6.2f)
                        spawnLightning(e.x + 54f, e.y - 420f, e.x + 12f, e.y, IceWhite, 0.28f, 4.8f)
                        triggerImpactFrame(0.065f)
                        triggerScreenFlash(CrimsonHp, 0.52f)
                        triggerSpeedlines(0.85f)
                        triggerCutIn("${e.name.uppercase()}!", "CUỒNG NỘ • PHASE $newPhase", CrimsonHp, 0.82f)
                        shakeIntensity = 11f
                    }
                )
            } else {
                if (e.stunTimer > 0f) { e.stunTimer -= dt; continue }
                if (dist > 450f) {
                    val hdx = e.homeX - e.x; val hdy = e.homeY - e.y
                    val hDist = hypot(hdx, hdy)
                    if (hDist > 130f) {
                        e.x += (hdx / hDist) * e.moveSpeed * 0.55f * moveMult * dt
                        e.y += (hdy / hDist) * e.moveSpeed * 0.55f * moveMult * dt
                        e.facingX = if (hdx >= 0f) 1f else -1f
                    }
                    continue
                }
                // Non-boss enemies attack nearest Mộc summon if closer than the player
                val nearSummon = if (activeMocSummons.isNotEmpty()) {
                    activeMocSummons
                        .filter { it.active && it.hp > 0f }
                        .minByOrNull { hypot(it.x - e.x, it.y - e.y) }
                        ?.takeIf { hypot(it.x - e.x, it.y - e.y) < dist * 0.85f && hypot(it.x - e.x, it.y - e.y) < 320f }
                } else null

                if (nearSummon != null) {
                    val sdx = nearSummon.x - e.x
                    val sdy = nearSummon.y - e.y
                    val sDist = hypot(sdx, sdy).coerceAtLeast(1f)
                    e.facingX = if (sdx >= 0f) 1f else -1f
                    if (sDist > e.radius + nearSummon.radius + 10f) {
                        e.x += (sdx / sDist) * e.moveSpeed * moveMult * dt
                        e.y += (sdy / sDist) * e.moveSpeed * moveMult * dt
                    } else {
                        e.attackCooldown -= dt
                        if (e.attackCooldown <= 0f && e.blindTimer <= 0f) {
                            nearSummon.hp = (nearSummon.hp - e.damage * 0.85f).coerceAtLeast(0f)
                            nearSummon.hitFlashTimer = 0.16f
                            burstParticles(nearSummon.x, nearSummon.y, 4, ElementType.MOC.color, 110f)
                            e.attackCooldown = 1.15f
                        }
                    }
                } else {
                    e.facingX = if (dx >= 0f) 1f else -1f
                    if (dist > e.radius + player.radius + 14f) {
                        e.x += (dx / dist) * e.moveSpeed * moveMult * dt
                        e.y += (dy / dist) * e.moveSpeed * moveMult * dt
                    } else {
                        e.attackCooldown -= dt
                        if (e.attackCooldown <= 0f && e.blindTimer <= 0f) {
                            damagePlayer(e.damage)
                            e.attackCooldown = 1.15f
                        }
                    }
                }
                e.x = e.x.coerceIn(70f, worldWidth - 70f)
                e.y = e.y.coerceIn(80f, worldHeight - 70f)
            }
        }
    }

    private fun handleEnemyKilled(e: EnemyEntity) {
        burstParticles(e.x, e.y, if (e.kind == EnemyKind.BOSS) 42 else 14, EmberGold, 250f)
        val mats = mutableMapOf<MaterialType, Int>()
        var banner: String? = null
        val triggerId = e.triggerId
        if (triggerId != null) {
            activeTriggerIds.remove(triggerId)
            val def = currentWorld.ambushTriggers.find { it.id == triggerId }
            if (def != null) {
                triggerCooldowns[triggerId] = if (def.kind == TriggerKind.BOSS) 55f else 38f
                mats.putAll(def.materialDrops)
                banner = if (def.kind == TriggerKind.BOSS) "ĐÃ HẠ ĐẠI BOSS ${def.name.uppercase()}! (+${def.goldReward} VÀNG)"
                else "ĐÃ HẠ TINH ANH ${def.name.uppercase()}!"
                showBanner(banner, 2.8f)
            }
        } else {
            if (Random.nextFloat() < 0.52f) mats[MaterialType.IRON_SHARD] = 1
            if (e.bossTheme == BossTheme.EMBER_TEMPLE && Random.nextFloat() < 0.25f) mats[MaterialType.EMBER_HEART] = 1
            else if (e.bossTheme == BossTheme.ASTRAL_CITADEL && Random.nextFloat() < 0.22f) mats[MaterialType.ASTRAL_DUST] = 1
            else if (Random.nextFloat() < 0.22f) mats[MaterialType.STORM_CORE] = 1
        }
        spawnDamageNumber(e.x, e.y - 22f, "+${e.xpReward} XP", StormCyan, false)
        onKillReward?.invoke(KillRewardEvent(e.xpReward, e.goldReward, mats, triggerId, banner))
    }

    private fun updateProjectiles(dt: Float) {
        val iter = activeProjectiles.iterator()
        while (iter.hasNext()) {
            val p = iter.next()
            p.x += p.vx * dt; p.y += p.vy * dt; p.life -= dt
            var remove = p.life <= 0f || p.x < 10f || p.x > worldWidth - 10f || p.y < 10f || p.y > worldHeight - 10f
            if (!remove) {
                if (p.fromPlayer) {
                    for (enemy in activeEnemies) {
                        if (enemy.hp <= 0f || enemy.id in p.hitIds) continue
                        if (hypot(enemy.x - p.x, enemy.y - p.y) <= enemy.radius + p.radius) {
                            if (p.isRootSnare) {
                                enemy.rootBindTimer = maxOf(enemy.rootBindTimer, p.rootBindSec)
                                enemy.poisonDotTimer = maxOf(enemy.poisonDotTimer, p.poisonDurationSec)
                                if (enemy.poisonTickTimer <= 0f) enemy.poisonTickTimer = 1.0f
                                spawnSpellBurst(ElementBurstKind.VINE_SNARE, enemy.x, enemy.y, 0f, enemy.radius + 64f, ElementType.MOC.color, JadeEnergy, 0.72f)
                                spawnImpactRing(enemy.x, enemy.y, enemy.radius + 52f, ElementType.MOC.color, 0.34f, withSpikes = true)
                                spawnDamageNumber(enemy.x, enemy.y - enemy.radius - 26f, "BỊ TRÓI BỞI RỄ!", ElementType.MOC.color, true)
                                shakeIntensity = maxOf(shakeIntensity, 5.2f)
                            }
                            if (p.slowSec > 0f) enemy.slowTimer = maxOf(enemy.slowTimer, p.slowSec)
                            if (p.blindSec > 0f) enemy.blindTimer = maxOf(enemy.blindTimer, p.blindSec)
                            damageEnemy(enemy, p.damage, p.color, p.knockback, p.stunSec, p.element)
                            p.hitIds.add(enemy.id)
                            if (!p.pierce) { remove = true; break }
                        }
                    }
                } else {
                    if (hypot(player.x - p.x, player.y - p.y) <= player.radius + p.radius) {
                        damagePlayer(p.damage); remove = true
                    }
                }
            }
            if (remove) { p.active = false; p.hitIds.clear(); iter.remove(); projectilePool.release(p) }
        }
    }

    private fun updateTelegraphs(dt: Float) {
        val iter = activeTelegraphs.iterator()
        while (iter.hasNext()) {
            val t = iter.next(); t.elapsed += dt
            if (!t.triggered && t.elapsed >= t.duration) {
                t.triggered = true
                shakeIntensity = maxOf(shakeIntensity, 7.5f)
                when (t.shape) {
                    TelegraphShape.CIRCLE -> {
                        burstParticles(t.x, t.y, 20, t.color, 220f)
                        spawnImpactRing(t.x, t.y, t.radius * 1.15f, t.color, 0.36f, withSpikes = true)
                        spawnGroundCrack(t.x, t.y, t.radius * 0.85f, t.color, 2.2f)
                        spawnLightning(t.x, t.y - 310f, t.x, t.y, t.color, 0.22f, 4.5f)
                        if (hypot(player.x - t.x, player.y - t.y) <= t.radius + player.radius * 0.6f) damagePlayer(t.damage)
                    }
                    TelegraphShape.RING -> {
                        burstParticles(t.x, t.y, 26, t.color, 290f)
                        spawnImpactRing(t.x, t.y, t.radius * 1.05f, t.color, 0.40f, withSpikes = true, isDarkFlame = true)
                        spawnGroundCrack(t.x, t.y, t.radius * 0.72f, t.color, 2.4f)
                        if (hypot(player.x - t.x, player.y - t.y) in t.innerRadius..t.radius) damagePlayer(t.damage)
                    }
                    TelegraphShape.LINE -> {
                        val d = distPointToSegment(player.x, player.y, t.x, t.y, t.endX, t.endY)
                        burstParticles((t.x + t.endX) / 2f, (t.y + t.endY) / 2f, 18, t.color, 200f)
                        spawnLightning(t.x, t.y, t.endX, t.endY, t.color, 0.24f, 5.2f)
                        if (d <= t.radius * 0.65f + player.radius * 0.5f) damagePlayer(t.damage)
                    }
                }
            }
            if (t.elapsed >= t.duration + 0.25f) iter.remove()
        }
    }

    private fun applyAreaDamage(
        cx: Float, cy: Float, radius: Float, baseDamage: Float,
        knockback: Float, color: Color, extraLifeSteal: Float,
        element: ElementType?, rootSec: Float = 0f, slowSec: Float = 0f, blindSec: Float = 0f
    ) {
        var totalDealt = 0f
        for (enemy in activeEnemies) {
            if (enemy.hp <= 0f) continue
            if (hypot(enemy.x - cx, enemy.y - cy) <= radius + enemy.radius) {
                if (rootSec > 0f && enemy.kind != EnemyKind.BOSS) enemy.rootTimer = maxOf(enemy.rootTimer, rootSec)
                if (slowSec > 0f) enemy.slowTimer = maxOf(enemy.slowTimer, slowSec)
                if (blindSec > 0f) enemy.blindTimer = maxOf(enemy.blindTimer, blindSec)
                totalDealt += damageEnemy(enemy, baseDamage, color, knockback, 0f, element)
            }
        }
        val stealPct = extraLifeSteal + currentStats.lifeSteal
        if (totalDealt > 0f && stealPct > 0f) {
            val heal = totalDealt * stealPct
            player = player.copy(hp = (player.hp + heal).coerceAtMost(player.maxHp))
            spawnDamageNumber(player.x, player.y - 36f, "+${heal.toInt()}", JadeEnergy, false)
        }
    }

    private fun damageEnemy(
        enemy: EnemyEntity, baseDamage: Float, color: Color,
        knockback: Float, stunSec: Float, element: ElementType?
    ): Float {
        val isHoaBoiRe = element == ElementType.HOA && enemy.rootBindTimer > 0f
        val effectiveBase = baseDamage * (if (isHoaBoiRe) ElementSystem.HOA_BOI_RE_FIRE_MULT else 1f)
        val isCrit = Random.nextFloat() < currentStats.critChance
        val finalDmg = effectiveBase * (if (isCrit) 1.75f else 1f) * (0.94f + Random.nextFloat() * 0.12f)
        enemy.hp = (enemy.hp - finalDmg).coerceAtLeast(0f)
        enemy.hitFlashTimer = 0.11f
        if (stunSec > 0f) enemy.stunTimer = maxOf(enemy.stunTimer, if (enemy.kind == EnemyKind.BOSS) stunSec * 0.45f else stunSec)

        val kbFactor = if (enemy.kind == EnemyKind.BOSS || enemy.isElite) 0.15f else 1f
        val dir = Vec2(enemy.x - player.x, enemy.y - player.y).normalized()
        enemy.x = (enemy.x + dir.x * knockback * kbFactor).coerceIn(70f, worldWidth - 70f)
        enemy.y = (enemy.y + dir.y * knockback * kbFactor).coerceIn(80f, worldHeight - 70f)

        player = player.copy(comboCount = player.comboCount + 1, comboResetTimer = 3.0f)
        burstParticles(enemy.x, enemy.y, if (isCrit) 10 else 6, if (isCrit || isHoaBoiRe) EmberGold else color, 175f)
        if (isCrit) {
            spawnImpactRing(enemy.x, enemy.y, 92f, EmberGold, 0.30f, withSpikes = true)
            spawnFlashLine(enemy.x, enemy.y, (Random.nextFloat() - 0.5f) * 1.6f, 195f, EmberGold, 0.16f)
            triggerSpeedlines(0.28f)
            triggerHitstop(0.018f)
            if (player.comboCount >= 8) {
                spawnLightning(enemy.x, enemy.y - 160f, enemy.x, enemy.y, EmberGold, 0.16f, 3.6f)
            }
        }
        spawnDamageNumber(
            enemy.x + (Random.nextFloat() - 0.5f) * 26f,
            enemy.y - enemy.radius - 10f,
            if (isCrit || isHoaBoiRe) "${finalDmg.toInt()}!" else "${finalDmg.toInt()}",
            if (isCrit || isHoaBoiRe) EmberGold else Color.White,
            isCrit || isHoaBoiRe
        )

        if (isHoaBoiRe && enemy.hp > 0f) {
            triggerHoaBoiRe(enemy)
        }

        if (element != null && enemy.hp > 0f) {
            applyElementMark(enemy, element)
        }
        propagateLoiDanDamage(enemy, finalDmg)
        return finalDmg
    }

    private fun damagePlayer(rawDamage: Float) {
        if (player.invulnTimer > 0f || phase == GamePhase.DEFEAT) return
        val effectiveDefense = currentStats.defense * (1f + player.hoaThanArmorBonus)
        val mitigated = (rawDamage * (100f / (100f + effectiveDefense))).coerceAtLeast(4f)
        var remaining = mitigated; var shield = player.shield
        if (shield > 0f) { val abs = minOf(shield, remaining); shield -= abs; remaining -= abs }
        val newHp = (player.hp - remaining).coerceAtLeast(0f)
        player = player.copy(hp = newHp, shield = shield, hitFlashTimer = 0.22f, invulnTimer = 0.42f)
        shakeIntensity = maxOf(shakeIntensity, 8f)
        burstParticles(player.x, player.y, 10, CrimsonHp, 190f)
        spawnDamageNumber(player.x, player.y - 36f, "-${mitigated.toInt()}", CrimsonHp, false)
        if (newHp <= 0f) {
            stopFireBreath(applyCooldown = false)
            stopWindSphere(applyCooldown = false)
            stopWaterSkill(applyCooldown = false)
            stopMocSkill()
            stopKimSkill()
            stopLoiSkill()
            exitHoaThan(applyCooldown = false)
            phase = GamePhase.DEFEAT
            showBanner("BẠN ĐÃ NGÃ GỤC", 3f)
        }
    }

    private fun spawnProjectile(
        fromPlayer: Boolean, x: Float, y: Float, vx: Float, vy: Float,
        radius: Float, damage: Float, life: Float, color: Color,
        pierce: Boolean, isCrescent: Boolean, stunSec: Float,
        knockback: Float, slowSec: Float, blindSec: Float, element: ElementType?
    ) {
        val p = projectilePool.obtain()
        p.active = true; p.fromPlayer = fromPlayer
        p.x = x; p.y = y; p.vx = vx; p.vy = vy
        p.radius = radius; p.damage = damage; p.life = life
        p.color = color; p.pierce = pierce; p.hitIds.clear()
        p.isCrescent = isCrescent; p.stunSec = stunSec
        p.knockback = knockback; p.slowSec = slowSec; p.blindSec = blindSec
        p.element = element
        p.isRootSnare = false
        p.rootBindSec = 0f
        p.poisonDurationSec = 0f
        activeProjectiles.add(p)
    }

    private fun burstParticles(x: Float, y: Float, count: Int, color: Color, speed: Float) {
        if (activeParticles.size > 180) return
        repeat(count) {
            val pt = particlePool.obtain()
            val a = Random.nextFloat() * (Math.PI * 2f).toFloat()
            val sp = (0.35f + Random.nextFloat() * 0.65f) * speed
            pt.active = true; pt.x = x; pt.y = y; pt.vx = cos(a) * sp; pt.vy = sin(a) * sp
            pt.size = 4f + Random.nextFloat() * 5f; pt.maxLife = 0.25f + Random.nextFloat() * 0.3f
            pt.life = pt.maxLife; pt.color = color; activeParticles.add(pt)
        }
    }

    private fun spawnDamageNumber(x: Float, y: Float, text: String, color: Color, isCrit: Boolean) {
        if (activeDamageNumbers.size > 48) return
        val dn = damagePool.obtain()
        dn.active = true; dn.x = x; dn.y = y; dn.vy = if (isCrit) -85f else -58f
        dn.text = text; dn.color = color; dn.isCrit = isCrit; dn.maxLife = 0.85f; dn.life = dn.maxLife
        activeDamageNumbers.add(dn)
    }

    private fun updateSlashes(dt: Float) {
        val iter = activeSlashes.iterator()
        while (iter.hasNext()) { val s = iter.next(); s.life -= dt; if (s.life <= 0f) iter.remove() }
    }

    private fun updateImpactRings(dt: Float) {
        val iter = activeImpactRings.iterator()
        while (iter.hasNext()) { val r = iter.next(); r.life -= dt; if (r.life <= 0f) iter.remove() }
    }

    private fun updateLightningBolts(dt: Float) {
        val iter = activeLightningBolts.iterator()
        while (iter.hasNext()) { val b = iter.next(); b.life -= dt; if (b.life <= 0f) iter.remove() }
    }

    private fun updateFlashLines(dt: Float) {
        val iter = activeFlashLines.iterator()
        while (iter.hasNext()) { val fl = iter.next(); fl.life -= dt; if (fl.life <= 0f) iter.remove() }
    }

    private fun updateGroundCracks(dt: Float) {
        val iter = activeGroundCracks.iterator()
        while (iter.hasNext()) { val c = iter.next(); c.life -= dt; if (c.life <= 0f) iter.remove() }
    }

    private fun updateSpellBursts(dt: Float) {
        val iter = activeSpellBursts.iterator()
        while (iter.hasNext()) { val b = iter.next(); b.life -= dt; if (b.life <= 0f) iter.remove() }
    }

    private fun updateThrustBeams(dt: Float) {
        val iter = activeThrustBeams.iterator()
        while (iter.hasNext()) { val t = iter.next(); t.life -= dt; if (t.life <= 0f) iter.remove() }
    }

    private fun updateParticles(dt: Float) {
        val iter = activeParticles.iterator()
        while (iter.hasNext()) {
            val pt = iter.next(); pt.x += pt.vx * dt; pt.y += pt.vy * dt
            pt.vx *= 0.92f; pt.vy *= 0.92f; pt.life -= dt
            if (pt.life <= 0f) { pt.active = false; iter.remove(); particlePool.release(pt) }
        }
    }

    private fun updateDamageNumbers(dt: Float) {
        val iter = activeDamageNumbers.iterator()
        while (iter.hasNext()) {
            val dn = iter.next(); dn.y += dn.vy * dt; dn.vy *= 0.93f; dn.life -= dt
            if (dn.life <= 0f) { dn.active = false; iter.remove(); damagePool.release(dn) }
        }
    }

    private fun distPointToSegment(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x2 - x1; val dy = y2 - y1; val lenSq = dx * dx + dy * dy
        if (lenSq < 0.001f) return hypot(px - x1, py - y1)
        val t = (((px - x1) * dx + (py - y1) * dy) / lenSq).coerceIn(0f, 1f)
        return hypot(px - (x1 + t * dx), py - (y1 + t * dy))
    }

    fun snapshot(): WorldRenderSnapshot {
        val focusedBoss = activeEnemies
            .filter { (it.kind == EnemyKind.BOSS || it.isElite) && hypot(it.x - player.x, it.y - player.y) < 980f }
            .minByOrNull { hypot(it.x - player.x, it.y - player.y) }
            ?.let { boss -> boss.copy(marks = boss.marks.toMutableList()) }

        val triggerStates = currentWorld.ambushTriggers.map { def ->
            TriggerRuntimeState(def, def.id in activeTriggerIds, triggerCooldowns[def.id] ?: 0f)
        }
        return WorldRenderSnapshot(
            worldWidth = worldWidth, worldHeight = worldHeight,
            worldId = currentWorld.id,
            worldIndex = currentWorld.index,
            worldName = currentWorld.name,
            worldAccentColor = currentWorld.accentColor,
            worldOverlayTint = currentWorld.overlayTint,
            roadLinks = currentWorld.roadLinks,
            prevPortal = currentWorld.prevPortal,
            nextPortal = currentWorld.nextPortal,
            nearbyPortal = findNearbyPortal(),
            cameraX = cameraX, cameraY = cameraY, cameraZoom = cameraZoom,
            regionName = "TG ${currentWorld.index}/8 • ${currentWorld.name}",
            regionSubtitle = currentWorld.subtitle,
            theme = currentWorld.theme,
            phase = phase, alertBannerText = alertBannerText, elapsedSec = elapsedSec,
            shakeIntensity = shakeIntensity,
            impactFrameTimer = impactFrameTimer,
            screenFlashAlpha = screenFlashAlpha,
            screenFlashColor = screenFlashColor,
            screenSpeedlineAlpha = screenSpeedlineAlpha,
            player = player,
            clones = activeClones.map { it.copy() },
            mocSummons = activeMocSummons.filter { it.active && it.hp > 0f }.map { s ->
                MocSummonSnapshot(
                    id = s.id, isGiant = s.isGiant, x = s.x, y = s.y,
                    facingX = s.facingX, radius = s.radius, hp = s.hp, maxHp = s.maxHp,
                    attackAnimTimer = s.attackAnimTimer, hitFlashTimer = s.hitFlashTimer,
                    animTime = s.animTime, mergePulseTimer = s.mergePulseTimer
                )
            },
            mocGreatTrees = activeMocGreatTrees.map { it.copy(boundEnemyIds = it.boundEnemyIds.toList()) },
            meteors = activeMeteors.filter { it.active }.map { m ->
                MeteorSnapshot(
                    id = m.id, targetX = m.targetX, targetY = m.targetY,
                    delayRemaining = m.delayRemaining, maxDelay = m.maxDelay, radius = m.radius
                )
            },
            playerLevel = currentProgress.level, playerXp = currentProgress.xp,
            playerXpToNext = currentProgress.xpToNextLevel, playerGold = currentProgress.gold,
            unlockedSkillSlots = currentProgress.unlockedSkillSlots,
            equippedSkillIds = currentProgress.equippedSkills.toMap(),
            enemies = activeEnemies.map { it.copy(marks = it.marks.toMutableList()) },
            focusedBoss = focusedBoss,
            savePoints = currentWorld.savePoints, unlockedSavePoints = unlockedSavePoints.toSet(),
            activeSavePointId = activeSavePointId, nearbySavePoint = findNearbySavePoint(),
            triggers = triggerStates,
            elementZones = activeElementZones.map { it.copy() },
            tornadoes = activeTornadoes.map { it.copy() },
            tsunamiWaves = activeTsunamiWaves.map { it.copy(hitIds = it.hitIds.toMutableSet()) },
            rainZones = activeRainZones.map { it.copy() },
            spellBursts = activeSpellBursts.map { it.copy() },
            projectiles = activeProjectiles.toList(), telegraphs = activeTelegraphs.map { it.copy() },
            slashes = activeSlashes.map { it.copy() },
            thrustBeams = activeThrustBeams.map { it.copy() },
            impactRings = activeImpactRings.map { it.copy() },
            lightningBolts = activeLightningBolts.map { it.copy() },
            flashLines = activeFlashLines.map { it.copy() },
            groundCracks = activeGroundCracks.map { it.copy() },
            activeCutIn = activeCutIn?.copy(),
            particles = activeParticles.toList(),
            damageNumbers = activeDamageNumbers.toList(), afterimages = activeAfterimages.map { it.copy() },
            skillCooldowns = skillSystem.cooldowns.toMap(), skillMaxCooldowns = skillSystem.maxCooldowns.toMap(),
            activeSkillNames = skillSystem.activeSkillNames.toMap(),
            equippedSupportIds = currentProgress.equippedSupports.toMap(),
            supportCooldowns = skillSystem.supportCooldowns.toMap(),
            supportMaxCooldowns = skillSystem.supportMaxCooldowns.toMap(),
            renderTick = renderTick
        )
    }
}
