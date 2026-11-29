package com.example.domain

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.min

object ProgressionEngine {
    const val MAX_HP = 200
    const val MAX_SP = 1000
    const val COMPLETION_MIN_RATIO = 0.80

    private val FIFTY = BigInteger.valueOf(50L)

    private val TIER_TITLES = listOf(
        "Initiate",          // 0-9
        "Pacer",             // 10-19
        "Strider",           // 20-29
        "Cadence Runner",    // 30-39
        "Trailblazer",       // 40-49
        "Endurer",           // 50-59
        "Vanguard",          // 60-69
        "Ironheart",         // 70-79
        "Tempest",           // 80-89
        "Horizon Seeker",    // 90-99
        "Centurion",         // 100-109
        "Apex Courier",      // 110-119
        "Chronos",           // 120-129
        "Radiant",           // 130-139
        "Mythic Pacer",      // 140-149
        "Ascendant",         // 150-159
        "Sovereign",         // 160-169
        "Starforged",        // 170-179
        "Eternity",          // 180-189
        "Infinite Stride"    // 190-199
    )

    private val YEARLY_TITLES = listOf(
        "Yearling",
        "Solar Vanguard",
        "Orbital Sentinel",
        "Equinox Master",
        "Chronicle Keeper",
        "Astral Paragon"
    )

    fun bigIntSqrt(n: BigInteger): BigInteger {
        if (n <= BigInteger.ZERO) return BigInteger.ZERO
        if (n == BigInteger.ONE) return BigInteger.ONE
        var a = BigInteger.ONE
        var b = n.shiftRight(5).add(BigInteger.valueOf(8))
        while (b >= a) {
            val mid = a.add(b).shiftRight(1)
            if (mid * mid > n) {
                b = mid.subtract(BigInteger.ONE)
            } else {
                a = mid.add(BigInteger.ONE)
            }
        }
        return a.subtract(BigInteger.ONE)
    }

    fun xpForLevel(level: BigInteger): BigInteger {
        if (level <= BigInteger.ZERO) return BigInteger.ZERO
        return FIFTY.multiply(level).multiply(level.add(BigInteger.ONE))
    }

    fun levelFromXp(xp: BigInteger): BigInteger {
        if (xp <= BigInteger.ZERO) return BigInteger.ZERO
        val q = xp.divide(FIFTY)
        val disc = q.multiply(BigInteger.valueOf(4L)).add(BigInteger.ONE)
        val root = bigIntSqrt(disc)
        var lvl = root.subtract(BigInteger.ONE).divide(BigInteger.TWO)
        while (xpForLevel(lvl.add(BigInteger.ONE)) <= xp) {
            lvl = lvl.add(BigInteger.ONE)
        }
        while (lvl > BigInteger.ZERO && xpForLevel(lvl) > xp) {
            lvl = lvl.subtract(BigInteger.ONE)
        }
        return lvl
    }

    fun levelProgressFraction(xp: BigInteger): Float {
        val lvl = levelFromXp(xp)
        val currentFloor = xpForLevel(lvl)
        val nextFloor = xpForLevel(lvl.add(BigInteger.ONE))
        val span = nextFloor.subtract(currentFloor)
        if (span <= BigInteger.ZERO) return 0f
        val into = xp.subtract(currentFloor)
        return BigDecimal(into).divide(BigDecimal(span), 4, RoundingMode.DOWN).toFloat().coerceIn(0f, 1f)
    }

    fun titleForLevel(level: BigInteger): String {
        val tierIndex = level.divide(BigInteger.TEN)
        return if (tierIndex < BigInteger.valueOf(TIER_TITLES.size.toLong())) {
            TIER_TITLES[tierIndex.toInt()]
        } else {
            "Tier ${tierIndex}"
        }
    }

    fun titleForYearlyLevel(yearlyLevel: Int): String {
        if (yearlyLevel <= 0) return "Unranked"
        val base = if (yearlyLevel <= YEARLY_TITLES.size) {
            YEARLY_TITLES[yearlyLevel - 1]
        } else {
            "Epoch $yearlyLevel"
        }
        return "Year $yearlyLevel · $base"
    }

