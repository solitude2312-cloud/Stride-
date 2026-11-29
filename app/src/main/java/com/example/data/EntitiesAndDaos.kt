package com.example.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import com.example.domain.BadgeId
import com.example.domain.CharacterPack
import com.example.domain.DailyActivitySummary
import com.example.domain.StrideTask
import com.example.domain.TaskCategory
import com.example.domain.TaskStatus
import com.example.domain.UnlockedBadge
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigInteger

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val categoryKey: String,
    val notes: String,
    val scheduledStartUtc: Long,
    val scheduledEndUtc: Long,
    val zoneOffsetSeconds: Int,
    val localDateKey: String,
    val actualStartUtc: Long? = null,
    val actualEndUtc: Long? = null,
    val extendedMinutes: Int = 0,
    val statusName: String = TaskStatus.SCHEDULED.name,
    val proofImagePath: String? = null,
    val proofHashHex: String? = null,
    val xpDeltaString: String = "0",
    val hpDelta: Int = 0,
    val spDelta: Int = 0,
    val characterComment: String = ""
) {
    fun toDomain(): StrideTask = StrideTask(
        id = id,
        title = title,
        category = TaskCategory.fromKey(categoryKey),
        notes = notes,
        scheduledStartUtc = scheduledStartUtc,
        scheduledEndUtc = scheduledEndUtc,
        zoneOffsetSeconds = zoneOffsetSeconds,
        localDateKey = localDateKey,
        actualStartUtc = actualStartUtc,
        actualEndUtc = actualEndUtc,
        extendedMinutes = extendedMinutes,
        status = TaskStatus.fromString(statusName),
        proofImagePath = proofImagePath,
        proofHashHex = proofHashHex,
        xpDelta = xpDeltaString.toBigIntegerOrNull() ?: BigInteger.ZERO,
        hpDelta = hpDelta,
        spDelta = spDelta,
        characterComment = characterComment
    )

    companion object {
        fun fromDomain(task: StrideTask): TaskEntity = TaskEntity(
            id = task.id,
            title = task.title,
            categoryKey = task.category.key,
            notes = task.notes,
            scheduledStartUtc = task.scheduledStartUtc,
            scheduledEndUtc = task.scheduledEndUtc,
            zoneOffsetSeconds = task.zoneOffsetSeconds,
            localDateKey = task.localDateKey,
            actualStartUtc = task.actualStartUtc,
            actualEndUtc = task.actualEndUtc,
            extendedMinutes = task.extendedMinutes,
            statusName = task.status.name,
            proofImagePath = task.proofImagePath,
            proofHashHex = task.proofHashHex,
            xpDeltaString = task.xpDelta.toString(),
            hpDelta = task.hpDelta,
            spDelta = task.spDelta,
            characterComment = task.characterComment
        )
    }
}

@Entity(tableName = "proof_hashes")
data class ProofHashEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hashValue: Long,
    val hashHex: String,
    val imagePath: String,
    val taskId: Long,
    val createdAtUtc: Long
)

@Entity(tableName = "character_pack")
data class CharacterPackEntity(
    @PrimaryKey val id: String,
    val name: String,
    val tagline: String,
    val avatarStyleId: Int,
    val paletteId: Int,
    val voiceNotes: String,
    val personaPrompt: String,
    val isAiGenerated: Boolean,
    val linesJson: String,
    val createdAtUtc: Long
) {
    fun toDomain(): CharacterPack {
        val map = mutableMapOf<String, List<String>>()
        runCatching {
            val root = JSONObject(linesJson)
            val keys = root.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val arr = root.optJSONArray(k) ?: JSONArray()
                val list = (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
                if (list.isNotEmpty()) map[k] = list
            }
        }
        return CharacterPack(
            id = id,
            name = name,
            tagline = tagline,
            avatarStyleId = avatarStyleId,
            paletteId = paletteId,
            voiceNotes = voiceNotes,
            personaPrompt = personaPrompt,
            isAiGenerated = isAiGenerated,
            lines = map,
            createdAtUtc = createdAtUtc
        )
    }

    companion object {
        fun fromDomain(pack: CharacterPack): CharacterPackEntity {
            val obj = JSONObject()
            pack.lines.forEach { (k, list) ->
                val arr = JSONArray()
                list.forEach { arr.put(it) }
                obj.put(k, arr)
            }
            return CharacterPackEntity(
                id = pack.id,
                name = pack.name,
                tagline = pack.tagline,
                avatarStyleId = pack.avatarStyleId,
                paletteId = pack.paletteId,
                voiceNotes = pack.voiceNotes,
                personaPrompt = pack.personaPrompt,
                isAiGenerated = pack.isAiGenerated,
                linesJson = obj.toString(),
                createdAtUtc = pack.createdAtUtc
            )
        }
    }
}

