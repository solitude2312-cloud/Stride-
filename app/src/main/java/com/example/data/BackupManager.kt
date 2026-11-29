package com.example.data

import com.example.domain.LocalCharacterTemplates
import com.example.domain.UserProgress
import com.example.domain.WidgetSize
import com.example.domain.WidgetSlot
import com.example.domain.WidgetType
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigInteger

object BackupManager {
    private const val BACKUP_VERSION = 1

    suspend fun exportJson(db: StrideDatabase, prefs: UserPreferencesRepository): String {
        val progress = prefs.getProgressSync()
        val widgets = prefs.getWidgetsSync()
        val tasks = db.taskDao().getAllTasksSync()
        val daily = db.dailyActivityDao().getAllSync()
        val badges = db.badgeDao().getAllSync()
        val pack = db.characterPackDao().getActivePackSync()

        val root = JSONObject().apply {
            put("version", BACKUP_VERSION)
            put("exportedAtUtc", System.currentTimeMillis())

            put("progress", JSONObject().apply {
                put("hp", progress.hp)
                put("shieldPoints", progress.shieldPoints)
                put("overallXp", progress.overallXp.toString())
                put("academicsXp", progress.academicsXp.toString())
                put("sportsXp", progress.sportsXp.toString())
                put("healthXp", progress.healthXp.toString())
                put("dailyStreak", progress.dailyStreak)
                put("bestDailyStreak", progress.bestDailyStreak)
                put("weeklyStreak", progress.weeklyStreak)
                put("monthlyStreak", progress.monthlyStreak)
                put("yearlyLevel", progress.yearlyLevel)
                put("yearlyDaysAccumulated", progress.yearlyDaysAccumulated)
                put("yearlyThemeUnlocked", progress.yearlyThemeUnlocked)
                put("yearlyThemeEnabled", progress.yearlyThemeEnabled)
                put("isDownState", progress.isDownState)
                put("hadZeroHp", progress.hadZeroHp)
                put("shieldFullCount", progress.shieldFullCount)
                put("noExtensionCleanStreak", progress.noExtensionCleanStreak)
                put("lastCompletedDateKey", progress.lastCompletedDateKey ?: JSONObject.NULL)
                put("lastShieldAwardedDateKey", progress.lastShieldAwardedDateKey ?: JSONObject.NULL)
                put("lastEvaluatedDateKey", progress.lastEvaluatedDateKey ?: JSONObject.NULL)
                put("demoSeedActive", progress.demoSeedActive)
                put("onboardingCompleted", progress.onboardingCompleted)
            })

            if (pack != null) {
                put("characterPack", JSONObject().apply {
                    put("id", pack.id)
                    put("name", pack.name)
                    put("tagline", pack.tagline)
                    put("avatarStyleId", pack.avatarStyleId)
                    put("paletteId", pack.paletteId)
                    put("voiceNotes", pack.voiceNotes)
                    put("personaPrompt", pack.personaPrompt)
                    put("isAiGenerated", pack.isAiGenerated)
                    put("linesJson", pack.linesJson)
                    put("createdAtUtc", pack.createdAtUtc)
                })
            }

            put("tasks", JSONArray().apply {
                tasks.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("title", t.title)
                        put("categoryKey", t.categoryKey)
                        put("notes", t.notes)
                        put("scheduledStartUtc", t.scheduledStartUtc)
                        put("scheduledEndUtc", t.scheduledEndUtc)
                        put("zoneOffsetSeconds", t.zoneOffsetSeconds)
                        put("localDateKey", t.localDateKey)
                        put("actualStartUtc", t.actualStartUtc ?: JSONObject.NULL)
                        put("actualEndUtc", t.actualEndUtc ?: JSONObject.NULL)
                        put("extendedMinutes", t.extendedMinutes)
                        put("statusName", t.statusName)
                        put("proofImagePath", t.proofImagePath ?: JSONObject.NULL)
                        put("proofHashHex", t.proofHashHex ?: JSONObject.NULL)
                        put("xpDeltaString", t.xpDeltaString)
                        put("hpDelta", t.hpDelta)
                        put("spDelta", t.spDelta)
                        put("characterComment", t.characterComment)
                    })
                }
            })

            put("dailyActivity", JSONArray().apply {
                daily.forEach { d ->
                    put(JSONObject().apply {
                        put("localDateKey", d.localDateKey)
                        put("completionsCount", d.completionsCount)
                        put("missedCount", d.missedCount)
                        put("academicsMinutes", d.academicsMinutes)
                        put("sportsMinutes", d.sportsMinutes)
                        put("healthMinutes", d.healthMinutes)
                    })
                }
            })

            put("badges", JSONArray().apply {
                badges.forEach { b ->
                    put(JSONObject().apply {
                        put("badgeName", b.badgeName)
                        put("unlockedAtUtc", b.unlockedAtUtc)
                    })
                }
            })

            put("widgets", JSONArray().apply {
                widgets.forEach { w ->
                    put(JSONObject().apply {
                        put("type", w.type.name)
                        put("size", w.size.name)
                        put("pinned", w.pinnedOnHome)
                        put("order", w.orderIndex)
                    })
                }
            })
        }

        return root.toString(2)
    }

    suspend fun importJson(
        jsonString: String,
        db: StrideDatabase,
        prefs: UserPreferencesRepository
    ): Result<Int> = runCatching {
        val root = JSONObject(jsonString)
        val pObj = root.getJSONObject("progress")

        val progress = UserProgress(
            hp = pObj.optInt("hp", 200).coerceIn(0, 200),
            shieldPoints = pObj.optInt("shieldPoints", 0).coerceIn(0, 1000),
            overallXp = pObj.optString("overallXp", "0").toBigIntegerOrNull() ?: BigInteger.ZERO,
            academicsXp = pObj.optString("academicsXp", "0").toBigIntegerOrNull() ?: BigInteger.ZERO,
            sportsXp = pObj.optString("sportsXp", "0").toBigIntegerOrNull() ?: BigInteger.ZERO,
            healthXp = pObj.optString("healthXp", "0").toBigIntegerOrNull() ?: BigInteger.ZERO,
            dailyStreak = pObj.optInt("dailyStreak", 0).coerceAtLeast(0),
            bestDailyStreak = pObj.optInt("bestDailyStreak", 0).coerceAtLeast(0),
            weeklyStreak = pObj.optInt("weeklyStreak", 0).coerceAtLeast(0),
            monthlyStreak = pObj.optInt("monthlyStreak", 0).coerceAtLeast(0),
            yearlyLevel = pObj.optInt("yearlyLevel", 0).coerceAtLeast(0),
            yearlyDaysAccumulated = pObj.optInt("yearlyDaysAccumulated", 0).coerceAtLeast(0),
            yearlyThemeUnlocked = pObj.optBoolean("yearlyThemeUnlocked", false),
            yearlyThemeEnabled = pObj.optBoolean("yearlyThemeEnabled", false),
            isDownState = pObj.optBoolean("isDownState", false),
            hadZeroHp = pObj.optBoolean("hadZeroHp", false),
            shieldFullCount = pObj.optInt("shieldFullCount", 0).coerceAtLeast(0),
            noExtensionCleanStreak = pObj.optInt("noExtensionCleanStreak", 0).coerceAtLeast(0),
            lastCompletedDateKey = pObj.optString("lastCompletedDateKey", "").takeIf { it.isNotBlank() && it != "null" },
            lastShieldAwardedDateKey = pObj.optString("lastShieldAwardedDateKey", "").takeIf { it.isNotBlank() && it != "null" },
            lastEvaluatedDateKey = pObj.optString("lastEvaluatedDateKey", "").takeIf { it.isNotBlank() && it != "null" },
            demoSeedActive = pObj.optBoolean("demoSeedActive", false),
            onboardingCompleted = pObj.optBoolean("onboardingCompleted", true)
        )

        val tasksArr = root.optJSONArray("tasks") ?: JSONArray()
        val tasks = (0 until tasksArr.length()).map { i ->
            val o = tasksArr.getJSONObject(i)
            TaskEntity(
                id = o.optLong("id", 0L),
                title = o.getString("title"),
                categoryKey = o.getString("categoryKey"),
                notes = o.optString("notes", ""),
                scheduledStartUtc = o.getLong("scheduledStartUtc"),
                scheduledEndUtc = o.getLong("scheduledEndUtc"),
                zoneOffsetSeconds = o.optInt("zoneOffsetSeconds", 0),
                localDateKey = o.getString("localDateKey"),
                actualStartUtc = if (o.isNull("actualStartUtc")) null else o.optLong("actualStartUtc"),
                actualEndUtc = if (o.isNull("actualEndUtc")) null else o.optLong("actualEndUtc"),
                extendedMinutes = o.optInt("extendedMinutes", 0),
                statusName = o.getString("statusName"),
                proofImagePath = if (o.isNull("proofImagePath")) null else o.optString("proofImagePath"),
                proofHashHex = if (o.isNull("proofHashHex")) null else o.optString("proofHashHex"),
                xpDeltaString = o.optString("xpDeltaString", "0"),
                hpDelta = o.optInt("hpDelta", 0),
                spDelta = o.optInt("spDelta", 0),
                characterComment = o.optString("characterComment", "")
            )
        }

        val dailyArr = root.optJSONArray("dailyActivity") ?: JSONArray()
        val daily = (0 until dailyArr.length()).map { i ->
            val o = dailyArr.getJSONObject(i)
            DailyActivityEntity(
                localDateKey = o.getString("localDateKey"),
                completionsCount = o.optInt("completionsCount", 0),
                missedCount = o.optInt("missedCount", 0),
                academicsMinutes = o.optInt("academicsMinutes", 0),
                sportsMinutes = o.optInt("sportsMinutes", 0),
                healthMinutes = o.optInt("healthMinutes", 0)
            )
        }

        val badgesArr = root.optJSONArray("badges") ?: JSONArray()
        val badges = (0 until badgesArr.length()).map { i ->
            val o = badgesArr.getJSONObject(i)
            BadgeEntity(
                badgeName = o.getString("badgeName"),
                unlockedAtUtc = o.optLong("unlockedAtUtc", System.currentTimeMillis())
            )
        }

        val packObj = root.optJSONObject("characterPack")
        val packEntity = if (packObj != null) {
            CharacterPackEntity(
                id = packObj.getString("id"),
                name = packObj.getString("name"),
                tagline = packObj.optString("tagline", ""),
                avatarStyleId = packObj.optInt("avatarStyleId", 0).coerceIn(0, 7),
                paletteId = packObj.optInt("paletteId", 0).coerceIn(0, 7),
                voiceNotes = packObj.optString("voiceNotes", ""),
                personaPrompt = packObj.optString("personaPrompt", ""),
                isAiGenerated = packObj.optBoolean("isAiGenerated", false),
                linesJson = packObj.getString("linesJson"),
                createdAtUtc = packObj.optLong("createdAtUtc", System.currentTimeMillis())
            )
        } else {
            CharacterPackEntity.fromDomain(LocalCharacterTemplates.defaultSeedPack())
        }

        val widgetsArr = root.optJSONArray("widgets")
        val widgets = if (widgetsArr != null) {
            (0 until widgetsArr.length()).mapNotNull { i ->
                val o = widgetsArr.getJSONObject(i)
                val type = runCatching { WidgetType.valueOf(o.getString("type")) }.getOrNull() ?: return@mapNotNull null
                val size = runCatching { WidgetSize.valueOf(o.getString("size")) }.getOrNull() ?: WidgetSize.WIDE
                WidgetSlot(type, size, o.optBoolean("pinned", true), o.optInt("order", i))
            }
        } else UserPreferencesRepository.defaultWidgets()

        db.taskDao().deleteAll()
        db.dailyActivityDao().deleteAll()
        db.badgeDao().deleteAll()
        db.characterPackDao().deleteAll()

        db.taskDao().insertAll(tasks)
        db.dailyActivityDao().insertAll(daily)
        db.badgeDao().insertAll(badges)
        db.characterPackDao().upsertPack(packEntity)

        prefs.saveProgress(progress)
        prefs.saveWidgets(widgets)

        tasks.size
    }
}
