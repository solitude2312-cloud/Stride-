package com.example.domain

import java.math.BigInteger

enum class TaskCategory(val label: String, val key: String) {
    ACADEMICS("Academics", "academics"),
    SPORTS("Sports", "sports"),
    HEALTH("Health", "health");

    companion object {
        fun fromKey(key: String): TaskCategory =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) || it.name.equals(key, ignoreCase = true) }
                ?: ACADEMICS
    }
}

enum class TaskStatus {
    SCHEDULED,
    ACTIVE,
    OVERDUE,
    COMPLETED,
    MISSED;

    companion object {
        fun fromString(value: String): TaskStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: SCHEDULED
    }
}

enum class CharacterTrigger(val key: String, val supportsCategoryVariants: Boolean = false) {
    TASK_START("task_start", supportsCategoryVariants = true),
    HALFWAY("halfway", supportsCategoryVariants = true),
    FIVE_MIN_LEFT("five_min_left", supportsCategoryVariants = true),
    COMPLETED("completed", supportsCategoryVariants = true),
    OVERDUE("overdue", supportsCategoryVariants = true),
    EXTENDED("extended", supportsCategoryVariants = true),
    MISSED("missed", supportsCategoryVariants = true),
    HP_LOSS("hp_loss"),
    HP_LOW("hp_low"),
    HP_ZERO("hp_zero"),
    SHIELD_GAIN("shield_gain"),
    SHIELD_ABSORB("shield_absorb"),
    SHIELD_BREAK("shield_break"),
    SHIELD_FULL("shield_full"),
    LEVEL_UP("level_up"),
    STREAK_DAILY_MILESTONE("streak_daily_milestone"),
    STREAK_WEEKLY_MILESTONE("streak_weekly_milestone"),
    STREAK_MONTHLY_MILESTONE("streak_monthly_milestone"),
    YEARLY_UNLOCK("yearly_unlock"),
    RETURN_AFTER_ABSENCE("return_after_absence")
}

enum class CharacterMood(val label: String) {
    THRIVING("Thriving"),
    STEADY("Steady"),
    STRAINED("Strained"),
    DOWN("Down")
}

data class CharacterPack(
    val id: String,
    val name: String,
    val tagline: String,
    val avatarStyleId: Int, // 0..7
    val paletteId: Int, // 0..7
    val voiceNotes: String,
    val personaPrompt: String,
    val isAiGenerated: Boolean,
    val lines: Map<String, List<String>>, // trigger key or "${trigger}_${category}" -> 8 lines
    val createdAtUtc: Long
)

data class StrideTask(
    val id: Long = 0,
    val title: String,
    val category: TaskCategory,
    val notes: String,
    val scheduledStartUtc: Long,
    val scheduledEndUtc: Long,
    val zoneOffsetSeconds: Int,
    val localDateKey: String,
    val actualStartUtc: Long? = null,
    val actualEndUtc: Long? = null,
    val extendedMinutes: Int = 0,
    val status: TaskStatus = TaskStatus.SCHEDULED,
    val proofImagePath: String? = null,
    val proofHashHex: String? = null,
    val xpDelta: BigInteger = BigInteger.ZERO,
    val hpDelta: Int = 0,
    val spDelta: Int = 0,
    val characterComment: String = ""
) {
    val effectiveEndUtc: Long
        get() = scheduledEndUtc + extendedMinutes * 60_000L

    val plannedMinutes: Int
        get() = (((scheduledEndUtc - scheduledStartUtc) / 60_000L).toInt()).coerceAtLeast(1)

    val actualDurationMinutes: Int
        get() {
            val start = actualStartUtc ?: return 0
            val end = actualEndUtc ?: System.currentTimeMillis()
            return (((end - start) / 60_000L).toInt()).coerceAtLeast(0)
        }
}