    fun formatCompact(value: BigInteger): String {
        val abs = value.abs()
        val sign = if (value.signum() < 0) "-" else ""
        if (abs < BigInteger.valueOf(1_000L)) {
            return "$sign$abs"
        }
        val suffixes = listOf(
            BigInteger.TEN.pow(3) to "K",
            BigInteger.TEN.pow(6) to "M",
            BigInteger.TEN.pow(9) to "B",
            BigInteger.TEN.pow(12) to "T",
            BigInteger.TEN.pow(15) to "Qa"
        )
        for ((threshold, suffix) in suffixes.reversed()) {
            if (abs >= threshold) {
                if (abs >= BigInteger.TEN.pow(18)) {
                    val bd = BigDecimal(abs, MathContext(4))
                    val str = bd.toString()
                    // Format as scientific notation like 1.23e18
                    val digits = abs.toString()
                    val exp = digits.length - 1
                    val lead = digits.take(1)
                    val dec = digits.drop(1).take(2).padEnd(2, '0')
                    return "$sign$lead.${dec}e$exp"
                }
                val scaled = BigDecimal(abs).divide(BigDecimal(threshold), 1, RoundingMode.DOWN)
                val formatted = if (scaled.stripTrailingZeros().scale() <= 0) {
                    scaled.toBigInteger().toString()
                } else {
                    scaled.toPlainString()
                }
                return "$sign$formatted$suffix"
            }
        }
        return value.toString()
    }

    fun formatFull(value: BigInteger): String {
        return NumberFormat.getIntegerInstance(Locale.US).format(value)
    }

    fun streakBonusPercent(dailyStreak: Int, weeklyStreak: Int, monthlyStreak: Int): Int {
        val dailyPct = min(dailyStreak * 2, 50)
        val weeklyPct = if (weeklyStreak >= 4) 10 else 0
        val monthlyPct = if (monthlyStreak >= 3) 25 else 0
        return min(dailyPct + weeklyPct + monthlyPct, 100)
    }

    fun yearlyBonusPercent(yearlyLevel: Int): Int {
        return min(yearlyLevel * 25, 200)
    }

    fun calculateTaskXp(
        plannedMinutes: Int,
        isExtended: Boolean,
        isDownState: Boolean,
        dailyStreak: Int,
        weeklyStreak: Int,
        monthlyStreak: Int,
        yearlyLevel: Int
    ): BigInteger {
        val base = min(plannedMinutes.coerceAtLeast(1), 120).toLong()
        val extNum = if (isExtended) 3L else 4L // /4
        val downNum = if (isDownState) 1L else 2L // /2
        val streakMult = 100L + streakBonusPercent(dailyStreak, weeklyStreak, monthlyStreak)
        val yearlyMult = 100L + yearlyBonusPercent(yearlyLevel)

        val numerator = BigInteger.valueOf(base)
            .multiply(BigInteger.valueOf(extNum))
            .multiply(BigInteger.valueOf(downNum))
            .multiply(BigInteger.valueOf(streakMult))
            .multiply(BigInteger.valueOf(yearlyMult))

        val denominator = BigInteger.valueOf(4L * 2L * 100L * 100L)
        return numerator.divide(denominator).max(BigInteger.ONE)
    }

    fun calculateShieldGainForStreakDay(streakDay: Int): Int {
        if (streakDay < 3) return 0
        val exp = (streakDay - 3).coerceAtMost(10)
        return (5 * (1 shl exp)).coerceAtMost(MAX_SP)
    }

    fun hasMinimumCompletionDuration(task: StrideTask, nowUtc: Long): Boolean {
        val actualStart = task.actualStartUtc ?: return false
        val actualSeconds = ((nowUtc - actualStart) / 1000L).coerceAtLeast(0L)
        val requiredSeconds = (task.plannedMinutes * 60L * COMPLETION_MIN_RATIO).toLong()
        return actualSeconds >= requiredSeconds
    }

