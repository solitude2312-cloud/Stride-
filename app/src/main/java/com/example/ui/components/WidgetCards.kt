package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.CharacterPack
import com.example.domain.DailyActivitySummary
import com.example.domain.ProgressionEngine
import com.example.domain.StrideTask
import com.example.domain.TaskCategory
import com.example.domain.TaskStatus
import com.example.domain.TimeUtils
import com.example.domain.UserProgress
import com.example.domain.WidgetSize
import com.example.domain.WidgetSlot
import com.example.domain.WidgetType
import com.example.ui.theme.StrideTheme

@Composable
fun StrideWidgetCard(
    slot: WidgetSlot,
    progress: UserProgress,
    character: CharacterPack,
    tasks: List<StrideTask>,
    dailySummaries: List<DailyActivitySummary>,
    onShareClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = StrideTheme.colors
    val heightMin = when (slot.size) {
        WidgetSize.SMALL -> 112.dp
        WidgetSize.WIDE -> 136.dp
        WidgetSize.LARGE -> 200.dp
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.card)
            .border(1.dp, colors.border, RoundedCornerShape(18.dp))
            .padding(14.dp)
            .testTag("widget_${slot.type.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = slot.type.title.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
                fontWeight = FontWeight.Bold
            )
            if (onShareClick != null) {
                IconButton(
                    onClick = onShareClick,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "Share ${slot.type.title}",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        Box(modifier = Modifier.fillMaxWidth().padding(bottom = if (heightMin > 136.dp) 4.dp else 0.dp)) {
            when (slot.type) {
                WidgetType.STREAK -> StreakWidgetBody(progress, slot.size)
                WidgetType.CHARACTER_STATUS -> CharacterStatusWidgetBody(progress, character, slot.size)
                WidgetType.LEVEL -> LevelWidgetBody(progress, slot.size)
                WidgetType.DISCIPLINE_SCORE -> DisciplineWidgetBody(progress, tasks, slot.size)
                WidgetType.CATEGORY_SPLIT -> CategorySplitWidgetBody(tasks, slot.size)
                WidgetType.HEATMAP -> HeatmapWidgetBody(dailySummaries, slot.size)
                WidgetType.YEARLY_PROGRESS -> YearlyWidgetBody(progress, slot.size)
            }
        }
    }
}

@Composable
private fun StreakWidgetBody(progress: UserProgress, size: WidgetSize) {
    val colors = StrideTheme.colors
    val nextMilestone = listOf(3, 7, 14, 30, 60, 100, 180, 365).firstOrNull { it > progress.dailyStreak } ?: 365
    val daysToNext = (nextMilestone - progress.dailyStreak).coerceAtLeast(0)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Filled.LocalFireDepartment, contentDescription = "Streak flame", tint = colors.primaryAccent, modifier = Modifier.size(28.dp))
            Column {
                Text("${progress.dailyStreak}d Daily", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                Text("Best ${progress.bestDailyStreak}d · ${daysToNext}d to ${nextMilestone}d", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
            }
        }
        if (size != WidgetSize.SMALL) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StreakChipSmall("Weekly", "${progress.weeklyStreak}w", Modifier.weight(1f))
                StreakChipSmall("Monthly", "${progress.monthlyStreak}m", Modifier.weight(1f))
                StreakChipSmall("Bonus", "+${ProgressionEngine.streakBonusPercent(progress.dailyStreak, progress.weeklyStreak, progress.monthlyStreak)}%", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun StreakChipSmall(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = StrideTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(colors.background)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
        Text(value, style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
    }
}

@Composable
private fun CharacterStatusWidgetBody(progress: UserProgress, character: CharacterPack, size: WidgetSize) {
    val colors = StrideTheme.colors
    val lvl = ProgressionEngine.levelFromXp(progress.overallXp)
    val title = ProgressionEngine.titleForLevel(lvl)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CharacterAvatar(character.avatarStyleId, character.paletteId, size = 40.dp)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("${character.name} · ${progress.mood.label}", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Text("Lvl $lvl · $title", style = MaterialTheme.typography.bodyMedium, color = colors.secondaryAccent)
            }
        }
        if (size != WidgetSize.SMALL) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("HP ${progress.hp}/200", style = MaterialTheme.typography.labelMedium, color = colors.hpGreen)
                Text("SP ${progress.shieldPoints}/1000", style = MaterialTheme.typography.labelMedium, color = colors.shieldStart)
            }
        }
    }
}

