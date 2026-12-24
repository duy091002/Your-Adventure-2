package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Entity(tableName = "player_save")
data class PlayerSaveEntity(
    @PrimaryKey val id: Int = 1,
    val level: Int,
    val xp: Int,
    val skillPoints: Int,
    val gold: Int,
    val materialsJson: String,
    val skillLevelsJson: String,
    val equippedSkillsJson: String,
    val ownedEquipmentJson: String,
    val equippedWeaponId: String,
    val equippedArmorId: String,
    val equippedRelicId: String?,
    val clearedStagesCsv: String,
    val bestTimesJson: String,
    val lastSavePointId: String = "w1_sp_entry",
    val unlockedSavePointsCsv: String = "w1_sp_entry",
    val defeatedTriggersCsv: String = "",
    val supportPoints: Int = 0,
    val supportLevelsJson: String = "",
    val equippedSupportsJson: String = ""
)

@Dao
interface PlayerSaveDao {
    @Query("SELECT * FROM player_save WHERE id = 1 LIMIT 1")
    fun observeSave(): Flow<PlayerSaveEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSave(save: PlayerSaveEntity)
}

@Database(entities = [PlayerSaveEntity::class], version = 5, exportSchema = false)
abstract class GameDatabase : RoomDatabase() {
    abstract fun playerSaveDao(): PlayerSaveDao

    companion object {
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE player_save ADD COLUMN supportPoints INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE player_save ADD COLUMN supportLevelsJson TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE player_save ADD COLUMN equippedSupportsJson TEXT NOT NULL DEFAULT ''")
            }
        }

        @Volatile
        private var INSTANCE: GameDatabase? = null

        fun getInstance(context: Context): GameDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GameDatabase::class.java,
                    "your_adventure_save.db"
                )
                    .addMigrations(MIGRATION_4_5)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

class GameRepository(private val dao: PlayerSaveDao) {

    val playerProgress: Flow<PlayerProgress> = dao.observeSave().map { entity ->
        entity?.toDomain() ?: PlayerProgress()
    }

    suspend fun saveProgress(progress: PlayerProgress) {
        dao.upsertSave(progress.toEntity())
    }

    private fun PlayerProgress.toEntity(): PlayerSaveEntity {
        val matStr = materials.entries.joinToString(";") { "${it.key.name}:${it.value}" }
        val skillStr = skillLevels.entries.joinToString(";") { "${it.key}:${it.value}" }
        val eqSkillStr = equippedSkills.entries.joinToString(";") { "${it.key}:${it.value}" }
        val ownedStr = ownedEquipment.joinToString(";") { "${it.templateId}:${it.enhanceLevel}" }
        val clearedStr = clearedStages.joinToString(",")
        val timesStr = bestTimesSec.entries.joinToString(";") { "${it.key}:${it.value}" }
        val supStr = supportLevels.entries.joinToString(";") { "${it.key}:${it.value}" }
        val eqSupStr = equippedSupports.entries.joinToString(";") { "${it.key}:${it.value}" }
        return PlayerSaveEntity(
            id = 1,
            level = level,
            xp = xp,
            skillPoints = skillPoints,
            gold = gold,
            materialsJson = matStr,
            skillLevelsJson = skillStr,
            equippedSkillsJson = eqSkillStr,
            ownedEquipmentJson = ownedStr,
            equippedWeaponId = equippedWeaponId,
            equippedArmorId = equippedArmorId,
            equippedRelicId = equippedRelicId,
            clearedStagesCsv = clearedStr,
            bestTimesJson = timesStr,
            lastSavePointId = lastSavePointId,
            unlockedSavePointsCsv = unlockedSavePoints.joinToString(","),
            defeatedTriggersCsv = defeatedTriggers.joinToString(","),
            supportPoints = supportPoints,
            supportLevelsJson = supStr,
            equippedSupportsJson = eqSupStr
        )
    }

