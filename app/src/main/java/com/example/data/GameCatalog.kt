package com.example.data

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.CrimsonHp
import com.example.ui.theme.EmberGold
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.JadeEnergy
import com.example.ui.theme.MysticViolet
import com.example.ui.theme.StormCyan

/**
 * Kho dữ liệu 8 Thế Giới độc lập "Your Adventure" — mỗi thế giới là 1 bản đồ cực rộng (16000 x 9600):
 * - 1 map = 1 thế giới (khi chuyển thế giới sẽ tải lại toàn bộ map mới).
 * - Mỗi thế giới gồm: 4 Điểm Lưu, 12 bãi quái, 2 Tinh Anh, 1 Đại Boss, cổng tiến/lùi.
 * - Cân bằng độ trâu mới:
 *   • Boss HP = x10 máu Boss cũ (26,000 -> 68,000), công mạnh hơn.
 *   • Tinh Anh HP = x5 máu Boss cũ (13,000 -> 34,000), công mạnh hơn.
 */
object GameCatalog {

    const val WORLD_WIDTH = 16000f
    const val WORLD_HEIGHT = 9600f

    private fun buildWorld(
        index: Int,
        id: String,
        name: String,
        subtitle: String,
        theme: BossTheme,
        overlayTint: Color,
        accentColor: Color,
        recommendedLevel: Int,
        campScaleBase: Float,
        oldBossHpRef: Float,
        elite1Name: String,
        elite2Name: String,
        bossName: String,
        bossTitle: String,
        bossDamage: Float,
        eliteDamage: Float,
        bossSpeed: Float,
        eliteSpeed: Float,
        primaryMats: Map<MaterialType, Int>,
        prevInfo: Triple<String, Int, String>? = null,
        nextInfo: Triple<String, Int, String>? = null
    ): WorldDef {
        val spEntry = SavePointDef("${id}_sp_entry", "Trạm Khởi Hành", name, theme, 2200f, 7600f)
        val spWest = SavePointDef("${id}_sp_west", "Đài Canh Bắc", name, theme, 3400f, 2600f)
        val spMid = SavePointDef("${id}_sp_mid", "Miếu Trung Tâm", name, theme, 8600f, 5400f)
        val spSanctum = SavePointDef("${id}_sp_sanctum", "Thánh Điện Boss", name, theme, 13100f, 2850f)

        val saveList = listOf(spEntry, spWest, spMid, spSanctum)
        val roads = listOf(
            spEntry.id to spWest.id,
            spEntry.id to spMid.id,
            spWest.id to spMid.id,
            spMid.id to spSanctum.id
        )

        val camps = listOf(
            MonsterCampDef("${id}_c1", 2950f, 7350f, 230f, 4, campScaleBase * 0.90f, theme),
            MonsterCampDef("${id}_c2", 1800f, 5850f, 250f, 4, campScaleBase * 0.96f, theme),
            MonsterCampDef("${id}_c3", 4650f, 8050f, 260f, 4, campScaleBase * 1.00f, theme),
            MonsterCampDef("${id}_c4", 2650f, 4150f, 260f, 4, campScaleBase * 1.04f, theme),
            MonsterCampDef("${id}_c5", 4950f, 1650f, 270f, 4, campScaleBase * 1.08f, theme),
            MonsterCampDef("${id}_c6", 6900f, 7050f, 270f, 4, campScaleBase * 1.12f, theme),
            MonsterCampDef("${id}_c7", 7450f, 3850f, 270f, 4, campScaleBase * 1.15f, theme),
            MonsterCampDef("${id}_c8", 9350f, 2250f, 270f, 4, campScaleBase * 1.18f, theme),
            MonsterCampDef("${id}_c9", 9900f, 8150f, 270f, 4, campScaleBase * 1.22f, theme),
            MonsterCampDef("${id}_c10", 11850f, 4900f, 280f, 4, campScaleBase * 1.26f, theme),
            MonsterCampDef("${id}_c11", 13650f, 7250f, 280f, 4, campScaleBase * 1.30f, theme),
            MonsterCampDef("${id}_c12", 11450f, 1750f, 270f, 4, campScaleBase * 1.34f, theme)
        )

        // Exact user rebalance: Boss HP = oldBossHpRef * 10, Elite HP = oldBossHpRef * 5
        val eliteHp = oldBossHpRef * 5f
        val bossHp = oldBossHpRef * 10f
        val eliteBars = (4 + (index + 1) / 2).coerceIn(5, 8)
        val bossBars = (7 + (index + 1) / 2).coerceIn(8, 12)
        val baseGold = 180 + index * 110
        val baseXp = 210 + index * 120

        val triggers = listOf(
            AmbushTriggerDef(
                id = "${id}_elite_1",
                kind = TriggerKind.ELITE,
                name = elite1Name,
                title = "TINH ANH • TG $index",
                theme = theme,
                x = 5600f, y = 3400f,
                triggerRadius = 310f,
                maxHp = eliteHp,
                hpBars = eliteBars,
                damage = eliteDamage,
                moveSpeed = eliteSpeed,
                enemyRadius = 40f,
                goldReward = baseGold,
                xpReward = baseXp,
                materialDrops = primaryMats,
                primaryColor = EmberGold
            ),
            AmbushTriggerDef(
                id = "${id}_elite_2",
                kind = TriggerKind.ELITE,
                name = elite2Name,
                title = "TINH ANH • TG $index",
                theme = theme,
                x = 10800f, y = 6800f,
                triggerRadius = 310f,
                maxHp = eliteHp,
                hpBars = eliteBars,
                damage = eliteDamage * 1.06f,
                moveSpeed = eliteSpeed + 4f,
                enemyRadius = 42f,
                goldReward = (baseGold * 1.15f).toInt(),
                xpReward = (baseXp * 1.15f).toInt(),
                materialDrops = primaryMats,
                primaryColor = accentColor
            ),
            AmbushTriggerDef(
                id = "${id}_boss",
                kind = TriggerKind.BOSS,
                name = bossName,
                title = bossTitle,
                theme = theme,
                x = 13850f, y = 2150f,
                triggerRadius = 380f,
                maxHp = bossHp,
                hpBars = bossBars,
                damage = bossDamage,
                moveSpeed = bossSpeed,
                enemyRadius = 54f,
                goldReward = baseGold * 2 + 180,
                xpReward = baseXp * 2 + 160,
                materialDrops = primaryMats.mapValues { (_, v) -> v + 2 },
                primaryColor = accentColor
            )
        )

        val prevPortal = prevInfo?.let { (tId, tIdx, tName) ->
            WorldPortalDef(
                targetWorldId = tId,
                targetWorldIndex = tIdx,
                targetWorldName = tName,
                label = "VỀ TG $tIdx: $tName",
                x = 1280f, y = 7600f,
                radius = 190f,
                accentColor = StormCyan
            )
        }
        val nextPortal = nextInfo?.let { (tId, tIdx, tName) ->
            WorldPortalDef(
                targetWorldId = tId,
                targetWorldIndex = tIdx,
                targetWorldName = tName,
                label = "QUA TG $tIdx: $tName",
                x = 14950f, y = 1850f,
                radius = 195f,
                accentColor = accentColor
            )
        }

        return WorldDef(
            index = index,
            id = id,
            name = name,
            subtitle = subtitle,
            theme = theme,
            overlayTint = overlayTint,
            accentColor = accentColor,
            recommendedLevel = recommendedLevel,
            savePoints = saveList,
            roadLinks = roads,
            monsterCamps = camps,
            ambushTriggers = triggers,
            prevPortal = prevPortal,
            nextPortal = nextPortal
        )
    }

