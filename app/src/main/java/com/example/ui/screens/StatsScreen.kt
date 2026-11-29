package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.ProgressionEngine
import com.example.domain.TaskCategory
import com.example.domain.TaskStatus
import com.example.domain.TimeUtils
import com.example.domain.WidgetSize
import com.example.ui.StrideUiState
import com.example.ui.components.HeatmapWidgetBody
import com.example.ui.theme.StrideTheme
import kotlin.math.roundToInt

enum class StatsHorizon(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly")
}

@Composable
fun StatsScreen(
    state: StrideUiState,
    modifier: Modifier = Modifier
) {
    val colors = StrideTheme.colors
    var horizon by remember { mutableStateOf(StatsHorizon.WEEKLY) }
    val todayKey = TimeUtils.todayLocalDateKey(state.nowUtc)
    val weekKey = TimeUtils.weekKeyMondayStart(todayKey)
    val monthKey = TimeUtils.monthKey(todayKey)

    val filteredTasks = remember(state.tasks, horizon, todayKey) {
        state.tasks.filter { task ->
            when (horizon) {
                StatsHorizon.DAILY -> task.localDateKey == todayKey
                StatsHorizon.WEEKLY -> TimeUtils.weekKeyMondayStart(task.localDateKey) == weekKey
                StatsHorizon.MONTHLY -> TimeUtils.monthKey(task.localDateKey) == monthKey
            }
        }
    }

    val completed = filteredTasks.filter { it.status == TaskStatus.COMPLETED }
    val missed = filteredTasks.filter { it.status == TaskStatus.MISSED }
    val completionRate = if (completed.size + missed.size > 0) {
        ((completed.size.toFloat() / (completed.size + missed.size).toFloat()) * 100f).roundToInt()
    } else 0

    val acadMin = completed.filter { it.category == TaskCategory.ACADEMICS }.sumOf { it.actualDurationMinutes.coerceAtLeast(it.plannedMinutes) }
    val sportsMin = completed.filter { it.category == TaskCategory.SPORTS }.sumOf { it.actualDurationMinutes.coerceAtLeast(it.plannedMinutes) }
    val healthMin = completed.filter { it.category == TaskCategory.HEALTH }.sumOf { it.actualDurationMinutes.coerceAtLeast(it.plannedMinutes) }

    val (disciplineScore, trend) = remember(state.tasks, state.progress.dailyStreak, todayKey) {
        ProgressionEngine.computeDisciplineScoreAndTrend(state.tasks, state.progress.dailyStreak, todayKey)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(colors.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Analytics", style = MaterialTheme.typography.headlineLarge, color = colors.textPrimary)
            Spacer(Modifier.height(4.dp))
            Text("Calculated strictly from verified local logs", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
        }

        // Daily / Weekly / Monthly Switcher
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatsHorizon.entries.forEach { h ->
                    val selected = horizon == h
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) colors.primaryAccent.copy(alpha = 0.2f) else colors.card)
                            .border(1.dp, if (selected) colors.primaryAccent else colors.border, RoundedCornerShape(12.dp))
                            .clickable { horizon = h }
                            .testTag("stats_horizon_${h.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(h.label, style = MaterialTheme.typography.labelLarge, color = if (selected) colors.primaryAccent else colors.textSecondary)
                    }
                }
            }
        }

        // Summary KPIs
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatsKpiCard("Completed", "${completed.size}", colors.hpGreen, Modifier.weight(1f))
                StatsKpiCard("Completion Rate", "$completionRate%", colors.secondaryAccent, Modifier.weight(1f))
                StatsKpiCard("Discipline", "$disciplineScore", colors.primaryAccent, Modifier.weight(1f))
            }
        }

        // Hours per Category Bar Chart
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.card)
                    .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                    .padding(16.dp)
            ) {
                Text("HOURS PER CATEGORY (${horizon.label.uppercase()})", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                Spacer(Modifier.height(14.dp))

                val maxMin = maxOf(acadMin, sportsMin, healthMin, 60).toFloat()
                Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                    val bars = listOf(
                        acadMin to colors.academics,
                        sportsMin to colors.sports,
                        healthMin to colors.health
                    )
                    val slotW = size.width / bars.size
                    val barW = slotW * 0.48f
                    bars.forEachIndexed { idx, (mins, barColor) ->
                        val ratio = (mins.toFloat() / maxMin).coerceIn(0f, 1f)
                        val barH = (size.height - 16.dp.toPx()) * ratio
                        val left = idx * slotW + (slotW - barW) / 2f
                        val top = size.height - barH
                        drawRoundRect(
                            color = colors.background,
                            topLeft = Offset(left, 0f),
                            size = Size(barW, size.height),
                            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                        )
                        if (barH > 0f) {
                            drawRoundRect(
                                color = barColor,
                                topLeft = Offset(left, top),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    Text("Acad: ${TimeUtils.formatDurationMinutes(acadMin)}", style = MaterialTheme.typography.labelMedium, color = colors.academics)
                    Text("Sports: ${TimeUtils.formatDurationMinutes(sportsMin)}", style = MaterialTheme.typography.labelMedium, color = colors.sports)
                    Text("Health: ${TimeUtils.formatDurationMinutes(healthMin)}", style = MaterialTheme.typography.labelMedium, color = colors.health)
                }
            }
        }

        // 30-Day Discipline Trend
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.card)
                    .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                    .padding(16.dp)
            ) {
                Text("30-DAY DISCIPLINE TREND", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                Spacer(Modifier.height(10.dp))
                if (trend.size >= 2) {
                    Canvas(modifier = Modifier.fillMaxWidth().height(90.dp)) {
                        val minV = trend.minOrNull() ?: 0f
                        val maxV = (trend.maxOrNull() ?: 1000f).coerceAtLeast(minV + 1f)
                        val stepX = size.width / (trend.size - 1)
                        val path = Path()
                        trend.forEachIndexed { idx, v ->
                            val x = idx * stepX
                            val y = size.height - ((v - minV) / (maxV - minV)) * (size.height - 12f) - 6f
                            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(path, colors.secondaryAccent, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                    }
                }
            }
        }

        // 12-Week Calendar Heatmap
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.card)
                    .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                    .padding(16.dp)
            ) {
                Text("12-WEEK COMPLETION HEATMAP", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                Spacer(Modifier.height(10.dp))
                HeatmapWidgetBody(dailySummaries = state.dailySummaries, size = WidgetSize.LARGE)
            }
        }
    }
}

@Composable
private fun StatsKpiCard(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    val colors = StrideTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(colors.card)
            .border(1.dp, colors.border, RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.headlineMedium, color = accent)
    }
}