@Composable
private fun LevelWidgetBody(progress: UserProgress, size: WidgetSize) {
    val colors = StrideTheme.colors
    val overallLvl = ProgressionEngine.levelFromXp(progress.overallXp)
    val acadLvl = ProgressionEngine.levelFromXp(progress.academicsXp)
    val sportsLvl = ProgressionEngine.levelFromXp(progress.sportsXp)
    val healthLvl = ProgressionEngine.levelFromXp(progress.healthXp)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Column {
                Text("LVL $overallLvl", style = MaterialTheme.typography.headlineMedium, color = colors.primaryAccent)
                Text(ProgressionEngine.titleForLevel(overallLvl), style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
            }
            BigIntXpText(xp = progress.overallXp, prefix = "XP ", color = colors.textPrimary)
        }
        if (size != WidgetSize.SMALL) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                MiniLevelRing("Acad", acadLvl.toString(), ProgressionEngine.levelProgressFraction(progress.academicsXp), colors.academics)
                MiniLevelRing("Sports", sportsLvl.toString(), ProgressionEngine.levelProgressFraction(progress.sportsXp), colors.sports)
                MiniLevelRing("Health", healthLvl.toString(), ProgressionEngine.levelProgressFraction(progress.healthXp), colors.health)
            }
        }
    }
}

@Composable
private fun MiniLevelRing(label: String, levelText: String, fraction: Float, ringColor: Color) {
    val colors = StrideTheme.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(46.dp)) {
            Canvas(modifier = Modifier.size(46.dp)) {
                drawArc(colors.background, 0f, 360f, false, style = Stroke(5.dp.toPx()))
                drawArc(ringColor, -90f, 360f * fraction.coerceIn(0.05f, 1f), false, style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
            }
            Text(levelText, style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
        }
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
    }
}

@Composable
private fun DisciplineWidgetBody(progress: UserProgress, tasks: List<StrideTask>, size: WidgetSize) {
    val colors = StrideTheme.colors
    val todayKey = TimeUtils.todayLocalDateKey()
    val (score, trend) = ProgressionEngine.computeDisciplineScoreAndTrend(tasks, progress.dailyStreak, todayKey)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            Text("$score", style = MaterialTheme.typography.headlineLarge, color = colors.secondaryAccent)
            Text("30-day rating", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
        }
        if (size != WidgetSize.SMALL && trend.size >= 2) {
            val chartHeight = if (size == WidgetSize.LARGE) 86.dp else 44.dp
            Canvas(modifier = Modifier.fillMaxWidth().height(chartHeight)) {
                val minV = trend.minOrNull() ?: 0f
                val maxV = (trend.maxOrNull() ?: 1000f).coerceAtLeast(minV + 1f)
                val stepX = this.size.width / (trend.size - 1)
                val path = Path()
                trend.forEachIndexed { idx, v ->
                    val x = idx * stepX
                    val y = this.size.height - ((v - minV) / (maxV - minV)) * (this.size.height - 8f) - 4f
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, colors.secondaryAccent, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
            }
        }
    }
}