    val worlds: List<WorldDef> = listOf(
        buildWorld(
            index = 1, id = "world_1",
            name = "Thung Lũng Mưa Ngàn",
            subtitle = "Làng mưa yên ả • Boss Vô Diện Tướng",
            theme = BossTheme.RAIN_VILLAGE,
            overlayTint = Color(0x220B2A30),
            accentColor = StormCyan,
            recommendedLevel = 1,
            campScaleBase = 0.85f,
            oldBossHpRef = 2600f,
            elite1Name = "Thiết Giáp Rừng Tre",
            elite2Name = "Thủ Vệ Thung Lũng",
            bossName = "Vô Diện Tướng",
            bossTitle = "CHÚA TỂ BÓNG ĐÊM",
            bossDamage = 55f, eliteDamage = 46f,
            bossSpeed = 142f, eliteSpeed = 132f,
            primaryMats = mapOf(MaterialType.IRON_SHARD to 6, MaterialType.STORM_CORE to 2),
            nextInfo = Triple("world_2", 2, "Rừng Trúc Sương Mù")
        ),
        buildWorld(
            index = 2, id = "world_2",
            name = "Rừng Trúc Sương Mù",
            subtitle = "Cổ mộc sâu thẳm • Boss Mộc Ảnh Yêu Vương",
            theme = BossTheme.RAIN_VILLAGE,
            overlayTint = Color(0x2C0E321F),
            accentColor = JadeEnergy,
            recommendedLevel = 2,
            campScaleBase = 1.15f,
            oldBossHpRef = 3100f,
            elite1Name = "Hắc Trúc Kiếm Sĩ",
            elite2Name = "Độc Đằng Thủ Hộ",
            bossName = "Mộc Ảnh Yêu Vương",
            bossTitle = "VUA RỪNG SƯƠNG MÙ",
            bossDamage = 62f, eliteDamage = 52f,
            bossSpeed = 148f, eliteSpeed = 136f,
            primaryMats = mapOf(MaterialType.IRON_SHARD to 7, MaterialType.STORM_CORE to 3),
            prevInfo = Triple("world_1", 1, "Thung Lũng Mưa Ngàn"),
            nextInfo = Triple("world_3", 3, "Thành Phố Đêm Bão")
        ),
        buildWorld(
            index = 3, id = "world_3",
            name = "Thành Phố Đêm Bão",
            subtitle = "Sấm chớp ngập trời • Boss Lôi Đế Thiết Giáp",
            theme = BossTheme.RAIN_VILLAGE,
            overlayTint = Color(0x32142048),
            accentColor = Color(0xFF60A5FA),
            recommendedLevel = 3,
            campScaleBase = 1.45f,
            oldBossHpRef = 3700f,
            elite1Name = "Lôi Ảnh Tướng",
            elite2Name = "Thiết Vệ Mưa Đen",
            bossName = "Lôi Đế Thiết Giáp",
            bossTitle = "BÁ CHỦ SẤM SÉT",
            bossDamage = 69f, eliteDamage = 58f,
            bossSpeed = 156f, eliteSpeed = 142f,
            primaryMats = mapOf(MaterialType.IRON_SHARD to 8, MaterialType.STORM_CORE to 4),
            prevInfo = Triple("world_2", 2, "Rừng Trúc Sương Mù"),
            nextInfo = Triple("world_4", 4, "Đầm Lầy Tro Tàn")
        ),
        buildWorld(
            index = 4, id = "world_4",
            name = "Đầm Lầy Tro Tàn",
            subtitle = "Mưa tro huyết nguyệt • Boss Huyết Ma Tướng Quân",
            theme = BossTheme.EMBER_TEMPLE,
            overlayTint = Color(0x30301218),
            accentColor = CrimsonHp,
            recommendedLevel = 4,
            campScaleBase = 1.78f,
            oldBossHpRef = 4400f,
            elite1Name = "Huyết Kiếm Ma",
            elite2Name = "Tro Tàn Đao Hồn",
            bossName = "Huyết Ma Tướng Quân",
            bossTitle = "THỐNG LĨNH HUYẾT NGUYỆT",
            bossDamage = 76f, eliteDamage = 65f,
            bossSpeed = 160f, eliteSpeed = 148f,
            primaryMats = mapOf(MaterialType.IRON_SHARD to 9, MaterialType.EMBER_HEART to 3),
            prevInfo = Triple("world_3", 3, "Thành Phố Đêm Bão"),
            nextInfo = Triple("world_5", 5, "Hoang Mạc Hoàng Sa")
        ),
        buildWorld(
            index = 5, id = "world_5",
            name = "Hoang Mạc Hoàng Sa",
            subtitle = "Cát vàng cổ mộ • Boss Hoàng Sa Cự Nhân",
            theme = BossTheme.EMBER_TEMPLE,
            overlayTint = Color(0x343D280E),
            accentColor = EmberGold,
            recommendedLevel = 5,
            campScaleBase = 2.08f,
            oldBossHpRef = 5100f,
            elite1Name = "Thạch Thần Canh Mộ",
            elite2Name = "Sa Mạc Kỵ Sĩ",
            bossName = "Hoàng Sa Cự Nhân",
            bossTitle = "HỘ THẦN CỔ MỘ",
            bossDamage = 84f, eliteDamage = 71f,
            bossSpeed = 164f, eliteSpeed = 152f,
            primaryMats = mapOf(MaterialType.IRON_SHARD to 10, MaterialType.EMBER_HEART to 4),
            prevInfo = Triple("world_4", 4, "Đầm Lầy Tro Tàn"),
            nextInfo = Triple("world_6", 6, "Thánh Địa Hỏa Ngục")
        ),
        buildWorld(
            index = 6, id = "world_6",
            name = "Thánh Địa Hỏa Ngục",
            subtitle = "Dung nham rực cháy • Boss Hỏa Kỳ Lân",
            theme = BossTheme.EMBER_TEMPLE,
            overlayTint = Color(0x38461408),
            accentColor = EmberOrange,
            recommendedLevel = 6,
            campScaleBase = 2.38f,
            oldBossHpRef = 5800f,
            elite1Name = "Dung Nham Thủ Vệ",
            elite2Name = "Hỏa Dực Quỷ Sứ",
            bossName = "Hỏa Kỳ Lân",
            bossTitle = "CHIẾN THẦN LÔI HỎA",
            bossDamage = 92f, eliteDamage = 78f,
            bossSpeed = 170f, eliteSpeed = 156f,
            primaryMats = mapOf(MaterialType.STORM_CORE to 5, MaterialType.EMBER_HEART to 5),
            prevInfo = Triple("world_5", 5, "Hoang Mạc Hoàng Sa"),
            nextInfo = Triple("world_7", 7, "Cung Điện Băng Hàn")
        ),
        buildWorld(
            index = 7, id = "world_7",
            name = "Cung Điện Băng Hàn",
            subtitle = "Băng tuyết vĩnh cửu • Boss Hàn Băng Thiên Đế",
            theme = BossTheme.ASTRAL_CITADEL,
            overlayTint = Color(0x340D2A44),
            accentColor = Color(0xFF7DD3FC),
            recommendedLevel = 7,
            campScaleBase = 2.68f,
            oldBossHpRef = 6300f,
            elite1Name = "Băng Phách Chiến Thần",
            elite2Name = "Tuyết Ảnh Thích Khách",
            bossName = "Hàn Băng Thiên Đế",
            bossTitle = "VUA BĂNG GIÁ",
            bossDamage = 100f, eliteDamage = 85f,
            bossSpeed = 175f, eliteSpeed = 161f,
            primaryMats = mapOf(MaterialType.STORM_CORE to 6, MaterialType.ASTRAL_DUST to 4),
            prevInfo = Triple("world_6", 6, "Thánh Địa Hỏa Ngục"),
            nextInfo = Triple("world_8", 8, "Đỉnh Hư Không")
        ),
        buildWorld(
            index = 8, id = "world_8",
            name = "Đỉnh Hư Không",
            subtitle = "Tinh tú cổ đài • Boss Bạch Diện Đế",
            theme = BossTheme.ASTRAL_CITADEL,
            overlayTint = Color(0x341D123E),
            accentColor = MysticViolet,
            recommendedLevel = 8,
            campScaleBase = 3.00f,
            oldBossHpRef = 6800f,
            elite1Name = "Vệ Thần Tinh Tú",
            elite2Name = "Hư Vô Phán Quan",
            bossName = "Bạch Diện Đế",
            bossTitle = "PHÁN QUAN TINH TÚ",
            bossDamage = 108f, eliteDamage = 92f,
            bossSpeed = 182f, eliteSpeed = 166f,
            primaryMats = mapOf(
                MaterialType.STORM_CORE to 6,
                MaterialType.EMBER_HEART to 5,
                MaterialType.ASTRAL_DUST to 6
            ),
            prevInfo = Triple("world_7", 7, "Cung Điện Băng Hàn")
        )
    )