    data class CompletionOutcome(
        val updatedProgress: UserProgress,
        val xpGained: BigInteger,
        val hpDelta: Int,
        val spDelta: Int,
        val leveledUp: Boolean,
        val newOverallLevel: BigInteger,
        val shieldBecameFull: Boolean,
        val yearlyJustUnlocked: Boolean,
        val milestoneDaily: Int?,
        val milestoneWeekly: Int?,
        val milestoneMonthly: Int?
    )

    fun applyTaskCompletion(
        progress: UserProgress,
        task: StrideTask,
        completionDateKey: String,
        allCompletedDateKeys: Set<String>
    ): CompletionOutcome {
        val isExtended = task.extendedMinutes > 0
        val dateSetAfter = allCompletedDateKeys + completionDateKey

        // Evaluate daily streak update on this completion
        val prevCompletedDate = progress.lastCompletedDateKey
        val newDailyStreak: Int
        val streakBrokenBeforeThis: Boolean
        if (prevCompletedDate == null) {
            newDailyStreak = 1
            streakBrokenBeforeThis = false
        } else if (prevCompletedDate == completionDateKey) {
            newDailyStreak = progress.dailyStreak.coerceAtLeast(1)
            streakBrokenBeforeThis = false
        } else {
            val gap = TimeUtils.daysBetween(prevCompletedDate, completionDateKey)
            if (gap == 1) {
                newDailyStreak = progress.dailyStreak + 1
                streakBrokenBeforeThis = false
            } else if (gap > 1) {
                newDailyStreak = 1
                streakBrokenBeforeThis = true
            } else {
                // Past date backfill or same day
                newDailyStreak = progress.dailyStreak.coerceAtLeast(1)
                streakBrokenBeforeThis = false
            }
        }

        // Compute weekly & monthly streaks from completed calendar dates
        val newWeeklyStreak = computeWeeklyStreak(dateSetAfter, completionDateKey)
        val newMonthlyStreak = computeMonthlyStreak(dateSetAfter, completionDateKey)

        // Yearly accumulation: every 365 consecutive days increments Yearly level; breaking pauses progress
        val isFirstCompletionToday = prevCompletedDate != completionDateKey
        val newYearlyDays = if (isFirstCompletionToday) {
            progress.yearlyDaysAccumulated + 1
        } else {
            progress.yearlyDaysAccumulated
        }
        val computedYearlyLevel = newYearlyDays / 365
        val newYearlyLevel = maxOf(progress.yearlyLevel, computedYearlyLevel)
        val yearlyJustUnlocked = !progress.yearlyThemeUnlocked && newYearlyLevel >= 1

        // Shield points: halve if streak broke prior to this day's completion, then add exponential day reward
        var workingSp = if (streakBrokenBeforeThis) progress.shieldPoints / 2 else progress.shieldPoints
        var spDelta = 0
        val awardShieldToday = progress.lastShieldAwardedDateKey != completionDateKey
        if (awardShieldToday) {
            val potentialGain = calculateShieldGainForStreakDay(newDailyStreak)
            val actualGain = potentialGain.coerceAtMost(MAX_SP - workingSp)
            workingSp += actualGain
            spDelta = actualGain
        }
        val shieldBecameFull = progress.shieldPoints < MAX_SP && workingSp >= MAX_SP
        val newShieldFullCount = if (shieldBecameFull) progress.shieldFullCount + 1 else progress.shieldFullCount

        // XP calculation
        val xpGained = calculateTaskXp(
            plannedMinutes = task.plannedMinutes,
            isExtended = isExtended,
            isDownState = progress.isDownState,
            dailyStreak = newDailyStreak,
            weeklyStreak = newWeeklyStreak,
            monthlyStreak = newMonthlyStreak,
            yearlyLevel = newYearlyLevel
        )

        val oldLevel = levelFromXp(progress.overallXp)
        val newOverallXp = progress.overallXp.add(xpGained)
        val newLevel = levelFromXp(newOverallXp)
        val leveledUp = newLevel > oldLevel

        val newAcademicsXp = if (task.category == TaskCategory.ACADEMICS) progress.academicsXp.add(xpGained) else progress.academicsXp
        val newSportsXp = if (task.category == TaskCategory.SPORTS) progress.sportsXp.add(xpGained) else progress.sportsXp
        val newHealthXp = if (task.category == TaskCategory.HEALTH) progress.healthXp.add(xpGained) else progress.healthXp

        // HP regeneration (+10 on-time, +5 extended; full restore on level-up)
        val regen = if (isExtended) 5 else 10
        val newHp = if (leveledUp) MAX_HP else (progress.hp + regen).coerceAtMost(MAX_HP)
        val hpDelta = newHp - progress.hp
        val newDownState = if (progress.isDownState && newHp <= 50) true else false

        val newNoExtStreak = if (!isExtended) progress.noExtensionCleanStreak + 1 else 0

        val updatedProgress = progress.copy(
            hp = newHp,
            shieldPoints = workingSp,
            overallXp = newOverallXp,
            academicsXp = newAcademicsXp,
            sportsXp = newSportsXp,
            healthXp = newHealthXp,
            dailyStreak = newDailyStreak,
            bestDailyStreak = maxOf(progress.bestDailyStreak, newDailyStreak),
            weeklyStreak = newWeeklyStreak,
            monthlyStreak = newMonthlyStreak,
            yearlyLevel = newYearlyLevel,
            yearlyDaysAccumulated = newYearlyDays,
            yearlyThemeUnlocked = progress.yearlyThemeUnlocked || newYearlyLevel >= 1,
            isDownState = newDownState,
            shieldFullCount = newShieldFullCount,
            noExtensionCleanStreak = newNoExtStreak,
            lastCompletedDateKey = completionDateKey,
            lastShieldAwardedDateKey = if (awardShieldToday) completionDateKey else progress.lastShieldAwardedDateKey
        )

        val milestoneDaily = if (isFirstCompletionToday && newDailyStreak in setOf(3, 7, 14, 30, 60, 100, 180, 365)) newDailyStreak else null
        val milestoneWeekly = if (newWeeklyStreak > progress.weeklyStreak && newWeeklyStreak in setOf(1, 4, 8, 12, 26, 52)) newWeeklyStreak else null
        val milestoneMonthly = if (newMonthlyStreak > progress.monthlyStreak && newMonthlyStreak in setOf(1, 3, 6, 12)) newMonthlyStreak else null

        return CompletionOutcome(
            updatedProgress = updatedProgress,
            xpGained = xpGained,
            hpDelta = hpDelta,
            spDelta = spDelta,
            leveledUp = leveledUp,
            newOverallLevel = newLevel,
            shieldBecameFull = shieldBecameFull,
            yearlyJustUnlocked = yearlyJustUnlocked,
            milestoneDaily = milestoneDaily,
            milestoneWeekly = milestoneWeekly,
            milestoneMonthly = milestoneMonthly
        )
    }