@Composable
private fun CategorySplitWidgetBody(tasks: List<StrideTask>, size: WidgetSize) {
    val colors = StrideTheme.colors
    val todayKey = TimeUtils.todayLocalDateKey()
    val weekStart = TimeUtils.weekKeyMondayStart(todayKey)
    val completedThisWeek = tasks.filter {
        it.status == TaskStatus.COMPLETED && TimeUtils.weekKeyMondayStart(it.localDateKey) == weekStart
    }
    val acadMin = completedThisWeek.filter { it.category == TaskCategory.ACADEMICS }.sumOf { it.plannedMinutes }
    val sportsMin = completedThisWeek.filter { it.category == TaskCategory.SPORTS }.sumOf { it.plannedMinutes }
    val healthMin = completedThisWeek.filter { it.category == TaskCategory.HEALTH }.sumOf { it.plannedMinutes }
    val total = (acadMin + sportsMin + healthMin).coerceAtLeast(1)

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Canvas(modifier = Modifier.size(if (size == WidgetSize.LARGE) 84.dp else 56.dp)) {
            val stroke = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Butt)
            if (acadMin + sportsMin + healthMin == 0) {
                drawArc(colors.background, 0f, 360f, false, style = stroke)
            } else {
                var start = -90f
                val slices = listOf(acadMin to colors.academics, sportsMin to colors.sports, healthMin to colors.health)
                slices.forEach { (mins, c) ->
                    val sweep = (mins.toFloat() / total.toFloat()) * 360f
                    if (sweep > 0f) {
                        drawArc(c, start, sweep, false, style = stroke)
                        start += sweep
                    }
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Acad ${TimeUtils.formatDurationMinutes(acadMin)}", style = MaterialTheme.typography.bodyMedium, color = colors.academics)
            Text("Sports ${TimeUtils.formatDurationMinutes(sportsMin)}", style = MaterialTheme.typography.bodyMedium, color = colors.sports)
            Text("Health ${TimeUtils.formatDurationMinutes(healthMin)}", style = MaterialTheme.typography.bodyMedium, color = colors.health)
        }
    }
}

@Composable
fun HeatmapWidgetBody(dailySummaries: List<DailyActivitySummary>, size: WidgetSize) {
    val colors = StrideTheme.colors
    val todayKey = TimeUtils.todayLocalDateKey()
    val map = dailySummaries.associateBy { it.localDateKey }
    val weeks = if (size == WidgetSize.SMALL) 6 else 12
    val totalDays = weeks * 7
    val startKey = TimeUtils.shiftDateKey(todayKey, -(totalDays - 1))

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(modifier = Modifier.fillMaxWidth().height(if (size == WidgetSize.LARGE) 110.dp else 80.dp)) {
            val cols = weeks
            val rows = 7
            val gap = 4.dp.toPx()
            val cellW = (this.size.width - gap * (cols - 1)) / cols
            val cellH = (this.size.height - gap * (rows - 1)) / rows
            val cellSize = minOf(cellW, cellH)
            val totalGridW = cols * cellSize + (cols - 1) * gap
            val offsetX = (this.size.width - totalGridW) / 2f

            for (i in 0 until totalDays) {
                val key = TimeUtils.shiftDateKey(startKey, i)
                val count = map[key]?.completionsCount ?: 0
                val col = i / 7
                val row = i % 7
                val cellColor = when {
                    count <= 0 -> colors.background
                    count == 1 -> colors.primaryAccent.copy(alpha = 0.4f)
                    count == 2 -> colors.primaryAccent.copy(alpha = 0.72f)
                    else -> colors.primaryAccent
                }
                drawRoundRect(
                    color = cellColor,
                    topLeft = Offset(offsetX + col * (cellSize + gap), row * (cellSize + gap)),
                    size = Size(cellSize, cellSize),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
            }
        }
        Text("Last $weeks weeks", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
    }
}

@Composable
private fun YearlyWidgetBody(progress: UserProgress, size: WidgetSize) {
    val colors = StrideTheme.colors
    val daysIntoYear = progress.yearlyDaysAccumulated % 365
    val fraction = (daysIntoYear.toFloat() / 365f).coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (progress.yearlyLevel >= 1) {
            Text(ProgressionEngine.titleForYearlyLevel(progress.yearlyLevel), style = MaterialTheme.typography.titleLarge, color = colors.primaryAccent)
            Text("Permanent +${ProgressionEngine.yearlyBonusPercent(progress.yearlyLevel)}% XP · $daysIntoYear/365 toward Year ${progress.yearlyLevel + 1}", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
        } else {
            val statusLabel = if (progress.dailyStreak > 30) {
                "$daysIntoYear / 365 days toward Yearly Tier"
            } else {
                "$daysIntoYear / 365 days (highlights after 30d streak)"
            }
            Text(statusLabel, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(colors.background)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceAtLeast(0.02f))
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(colors.primaryAccent)
            )
        }
    }
}
