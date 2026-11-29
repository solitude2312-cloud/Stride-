package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.UserProgress
import com.example.domain.WidgetSize
import com.example.domain.WidgetSlot
import com.example.domain.WidgetType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigInteger

private val Context.strideDataStore: DataStore<Preferences> by preferencesDataStore(name = "stride_prefs")

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val HP = intPreferencesKey("hp")
        val SHIELD_POINTS = intPreferencesKey("shield_points")
        val OVERALL_XP = stringPreferencesKey("overall_xp")
        val ACADEMICS_XP = stringPreferencesKey("academics_xp")
        val SPORTS_XP = stringPreferencesKey("sports_xp")
        val HEALTH_XP = stringPreferencesKey("health_xp")
        val DAILY_STREAK = intPreferencesKey("daily_streak")
        val BEST_DAILY_STREAK = intPreferencesKey("best_daily_streak")
        val WEEKLY_STREAK = intPreferencesKey("weekly_streak")
        val MONTHLY_STREAK = intPreferencesKey("monthly_streak")
        val YEARLY_LEVEL = intPreferencesKey("yearly_level")
        val YEARLY_DAYS_ACC = intPreferencesKey("yearly_days_acc")
        val YEARLY_THEME_UNLOCKED = booleanPreferencesKey("yearly_theme_unlocked")
        val YEARLY_THEME_ENABLED = booleanPreferencesKey("yearly_theme_enabled")
        val IS_DOWN_STATE = booleanPreferencesKey("is_down_state")
        val HAD_ZERO_HP = booleanPreferencesKey("had_zero_hp")
        val SHIELD_FULL_COUNT = intPreferencesKey("shield_full_count")
        val NO_EXT_CLEAN_STREAK = intPreferencesKey("no_ext_clean_streak")
        val LAST_COMPLETED_DATE = stringPreferencesKey("last_completed_date")
        val LAST_SHIELD_DATE = stringPreferencesKey("last_shield_date")
        val LAST_EVALUATED_DATE = stringPreferencesKey("last_evaluated_date")
        val DEMO_SEED_ACTIVE = booleanPreferencesKey("demo_seed_active")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val INITIALIZED = booleanPreferencesKey("initialized")
        val WIDGET_LAYOUT_JSON = stringPreferencesKey("widget_layout_json")
        val RECENT_LINES_JSON = stringPreferencesKey("recent_lines_json")
    }

    val progressFlow: Flow<UserProgress> = context.strideDataStore.data.map { prefs ->
        mapPrefsToProgress(prefs)
    }

    val widgetsFlow: Flow<List<WidgetSlot>> = context.strideDataStore.data.map { prefs ->
        decodeWidgets(prefs[Keys.WIDGET_LAYOUT_JSON])
    }

    val recentLinesFlow: Flow<List<String>> = context.strideDataStore.data.map { prefs ->
        decodeRecentLines(prefs[Keys.RECENT_LINES_JSON])
    }

    suspend fun isInitialized(): Boolean =
        context.strideDataStore.data.first()[Keys.INITIALIZED] == true

    suspend fun markInitialized() {
        context.strideDataStore.edit { it[Keys.INITIALIZED] = true }
    }

    suspend fun getProgressSync(): UserProgress =
        mapPrefsToProgress(context.strideDataStore.data.first())

    suspend fun getWidgetsSync(): List<WidgetSlot> =
        decodeWidgets(context.strideDataStore.data.first()[Keys.WIDGET_LAYOUT_JSON])

    suspend fun getRecentLinesSync(): List<String> =
        decodeRecentLines(context.strideDataStore.data.first()[Keys.RECENT_LINES_JSON])

    suspend fun saveProgress(progress: UserProgress) {
        context.strideDataStore.edit { prefs ->
            prefs[Keys.HP] = progress.hp
            prefs[Keys.SHIELD_POINTS] = progress.shieldPoints
            prefs[Keys.OVERALL_XP] = progress.overallXp.toString()
            prefs[Keys.ACADEMICS_XP] = progress.academicsXp.toString()
            prefs[Keys.SPORTS_XP] = progress.sportsXp.toString()
            prefs[Keys.HEALTH_XP] = progress.healthXp.toString()
            prefs[Keys.DAILY_STREAK] = progress.dailyStreak
            prefs[Keys.BEST_DAILY_STREAK] = progress.bestDailyStreak
            prefs[Keys.WEEKLY_STREAK] = progress.weeklyStreak
            prefs[Keys.MONTHLY_STREAK] = progress.monthlyStreak
            prefs[Keys.YEARLY_LEVEL] = progress.yearlyLevel
            prefs[Keys.YEARLY_DAYS_ACC] = progress.yearlyDaysAccumulated
            prefs[Keys.YEARLY_THEME_UNLOCKED] = progress.yearlyThemeUnlocked
            prefs[Keys.YEARLY_THEME_ENABLED] = progress.yearlyThemeEnabled
            prefs[Keys.IS_DOWN_STATE] = progress.isDownState
            prefs[Keys.HAD_ZERO_HP] = progress.hadZeroHp
            prefs[Keys.SHIELD_FULL_COUNT] = progress.shieldFullCount
            prefs[Keys.NO_EXT_CLEAN_STREAK] = progress.noExtensionCleanStreak
            if (progress.lastCompletedDateKey != null) {
                prefs[Keys.LAST_COMPLETED_DATE] = progress.lastCompletedDateKey
            } else {
                prefs.remove(Keys.LAST_COMPLETED_DATE)
            }
            if (progress.lastShieldAwardedDateKey != null) {
                prefs[Keys.LAST_SHIELD_DATE] = progress.lastShieldAwardedDateKey
            } else {
                prefs.remove(Keys.LAST_SHIELD_DATE)
            }
            if (progress.lastEvaluatedDateKey != null) {
                prefs[Keys.LAST_EVALUATED_DATE] = progress.lastEvaluatedDateKey
            } else {
                prefs.remove(Keys.LAST_EVALUATED_DATE)
            }
            prefs[Keys.DEMO_SEED_ACTIVE] = progress.demoSeedActive
            prefs[Keys.ONBOARDING_COMPLETED] = progress.onboardingCompleted
            prefs[Keys.INITIALIZED] = true
        }
    }

    suspend fun saveWidgets(slots: List<WidgetSlot>) {
        val arr = JSONArray()
        slots.sortedBy { it.orderIndex }.forEachIndexed { idx, slot ->
            arr.put(JSONObject().apply {
                put("type", slot.type.name)
                put("size", slot.size.name)
                put("pinned", slot.pinnedOnHome)
                put("order", idx)
            })
        }
        context.strideDataStore.edit { it[Keys.WIDGET_LAYOUT_JSON] = arr.toString() }
    }

    suspend fun saveRecentLines(lines: List<String>) {
        val arr = JSONArray()
        lines.takeLast(3).forEach { arr.put(it) }
        context.strideDataStore.edit { it[Keys.RECENT_LINES_JSON] = arr.toString() }
    }

    suspend fun resetAll(onboardingCompleted: Boolean = true) {
        saveProgress(
            UserProgress(
                hp = 200,
                shieldPoints = 0,
                demoSeedActive = false,
                onboardingCompleted = onboardingCompleted
            )
        )
        saveWidgets(defaultWidgets())
        saveRecentLines(emptyList())
    }

    private fun mapPrefsToProgress(prefs: Preferences): UserProgress {
        return UserProgress(
            hp = prefs[Keys.HP] ?: 200,
            shieldPoints = prefs[Keys.SHIELD_POINTS] ?: 0,
            overallXp = prefs[Keys.OVERALL_XP]?.toBigIntegerOrNull() ?: BigInteger.ZERO,
            academicsXp = prefs[Keys.ACADEMICS_XP]?.toBigIntegerOrNull() ?: BigInteger.ZERO,
            sportsXp = prefs[Keys.SPORTS_XP]?.toBigIntegerOrNull() ?: BigInteger.ZERO,
            healthXp = prefs[Keys.HEALTH_XP]?.toBigIntegerOrNull() ?: BigInteger.ZERO,
            dailyStreak = prefs[Keys.DAILY_STREAK] ?: 0,
            bestDailyStreak = prefs[Keys.BEST_DAILY_STREAK] ?: 0,
            weeklyStreak = prefs[Keys.WEEKLY_STREAK] ?: 0,
            monthlyStreak = prefs[Keys.MONTHLY_STREAK] ?: 0,
            yearlyLevel = prefs[Keys.YEARLY_LEVEL] ?: 0,
            yearlyDaysAccumulated = prefs[Keys.YEARLY_DAYS_ACC] ?: 0,
            yearlyThemeUnlocked = prefs[Keys.YEARLY_THEME_UNLOCKED] ?: false,
            yearlyThemeEnabled = prefs[Keys.YEARLY_THEME_ENABLED] ?: false,
            isDownState = prefs[Keys.IS_DOWN_STATE] ?: false,
            hadZeroHp = prefs[Keys.HAD_ZERO_HP] ?: false,
            shieldFullCount = prefs[Keys.SHIELD_FULL_COUNT] ?: 0,
            noExtensionCleanStreak = prefs[Keys.NO_EXT_CLEAN_STREAK] ?: 0,
            lastCompletedDateKey = prefs[Keys.LAST_COMPLETED_DATE],
            lastShieldAwardedDateKey = prefs[Keys.LAST_SHIELD_DATE],
            lastEvaluatedDateKey = prefs[Keys.LAST_EVALUATED_DATE],
            demoSeedActive = prefs[Keys.DEMO_SEED_ACTIVE] ?: true,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false
        )
    }

    private fun decodeWidgets(raw: String?): List<WidgetSlot> {
        if (raw.isNullOrBlank()) return defaultWidgets()
        return runCatching {
            val arr = JSONArray(raw)
            val parsed = (0 until arr.length()).mapNotNull { i ->
                val obj = arr.getJSONObject(i)
                val type = runCatching { WidgetType.valueOf(obj.getString("type")) }.getOrNull() ?: return@mapNotNull null
                val size = runCatching { WidgetSize.valueOf(obj.getString("size")) }.getOrNull() ?: WidgetSize.WIDE
                WidgetSlot(
                    type = type,
                    size = size,
                    pinnedOnHome = obj.optBoolean("pinned", true),
                    orderIndex = obj.optInt("order", i)
                )
            }
            val missing = WidgetType.entries.filter { t -> parsed.none { it.type == t } }
                .mapIndexed { idx, t ->
                    WidgetSlot(t, WidgetSize.WIDE, pinnedOnHome = false, orderIndex = parsed.size + idx)
                }
            (parsed + missing).sortedBy { it.orderIndex }
        }.getOrElse { defaultWidgets() }
    }

    private fun decodeRecentLines(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.getString(it) }
        }.getOrElse { emptyList() }
    }

    companion object {
        fun defaultWidgets(): List<WidgetSlot> = listOf(
            WidgetSlot(WidgetType.STREAK, WidgetSize.WIDE, pinnedOnHome = true, orderIndex = 0),
            WidgetSlot(WidgetType.CHARACTER_STATUS, WidgetSize.WIDE, pinnedOnHome = true, orderIndex = 1),
            WidgetSlot(WidgetType.LEVEL, WidgetSize.SMALL, pinnedOnHome = true, orderIndex = 2),
            WidgetSlot(WidgetType.CATEGORY_SPLIT, WidgetSize.SMALL, pinnedOnHome = true, orderIndex = 3),
            WidgetSlot(WidgetType.DISCIPLINE_SCORE, WidgetSize.WIDE, pinnedOnHome = false, orderIndex = 4),
            WidgetSlot(WidgetType.HEATMAP, WidgetSize.LARGE, pinnedOnHome = false, orderIndex = 5),
            WidgetSlot(WidgetType.YEARLY_PROGRESS, WidgetSize.WIDE, pinnedOnHome = false, orderIndex = 6)
        )
    }
}
