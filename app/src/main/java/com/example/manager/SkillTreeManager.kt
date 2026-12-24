package com.example.manager

import com.example.data.GameCatalog
import com.example.data.PlayerProgress
import com.example.data.PlayerStats
import com.example.data.SkillBranch
import com.example.data.SkillNodeData
import com.example.data.SkillType

/**
 * Quản lý 2 hệ thống tách biệt:
 * 1) Cây Kỹ Năng (Ngũ Hành & Nội Tại): dùng `skillPoints`, gắn vào 4 ô kỹ năng góc phải (mở Lv.2→Lv.5).
 * 2) Nhánh Bổ Trợ (Võ Kỹ): dùng `supportPoints` (+1 điểm mỗi 5 cấp), gắn vào 2 ô bổ trợ gần giữa màn hình.
 */
object SkillTreeManager {

    fun isSupportNode(node: SkillNodeData): Boolean = node.branch == SkillBranch.TECHNIQUE

    fun isUnlocked(progress: PlayerProgress, node: SkillNodeData): Boolean {
        return if (isSupportNode(node)) {
            (progress.supportLevels[node.id] ?: 0) > 0
        } else {
            (progress.skillLevels[node.id] ?: 0) > 0
        }
    }

    fun getConflictingExclusiveNode(progress: PlayerProgress, node: SkillNodeData): SkillNodeData? {
        val group = node.exclusiveGroup ?: return null
        return GameCatalog.skillNodes.firstOrNull {
            it.exclusiveGroup == group && it.id != node.id && (progress.skillLevels[it.id] ?: 0) > 0
        }
    }

    fun canUpgrade(progress: PlayerProgress, node: SkillNodeData): Boolean {
        if (isSupportNode(node)) return false
        if (progress.skillPoints <= 0) return false
        val currentLvl = progress.skillLevels[node.id] ?: 0
        if (currentLvl >= node.maxLevel) return false
        if (getConflictingExclusiveNode(progress, node) != null) return false
        val prereq = node.prerequisiteId ?: return true
        return (progress.skillLevels[prereq] ?: 0) > 0
    }

    fun upgradeSkill(progress: PlayerProgress, nodeId: String): PlayerProgress {
        val node = GameCatalog.getSkillById(nodeId) ?: return progress
        if (!canUpgrade(progress, node)) return progress
        val currentLvl = progress.skillLevels[nodeId] ?: 0
        val newLevels = progress.skillLevels.toMutableMap().apply {
            put(nodeId, currentLvl + 1)
        }
        val newEquipped = progress.equippedSkills.toMutableMap()
        if (node.type == SkillType.ACTIVE && currentLvl == 0 && node.id !in newEquipped.values) {
            val openSlot = (0 until progress.unlockedSkillSlots).firstOrNull { it !in newEquipped }
            if (openSlot != null) {
                newEquipped[openSlot] = node.id
            }
        }
        return progress.copy(
            skillPoints = progress.skillPoints - 1,
            skillLevels = newLevels,
            equippedSkills = newEquipped
        )
    }

    fun resetSkills(progress: PlayerProgress): PlayerProgress {
        val spent = progress.skillLevels.values.sum()
        if (spent <= 0 && progress.equippedSkills.isEmpty()) return progress
        return progress.copy(
            skillPoints = progress.skillPoints + spent,
            skillLevels = emptyMap(),
            equippedSkills = emptyMap()
        )
    }

    fun equipActiveSkill(progress: PlayerProgress, nodeId: String, targetSlot: Int): PlayerProgress {
        val node = GameCatalog.getSkillById(nodeId) ?: return progress
        if (isSupportNode(node)) return progress
        if (node.type != SkillType.ACTIVE) return progress
        if (!isUnlocked(progress, node)) return progress
        if (targetSlot < 0 || targetSlot >= progress.unlockedSkillSlots) return progress

        val newEquipped = progress.equippedSkills.toMutableMap()
        val previousSlot = newEquipped.entries.firstOrNull { it.value == nodeId }?.key
        val occupant = newEquipped[targetSlot]
        if (previousSlot != null && previousSlot != targetSlot) {
            if (occupant != null) newEquipped[previousSlot] = occupant
            else newEquipped.remove(previousSlot)
        }
        newEquipped[targetSlot] = nodeId
        return progress.copy(equippedSkills = newEquipped)
    }

    fun unequipSlot(progress: PlayerProgress, targetSlot: Int): PlayerProgress {
        if (targetSlot !in progress.equippedSkills) return progress
        val newEquipped = progress.equippedSkills.toMutableMap().apply { remove(targetSlot) }
        return progress.copy(equippedSkills = newEquipped)
    }

    // === NHÁNH BỔ TRỢ (VÕ KỸ) — TÁCH BIỆT HOÀN TOÀN VỚI CÂY KỸ NĂNG ===

    fun canUpgradeSupport(progress: PlayerProgress, node: SkillNodeData): Boolean {
        if (!isSupportNode(node)) return false
        if (progress.supportPoints <= 0) return false
        val currentLvl = progress.supportLevels[node.id] ?: 0
        return currentLvl < node.maxLevel
    }

