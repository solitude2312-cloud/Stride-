package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.domain.CharacterTrigger
import com.example.domain.ProgressionEngine
import com.example.domain.StrideTask
import com.example.domain.TaskCategory
import com.example.domain.TaskStatus
import com.example.domain.TimeUtils
import com.example.domain.WidgetType
import com.example.ui.StrideUiState
import com.example.ui.components.BigIntXpText
import com.example.ui.components.MonologueBox
import com.example.ui.components.StrideWidgetCard
import com.example.ui.components.VitalBarsPanel
import com.example.ui.theme.StrideTheme

@Composable
fun HomeScreen(
    state: StrideUiState,
    onCreateTask: () -> Unit,
    onEditTask: (Long) -> Unit,
    onOpenTask: (Long) -> Unit,
    onStartTask: (Long) -> Unit,
    onExtendTask: (Long, Int) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onOpenOnboarding: () -> Unit,
    onClearDemoData: () -> Unit,
    onRefreshMonologue: () -> Unit,
    onDismissAbsorb: () -> Unit,
    onDismissLevelUp: () -> Unit,
    onShareWidget: (WidgetType) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = StrideTheme.colors
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var notifDeniedBanner by remember { mutableStateOf(false) }
    val needsNotifPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) notifDeniedBanner = true
    }

    val todayKey = TimeUtils.todayLocalDateKey(state.nowUtc)
    val todaysTasks = remember(state.tasks, todayKey) {
        state.tasks.filter {
            it.localDateKey == todayKey || it.status == TaskStatus.ACTIVE || it.status == TaskStatus.OVERDUE
        }.sortedWith(
            compareBy<StrideTask> {
                when (it.status) {
                    TaskStatus.OVERDUE -> 0
                    TaskStatus.ACTIVE -> 1
                    TaskStatus.SCHEDULED -> 2
                    TaskStatus.COMPLETED -> 3
                    TaskStatus.MISSED -> 4
                }
            }.thenBy { it.scheduledStartUtc }
        )
    }

    val overallLevel = ProgressionEngine.levelFromXp(state.progress.overallXp)
    val levelTitle = ProgressionEngine.titleForLevel(overallLevel)
    val pinnedWidgets = remember(state.widgets, state.progress.dailyStreak, state.progress.yearlyLevel) {
        state.widgets
            .filter { it.pinnedOnHome }
            .filter { slot ->
                if (slot.type == WidgetType.YEARLY_PROGRESS) {
                    state.progress.dailyStreak > 30 || state.progress.yearlyLevel >= 1
                } else true
            }
            .sortedBy { it.orderIndex }
    }

    Box(modifier = modifier.fillMaxSize().background(colors.background)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "STRIDE",
                            style = MaterialTheme.typography.headlineLarge,
                            color = colors.primaryAccent
                        )
                        Text(
                            text = "LVL $overallLevel · $levelTitle",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.card)
                                .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            BigIntXpText(xp = state.progress.overallXp, prefix = "XP ", color = colors.secondaryAccent)
                        }
                    }
                }
            }

            // Notification Permission Prompt (graceful degradation)
            if (needsNotifPermission && !notifDeniedBanner) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.card)
                            .border(1.dp, colors.secondaryAccent.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = colors.secondaryAccent)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Enable reminders for task starts & deadlines.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }) {
                            Text("Allow")
                        }
                    }
                }
            }

            // Demo Seed Banner
            if (state.progress.demoSeedActive) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.primaryAccent.copy(alpha = 0.12f))
                            .border(1.dp, colors.primaryAccent.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                            .padding(12.dp)
                    ) {
                        Text("Demo Workspace Active (5 Tasks · 5-Day Streak)", style = MaterialTheme.typography.labelLarge, color = colors.primaryAccent)
                        Spacer(Modifier.height(4.dp))
                        Text("Customize your AI persona or clear sample data anytime.", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onOpenOnboarding,
                                modifier = Modifier.testTag("customize_persona_button")
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Customize Persona")
                            }
                            TextButton(
                                onClick = onClearDemoData,
                                modifier = Modifier.testTag("clear_demo_button")
                            ) {
                                Text("Clear Demo Data", color = colors.textSecondary)
                            }
                        }
                    }
                }
            }

            // HP & Shield Bars
            item {
                VitalBarsPanel(
                    hp = state.progress.hp,
                    shieldPoints = state.progress.shieldPoints,
                    yearlyUnlocked = state.progress.yearlyThemeUnlocked,
                    isDownState = state.progress.isDownState,
                    absorbEvent = state.shieldAbsorbEvent,
                    onDismissAbsorb = onDismissAbsorb
                )
            }

            // Down-state Recovery Screen Card
            if (state.progress.isDownState || state.progress.hp <= 0) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.hpRed.copy(alpha = 0.14f))
                            .border(1.5.dp, colors.hpRed, RoundedCornerShape(18.dp))
                            .padding(16.dp)
                            .testTag("recovery_banner")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Warning, contentDescription = "Down state warning", tint = colors.hpRed)
                            Spacer(Modifier.width(8.dp))
                            Text("DOWN STATE — RECOVERY MODE", style = MaterialTheme.typography.titleMedium, color = colors.hpRed)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Streaks are safe, but new XP is halved until HP climbs above 50. Complete small on-time tasks (+10 HP each) to recover.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = onCreateTask,
                            colors = ButtonDefaults.buttonColors(containerColor = colors.hpRed)
                        ) {
                            Text("Schedule Recovery Block")
                        }
                    }
                }
            }

            // Streak Chips
            item {
                val bonusPct = ProgressionEngine.streakBonusPercent(
                    state.progress.dailyStreak,
                    state.progress.weeklyStreak,
                    state.progress.monthlyStreak
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HomeStreakChip("Daily", "${state.progress.dailyStreak}d", Modifier.weight(1f))
                    HomeStreakChip("Weekly", "${state.progress.weeklyStreak}w", Modifier.weight(1f))
                    HomeStreakChip("Monthly", "${state.progress.monthlyStreak}m", Modifier.weight(1f))
                    HomeStreakChip("XP Bonus", "+$bonusPct%", Modifier.weight(1f))
                }
            }

            // Character Monologue Box
            item {
                MonologueBox(
                    character = state.character,
                    mood = state.progress.mood,
                    monologueText = state.currentMonologue.text,
                    onTapCycle = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val trigger = if (state.progress.hp <= 0) CharacterTrigger.HP_ZERO else CharacterTrigger.TASK_START
                        onRefreshMonologue()
                    }
                )
            }

            // Today's Tasks Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Today's Tasks", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    Text("${todaysTasks.size} blocks", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                }
            }

            if (todaysTasks.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.card)
                            .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = colors.textTertiary, modifier = Modifier.size(36.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("No tasks scheduled yet today", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text("Tap + to schedule Academics, Sports, or Health blocks.", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    }
                }
            } else {
                items(todaysTasks, key = { it.id }) { task ->
                    HomeTaskCard(
                        task = task,
                        nowUtc = state.nowUtc,
                        onOpen = { onOpenTask(task.id) },
                        onStart = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onStartTask(task.id)
                        },
                        onEdit = { onEditTask(task.id) },
                        onExtend = { mins -> onExtendTask(task.id, mins) },
                        onDelete = { onDeleteTask(task.id) }
                    )
                }
            }

            // Pinned Widgets
            if (pinnedWidgets.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(4.dp))
                    Text("Pinned Widgets", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                }
                items(pinnedWidgets, key = { it.type.name }) { slot ->
                    StrideWidgetCard(
                        slot = slot,
                        progress = state.progress,
                        character = state.character,
                        tasks = state.tasks,
                        dailySummaries = state.dailySummaries,
                        onShareClick = { onShareWidget(slot.type) }
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCreateTask()
            },
            containerColor = colors.primaryAccent,
            contentColor = colors.textPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("create_task_fab")
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Create task")
        }
    }

    // Level-Up Celebration Dialog
    state.levelUpEvent?.let { ev ->
        AlertDialog(
            onDismissRequest = onDismissLevelUp,
            title = { Text("LEVEL UP · LVL ${ev.newLevel}", color = colors.primaryAccent) },
            text = {
                Text("You reached ${ev.newTitle}! Full 200 HP has been restored to your vital bar.")
            },
            confirmButton = {
                Button(onClick = onDismissLevelUp) { Text("Keep Striding") }
            }
        )
    }
}