    // Convenience views / legacy compatibility
    val savePoints: List<SavePointDef> get() = worlds.flatMap { it.savePoints }
    val worldRegions: List<WorldRegionDef> get() = worlds.map {
        WorldRegionDef(it.id, it.name, it.subtitle, it.theme, 0f, 0f, WORLD_WIDTH, WORLD_HEIGHT, it.recommendedLevel)
    }
    val roadLinks: List<Pair<String, String>> get() = worlds.first().roadLinks
    val monsterCamps: List<MonsterCampDef> get() = worlds.first().monsterCamps
    val ambushTriggers: List<AmbushTriggerDef> get() = worlds.first().ambushTriggers
    val stages: List<StageData> = emptyList()

    /**
     * Cây kỹ năng cân bằng & độc lập (Bỏ hoàn toàn S1/S2/S3/ULT):
     * - Nhánh NGŨ HÀNH: 5 kỹ năng chủ động đặc trưng (Phun Lửa, Phun Nước, Phong Nhận, Đằng Trói, Thạch Bộc)
     * - Nhánh VÕ KỸ: Phân Thân Ảnh + 4 kỹ năng chiến đấu độc lập cân bằng
     * - Nhánh NỘI TẠI: 6 kỹ năng tăng chỉ số nền
     * Mọi kỹ năng chủ động đều học độc lập từ Lv.2 trở đi và gắn tự do vào bất kỳ ô trống nào (Ô 1–4)!
     */
    val skillNodes: List<SkillNodeData> = listOf(
        // === NHÁNH NGŨ HÀNH (5 KỸ NĂNG CHỦ ĐỘNG ĐỘC LẬP) ===
        SkillNodeData(
            id = "elem_hoa",
            name = "Phun Lửa",
            branch = SkillBranch.ELEMENTAL,
            type = SkillType.ACTIVE,
            description = "Ấn/giữ để thổi lửa hình nón liên tục (tốn mana), đốt cháy mặt đất & hợp với Lốc Xoáy tạo Lốc Xoáy Lửa khổng lồ!",
            maxLevel = 5, tier = 0, column = -1,
            energyCost = 8f, cooldownSec = 2.0f,
            basePower = 1.65f, powerPerLevel = 0.28f,
            element = ElementType.HOA, shortLabel = "LỬA"
        ),
        SkillNodeData(
            id = "elem_thuy",
            name = "Phun Nước",
            branch = SkillBranch.ELEMENTAL,
            type = SkillType.ACTIVE,
            description = "Bậc 1 (Ấn): Phun luồng nước hình nón đẩy lùi, làm chậm & gắn Ấn Thủy. Học 1 nhánh Bậc 2 để mở khóa Ấn Giữ tụ lực!",
            maxLevel = 5, tier = 0, column = 1,
            energyCost = 18f, cooldownSec = 3.0f,
            basePower = 1.55f, powerPerLevel = 0.26f,
            element = ElementType.THUY, shortLabel = "NƯỚC"
        ),
        SkillNodeData(
            id = "elem_thuy_flood",
            name = "Đại Hồng Thủy",
            branch = SkillBranch.ELEMENTAL,
            type = SkillType.PASSIVE,
            description = "Bậc 2 — Nhánh 1 (Ấn Giữ Phun Nước): Tụ khối nước khổng lồ; thả nút phóng cơn sóng thần khổng lồ quét sạch & hất văng kẻ địch. Chỉ chọn 1 nhánh Bậc 2.",
            maxLevel = 5, tier = 0, column = 2,
            prerequisiteId = "elem_thuy",
            energyCost = 34f, cooldownSec = 6.2f,
            basePower = 2.40f, powerPerLevel = 0.38f,
            element = ElementType.THUY, shortLabel = "HỒNG\nTHỦY",
            exclusiveGroup = "thuy_tier2"
        ),
        SkillNodeData(
            id = "elem_thuy_rain",
            name = "Thủy Tinh Vũ",
            branch = SkillBranch.ELEMENTAL,
            type = SkillType.PASSIVE,
            description = "Bậc 2 — Nhánh 2 (Ấn Giữ Phun Nước): Tụ tinh thể nước; thả nút bắn lên trời rơi xuống tạo vùng mưa cố định gây sát thương liên tục. Gặp Phong hóa Mưa Băng đóng băng địch. Chỉ chọn 1 nhánh Bậc 2.",
            maxLevel = 5, tier = 0, column = 3,
            prerequisiteId = "elem_thuy",
            energyCost = 32f, cooldownSec = 7.4f,
            basePower = 1.95f, powerPerLevel = 0.32f,
            element = ElementType.THUY, shortLabel = "TINH\nVŨ",
            exclusiveGroup = "thuy_tier2"
        ),
        SkillNodeData(
            id = "elem_kim",
            name = "Phong Long Quyển",
            branch = SkillBranch.ELEMENTAL,
            type = SkillType.ACTIVE,
            description = "Ấn: Phóng 1 lốc xoáy đi thẳng hút địch & gắn Ấn Kim. Giữ–Thả: Tạo Vòm Gió Xanh quanh bản thân (không thể di chuyển), liên tục hút & giữ địch ở rìa vòng (càng giữ càng to); thả ra tung sóng khí hất tung & đẩy văng xa!",
            maxLevel = 5, tier = 1, column = 0,
            energyCost = 22f, cooldownSec = 4.6f,
            basePower = 1.60f, powerPerLevel = 0.28f,
            element = ElementType.KIM, shortLabel = "LỐC"
        ),
        SkillNodeData(
            id = "elem_kim_sphere",
            name = "Phong Cầu Bạo Kích",
            branch = SkillBranch.ELEMENTAL,
            type = SkillType.ACTIVE,
            description = "Nhấn giữ tụ vòng cầu gió xoáy hút kẻ địch vào tâm; thả nút tung nhát gió hình cầu cực mạnh & hất tung tất cả lên không trung (càng giữ lâu càng mạnh & rộng).",
            maxLevel = 5, tier = 1, column = 1,
            energyCost = 22f, cooldownSec = 5.2f,
            basePower = 1.75f, powerPerLevel = 0.30f,
            element = ElementType.KIM, shortLabel = "CẦU\nGIÓ"
        ),
        SkillNodeData(
            id = "elem_moc",
            name = "Mộc Linh Ấn",
            branch = SkillBranch.ELEMENTAL,
            type = SkillType.ACTIVE,
            description = "Ấn: Sinh Hình Nhân (1 + cấp/2, 10 mana, CD 4s; HP 30%, ATK 20%, tồn tại vĩnh viễn; đủ 10 tự hợp nhất thành Mộc Nhân Khổng Lồ). Giữ–Thả: Triệu hồi Cổ Thụ Khổng Lồ tự mọc dây leo trói địch xung quanh (trói 2→4s + độc 5% MaxHP/s trong 5s, gắn Ấn Mộc 12s). Gặp Hỏa kích hoạt Hỏa Bồi Rễ!",
            maxLevel = 5, tier = 2, column = -1,
            energyCost = 10f, cooldownSec = 4.0f,
            basePower = 1.0f, powerPerLevel = 0.2f,
            element = ElementType.MOC, shortLabel = "MỘC"
        ),
        SkillNodeData(
            id = "elem_moc_giant",
            name = "Mộc Nhân Cổ Đại",
            branch = SkillBranch.ELEMENTAL,
            type = SkillType.PASSIVE,
            description = "Bậc 2 Hệ Mộc: Tăng +15% HP & +12% ATK mỗi cấp cho Mộc Nhân Khổng Lồ, mở rộng tầm chấn động & kéo dài choáng thêm 0.1s/cấp.",
            maxLevel = 5, tier = 2, column = -2,
            prerequisiteId = "elem_moc",
            energyCost = 0f, cooldownSec = 0f,
            basePower = 0.15f, powerPerLevel = 0.12f,
            element = ElementType.MOC, shortLabel = "CỔ\nMỘC"
        ),
        SkillNodeData(
            id = "elem_tho",
            name = "Thạch Đế Ấn",
            branch = SkillBranch.ELEMENTAL,
            type = SkillType.ACTIVE,
            description = "Ấn: Thiên Thạch (3 + cấp/3 tối đa 9 viên, 10 mana, CD 4s; AOE 2m, 80% ATK, chậm 50% 2s). Giữ đủ lâu (20 mana): Hóa Thần 8s (+30% Giáp, +20% HP tối đa). Trong 8s nút Thổ đổi thành Đấm Thần (hồi chiêu bằng đánh thường, AOE tượng thần cực lớn & hất tung 1s).",
            maxLevel = 5, tier = 2, column = 1,
            energyCost = 10f, cooldownSec = 4.0f,
            basePower = 0.80f, powerPerLevel = 0.12f,
            element = ElementType.THO, shortLabel = "THỔ"
        ),
        SkillNodeData(
            id = "elem_tho_titan",
            name = "Thần Tượng Bất Diệt",
            branch = SkillBranch.ELEMENTAL,
            type = SkillType.PASSIVE,
            description = "Bậc 2 Hệ Thổ: Khi Hóa Thần tăng thêm +8% Giáp, +6% HP tối đa & +0.5s duy trì mỗi cấp.",
            maxLevel = 5, tier = 2, column = 2,
            prerequisiteId = "elem_tho",
            energyCost = 0f, cooldownSec = 0f,
            basePower = 0.08f, powerPerLevel = 0.06f,
            element = ElementType.THO, shortLabel = "THẦN\nĐẤT"
        ),
        SkillNodeData(
            id = "elem_loi",
            name = "Lôi Đình Ấn",
            branch = SkillBranch.ELEMENTAL,
            type = SkillType.ACTIVE,
            description = "Ấn: Tốc Độ Tia Chớp — lướt nhanh theo hướng joystick gây sát thương & gắn Ấn Lôi 12s. Giữ–Thả: Tụ sét quanh người rồi tốc biến chém sấm qua tối đa 6 địch gần nhất, gắn Lôi Dẫn (mọi sát thương truyền sang nhau 6s). Nếu chỉ có 1 địch sẽ chém liên tục 3 lần tại chỗ! (Lôi+Thủy: Điện Cảm, Lôi+Hỏa: Quá Tải choáng, Phong+Lôi: Lốc Lôi, Thổ+Lôi: Triệt tiêu, Mộc+Lôi: Không hiệu ứng.)",
            maxLevel = 5, tier = 3, column = 0,
            energyCost = 12f, cooldownSec = 3.2f,
            basePower = 1.25f, powerPerLevel = 0.25f,
            element = ElementType.LOI, shortLabel = "LÔI"
        ),

        // === NHÁNH VÕ KỸ & PHÂN THÂN ===
        SkillNodeData(
            id = "tech_shadow_clone",
            name = "Phân Thân Ảnh",
            branch = SkillBranch.TECHNIQUE,
            type = SkillType.ACTIVE,
            description = "Triệu hồi 1 phân thân (cấp 3+ gọi 2 phân thân) tự lao vào chém quái hỗ trợ trong 8–13s.",
            maxLevel = 5, tier = 0, column = 0,
            energyCost = 30f, cooldownSec = 10.5f,
            basePower = 0.62f, powerPerLevel = 0.14f,
            shortLabel = "PHÂN\nTHÂN"
        ),
        SkillNodeData(
            id = "tech_crimson_wave",
            name = "Huyết Nguyệt Trảm",
            branch = SkillBranch.TECHNIQUE,
            type = SkillType.ACTIVE,
            description = "Chém vòng cung rộng phía trước gây sát thương ổn định và hút máu hồi HP.",
            maxLevel = 5, tier = 1, column = -1,
            energyCost = 22f, cooldownSec = 4.5f,
            basePower = 1.90f, powerPerLevel = 0.32f,
            shortLabel = "HUYẾT"
        ),
        SkillNodeData(
            id = "tech_jade_guard",
            name = "Khiên Thanh Ngọc",
            branch = SkillBranch.TECHNIQUE,
            type = SkillType.ACTIVE,
            description = "Tạo lá chắn hộ thể, đẩy lùi kẻ địch xung quanh & hồi nhẹ máu.",
            maxLevel = 5, tier = 1, column = 1,
            energyCost = 24f, cooldownSec = 6.5f,
            basePower = 1.10f, powerPerLevel = 0.28f,
            shortLabel = "KHIÊN"
        ),
        SkillNodeData(
            id = "tech_thunder_step",
            name = "Lôi Ảnh Bộ",
            branch = SkillBranch.TECHNIQUE,
            type = SkillType.ACTIVE,
            description = "Lướt sét nhanh về hướng ngắm và làm choáng kẻ địch trúng tia chớp.",
            maxLevel = 5, tier = 2, column = -1,
            energyCost = 20f, cooldownSec = 5.0f,
            basePower = 1.65f, powerPerLevel = 0.28f,
            shortLabel = "LÔI\nBỘ"
        ),
        SkillNodeData(
            id = "tech_blade_storm",
            name = "Vạn Kiếm Quy Tông",
            branch = SkillBranch.TECHNIQUE,
            type = SkillType.ACTIVE,
            description = "Phóng 8 thanh kiếm khí xoay 360° quanh nhân vật, sát thương cân bằng.",
            maxLevel = 5, tier = 2, column = 1,
            energyCost = 30f, cooldownSec = 7.5f,
            basePower = 2.15f, powerPerLevel = 0.36f,
            shortLabel = "KIẾM"
        ),

        // === NHÁNH NỘI TẠI (CỘNG CHỈ SỐ NỀN) ===
        SkillNodeData(
            id = "pas_sharp_edge",
            name = "Bén Sắc",
            branch = SkillBranch.PASSIVE,
            type = SkillType.PASSIVE,
            description = "Tăng công kích cơ bản (+12% ATK mỗi cấp).",
            maxLevel = 5, tier = 0, column = -1,
            basePower = 0.12f, powerPerLevel = 0.08f
        ),
        SkillNodeData(
            id = "pas_iron_body",
            name = "Cường Thể",
            branch = SkillBranch.PASSIVE,
            type = SkillType.PASSIVE,
            description = "Tăng máu tối đa (+100 HP mỗi cấp).",
            maxLevel = 5, tier = 0, column = 1,
            basePower = 100f, powerPerLevel = 75f
        ),
        SkillNodeData(
            id = "pas_flow_qi",
            name = "Tụ Khí",
            branch = SkillBranch.PASSIVE,
            type = SkillType.PASSIVE,
            description = "Tăng năng lượng tối đa & hồi năng lượng mỗi giây.",
            maxLevel = 4, tier = 1, column = -1,
            basePower = 22f, powerPerLevel = 14f
        ),
        SkillNodeData(
            id = "pas_swift_wind",
            name = "Phong Hành",
            branch = SkillBranch.PASSIVE,
            type = SkillType.PASSIVE,
            description = "Tăng tốc độ di chuyển (+18 mỗi cấp).",
            maxLevel = 4, tier = 1, column = 1,
            basePower = 18f, powerPerLevel = 14f
        ),
        SkillNodeData(
            id = "pas_crit_eye",
            name = "Nhãn Lực",
            branch = SkillBranch.PASSIVE,
            type = SkillType.PASSIVE,
            description = "Tăng tỉ lệ chí mạng (+7% mỗi cấp).",
            maxLevel = 4, tier = 2, column = -1,
            basePower = 0.07f, powerPerLevel = 0.05f
        ),
        SkillNodeData(
            id = "pas_cdr",
            name = "Liên Hoàn",
            branch = SkillBranch.PASSIVE,
            type = SkillType.PASSIVE,
            description = "Giảm thời gian hồi chiêu toàn bộ kỹ năng (+6% mỗi cấp).",
            maxLevel = 4, tier = 2, column = 1,
            basePower = 0.06f, powerPerLevel = 0.04f
        )
    )