data class UserProgress(
    val hp: Int = 200,
    val shieldPoints: Int = 0,
    val overallXp: BigInteger = BigInteger.ZERO,
    val academicsXp: BigInteger = BigInteger.ZERO,
    val sportsXp: BigInteger = BigInteger.ZERO,
    val healthXp: BigInteger = BigInteger.ZERO,
    val dailyStreak: Int = 0,
    val bestDailyStreak: Int = 0,
    val weeklyStreak: Int = 0,
    val monthlyStreak: Int = 0,
    val yearlyLevel: Int = 0,
    val yearlyDaysAccumulated: Int = 0,
    val yearlyThemeUnlocked: Boolean = false,
    val yearlyThemeEnabled: Boolean = false,
    val isDownState: Boolean = false,
    val hadZeroHp: Boolean = false,
    val shieldFullCount: Int = 0,
    val noExtensionCleanStreak: Int = 0,
    val lastCompletedDateKey: String? = null,
    val lastShieldAwardedDateKey: String? = null,
    val lastEvaluatedDateKey: String? = null,
    val demoSeedActive: Boolean = true,
    val onboardingCompleted: Boolean = false
) {
    val mood: CharacterMood
        get() = when {
            hp <= 0 || isDownState -> CharacterMood.DOWN
            hp < 75 -> CharacterMood.STRAINED
            shieldPoints >= 250 || (hp >= 170 && dailyStreak >= 5) -> CharacterMood.THRIVING
            else -> CharacterMood.STEADY
        }
}

data class DailyActivitySummary(
    val localDateKey: String,
    val completionsCount: Int,
    val missedCount: Int,
    val academicsMinutes: Int,
    val sportsMinutes: Int,
    val healthMinutes: Int
)

enum class WidgetType(val title: String, val subtitle: String) {
    STREAK("Streak Momentum", "Daily, weekly & monthly chains"),
    CHARACTER_STATUS("Companion Status", "HP, Shield & current mood"),
    LEVEL("Level Mastery", "Overall & category rings"),
    DISCIPLINE_SCORE("Discipline Score", "30-day consistency rating"),
    CATEGORY_SPLIT("Category Split", "Weekly time distribution"),
    HEATMAP("Activity Heatmap", "12-week completion grid"),
    YEARLY_PROGRESS("Yearly Track", "365-day prestige journey")
}

enum class WidgetSize(val label: String) {
    SMALL("Small"),
    WIDE("Wide"),
    LARGE("Large")
}

data class WidgetSlot(
    val type: WidgetType,
    val size: WidgetSize = WidgetSize.WIDE,
    val pinnedOnHome: Boolean = true,
    val orderIndex: Int = 0
)

enum class BadgeId(
    val title: String,
    val description: String
) {
    FIRST_TASK("First Stride", "Complete your first proof-verified activity."),
    SEVEN_DAY_STREAK("Week Warrior", "Maintain a 7-day completion streak."),
    FIRST_WEEKLY_STREAK("Five-Day Rhythm", "Complete tasks on 5+ distinct days in a Mon-Sun week."),
    FIRST_MONTHLY_STREAK("Iron Month", "Complete tasks on 20+ distinct days in a calendar month."),
    YEARLY_UNLOCKED("Year Vanguard", "Reach a 365-day daily streak to unlock Yearly Tier."),
    TEN_PER_CATEGORY("Tri-Discipline", "Complete 10+ tasks in Academics, Sports, and Health."),
    NO_EXTENSIONS_TEN("Zero Excuses", "Complete 10 tasks without using a deadline extension."),
    SURVIVED_HP_ZERO("Second Wind", "Recover above 50 HP after hitting 0 HP Down state."),
    SHIELD_FULL("Aegis Charged", "Reach 1,000 Shield Points."),
    UNBROKEN_THREE("Unbroken Aegis", "Reach 1,000 Shield Points three separate times.")
}

data class UnlockedBadge(
    val badgeId: BadgeId,
    val unlockedAtUtc: Long?
)

data class MonologueEvent(
    val text: String,
    val trigger: CharacterTrigger,
    val timestampUtc: Long = System.currentTimeMillis()
)

data class ShieldAbsorbEvent(
    val absorbed: Int,
    val hpOverflowDamage: Int,
    val timestampUtc: Long = System.currentTimeMillis()
)

data class LevelUpEvent(
    val newLevel: BigInteger,
    val newTitle: String,
    val hpRestored: Boolean,
    val timestampUtc: Long = System.currentTimeMillis()
)