@Composable
private fun HomeStreakChip(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = StrideTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.card)
            .border(1.dp, colors.border, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = colors.primaryAccent, modifier = Modifier.size(13.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
        }
        Spacer(Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
    }
}

@Composable
private fun HomeTaskCard(
    task: StrideTask,
    nowUtc: Long,
    onOpen: () -> Unit,
    onStart: () -> Unit,
    onEdit: () -> Unit,
    onExtend: (Int) -> Unit,
    onDelete: () -> Unit
) {
    val colors = StrideTheme.colors
    val catColor = when (task.category) {
        TaskCategory.ACADEMICS -> colors.academics
        TaskCategory.SPORTS -> colors.sports
        TaskCategory.HEALTH -> colors.health
    }
    val statusColor = when (task.status) {
        TaskStatus.SCHEDULED -> colors.textSecondary
        TaskStatus.ACTIVE -> colors.secondaryAccent
        TaskStatus.OVERDUE -> colors.hpAmber
        TaskStatus.COMPLETED -> colors.hpGreen
        TaskStatus.MISSED -> colors.hpRed
    }

    val canStartNow = task.status == TaskStatus.SCHEDULED && nowUtc >= task.scheduledStartUtc

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.card)
            .border(1.dp, if (task.status == TaskStatus.ACTIVE) colors.secondaryAccent else colors.border, RoundedCornerShape(16.dp))
            .clickable { onOpen() }
            .padding(14.dp)
            .testTag("task_card_${task.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(catColor.copy(alpha = 0.18f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(task.category.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = catColor)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(statusColor.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(task.status.name, style = MaterialTheme.typography.labelSmall, color = statusColor)
                }
            }

            Text(
                text = "${TimeUtils.formatClockTime(task.scheduledStartUtc)} – ${TimeUtils.formatClockTime(task.effectiveEndUtc)}",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary
            )
        }

        Spacer(Modifier.height(8.dp))
        Text(task.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
        if (task.notes.isNotBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(task.notes, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary, maxLines = 2)
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            when (task.status) {
                TaskStatus.SCHEDULED -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = {
                                onStart()
                                if (canStartNow) onOpen()
                            },
                            enabled = canStartNow,
                            colors = ButtonDefaults.buttonColors(containerColor = colors.primaryAccent),
                            modifier = Modifier.testTag("start_task_${task.id}")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (canStartNow) "Start" else "Starts ${TimeUtils.formatClockTime(task.scheduledStartUtc)}")
                        }
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit task", tint = colors.textSecondary)
                        }
                    }
                }
                TaskStatus.ACTIVE -> {
                    val remainingSec = ((task.effectiveEndUtc - nowUtc) / 1000L).coerceAtLeast(0L)
                    Button(
                        onClick = onOpen,
                        colors = ButtonDefaults.buttonColors(containerColor = colors.secondaryAccent, contentColor = colors.background)
                    ) {
                        Text("Live · ${TimeUtils.formatCountdown(remainingSec)}")
                    }
                }
                TaskStatus.OVERDUE -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(onClick = onOpen, colors = ButtonDefaults.buttonColors(containerColor = colors.hpAmber, contentColor = colors.background)) {
                            Text("Attach Proof")
                        }
                        if (task.extendedMinutes == 0) {
                            OutlinedButton(onClick = { onExtend(15) }) { Text("+15m") }
                        }
                    }
                }
                TaskStatus.COMPLETED -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = colors.hpGreen, modifier = Modifier.size(18.dp))
                        Text("+${ProgressionEngine.formatCompact(task.xpDelta)} XP", style = MaterialTheme.typography.labelMedium, color = colors.hpGreen)
                    }
                }
                TaskStatus.MISSED -> {
                    Text(
                        text = "${ProgressionEngine.formatCompact(task.xpDelta)} XP · ${task.hpDelta} HP",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.hpRed
                    )
                }
            }

            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete task", tint = colors.textTertiary)
            }
        }
    }
}