    val equipmentTemplates: List<EquipmentTemplate> = listOf(
        EquipmentTemplate(
            id = "wpn_iron_katana",
            name = "Thiết Đao Lữ Khách",
            slot = EquipmentSlot.WEAPON,
            rarity = EquipmentRarity.COMMON,
            description = "Thanh kiếm sắc bén khởi đầu của Kael.",
            baseAtk = 36f, baseCrit = 0.06f, goldCost = 0, recipe = emptyMap()
        ),
        EquipmentTemplate(
            id = "wpn_storm_blade",
            name = "Lôi Quang Kiếm",
            slot = EquipmentSlot.WEAPON,
            rarity = EquipmentRarity.RARE,
            description = "Rèn từ lõi sấm sét, mang lại sát thương điện mạnh mẽ.",
            baseAtk = 68f, baseCrit = 0.14f, goldCost = 180,
            recipe = mapOf(MaterialType.IRON_SHARD to 6, MaterialType.STORM_CORE to 3)
        ),
        EquipmentTemplate(
            id = "wpn_ember_fang",
            name = "Xích Hỏa Nha",
            slot = EquipmentSlot.WEAPON,
            rarity = EquipmentRarity.EPIC,
            description = "Thần binh rèn từ Tim Hỏa Ngục, bùng cháy theo mỗi đường chém.",
            baseAtk = 112f, baseCrit = 0.20f, baseHp = 120f, goldCost = 340,
            recipe = mapOf(MaterialType.IRON_SHARD to 10, MaterialType.STORM_CORE to 4, MaterialType.EMBER_HEART to 3)
        ),
        EquipmentTemplate(
            id = "wpn_astral_sovereign",
            name = "Tinh Tú Đế Kiếm",
            slot = EquipmentSlot.WEAPON,
            rarity = EquipmentRarity.MYTHIC,
            description = "Thanh kiếm tối thượng kết tinh ánh sáng từ Đỉnh Hư Không.",
            baseAtk = 175f, baseCrit = 0.28f, baseHp = 220f, goldCost = 580,
            recipe = mapOf(MaterialType.STORM_CORE to 6, MaterialType.EMBER_HEART to 4, MaterialType.ASTRAL_DUST to 3)
        ),
        EquipmentTemplate(
            id = "arm_wanderer_cloak",
            name = "Áo Choàng Lữ Khách",
            slot = EquipmentSlot.ARMOR,
            rarity = EquipmentRarity.COMMON,
            description = "Áo choàng vải trắng viền đỏ nhẹ nhàng dễ di chuyển.",
            baseDef = 10f, baseHp = 180f, baseSpeed = 12f, goldCost = 0, recipe = emptyMap()
        ),
        EquipmentTemplate(
            id = "arm_shadow_mail",
            name = "Hắc Ảnh Chiến Y",
            slot = EquipmentSlot.ARMOR,
            rarity = EquipmentRarity.RARE,
            description = "Giáp lụa pha sắt đen giúp giảm sát thương từ boss.",
            baseDef = 24f, baseHp = 380f, baseSpeed = 18f, goldCost = 160,
            recipe = mapOf(MaterialType.IRON_SHARD to 8, MaterialType.STORM_CORE to 2)
        ),
        EquipmentTemplate(
            id = "arm_kirin_plate",
            name = "Kỳ Lân Hỏa Giáp",
            slot = EquipmentSlot.ARMOR,
            rarity = EquipmentRarity.EPIC,
            description = "Bộ giáp nặng tỏa hơi nóng bảo hộ chủ nhân trước đòn kết liễu.",
            baseDef = 42f, baseHp = 650f, baseAtk = 18f, goldCost = 320,
            recipe = mapOf(MaterialType.IRON_SHARD to 10, MaterialType.EMBER_HEART to 3)
        ),
        EquipmentTemplate(
            id = "rel_jade_talisman",
            name = "Ngọc Bội Hộ Tâm",
            slot = EquipmentSlot.RELIC,
            rarity = EquipmentRarity.RARE,
            description = "Bùa ngọc giúp tăng sinh lực và né tránh đòn đánh hiểm.",
            baseHp = 240f, baseDef = 12f, baseSpeed = 24f, goldCost = 150,
            recipe = mapOf(MaterialType.STORM_CORE to 3)
        ),
        EquipmentTemplate(
            id = "rel_astral_crown",
            name = "Ấn Ký Tinh Tú",
            slot = EquipmentSlot.RELIC,
            rarity = EquipmentRarity.MYTHIC,
            description = "Cổ vật tăng toàn diện công kích, chí mạng và máu tối đa.",
            baseAtk = 48f, baseCrit = 0.12f, baseHp = 400f, baseDef = 20f, goldCost = 420,
            recipe = mapOf(MaterialType.EMBER_HEART to 2, MaterialType.ASTRAL_DUST to 2)
        )
    )