    data class MissOutcome(
        val updatedProgress: UserProgress,
        val xpLost: BigInteger,
        val shieldAbsorbed: Int,
        val hpLost: Int,
        val enteredDownState: Boolean,
        val shieldBroken: Boolean
    )

    fun applyTaskMissed(progress: UserProgress, task: StrideTask): MissOutcome {
        val rawDamage = if (task.category == TaskCategory.ACADEMICS) 100 else 15
        val absorbed = min(progress.shieldPoints, rawDamage)
        val overflowHpLoss = (rawDamage - absorbed).coerceAtLeast(0)

        val newSp = (progress.shieldPoints - absorbed).coerceAtLeast(0)
        val newHp = (progress.hp - overflowHpLoss).coerceAtLeast(0)
        val enteredDownState = newHp == 0
        val shieldBroken = progress.shieldPoints > 0 && newSp == 0 && absorbed > 0

        // Lose 50% of the XP the task would have earned (never below 0)
        val wouldHaveEarned = calculateTaskXp(
            plannedMinutes = task.plannedMinutes,
            isExtended = task.extendedMinutes > 0,
            isDownState = progress.isDownState,
            dailyStreak = progress.dailyStreak,
            weeklyStreak = progress.weeklyStreak,
            monthlyStreak = progress.monthlyStreak,
            yearlyLevel = progress.yearlyLevel
        )
        val xpPenalty = wouldHaveEarned.divide(BigInteger.TWO)
        val newOverallXp = progress.overallXp.subtract(xpPenalty).max(BigInteger.ZERO)
        val actualXpLost = progress.overallXp.subtract(newOverallXp)

        val newCatXp = { catXp: BigInteger -> catXp.subtract(xpPenalty).max(BigInteger.ZERO) }

        val updatedProgress = progress.copy(
            hp = newHp,
            shieldPoints = newSp,
            overallXp = newOverallXp,
            academicsXp = if (task.category == TaskCategory.ACADEMICS) newCatXp(progress.academicsXp) else progress.academicsXp,
            sportsXp = if (task.category == TaskCategory.SPORTS) newCatXp(progress.sportsXp) else progress.sportsXp,
            healthXp = if (task.category == TaskCategory.HEALTH) newCatXp(progress.healthXp) else progress.healthXp,
            isDownState = progress.isDownState || enteredDownState,
            hadZeroHp = progress.hadZeroHp || enteredDownState,
            noExtensionCleanStreak = 0
        )

        return MissOutcome(
            updatedProgress = updatedProgress,
            xpLost = actualXpLost,
            shieldAbsorbed = absorbed,
            hpLost = progress.hp - newHp,
            enteredDownState = enteredDownState,
            shieldBroken = shieldBroken
        )
    }