    fun upgradeSupportSkill(progress: PlayerProgress, nodeId: String): PlayerProgress {
        val node = GameCatalog.getSkillById(nodeId) ?: return progress
        if (!canUpgradeSupport(progress, node)) return progress
        val currentLvl = progress.supportLevels[nodeId] ?: 0
        val newLevels = progress.supportLevels.toMutableMap().apply {
            put(nodeId, currentLvl + 1)
        }
        val newEquipped = progress.equippedSupports.toMutableMap()
        if (currentLvl == 0 && node.id !in newEquipped.values) {
            val openSlot = (0 until progress.unlockedSupportSlots).firstOrNull { it !in newEquipped }
            if (openSlot != null) {
                newEquipped[openSlot] = node.id
            }
        }
        return progress.copy(
            supportPoints = progress.supportPoints - 1,
            supportLevels = newLevels,
            equippedSupports = newEquipped
        )
    }

    fun equipSupportSkill(progress: PlayerProgress, nodeId: String, targetSlot: Int): PlayerProgress {
        val node = GameCatalog.getSkillById(nodeId) ?: return progress
        if (!isSupportNode(node)) return progress
        if (!isUnlocked(progress, node)) return progress
        if (targetSlot < 0 || targetSlot >= progress.unlockedSupportSlots) return progress

        val newEquipped = progress.equippedSupports.toMutableMap()
        val previousSlot = newEquipped.entries.firstOrNull { it.value == nodeId }?.key
        val occupant = newEquipped[targetSlot]
        if (previousSlot != null && previousSlot != targetSlot) {
            if (occupant != null) newEquipped[previousSlot] = occupant
            else newEquipped.remove(previousSlot)
        }
        newEquipped[targetSlot] = nodeId
        return progress.copy(equippedSupports = newEquipped)
    }

    fun unequipSupportSlot(progress: PlayerProgress, targetSlot: Int): PlayerProgress {
        if (targetSlot !in progress.equippedSupports) return progress
        val newEquipped = progress.equippedSupports.toMutableMap().apply { remove(targetSlot) }
        return progress.copy(equippedSupports = newEquipped)
    }

    fun resetSupportSkills(progress: PlayerProgress): PlayerProgress {
        val spent = progress.supportLevels.values.sum()
        if (spent <= 0 && progress.equippedSupports.isEmpty()) return progress
        return progress.copy(
            supportPoints = progress.supportPoints + spent,
            supportLevels = emptyMap(),
            equippedSupports = emptyMap()
        )
    }

    fun getSkillPower(progress: PlayerProgress, skillId: String): Float {
        val node = GameCatalog.getSkillById(skillId) ?: return 1f
        val rawLvl = if (isSupportNode(node)) progress.supportLevels[skillId] else progress.skillLevels[skillId]
        val level = (rawLvl ?: 1).coerceAtLeast(1)
        return node.basePower + (level - 1) * node.powerPerLevel
    }

    fun computeTotalStats(progress: PlayerProgress): PlayerStats {
        val lvlBonus = (progress.level - 1)
        var maxHp = 520f + lvlBonus * 55f
        var maxEnergy = 100f + lvlBonus * 6f
        var energyRegen = 12f
        var atk = 30f + lvlBonus * 6f
        var def = 8f + lvlBonus * 2f
        var crit = 0.08f
        var moveSpeed = 256f
        var cdr = 0f
        var lifeSteal = 0f

        val eqBonus = EquipmentSystem.computeEquipmentBonuses(progress)
        atk += eqBonus.atk
        def += eqBonus.def
        maxHp += eqBonus.hp
        crit += eqBonus.crit
        moveSpeed += eqBonus.speed

        var atkPctBonus = 0f
        progress.skillLevels.forEach { (id, level) ->
            if (level <= 0) return@forEach
            val node = GameCatalog.getSkillById(id) ?: return@forEach
            val power = node.basePower + (level - 1) * node.powerPerLevel
            when (id) {
                "pas_sharp_edge" -> atkPctBonus += power
                "pas_crit_eye" -> crit += power
                "pas_iron_body" -> maxHp += power
                "pas_swift_wind" -> moveSpeed += power
                "pas_flow_qi" -> {
                    maxEnergy += power
                    energyRegen += level * 2.4f
                }
                "pas_cdr" -> cdr += power
            }
        }
        atk *= (1f + atkPctBonus)

        return PlayerStats(
            maxHp = maxHp,
            maxEnergy = maxEnergy,
            energyRegen = energyRegen,
            attack = atk,
            defense = def,
            critChance = crit.coerceIn(0f, 0.75f),
            moveSpeed = moveSpeed.coerceIn(200f, 395f),
            cooldownReduction = cdr.coerceIn(0f, 0.45f),
            lifeSteal = lifeSteal.coerceIn(0f, 0.30f)
        )
    }
}