@Entity(tableName = "daily_activity")
data class DailyActivityEntity(
    @PrimaryKey val localDateKey: String,
    val completionsCount: Int,
    val missedCount: Int,
    val academicsMinutes: Int,
    val sportsMinutes: Int,
    val healthMinutes: Int
) {
    fun toDomain(): DailyActivitySummary = DailyActivitySummary(
        localDateKey = localDateKey,
        completionsCount = completionsCount,
        missedCount = missedCount,
        academicsMinutes = academicsMinutes,
        sportsMinutes = sportsMinutes,
        healthMinutes = healthMinutes
    )
}

@Entity(tableName = "badges")
data class BadgeEntity(
    @PrimaryKey val badgeName: String,
    val unlockedAtUtc: Long
) {
    fun toDomain(): UnlockedBadge? = runCatching {
        UnlockedBadge(BadgeId.valueOf(badgeName), unlockedAtUtc)
    }.getOrNull()
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY scheduledStartUtc DESC")
    fun observeAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY scheduledStartUtc DESC")
    suspend fun getAllTasksSync(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getTaskById(id: Long): TaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tasks: List<TaskEntity>)

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM tasks")
    suspend fun deleteAll()
}

@Dao
interface ProofHashDao {
    @Query("SELECT * FROM proof_hashes")
    suspend fun getAllSync(): List<ProofHashEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ProofHashEntity)

    @Query("DELETE FROM proof_hashes WHERE taskId = :taskId")
    suspend fun deleteByTaskId(taskId: Long)

    @Query("DELETE FROM proof_hashes")
    suspend fun deleteAll()
}

@Dao
interface CharacterPackDao {
    @Query("SELECT * FROM character_pack ORDER BY createdAtUtc DESC LIMIT 1")
    fun observeActivePack(): Flow<CharacterPackEntity?>

    @Query("SELECT * FROM character_pack ORDER BY createdAtUtc DESC LIMIT 1")
    suspend fun getActivePackSync(): CharacterPackEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPack(pack: CharacterPackEntity)

    @Query("DELETE FROM character_pack")
    suspend fun deleteAll()
}

@Dao
interface DailyActivityDao {
    @Query("SELECT * FROM daily_activity ORDER BY localDateKey ASC")
    fun observeAll(): Flow<List<DailyActivityEntity>>

    @Query("SELECT * FROM daily_activity ORDER BY localDateKey ASC")
    suspend fun getAllSync(): List<DailyActivityEntity>

    @Query("SELECT * FROM daily_activity WHERE localDateKey = :dateKey")
    suspend fun getByDateKey(dateKey: String): DailyActivityEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DailyActivityEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<DailyActivityEntity>)

    @Query("DELETE FROM daily_activity")
    suspend fun deleteAll()
}

@Dao
interface BadgeDao {
    @Query("SELECT * FROM badges")
    fun observeAll(): Flow<List<BadgeEntity>>

    @Query("SELECT * FROM badges")
    suspend fun getAllSync(): List<BadgeEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(badge: BadgeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(badges: List<BadgeEntity>)

    @Query("DELETE FROM badges")
    suspend fun deleteAll()
}