    /**
     * Evaluates streak breaks when a full local calendar day closes without completions.
     */
    fun evaluateCalendarRollover(
        progress: UserProgress,
        todayDateKey: String,
        completedDateKeys: Set<String>
    ): UserProgress {
        var updated = progress
        val lastCompleted = progress.lastCompletedDateKey
        if (lastCompleted != null) {
            val gapDays = TimeUtils.daysBetween(lastCompleted, todayDateKey)
            // If >= 2 days passed since last completed day, at least one full day had 0 completions -> daily streak resets
            if (gapDays >= 2 && progress.dailyStreak > 0) {
                updated = updated.copy(
                    dailyStreak = 0,
                    shieldPoints = progress.shieldPoints / 2
                )
            }
        }
        val weekly = computeWeeklyStreak(completedDateKeys, todayDateKey)
        val monthly = computeMonthlyStreak(completedDateKeys, todayDateKey)
        return updated.copy(
            weeklyStreak = weekly,
            monthlyStreak = monthly,
            lastEvaluatedDateKey = todayDateKey
        )
    }

    fun computeWeeklyStreak(completedDateKeys: Set<String>, referenceDateKey: String): Int {
        if (completedDateKeys.isEmpty()) return 0
        val daysByWeek = completedDateKeys.groupBy { TimeUtils.weekKeyMondayStart(it) }
        val currentWeek = TimeUtils.weekKeyMondayStart(referenceDateKey)
        var cursorWeek = currentWeek
        var streak = 0

        // Current week counts immediately if already >= 5 distinct days; otherwise start from previous week
        val currentCount = daysByWeek[currentWeek]?.distinct()?.size ?: 0
        if (currentCount >= 5) {
            streak += 1
            cursorWeek = TimeUtils.shiftDateKey(currentWeek, -7)
        } else {
            cursorWeek = TimeUtils.shiftDateKey(currentWeek, -7)
        }

        while (true) {
            val count = daysByWeek[cursorWeek]?.distinct()?.size ?: 0
            if (count >= 5) {
                streak += 1
                cursorWeek = TimeUtils.shiftDateKey(cursorWeek, -7)
            } else {
                break
            }
        }
        return streak
    }

    fun computeMonthlyStreak(completedDateKeys: Set<String>, referenceDateKey: String): Int {
        if (completedDateKeys.isEmpty()) return 0
        val daysByMonth = completedDateKeys.groupBy { TimeUtils.monthKey(it) }
        val currentMonth = TimeUtils.monthKey(referenceDateKey)
        var cursorMonth = currentMonth
        var streak = 0

        val currentCount = daysByMonth[currentMonth]?.distinct()?.size ?: 0
        if (currentCount >= 20) {
            streak += 1
            cursorMonth = TimeUtils.previousMonthKey(currentMonth)
        } else {
            cursorMonth = TimeUtils.previousMonthKey(currentMonth)
        }

        while (true) {
            val count = daysByMonth[cursorMonth]?.distinct()?.size ?: 0
            if (count >= 20) {
                streak += 1
                cursorMonth = TimeUtils.previousMonthKey(cursorMonth)
            } else {
                break
            }
        }
        return streak
    }