    private fun PlayerSaveEntity.toDomain(): PlayerProgress {
        val materials = mutableMapOf<MaterialType, Int>()
        materialsJson.split(";").forEach { token ->
            val parts = token.split(":")
            if (parts.size == 2) runCatching { materials[MaterialType.valueOf(parts[0])] = parts[1].toInt() }
        }
        val skillLevels = mutableMapOf<String, Int>()
        var refundedLegacyTechPoints = 0
        if (skillLevelsJson.isNotBlank()) {
            skillLevelsJson.split(";").forEach { token ->
                val parts = token.split(":")
                if (parts.size == 2) {
                    val key = parts[0]
                    val lvl = parts[1].toIntOrNull()
                    if (lvl != null) {
                        if (GameCatalog.getSkillById(key)?.branch == SkillBranch.TECHNIQUE) {
                            refundedLegacyTechPoints += lvl
                        } else {
                            skillLevels[key] = lvl
                        }
                    }
                }
            }
        }
        val equippedSkills = mutableMapOf<Int, String>()
        if (equippedSkillsJson.isNotBlank()) {
            equippedSkillsJson.split(";").forEach { token ->
                val parts = token.split(":")
                if (parts.size == 2) {
                    val slot = parts[0].toIntOrNull()
                    val key = parts[1]
                    if (slot != null && GameCatalog.getSkillById(key)?.branch != SkillBranch.TECHNIQUE) {
                        equippedSkills[slot] = key
                    }
                }
            }
        }
        val supportLevels = mutableMapOf<String, Int>()
        if (supportLevelsJson.isNotBlank()) {
            supportLevelsJson.split(";").forEach { token ->
                val parts = token.split(":")
                if (parts.size == 2) parts[1].toIntOrNull()?.let { supportLevels[parts[0]] = it }
            }
        }
        val equippedSupports = mutableMapOf<Int, String>()
        if (equippedSupportsJson.isNotBlank()) {
            equippedSupportsJson.split(";").forEach { token ->
                val parts = token.split(":")
                if (parts.size == 2) parts[0].toIntOrNull()?.let { equippedSupports[it] = parts[1] }
            }
        }
        val ownedEquipment = ownedEquipmentJson.split(";").mapNotNull { token ->
            val parts = token.split(":")
            if (parts.size == 2) parts[1].toIntOrNull()?.let { OwnedEquipment(parts[0], it) } else null
        }
        val cleared = clearedStagesCsv.split(",").mapNotNull { it.toIntOrNull() }.toSet()
        val bestTimes = mutableMapOf<Int, Int>()
        bestTimesJson.split(";").forEach { token ->
            val parts = token.split(":")
            if (parts.size == 2) {
                val k = parts[0].toIntOrNull(); val v = parts[1].toIntOrNull()
                if (k != null && v != null) bestTimes[k] = v
            }
        }
        val unlockedSps = unlockedSavePointsCsv.split(",").filter { it.isNotBlank() }.toSet().ifEmpty { setOf("w1_sp_entry") }
        val defeatedTrigs = defeatedTriggersCsv.split(",").filter { it.isNotBlank() }.toSet()
        val resolvedSupportPoints = if (supportPoints == 0 && supportLevels.isEmpty() && level >= 5) {
            level / 5
        } else {
            supportPoints
        }
        return PlayerProgress(
            level = level,
            xp = xp,
            skillPoints = skillPoints + refundedLegacyTechPoints,
            gold = gold,
            materials = materials.ifEmpty { PlayerProgress().materials },
            skillLevels = skillLevels,
            equippedSkills = equippedSkills,
            ownedEquipment = ownedEquipment.ifEmpty { PlayerProgress().ownedEquipment },
            equippedWeaponId = equippedWeaponId,
            equippedArmorId = equippedArmorId,
            equippedRelicId = equippedRelicId,
            clearedStages = cleared,
            bestTimesSec = bestTimes,
            lastSavePointId = lastSavePointId.ifBlank { "w1_sp_entry" },
            unlockedSavePoints = unlockedSps,
            defeatedTriggers = defeatedTrigs,
            supportPoints = resolvedSupportPoints,
            supportLevels = supportLevels,
            equippedSupports = equippedSupports
        )
    }
}