    fun getSkillById(id: String): SkillNodeData? = skillNodes.find { it.id == id }
    fun getEquipmentById(id: String): EquipmentTemplate? = equipmentTemplates.find { it.id == id }
    fun getWorldById(id: String): WorldDef = worlds.find { it.id == id } ?: worlds.first()
    fun getWorldForSavePoint(savePointId: String): WorldDef {
        val mappedId = when (savePointId) {
            "sp_start", "sp_valley_east" -> "world_1"
            "sp_bamboo" -> "world_2"
            "sp_rain" -> "world_3"
            "sp_ash" -> "world_4"
            "sp_ember", "sp_ember_peak" -> "world_6"
            "sp_astral" -> "world_8"
            else -> null
        }
        if (mappedId != null) return getWorldById(mappedId)
        return worlds.firstOrNull { w -> w.savePoints.any { it.id == savePointId } } ?: worlds.first()
    }
    fun getSavePointById(id: String): SavePointDef {
        val direct = worlds.asSequence().flatMap { it.savePoints.asSequence() }.firstOrNull { it.id == id }
        if (direct != null) return direct
        return getWorldForSavePoint(id).savePoints.first()
    }
    fun getRegionAt(x: Float, y: Float): WorldRegionDef {
        return worldRegions.firstOrNull { x in it.minX..it.maxX && y in it.minY..it.maxY } ?: worldRegions.first()
    }
}
