package com.example

import com.example.domain.ProgressionEngine
import com.example.domain.StrideTask
import com.example.domain.TaskCategory
import com.example.domain.TaskStatus
import com.example.domain.TimeUtils
import com.example.domain.UserProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigInteger

class ProgressionEngineTest {

    @Test
    fun bigIntegerLevelCurveMatchesQuadraticFormula() {
        // 50 * n * (n + 1): lvl 1 = 100, lvl 2 = 300, lvl 10 = 5500
        assertEquals(BigInteger.ZERO, ProgressionEngine.levelFromXp(BigInteger.ZERO))
        assertEquals(BigInteger.ZERO, ProgressionEngine.levelFromXp(BigInteger.valueOf(99)))
        assertEquals(BigInteger.ONE, ProgressionEngine.levelFromXp(BigInteger.valueOf(100)))
        assertEquals(BigInteger.valueOf(2), ProgressionEngine.levelFromXp(BigInteger.valueOf(300)))
        assertEquals(BigInteger.valueOf(10), ProgressionEngine.levelFromXp(BigInteger.valueOf(5500)))

        // Huge unbounded BigInteger test (beyond Long.MAX_VALUE)
        val hugeLevel = BigInteger.valueOf(1_000_000_000L)
        val hugeXp = ProgressionEngine.xpForLevel(hugeLevel)
        assertEquals(hugeLevel, ProgressionEngine.levelFromXp(hugeXp))
    }

    @Test
    fun shieldExponentialSequenceFromDay3ToDay10() {
        assertEquals(0, ProgressionEngine.calculateShieldGainForStreakDay(1))
        assertEquals(0, ProgressionEngine.calculateShieldGainForStreakDay(2))
        assertEquals(5, ProgressionEngine.calculateShieldGainForStreakDay(3))
        assertEquals(10, ProgressionEngine.calculateShieldGainForStreakDay(4))
        assertEquals(20, ProgressionEngine.calculateShieldGainForStreakDay(5))
        assertEquals(40, ProgressionEngine.calculateShieldGainForStreakDay(6))
        assertEquals(80, ProgressionEngine.calculateShieldGainForStreakDay(7))
        assertEquals(160, ProgressionEngine.calculateShieldGainForStreakDay(8))
        assertEquals(320, ProgressionEngine.calculateShieldGainForStreakDay(9))
        assertEquals(640, ProgressionEngine.calculateShieldGainForStreakDay(10))
    }

    @Test
    fun shieldAbsorbsDamageBeforeHpAndMissedDeductsHalfXp() {
        val progress = UserProgress(
            hp = 200,
            shieldPoints = 60,
            overallXp = BigInteger.valueOf(200),
            academicsXp = BigInteger.valueOf(200),
            dailyStreak = 4
        )
        val acadTask = StrideTask(
            id = 1,
            title = "Study",
            category = TaskCategory.ACADEMICS,
            notes = "",
            scheduledStartUtc = 0L,
            scheduledEndUtc = 60 * 60_000L,
            zoneOffsetSeconds = 0,
            localDateKey = "2026-11-29",
            status = TaskStatus.OVERDUE
        )

        val outcome = ProgressionEngine.applyTaskMissed(progress, acadTask)
        // Academics deals 100 damage: 60 absorbed by shield, 40 overflow to HP -> 160 HP
        assertEquals(60, outcome.shieldAbsorbed)
        assertEquals(0, outcome.updatedProgress.shieldPoints)
        assertEquals(40, outcome.hpLost)
        assertEquals(160, outcome.updatedProgress.hp)
        assertTrue(outcome.shieldBroken)
        assertFalse(outcome.enteredDownState)
        assertTrue(outcome.xpLost > BigInteger.ZERO)
        assertEquals(4, outcome.updatedProgress.dailyStreak) // HP/miss does not reset streak directly
    }

    @Test
    fun compactFormattingAndInfiniteTitles() {
        assertEquals("999", ProgressionEngine.formatCompact(BigInteger.valueOf(999)))
        assertEquals("1.2K", ProgressionEngine.formatCompact(BigInteger.valueOf(1250)))
        assertEquals("3.4M", ProgressionEngine.formatCompact(BigInteger.valueOf(3_400_000)))
        assertEquals("Initiate", ProgressionEngine.titleForLevel(BigInteger.ZERO))
        assertEquals("Pacer", ProgressionEngine.titleForLevel(BigInteger.TEN))
        assertEquals("Tier 25", ProgressionEngine.titleForLevel(BigInteger.valueOf(250)))
    }

    @Test
    fun weeklyAndMonthlyStreakThresholds() {
        val baseWeekMon = "2026-11-23" // Monday
        val fiveDays = (0..4).map { TimeUtils.shiftDateKey(baseWeekMon, it) }.toSet()
        assertEquals(1, ProgressionEngine.computeWeeklyStreak(fiveDays, "2026-11-27"))

        val twentyDays = (1..20).map { String.format("2026-11-%02d", it) }.toSet()
        assertEquals(1, ProgressionEngine.computeMonthlyStreak(twentyDays, "2026-11-20"))
    }
}