    /**
     * Rolling 30-day Discipline Score (0..1000) + 30-day daily trend series for sparkline.
     */
    fun computeDisciplineScoreAndTrend(
        tasks: List<StrideTask>,
        dailyStreak: Int,
        todayDateKey: String
    ): Pair<Int, List<Float>> {
        val windowKeys = (29 downTo 0).map { TimeUtils.shiftDateKey(todayDateKey, -it) }
        val windowSet = windowKeys.toSet()

        var rollingCompleted = 0
        var rollingTotal = 0
        val trend = mutableListOf<Float>()

        val tasksByDate = tasks.groupBy { it.localDateKey }
        for (dateKey in windowKeys) {
            val dayTasks = tasksByDate[dateKey].orEmpty()
            val c = dayTasks.count { it.status == TaskStatus.COMPLETED }
            val m = dayTasks.count { it.status == TaskStatus.MISSED }
            rollingCompleted += c
            rollingTotal += (c + m)

            val rate = if (rollingTotal > 0) rollingCompleted.toFloat() / rollingTotal.toFloat() else 0.75f
            val streakFactor = 1f + (min(dailyStreak, 30) * 0.02f)
            val point = (rate * 500f * streakFactor).coerceIn(0f, 1000f)
            trend.add(point)
        }

        val overallWindowTasks = tasks.filter { it.localDateKey in windowSet }
        val totalC = overallWindowTasks.count { it.status == TaskStatus.COMPLETED }
        val totalM = overallWindowTasks.count { it.status == TaskStatus.MISSED }
        val finalRate = if (totalC + totalM > 0) totalC.toFloat() / (totalC + totalM).toFloat() else 0f
        val streakFactor = 1f + (min(dailyStreak, 30) * 0.02f)
        val score = (finalRate * 625f * streakFactor).toInt().coerceIn(0, 1000)
        return score to trend
    }

    fun evaluateBadges(
        progress: UserProgress,
        tasks: List<StrideTask>,
        existingUnlocked: Map<BadgeId, Long?>
    ): List<BadgeId> {
        val completedTasks = tasks.filter { it.status == TaskStatus.COMPLETED }
        val acadCount = completedTasks.count { it.category == TaskCategory.ACADEMICS }
        val sportsCount = completedTasks.count { it.category == TaskCategory.SPORTS }
        val healthCount = completedTasks.count { it.category == TaskCategory.HEALTH }

        val newlyUnlocked = mutableListOf<BadgeId>()
        fun check(id: BadgeId, condition: Boolean) {
            if (condition && existingUnlocked[id] == null) {
                newlyUnlocked.add(id)
            }
        }

        check(BadgeId.FIRST_TASK, completedTasks.isNotEmpty())
        check(BadgeId.SEVEN_DAY_STREAK, progress.bestDailyStreak >= 7)
        check(BadgeId.FIRST_WEEKLY_STREAK, progress.weeklyStreak >= 1)
        check(BadgeId.FIRST_MONTHLY_STREAK, progress.monthlyStreak >= 1)
        check(BadgeId.YEARLY_UNLOCKED, progress.yearlyLevel >= 1 || progress.yearlyThemeUnlocked)
        check(BadgeId.TEN_PER_CATEGORY, acadCount >= 10 && sportsCount >= 10 && healthCount >= 10)
        check(BadgeId.NO_EXTENSIONS_TEN, progress.noExtensionCleanStreak >= 10)
        check(BadgeId.SURVIVED_HP_ZERO, progress.hadZeroHp && progress.hp > 50 && !progress.isDownState)
        check(BadgeId.SHIELD_FULL, progress.shieldFullCount >= 1 || progress.shieldPoints >= MAX_SP)
        check(BadgeId.UNBROKEN_THREE, progress.shieldFullCount >= 3)

        return newlyUnlocked
    }
}
