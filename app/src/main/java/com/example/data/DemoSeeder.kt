package com.example.data

import com.example.domain.BadgeId
import com.example.domain.LocalCharacterTemplates
import com.example.domain.TaskCategory
import com.example.domain.TaskStatus
import com.example.domain.TimeUtils
import com.example.domain.UserProgress
import java.math.BigInteger

object DemoSeeder {

    suspend fun seedIfFirstLaunch(
        db: StrideDatabase,
        prefs: UserPreferencesRepository
    ) {
        if (prefs.isInitialized()) return

        val now = System.currentTimeMillis()
        val offsetSec = TimeUtils.currentZoneOffsetSeconds(now)
        val todayKey = TimeUtils.todayLocalDateKey(now)
        val dayMinus1 = TimeUtils.shiftDateKey(todayKey, -1)
        val dayMinus2 = TimeUtils.shiftDateKey(todayKey, -2)
        val dayMinus3 = TimeUtils.shiftDateKey(todayKey, -3)
        val dayMinus4 = TimeUtils.shiftDateKey(todayKey, -4)

        // 5 seeded sample tasks across Academics, Sports, and Health
        // Days -4, -3, -2, -1, and today (1 completed today + 1 scheduled ready to start)
        // Gives a 5-day active streak -> Shield Points = d3(+5) + d4(+10) + d5(+20) = 35 SP!
        val seedTasks = listOf(
            TaskEntity(
                title = "Algorithms Problem Set",
                categoryKey = TaskCategory.ACADEMICS.key,
                notes = "Graph traversal drills & complexity proofs",
                scheduledStartUtc = now - 4 * 86_400_000L - 3_600_000L,
                scheduledEndUtc = now - 4 * 86_400_000L,
                zoneOffsetSeconds = offsetSec,
                localDateKey = dayMinus4,
                actualStartUtc = now - 4 * 86_400_000L - 3_600_000L,
                actualEndUtc = now - 4 * 86_400_000L - 120_000L,
                statusName = TaskStatus.COMPLETED.name,
                xpDeltaString = "60",
                hpDelta = 0,
                spDelta = 0,
                characterComment = "Day 1 in the books. Quiet focus compounds faster than bursts of noise."
            ),
            TaskEntity(
                title = "Zone 2 Tempo Run",
                categoryKey = TaskCategory.SPORTS.key,
                notes = "5km aerobic base run around the park loop",
                scheduledStartUtc = now - 3 * 86_400_000L - 2_700_000L,
                scheduledEndUtc = now - 3 * 86_400_000L,
                zoneOffsetSeconds = offsetSec,
                localDateKey = dayMinus3,
                actualStartUtc = now - 3 * 86_400_000L - 2_700_000L,
                actualEndUtc = now - 3 * 86_400_000L - 60_000L,
                statusName = TaskStatus.COMPLETED.name,
                xpDeltaString = "46",
                hpDelta = 0,
                spDelta = 0,
                characterComment = "Clean cadence and steady breathing. Two days stacked."
            ),
            TaskEntity(
                title = "Core Mobility & Hydration",
                categoryKey = TaskCategory.HEALTH.key,
                notes = "25m hip flexor stretch + 1L electrolytes",
                scheduledStartUtc = now - 2 * 86_400_000L - 1_500_000L,
                scheduledEndUtc = now - 2 * 86_400_000L,
                zoneOffsetSeconds = offsetSec,
                localDateKey = dayMinus2,
                actualStartUtc = now - 2 * 86_400_000L - 1_500_000L,
                actualEndUtc = now - 2 * 86_400_000L - 30_000L,
                statusName = TaskStatus.COMPLETED.name,
                xpDeltaString = "26",
                hpDelta = 0,
                spDelta = 5,
                characterComment = "Day 3 activates your Shield! Five points charged through steady care."
            ),
            TaskEntity(
                title = "Systems Architecture Reading",
                categoryKey = TaskCategory.ACADEMICS.key,
                notes = "Chapter 4 storage engines & B-Trees",
                scheduledStartUtc = now - 86_400_000L - 3_600_000L,
                scheduledEndUtc = now - 86_400_000L,
                zoneOffsetSeconds = offsetSec,
                localDateKey = dayMinus1,
                actualStartUtc = now - 86_400_000L - 3_600_000L,
                actualEndUtc = now - 86_400_000L - 90_000L,
                statusName = TaskStatus.COMPLETED.name,
                xpDeltaString = "64",
                hpDelta = 0,
                spDelta = 10,
                characterComment = "Shield doubled to 15 SP on Day 4. Keep this calm momentum rolling."
            ),
            TaskEntity(
                title = "Morning Strength Circuit",
                categoryKey = TaskCategory.SPORTS.key,
                notes = "Kettlebell swings, pull-ups, and plank holds",
                scheduledStartUtc = now - 2_400_000L,
                scheduledEndUtc = now - 300_000L,
                zoneOffsetSeconds = offsetSec,
                localDateKey = todayKey,
                actualStartUtc = now - 2_400_000L,
                actualEndUtc = now - 300_000L,
                statusName = TaskStatus.COMPLETED.name,
                xpDeltaString = "38",
                hpDelta = 0,
                spDelta = 20,
                characterComment = "Day 5 complete! Shield jumped to 35 SP. Ready whenever you start your next block."
            )
        )

        val seedDaily = listOf(
            DailyActivityEntity(dayMinus4, 1, 0, 60, 0, 0),
            DailyActivityEntity(dayMinus3, 1, 0, 0, 45, 0),
            DailyActivityEntity(dayMinus2, 1, 0, 0, 0, 25),
            DailyActivityEntity(dayMinus1, 1, 0, 60, 0, 0),
            DailyActivityEntity(todayKey, 1, 0, 0, 35, 0)
        )

        db.taskDao().insertAll(seedTasks)
        db.dailyActivityDao().insertAll(seedDaily)
        db.characterPackDao().upsertPack(
            CharacterPackEntity.fromDomain(LocalCharacterTemplates.defaultSeedPack())
        )
        db.badgeDao().insert(BadgeEntity(BadgeId.FIRST_TASK.name, now - 4 * 86_400_000L))

        val initialProgress = UserProgress(
            hp = 200,
            shieldPoints = 35,
            overallXp = BigInteger.valueOf(234L),
            academicsXp = BigInteger.valueOf(124L),
            sportsXp = BigInteger.valueOf(84L),
            healthXp = BigInteger.valueOf(26L),
            dailyStreak = 5,
            bestDailyStreak = 5,
            weeklyStreak = 1,
            monthlyStreak = 0,
            yearlyLevel = 0,
            yearlyDaysAccumulated = 5,
            yearlyThemeUnlocked = false,
            yearlyThemeEnabled = false,
            isDownState = false,
            hadZeroHp = false,
            shieldFullCount = 0,
            noExtensionCleanStreak = 5,
            lastCompletedDateKey = todayKey,
            lastShieldAwardedDateKey = todayKey,
            lastEvaluatedDateKey = todayKey,
            demoSeedActive = true,
            onboardingCompleted = true
        )
        prefs.saveProgress(initialProgress)
        prefs.saveWidgets(UserPreferencesRepository.defaultWidgets())
    }

    suspend fun clearDemoData(
        db: StrideDatabase,
        prefs: UserPreferencesRepository
    ) {
        db.taskDao().deleteAll()
        db.proofHashDao().deleteAll()
        db.dailyActivityDao().deleteAll()
        db.badgeDao().deleteAll()
        // Keep current character pack if user already customized it, otherwise keep default
        val existingPack = db.characterPackDao().getActivePackSync()
        if (existingPack == null) {
            db.characterPackDao().upsertPack(
                CharacterPackEntity.fromDomain(LocalCharacterTemplates.defaultSeedPack())
            )
        }
        prefs.resetAll(onboardingCompleted = true)
    }

    suspend fun clearAllData(
        db: StrideDatabase,
        prefs: UserPreferencesRepository
    ) {
        db.taskDao().deleteAll()
        db.proofHashDao().deleteAll()
        db.dailyActivityDao().deleteAll()
        db.badgeDao().deleteAll()
        db.characterPackDao().deleteAll()
        db.characterPackDao().upsertPack(
            CharacterPackEntity.fromDomain(LocalCharacterTemplates.defaultSeedPack())
        )
        prefs.resetAll(onboardingCompleted = false)
    }
}
